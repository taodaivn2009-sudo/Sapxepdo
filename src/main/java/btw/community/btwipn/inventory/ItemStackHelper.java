package btw.community.btwipn.inventory;

import btw.community.btwipn.config.SortMode;
import net.minecraft.src.ItemStack;
import net.minecraft.src.Slot;

import java.util.Locale;

/**
 * Verified Minecraft 1.6.4 + BTW CE 3.1.1 ItemStack comparison and merging utilities.
 */
public final class ItemStackHelper {

    private ItemStackHelper() {
    }

    /**
     * Checks whether two non-null stacks represent the same item type (ID, metadata/damage, NBT).
     */
    public static boolean matchesType(ItemStack a, ItemStack b) {
        if (a == null || b == null) {
            return false;
        }
        return a.itemID == b.itemID
                && a.getItemDamage() == b.getItemDamage()
                && ItemStack.areItemStackTagsEqual(a, b);
    }

    /**
     * Checks whether two stacks can legally merge in MC 1.6.4 / BTW CE 3.1.1.
     */
    public static boolean canMerge(ItemStack a, ItemStack b) {
        if (!matchesType(a, b)) {
            return false;
        }
        return a.isStackable() && a.getMaxStackSize() > 1;
    }

    /**
     * Checks exact equality including stack size and nullness for queue safety verification.
     */
    public static boolean isExactSameStack(ItemStack a, ItemStack b) {
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return a.itemID == b.itemID
                && a.getItemDamage() == b.getItemDamage()
                && a.stackSize == b.stackSize
                && ItemStack.areItemStackTagsEqual(a, b);
    }

    /**
     * Respects both BTW's custom ItemStack.getMaxStackSize() (1, 8, 16, 64...) and the Slot's limit.
     */
    public static int getEffectiveMaxStackSize(ItemStack stack, Slot slot) {
        if (stack == null) {
            return 0;
        }
        int itemMax = Math.max(1, stack.getMaxStackSize());
        if (slot == null) {
            return itemMax;
        }
        int slotMax = Math.max(1, slot.getSlotStackLimit());
        return Math.min(itemMax, slotMax);
    }

    /**
     * Safe deep copy helper wrapping ItemStack.copyItemStack.
     */
    public static ItemStack copyOrNull(ItemStack stack) {
        return ItemStack.copyItemStack(stack);
    }

    /**
     * Comparator for sorting ItemStacks according to SortMode. Nulls always sort last.
     */
    public static int compare(ItemStack a, ItemStack b, SortMode mode) {
        if (a == null && b == null) {
            return 0;
        }
        if (a == null) {
            return 1;
        }
        if (b == null) {
            return -1;
        }

        int cmp;
        switch (mode) {
            case NAME:
                cmp = getSafeDisplayName(a).compareToIgnoreCase(getSafeDisplayName(b));
                if (cmp != 0) return cmp;
                cmp = Integer.compare(a.itemID, b.itemID);
                if (cmp != 0) return cmp;
                cmp = Integer.compare(a.getItemDamage(), b.getItemDamage());
                if (cmp != 0) return cmp;
                cmp = Integer.compare(b.stackSize, a.stackSize);
                if (cmp != 0) return cmp;
                break;

            case COUNT:
                cmp = Integer.compare(b.stackSize, a.stackSize);
                if (cmp != 0) return cmp;
                cmp = Integer.compare(a.itemID, b.itemID);
                if (cmp != 0) return cmp;
                cmp = Integer.compare(a.getItemDamage(), b.getItemDamage());
                if (cmp != 0) return cmp;
                cmp = getSafeDisplayName(a).compareToIgnoreCase(getSafeDisplayName(b));
                if (cmp != 0) return cmp;
                break;

            case ID:
            default:
                cmp = Integer.compare(a.itemID, b.itemID);
                if (cmp != 0) return cmp;
                cmp = Integer.compare(a.getItemDamage(), b.getItemDamage());
                if (cmp != 0) return cmp;
                cmp = Integer.compare(b.stackSize, a.stackSize);
                if (cmp != 0) return cmp;
                cmp = getSafeDisplayName(a).compareToIgnoreCase(getSafeDisplayName(b));
                if (cmp != 0) return cmp;
                break;
        }

        return compareNbt(a, b);
    }

    private static String getSafeDisplayName(ItemStack stack) {
        try {
            String name = stack.getDisplayName();
            return name != null ? name.toLowerCase(Locale.ROOT) : "";
        } catch (Throwable ignored) {
            return Integer.toString(stack.itemID);
        }
    }

    private static int compareNbt(ItemStack a, ItemStack b) {
        boolean aHas = a.stackTagCompound != null;
        boolean bHas = b.stackTagCompound != null;
        if (!aHas && !bHas) {
            return 0;
        }
        if (!aHas) {
            return -1;
        }
        if (!bHas) {
            return 1;
        }
        if (a.stackTagCompound.equals(b.stackTagCompound)) {
            return 0;
        }
        return a.stackTagCompound.toString().compareTo(b.stackTagCompound.toString());
    }
}
