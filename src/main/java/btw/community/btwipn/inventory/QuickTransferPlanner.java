package btw.community.btwipn.inventory;

import btw.community.btwipn.config.ModConfig;
import btw.community.btwipn.queue.ClickAction;
import net.minecraft.src.Container;
import net.minecraft.src.InventoryPlayer;
import net.minecraft.src.ItemStack;
import net.minecraft.src.Slot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Plans Shift-Click (mode = 1 in MC 1.6.4) quick-transfer actions between player main inventory
 * and whitelisted storage containers. Respects locked player slots and never touches hotbar,
 * armor, crafting, or Hopper filter slots.
 */
public final class QuickTransferPlanner {

    private QuickTransferPlanner() {
    }

    /**
     * Move Matching (Player -> Container):
     * Moves unlocked player main-inventory items whose type already exists in the container.
     */
    public static List<ClickAction> planMoveMatchingToContainer(
            Container container,
            InventoryPlayer playerInv,
            ModConfig config
    ) {
        List<Slot> storageSlots = ContainerWhitelist.getStorageSlots(container, playerInv);
        List<Slot> playerSlots = ContainerWhitelist.getPlayerMainSlots(container, playerInv);
        if (storageSlots.isEmpty() || playerSlots.isEmpty()) {
            return Collections.emptyList();
        }

        List<ItemStack> containerTypes = new ArrayList<>();
        for (Slot storageSlot : storageSlots) {
            ItemStack s = storageSlot.getStack();
            if (s != null && !containsType(containerTypes, s)) {
                containerTypes.add(s);
            }
        }
        if (containerTypes.isEmpty()) {
            return Collections.emptyList();
        }

        List<ClickAction> actions = new ArrayList<>();
        for (Slot playerSlot : playerSlots) {
            if (config.isPlayerSlotLocked(playerSlot.getSlotIndex())) {
                continue;
            }
            ItemStack stack = playerSlot.getStack();
            if (stack != null && containsType(containerTypes, stack)) {
                actions.add(new ClickAction(
                        playerSlot.slotNumber,
                        0,
                        ClickAction.MODE_SHIFT_CLICK,
                        true,
                        stack,
                        true,
                        null
                ));
            }
        }
        return actions;
    }

    /**
     * Move All (Player -> Container):
     * Moves all unlocked player main-inventory items (excluding hotbar) into the container.
     */
    public static List<ClickAction> planMoveAllToContainer(
            Container container,
            InventoryPlayer playerInv,
            ModConfig config
    ) {
        List<Slot> storageSlots = ContainerWhitelist.getStorageSlots(container, playerInv);
        List<Slot> playerSlots = ContainerWhitelist.getPlayerMainSlots(container, playerInv);
        if (storageSlots.isEmpty() || playerSlots.isEmpty()) {
            return Collections.emptyList();
        }

        List<ClickAction> actions = new ArrayList<>();
        for (Slot playerSlot : playerSlots) {
            if (config.isPlayerSlotLocked(playerSlot.getSlotIndex())) {
                continue;
            }
            ItemStack stack = playerSlot.getStack();
            if (stack != null) {
                actions.add(new ClickAction(
                        playerSlot.slotNumber,
                        0,
                        ClickAction.MODE_SHIFT_CLICK,
                        true,
                        stack,
                        true,
                        null
                ));
            }
        }
        return actions;
    }

    /**
     * Move All (Container -> Player):
     * Pulls all items from whitelisted storage slots (excluding Hopper filter slot) into player inventory.
     */
    public static List<ClickAction> planMoveAllToPlayer(
            Container container,
            InventoryPlayer playerInv
    ) {
        List<Slot> storageSlots = ContainerWhitelist.getStorageSlots(container, playerInv);
        if (storageSlots.isEmpty()) {
            return Collections.emptyList();
        }

        List<ClickAction> actions = new ArrayList<>();
        for (Slot storageSlot : storageSlots) {
            ItemStack stack = storageSlot.getStack();
            if (stack != null) {
                actions.add(new ClickAction(
                        storageSlot.slotNumber,
                        0,
                        ClickAction.MODE_SHIFT_CLICK,
                        true,
                        stack,
                        true,
                        null
                ));
            }
        }
        return actions;
    }

    private static boolean containsType(List<ItemStack> types, ItemStack candidate) {
        for (ItemStack existing : types) {
            if (ItemStackHelper.matchesType(existing, candidate)) {
                return true;
            }
        }
        return false;
    }
}
