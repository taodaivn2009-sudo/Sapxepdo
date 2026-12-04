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
 * Automatically aborts on GUI close, windowId change, disconnect, unexpected
 * cursor item, or slot state mismatch.
 */
public final class ClickActionQueue {
    private final ModConfig config;
    private final Deque<ClickAction> queue = new ArrayDeque<>();
    private Container activeContainer;
    private int activeWindowId = -1;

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
    }

    /**
     * Enqueues a verified batch of click actions for the currently open container.
     * Refuses to start if another batch is running or the player is holding an item on cursor.
     */
    public boolean enqueueBatch(Minecraft mc, Container container, List<ClickAction> actions) {
        if (actions == null || actions.isEmpty()) {
            return false;
        }
        if (isRunning()) {
            return false;
        }
        if (!isContextValid(mc, container)) {
            return false;
        }
        // Safety rule: never start while cursor holds an unexpected item
        if (mc.thePlayer.inventory.getItemStack() != null) {
            return false;
        }

        this.activeContainer = container;
        this.activeWindowId = container.windowId;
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
                    // External modification (hopper tick, another player, or server desync) -> abort immediately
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
        }
    }

    private boolean isContextValid(Minecraft mc, Container container) {
        if (mc == null || mc.theWorld == null || mc.thePlayer == null || mc.playerController == null) {
            return false;
        }
        if (!(mc.currentScreen instanceof GuiContainer)) {
            return false;
        }
        if (container == null || mc.thePlayer.openContainer != container) {
            return false;
        }
        return !mc.thePlayer.isDead;
    }

    private boolean isActiveSessionValid(Minecraft mc) {
        if (!isContextValid(mc, activeContainer)) {
            return false;
        }
        return mc.thePlayer.openContainer.windowId == activeWindowId;
    }
}
