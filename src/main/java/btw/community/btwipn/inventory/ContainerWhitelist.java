package btw.community.btwipn.inventory;

import btw.inventory.container.HamperContainer;
import btw.inventory.container.HopperContainer;
import btw.inventory.slot.SlotHopperFilter;
import net.minecraft.src.Container;
import net.minecraft.src.ContainerChest;
import net.minecraft.src.ContainerHopper;
import net.minecraft.src.ContainerPlayer;
import net.minecraft.src.GuiContainer;
import net.minecraft.src.GuiContainerCreative;
import net.minecraft.src.InventoryPlayer;
import net.minecraft.src.Slot;

import java.util.ArrayList;
import java.util.List;

/**
 * Strict Container Whitelist verified against BTW CE 3.1.1 bytecode.
 * Only player inventory and pure storage containers are allowed; all machines,
 * crafting stations, cooking vessels, dispensers, and pulleys are explicitly blocked.
 */
public final class ContainerWhitelist {

    public enum SupportLevel {
        UNSUPPORTED,
        PLAYER_ONLY,
        STORAGE_CONTAINER
    }

    private ContainerWhitelist() {
    }

    public static SupportLevel classify(GuiContainer gui, Container container) {
        if (gui == null || container == null) {
            return SupportLevel.UNSUPPORTED;
        }
        if (gui instanceof GuiContainerCreative) {
            return SupportLevel.UNSUPPORTED;
        }
        if (container instanceof ContainerPlayer) {
            // Covers both net.minecraft.src.ContainerPlayer and btw.inventory.container.PlayerContainer
            return SupportLevel.PLAYER_ONLY;
        }
        if (container instanceof ContainerChest
                || container instanceof HamperContainer
                || container instanceof HopperContainer
                || container instanceof ContainerHopper) {
            return SupportLevel.STORAGE_CONTAINER;
        }
        return SupportLevel.UNSUPPORTED;
    }

    /**
     * Collects ONLY the 27 main player inventory slots (InventoryPlayer indices 9..35).
     * Never includes hotbar (0..8), armor (36..39), or 2x2 crafting slots.
     */
    public static List<Slot> getPlayerMainSlots(Container container, InventoryPlayer playerInv) {
        List<Slot> result = new ArrayList<>(27);
        if (container == null || playerInv == null || container.inventorySlots == null) {
            return result;
        }
        for (Object obj : container.inventorySlots) {
            if (!(obj instanceof Slot)) {
                continue;
            }
            Slot slot = (Slot) obj;
            if (slot.inventory == playerInv) {
                int invIndex = slot.getSlotIndex();
                if (invIndex >= 9 && invIndex <= 35) {
                    result.add(slot);
                }
            }
        }
        return result;
    }

    /**
     * Collects ONLY pure storage slots belonging to a whitelisted container.
     * Strictly excludes player inventory slots and BTW's SlotHopperFilter (Hopper slot 9).
     */
    public static List<Slot> getStorageSlots(Container container, InventoryPlayer playerInv) {
        List<Slot> result = new ArrayList<>();
        if (container == null || playerInv == null || container.inventorySlots == null) {
            return result;
        }
        for (Object obj : container.inventorySlots) {
            if (!(obj instanceof Slot)) {
                continue;
            }
            Slot slot = (Slot) obj;
            if (slot.inventory == playerInv) {
                continue;
            }
            if (slot instanceof SlotHopperFilter) {
                continue;
            }
            // Extra safeguard: only touch standard storage Slot instances
            if (slot.getClass() != Slot.class) {
                continue;
            }
            result.add(slot);
        }
        return result;
    }

    public static boolean isPlayerMainSlot(Slot slot, InventoryPlayer playerInv) {
        if (slot == null || playerInv == null) {
            return false;
        }
        if (slot.inventory != playerInv) {
            return false;
        }
        int invIndex = slot.getSlotIndex();
        return invIndex >= 9 && invIndex <= 35;
    }
}
