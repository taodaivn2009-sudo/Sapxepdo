package btw.community.btwipn.refill;

import btw.community.btwipn.config.ModConfig;
import btw.community.btwipn.inventory.ItemStackHelper;
import btw.community.btwipn.inventory.ToolClassifier;
import btw.community.btwipn.queue.ClickAction;
import btw.community.btwipn.queue.ClickActionQueue;
import net.minecraft.src.Container;
import net.minecraft.src.EntityClientPlayerMP;
import net.minecraft.src.InventoryPlayer;
import net.minecraft.src.ItemStack;
import net.minecraft.src.Minecraft;
import net.minecraft.src.Slot;
import net.minecraft.src.WorldClient;
import org.lwjgl.input.Keyboard;

import java.util.Collections;

/**
 * Server-safe Auto-Refill controller for MC 1.6.4 + BTW CE 3.1.1.
 * Monitors the active hotbar slot strictly outside GUIs, ignores manual drops (Q),
 * slot switches, deaths, world/dimension transitions, and GUI closes (5-tick cooldown),
 * waits a configurable anti-rollback delay (default 2 ticks), and refills atomically
 * via PlayerControllerMP.windowClick(..., mode = 2) on inventoryContainer (windowId = 0).
 */
public final class AutoRefillController {
    private static final int GUI_CLOSE_COOLDOWN_TICKS = 5;
    private static final int DROP_SUPPRESS_TICKS = 10;
    private static final int WORLD_JOIN_COOLDOWN_TICKS = 10;

    private final ModConfig config;
    private final ClickActionQueue queue;

    private WorldClient lastWorld;
    private EntityClientPlayerMP lastPlayer;
    private int lastDimension = Integer.MIN_VALUE;
    private int lastSelectedHotbar = -1;
    private ItemStack lastHeldSnapshot;

    private int guiCooldownTicks = 0;
    private int dropSuppressTicks = 0;
    private int worldJoinCooldownTicks = 0;
    private boolean wasToggleHotkeyDown = false;

    private PendingRefill pending;

    public AutoRefillController(ModConfig config, ClickActionQueue queue) {
        this.config = config;
        this.queue = queue;
    }

    /**
     * Called from EntityClientPlayerMPMixin at HEAD of dropOneItem(boolean).
     * Immediately suppresses Auto-Refill so manual drops (Q / Ctrl+Q) never refill.
     */
    public void onPlayerDropItem() {
        this.dropSuppressTicks = DROP_SUPPRESS_TICKS;
        this.pending = null;
        this.lastHeldSnapshot = null;
    }

    /**
     * Called from GuiContainerMixin onGuiClosed() to enforce the 5-tick post-GUI cooldown.
     */
    public void onGuiClosed() {
        this.guiCooldownTicks = GUI_CLOSE_COOLDOWN_TICKS;
        this.pending = null;
        this.lastHeldSnapshot = null;
    }

    /**
     * Toggles Auto-Refill, saves config, and prints a local client-only chat message.
     */
    public void toggleWithChatNotification(Minecraft mc) {
        boolean enabled = config.toggleAutoRefillEnabled();
        if (!enabled) {
            this.pending = null;
        }
        if (mc != null && mc.thePlayer != null) {
            String msg = enabled
                    ? "\u00A76[BTW-IPN] \u00A7fT\u1EF1 n\u1EA1p \u0111\u1ED3 (Auto-Refill): \u00A7aB\u1EACT"
                    : "\u00A76[BTW-IPN] \u00A7fT\u1EF1 n\u1EA1p \u0111\u1ED3 (Auto-Refill): \u00A7cT\u1EAET";
            mc.thePlayer.addChatMessage(msg);
        }
    }

