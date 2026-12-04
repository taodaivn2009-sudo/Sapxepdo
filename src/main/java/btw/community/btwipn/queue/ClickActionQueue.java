package btw.community.btwipn.queue;

import btw.community.btwipn.config.ModConfig;
import btw.community.btwipn.inventory.ItemStackHelper;
import net.minecraft.src.Container;
import net.minecraft.src.GuiContainer;
import net.minecraft.src.ItemStack;
import net.minecraft.src.Minecraft;
import net.minecraft.src.Slot;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Tick-paced click queue that exclusively routes all item movement through
 * PlayerControllerMP.windowClick(...) so the server validates every action.
 * Supports both GUI container batches (sort/transfer) and in-world Auto-Refill
 * on inventoryContainer (windowId = 0), with strict abort invariants.
 */
public final class ClickActionQueue {

    public enum SessionMode {
        GUI_CONTAINER,
        IN_WORLD_AUTO_REFILL
    }

    private final ModConfig config;
    private final Deque<ClickAction> queue = new ArrayDeque<>();
    private Container activeContainer;
    private int activeWindowId = -1;
    private SessionMode activeMode = SessionMode.GUI_CONTAINER;

    public ClickActionQueue(ModConfig config) {
        this.config = config;
    }

    public boolean isRunning() {
        return !queue.isEmpty();
    }

    public int getPendingCount() {
        return queue.size();
    }

    public void cancel() {
        queue.clear();
        activeContainer = null;
        activeWindowId = -1;
        activeMode = SessionMode.GUI_CONTAINER;
    }

    /**
     * Enqueues a verified batch of click actions for the currently open GuiContainer.
     */
    public boolean enqueueBatch(Minecraft mc, Container container, List<ClickAction> actions) {
        return enqueueBatch(mc, container, actions, SessionMode.GUI_CONTAINER);
    }

    /**
     * Enqueues a verified batch of click actions in the given session mode.
     * Refuses to start if another batch is running or cursor holds an unexpected item.
     */
    public boolean enqueueBatch(Minecraft mc, Container container, List<ClickAction> actions, SessionMode mode) {
        if (actions == null || actions.isEmpty() || mode == null) {
            return false;
        }
        if (isRunning()) {
            return false;
        }
        if (!isContextValid(mc, container, mode)) {
            return false;
        }
        if (mc.thePlayer.inventory.getItemStack() != null) {
            return false;
        }

        this.activeContainer = container;
        this.activeWindowId = container.windowId;
        this.activeMode = mode;
        this.queue.addAll(actions);
        return true;
    }

    /**
     * Called once per client tick from MinecraftTickMixin (Minecraft.runTick).
     */
    public void onClientTick(Minecraft mc) {
        if (queue.isEmpty()) {
            return;
        }

        if (!isActiveSessionValid(mc)) {
            cancel();
            return;
        }

        Container container = mc.thePlayer.openContainer;
        int limit = config.getClicksPerTick();
        if (limit < ModConfig.MIN_CLICKS_PER_TICK) {
            limit = ModConfig.MIN_CLICKS_PER_TICK;
        } else if (limit > ModConfig.MAX_CLICKS_PER_TICK) {
            limit = ModConfig.MAX_CLICKS_PER_TICK;
        }

        for (int i = 0; i < limit && !queue.isEmpty(); i++) {
            if (!isActiveSessionValid(mc)) {
                cancel();
                return;
            }

            ClickAction action = queue.peekFirst();
            if (action == null) {
                break;
            }

            int slotNum = action.getSlotNumber();
            if (container.inventorySlots == null
                    || slotNum < 0
                    || slotNum >= container.inventorySlots.size()) {
                cancel();
                return;
            }

            Object slotObj = container.inventorySlots.get(slotNum);
            if (!(slotObj instanceof Slot)) {
                cancel();
                return;
            }
            Slot slot = (Slot) slotObj;

            if (action.shouldVerifySlot()) {
                ItemStack actualSlot = slot.getStack();
                if (!ItemStackHelper.isExactSameStack(actualSlot, action.getExpectedSlotBefore())) {
                    cancel();
                    return;
                }
            }

            if (action.shouldVerifyCursor()) {
                ItemStack actualCursor = mc.thePlayer.inventory.getItemStack();
                if (!ItemStackHelper.isExactSameStack(actualCursor, action.getExpectedCursorBefore())) {
                    cancel();
                    return;
                }
            }

            if (action.shouldVerifyHotbar()) {
                int hbIdx = action.getExpectedHotbarIndex();
                if (hbIdx < 0 || hbIdx >= 9) {
                    cancel();
                    return;
                }
                ItemStack actualHotbar = mc.thePlayer.inventory.getStackInSlot(hbIdx);
                if (!ItemStackHelper.isExactSameStack(actualHotbar, action.getExpectedHotbarBefore())) {
                    cancel();
                    return;
                }
            }

            queue.pollFirst();
            mc.playerController.windowClick(
                    activeWindowId,
                    slotNum,
                    action.getMouseButton(),
                    action.getMode(),
                    mc.thePlayer
            );
        }

        if (queue.isEmpty()) {
            activeContainer = null;
            activeWindowId = -1;
            activeMode = SessionMode.GUI_CONTAINER;
        }
    }

    private boolean isContextValid(Minecraft mc, Container container, SessionMode mode) {
        if (mc == null || mc.theWorld == null || mc.thePlayer == null || mc.playerController == null) {
            return false;
        }
        if (mc.thePlayer.isDead || mc.thePlayer.deathTime > 0 || mc.thePlayer.getHealth() <= 0.0F) {
            return false;
        }
        if (container == null || mc.thePlayer.openContainer != container) {
            return false;
        }
        if (mode == SessionMode.GUI_CONTAINER) {
            return mc.currentScreen instanceof GuiContainer;
        }
        // IN_WORLD_AUTO_REFILL: must have no GUI open and operate strictly on player inventoryContainer (windowId = 0)
        return mc.currentScreen == null
                && container == mc.thePlayer.inventoryContainer
                && container.windowId == 0;
    }

    private boolean isActiveSessionValid(Minecraft mc) {
        if (!isContextValid(mc, activeContainer, activeMode)) {
            return false;
        }
        return mc.thePlayer.openContainer.windowId == activeWindowId;
    }
}
