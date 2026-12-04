package btw.community.btwipn.inventory;

import api.item.items.AxeItem;
import api.item.items.FireStarterItem;
import api.item.items.HoeItem;
import api.item.items.PickaxeItem;
import api.item.items.ShovelItem;
import btw.item.items.BucketItemDrinkable;
import btw.item.items.BucketItemFull;
import btw.item.items.ChiselItem;
import btw.item.items.ClubItem;
import btw.item.items.MushroomSoupItem;
import btw.item.items.SoupItem;
import net.minecraft.src.Item;
import net.minecraft.src.ItemAxe;
import net.minecraft.src.ItemBow;
import net.minecraft.src.ItemBucket;
import net.minecraft.src.ItemBucketMilk;
import net.minecraft.src.ItemHoe;
import net.minecraft.src.ItemPickaxe;
import net.minecraft.src.ItemPotion;
import net.minecraft.src.ItemShears;
import net.minecraft.src.ItemSoup;
import net.minecraft.src.ItemSpade;
import net.minecraft.src.ItemStack;
import net.minecraft.src.ItemSword;

/**
 * Classifies MC 1.6.4 + BTW CE 3.1.1 tools, weapons, and empty-container consumption transitions
 * verified directly from BTW CE 3.1.1 bytecode.
 */
public final class ToolClassifier {

    public enum ToolGroup {
        NONE,
        PICKAXE,
        AXE,
        SHOVEL,
        HOE,
        SWORD,
        CHISEL,
        CLUB,
        SHEARS,
        BOW,
        FIRE_STARTER
    }

    private ToolClassifier() {
    }

    public static ToolGroup getToolGroup(ItemStack stack) {
        if (stack == null) {
            return ToolGroup.NONE;
        }
        Item item = stack.getItem();
        if (item == null) {
            return ToolGroup.NONE;
        }
        // BTW CE 3.1.1 tool classes (extend api.item.items.ToolItem, NOT vanilla ItemTool)
        // plus vanilla subclasses for complete coverage.
        if (item instanceof PickaxeItem || item instanceof ItemPickaxe) {
            return ToolGroup.PICKAXE;
        }
        if (item instanceof AxeItem || item instanceof ItemAxe) {
            return ToolGroup.AXE;
        }
        if (item instanceof ShovelItem || item instanceof ItemSpade) {
            return ToolGroup.SHOVEL;
        }
        if (item instanceof HoeItem || item instanceof ItemHoe) {
            return ToolGroup.HOE;
        }
        if (item instanceof ItemSword) {
            return ToolGroup.SWORD;
        }
        if (item instanceof ChiselItem) {
            return ToolGroup.CHISEL;
        }
        if (item instanceof ClubItem) {
            return ToolGroup.CLUB;
        }
        if (item instanceof ItemShears) {
            return ToolGroup.SHEARS;
        }
        if (item instanceof ItemBow) {
            return ToolGroup.BOW;
        }
        if (item instanceof FireStarterItem) {
            return ToolGroup.FIRE_STARTER;
        }
        return ToolGroup.NONE;
    }

    /**
     * Returns true if the item is a damageable tool/weapon (e.g. pickaxe, axe, chisel, club, sword, bow).
     */
    public static boolean isToolOrWeapon(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        return stack.isItemStackDamageable() || getToolGroup(stack) != ToolGroup.NONE;
    }

    /**
     * Checks whether the active hotbar slot transitioned from a consumable container item
     * into its specific empty container item in MC 1.6.4 / BTW CE 3.1.1:
     * - Soup/Stew -> wooden bowl (Item.bowlEmpty)
     * - Filled/Drinkable Bucket -> empty bucket (Item.bucketEmpty)
     * - Potion -> glass bottle (Item.glassBottle)
     */
    public static boolean isEmptyContainerTransition(ItemStack previous, ItemStack current) {
        if (previous == null || current == null) {
            return false;
        }
        if (previous.itemID == current.itemID || current.stackSize != 1) {
            return false;
        }

        Item prevItem = previous.getItem();
        if (prevItem == null) {
            return false;
        }

        if (Item.bowlEmpty != null && current.itemID == Item.bowlEmpty.itemID) {
            return prevItem instanceof ItemSoup
                    || prevItem instanceof SoupItem
                    || prevItem instanceof MushroomSoupItem;
        }

        if (Item.bucketEmpty != null && current.itemID == Item.bucketEmpty.itemID) {
            boolean wasFilledBucket = prevItem instanceof BucketItemFull
                    || prevItem instanceof BucketItemDrinkable
                    || prevItem instanceof ItemBucketMilk
                    || (prevItem instanceof ItemBucket && previous.itemID != Item.bucketEmpty.itemID);
            return wasFilledBucket;
        }

        if (Item.glassBottle != null && current.itemID == Item.glassBottle.itemID) {
            return prevItem instanceof ItemPotion;
        }

        return false;
    }
}