    /**
     * Driven once per client tick from MinecraftTickMixin.
     */
    public void onClientTick(Minecraft mc) {
        if (mc == null || mc.theWorld == null || mc.thePlayer == null || mc.playerController == null) {
            resetAll();
            return;
        }

        handleInWorldHotkey(mc);

        EntityClientPlayerMP player = mc.thePlayer;

        // Guard 1: World change, new player entity (respawn/server join), or dimension switch
        if (mc.theWorld != lastWorld || player != lastPlayer || player.dimension != lastDimension) {
            this.lastWorld = mc.theWorld;
            this.lastPlayer = player;
            this.lastDimension = player.dimension;
            this.worldJoinCooldownTicks = WORLD_JOIN_COOLDOWN_TICKS;
            this.pending = null;
            this.lastSelectedHotbar = player.inventory.currentItem;
            this.lastHeldSnapshot = ItemStackHelper.copyOrNull(getSelectedHotbarStack(player));
            return;
        }

        // Guard 2: Player dead or dying
        if (player.isDead || player.deathTime > 0 || player.getHealth() <= 0.0F) {
            this.worldJoinCooldownTicks = WORLD_JOIN_COOLDOWN_TICKS;
            this.pending = null;
            this.lastHeldSnapshot = null;
            return;
        }

        // Guard 3: Any GUI screen open -> enforce 5-tick cooldown after close
        if (mc.currentScreen != null) {
            this.guiCooldownTicks = GUI_CLOSE_COOLDOWN_TICKS;
            this.pending = null;
            this.lastHeldSnapshot = null;
            return;
        }

        // Guard 4: Cooldowns (post-GUI close, post-join/respawn, post-Q-drop)
        if (guiCooldownTicks > 0 || worldJoinCooldownTicks > 0 || dropSuppressTicks > 0) {
            if (guiCooldownTicks > 0) guiCooldownTicks--;
            if (worldJoinCooldownTicks > 0) worldJoinCooldownTicks--;
            if (dropSuppressTicks > 0) dropSuppressTicks--;
            this.pending = null;
            refreshSnapshot(player);
            return;
        }

        // Guard 5: Must have empty cursor, standard player inventoryContainer (windowId = 0), and idle queue
        if (player.inventory.getItemStack() != null
                || player.openContainer != player.inventoryContainer
                || player.inventoryContainer == null
                || player.inventoryContainer.windowId != 0
                || queue.isRunning()) {
            this.pending = null;
            refreshSnapshot(player);
            return;
        }

        // Guard 6: Hotbar slot switch cancels any pending refill and refreshes baseline
        int currentHotbar = player.inventory.currentItem;
        if (currentHotbar < 0 || currentHotbar >= 9) {
            this.pending = null;
            this.lastHeldSnapshot = null;
            return;
        }
        ItemStack currentStack = getSelectedHotbarStack(player);

        if (currentHotbar != lastSelectedHotbar) {
            this.pending = null;
            this.lastSelectedHotbar = currentHotbar;
            this.lastHeldSnapshot = ItemStackHelper.copyOrNull(currentStack);
            return;
        }

        // Process delayed pending refill (anti-server-rollback delay)
        if (pending != null) {
            if (!ItemStackHelper.isExactSameStack(currentStack, pending.expectedHotbarState)) {
                // Server rolled back item/block or player picked up an item into the slot -> abort safely
                this.pending = null;
                this.lastHeldSnapshot = ItemStackHelper.copyOrNull(currentStack);
                return;
            }

            pending.delayRemaining--;
            if (pending.delayRemaining <= 0) {
                PendingRefill ready = this.pending;
                this.pending = null;
                executeRefillIfEligible(mc, player, ready);
                this.lastHeldSnapshot = ItemStackHelper.copyOrNull(getSelectedHotbarStack(player));
            }
            return;
        }

        // Detect valid transition from previously held item -> empty OR empty container
        if (config.isAutoRefillEnabled() && lastHeldSnapshot != null) {
            boolean depleted = (currentStack == null);
            boolean becameEmptyContainer = !depleted
                    && ToolClassifier.isEmptyContainerTransition(lastHeldSnapshot, currentStack);

            if (depleted || becameEmptyContainer) {
                boolean isTool = ToolClassifier.isToolOrWeapon(lastHeldSnapshot);
                boolean categoryEnabled = isTool
                        ? config.isAutoRefillTools()
                        : config.isAutoRefillBlocksAndItems();

                if (categoryEnabled) {
                    this.pending = new PendingRefill(
                            currentHotbar,
                            lastHeldSnapshot,
                            currentStack,
                            config.getAutoRefillDelayTicks()
                    );
                    this.lastHeldSnapshot = ItemStackHelper.copyOrNull(currentStack);
                    return;
                }
            }
        }

        this.lastHeldSnapshot = ItemStackHelper.copyOrNull(currentStack);
    }

    private void executeRefillIfEligible(Minecraft mc, EntityClientPlayerMP player, PendingRefill req) {
        if (!config.isAutoRefillEnabled()) {
            return;
        }
        Container invContainer = player.inventoryContainer;
        if (invContainer == null || invContainer.windowId != 0 || player.openContainer != invContainer) {
            return;
        }
        if (mc.currentScreen != null || player.inventory.getItemStack() != null) {
            return;
        }
        if (player.inventory.currentItem != req.hotbarIndex) {
            return;
        }

        ItemStack currentHotbarStack = player.inventory.getStackInSlot(req.hotbarIndex);
        if (!ItemStackHelper.isExactSameStack(currentHotbarStack, req.expectedHotbarState)) {
            return;
        }

        Slot replacementSlot = findBestReplacementSlot(invContainer, player.inventory, req.consumedSnapshot);
        if (replacementSlot == null) {
            return;
        }
        ItemStack replacementStack = replacementSlot.getStack();
        if (replacementStack == null) {
            return;
        }

        // Empty-container safety rule: NEVER drop the empty bowl/bucket/bottle on the ground.
        // Verify main inventory can safely absorb the empty container via mode 2 atomic swap
        // (replacement stack moves in full into the hotbar AND empty container fits cleanly into the vacated slot,
        // or main inventory has another free/mergeable slot).
        if (req.expectedHotbarState != null) {
            if (!canSafelyStoreEmptyContainer(player.inventory, req.expectedHotbarState, replacementSlot)) {
                return;
            }
        }

        // Atomic 1-packet MC 1.6.4 hotbar swap (mode = 2, button = hotbarIndex 0..8) on windowId = 0
        ClickAction swapAction = new ClickAction(
                replacementSlot.slotNumber,
                req.hotbarIndex,
                ClickAction.MODE_HOTBAR_SWAP,
                true,
                replacementStack,
                true,
                null,
                true,
                req.hotbarIndex,
                req.expectedHotbarState
        );

        queue.enqueueBatch(
                mc,
                invContainer,
                Collections.singletonList(swapAction),
                ClickActionQueue.SessionMode.IN_WORLD_AUTO_REFILL
        );
    }

    private Slot findBestReplacementSlot(Container invContainer, InventoryPlayer playerInv, ItemStack consumed) {
        if (invContainer.inventorySlots == null || consumed == null) {
            return null;
        }

        boolean isTool = ToolClassifier.isToolOrWeapon(consumed);
        boolean ignoreLocked = config.isAutoRefillIgnoreLockedSlots();

        if (isTool) {
            return findBestToolReplacement(invContainer, playerInv, consumed, ignoreLocked);
        }
        return findBestConsumableReplacement(invContainer, playerInv, consumed, ignoreLocked);
    }

    /**
     * For blocks, food, and consumables:
     * Exact match on itemID + itemDamage + NBT; prefers SMALLEST stack size to keep inventory tidy.
     */
    private Slot findBestConsumableReplacement(
            Container invContainer,
            InventoryPlayer playerInv,
            ItemStack consumed,
            boolean ignoreLocked
    ) {
        Slot best = null;
        int bestCount = Integer.MAX_VALUE;

        for (Object obj : invContainer.inventorySlots) {
            if (!(obj instanceof Slot)) {
                continue;
            }
            Slot slot = (Slot) obj;
            if (slot.inventory != playerInv) {
                continue;
            }
            int invIndex = slot.getSlotIndex();
            if (invIndex < 9 || invIndex > 35) {
                continue;
            }
            if (ignoreLocked && config.isPlayerSlotLocked(invIndex)) {
                continue;
            }

            ItemStack candidate = slot.getStack();
            if (candidate == null || candidate.stackSize <= 0) {
                continue;
            }
            if (!ItemStackHelper.matchesType(consumed, candidate)) {
                continue;
            }

            if (candidate.stackSize < bestCount) {
                best = slot;
                bestCount = candidate.stackSize;
            }
        }
        return best;
    }

    /**
     * For tools & weapons (damageable or in a verified BTW/vanilla ToolGroup):
     * Priority 1: Exact same itemID (any durability, preferring highest or lowest remaining durability per config).
     * Priority 2 (optional): Same verified ToolGroup (pickaxe, axe, shovel, hoe, sword, chisel, club, shears, bow, fire starter).
     */
    private Slot findBestToolReplacement(
            Container invContainer,
            InventoryPlayer playerInv,
            ItemStack consumed,
            boolean ignoreLocked
    ) {
        boolean preferHighest = config.isAutoRefillPreferHighestDurability();
        boolean allowGroupFallback = config.isAutoRefillSameToolGroup();
        ToolClassifier.ToolGroup targetGroup = ToolClassifier.getToolGroup(consumed);

        Slot bestExact = null;
        int bestExactRemaining = preferHighest ? Integer.MIN_VALUE : Integer.MAX_VALUE;

        Slot bestGroup = null;
        int bestGroupRemaining = preferHighest ? Integer.MIN_VALUE : Integer.MAX_VALUE;

        for (Object obj : invContainer.inventorySlots) {
            if (!(obj instanceof Slot)) {
                continue;
            }
            Slot slot = (Slot) obj;
            if (slot.inventory != playerInv) {
                continue;
            }
            int invIndex = slot.getSlotIndex();
            if (invIndex < 9 || invIndex > 35) {
                continue;
            }
            if (ignoreLocked && config.isPlayerSlotLocked(invIndex)) {
                continue;
            }

            ItemStack candidate = slot.getStack();
            if (candidate == null || candidate.stackSize <= 0) {
                continue;
            }

            int remaining = getRemainingDurability(candidate);

            if (candidate.itemID == consumed.itemID) {
                if (bestExact == null || isBetterDurability(remaining, bestExactRemaining, preferHighest)) {
                    bestExact = slot;
                    bestExactRemaining = remaining;
                }
            } else if (allowGroupFallback
                    && targetGroup != ToolClassifier.ToolGroup.NONE
                    && ToolClassifier.getToolGroup(candidate) == targetGroup) {
                if (bestGroup == null || isBetterDurability(remaining, bestGroupRemaining, preferHighest)) {
                    bestGroup = slot;
                    bestGroupRemaining = remaining;
                }
            }
        }

        return bestExact != null ? bestExact : bestGroup;
    }

    private static int getRemainingDurability(ItemStack stack) {
        int max = stack.getMaxDamage();
        if (max <= 0) {
            return 0;
        }
        return Math.max(0, max - stack.getItemDamage());
    }

    private static boolean isBetterDurability(int candidateRemaining, int currentBestRemaining, boolean preferHighest) {
        return preferHighest
                ? candidateRemaining > currentBestRemaining
                : candidateRemaining < currentBestRemaining;
    }

    /**
     * Ensures that swapping out an empty container (bowl/bucket/bottle) will NEVER drop it.
     * In MC 1.6.4 Container.slotClick mode 2, when replacementSlot belongs to InventoryPlayer and
     * replacementStack.stackSize <= replacementStack.getMaxStackSize(), the entire replacement stack
     * moves to the hotbar and the empty container is placed directly into replacementSlot (zero drops).
     * We additionally require that either an empty/mergeable main-inventory slot exists OR replacementSlot
     * itself is cleanly vacated by a full-stack move.
     */
    private boolean canSafelyStoreEmptyContainer(InventoryPlayer playerInv, ItemStack emptyContainer, Slot replacementSlot) {
        if (replacementSlot == null || replacementSlot.inventory != playerInv) {
            return false;
        }
        ItemStack rep = replacementSlot.getStack();
        if (rep == null) {
            return false;
        }
        if (!replacementSlot.isItemValid(emptyContainer)) {
            return false;
        }

        // Check if another free or mergeable slot exists in main inventory (9..35)
        for (int i = 9; i <= 35; i++) {
            ItemStack s = playerInv.getStackInSlot(i);
            if (s == null) {
                return true;
            }
            if (ItemStackHelper.canMerge(s, emptyContainer)
                    && s.stackSize + emptyContainer.stackSize <= s.getMaxStackSize()) {
                return true;
            }
        }

        // If main inventory has no empty slot, only allow atomic 1-to-1 swap when replacement moves cleanly in full
        int maxMove = Math.min(rep.getMaxStackSize(), replacementSlot.getSlotStackLimit());
        return rep.stackSize <= maxMove;
    }

    private void handleInWorldHotkey(Minecraft mc) {
        if (mc.currentScreen != null) {
            wasToggleHotkeyDown = false;
            return;
        }
        boolean altDown = Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU);
        boolean rDown = Keyboard.isKeyDown(Keyboard.KEY_R);
        boolean comboDown = altDown && rDown;

        if (comboDown && !wasToggleHotkeyDown) {
            toggleWithChatNotification(mc);
            if (mc.sndManager != null) {
                mc.sndManager.playSoundFX("random.click", 0.65F, config.isAutoRefillEnabled() ? 1.15F : 0.85F);
            }
        }
        wasToggleHotkeyDown = comboDown;
    }

    private void refreshSnapshot(EntityClientPlayerMP player) {
        int current = player.inventory.currentItem;
        this.lastSelectedHotbar = current;
        this.lastHeldSnapshot = ItemStackHelper.copyOrNull(getSelectedHotbarStack(player));
    }

    private void resetAll() {
        this.lastWorld = null;
        this.lastPlayer = null;
        this.lastDimension = Integer.MIN_VALUE;
        this.lastSelectedHotbar = -1;
        this.lastHeldSnapshot = null;
        this.guiCooldownTicks = 0;
        this.dropSuppressTicks = 0;
        this.worldJoinCooldownTicks = 0;
        this.wasToggleHotkeyDown = false;
        this.pending = null;
    }

    private static ItemStack getSelectedHotbarStack(EntityClientPlayerMP player) {
        if (player == null || player.inventory == null) {
            return null;
        }
        int idx = player.inventory.currentItem;
        if (idx < 0 || idx >= 9) {
            return null;
        }
        return player.inventory.getStackInSlot(idx);
    }

    private static final class PendingRefill {
        final int hotbarIndex;
        final ItemStack consumedSnapshot;
        final ItemStack expectedHotbarState;
        int delayRemaining;

        PendingRefill(int hotbarIndex, ItemStack consumedSnapshot, ItemStack expectedHotbarState, int delayTicks) {
            this.hotbarIndex = hotbarIndex;
            this.consumedSnapshot = ItemStackHelper.copyOrNull(consumedSnapshot);
            this.expectedHotbarState = ItemStackHelper.copyOrNull(expectedHotbarState);
            this.delayRemaining = Math.max(1, delayTicks);
        }
    }
}
