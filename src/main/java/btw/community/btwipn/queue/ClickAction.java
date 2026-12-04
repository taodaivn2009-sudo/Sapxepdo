package btw.community.btwipn.queue;

import btw.community.btwipn.inventory.ItemStackHelper;
import net.minecraft.src.ItemStack;

/**
 * Immutable click command executed through PlayerControllerMP.windowClick.
 * Optionally stores expected pre-click slot and cursor snapshots to prevent desync.
 */
public final class ClickAction {
    public static final int MODE_NORMAL = 0;
    public static final int MODE_SHIFT_CLICK = 1;

    private final int slotNumber;
    private final int mouseButton;
    private final int mode;
    private final boolean verifySlot;
    private final ItemStack expectedSlotBefore;
    private final boolean verifyCursor;
    private final ItemStack expectedCursorBefore;

    public ClickAction(
            int slotNumber,
            int mouseButton,
            int mode,
            boolean verifySlot,
            ItemStack expectedSlotBefore,
            boolean verifyCursor,
            ItemStack expectedCursorBefore
    ) {
        this.slotNumber = slotNumber;
        this.mouseButton = mouseButton;
        this.mode = mode;
        this.verifySlot = verifySlot;
        this.expectedSlotBefore = ItemStackHelper.copyOrNull(expectedSlotBefore);
        this.verifyCursor = verifyCursor;
        this.expectedCursorBefore = ItemStackHelper.copyOrNull(expectedCursorBefore);
    }

    public int getSlotNumber() {
        return slotNumber;
    }

    public int getMouseButton() {
        return mouseButton;
    }

    public int getMode() {
        return mode;
    }

    public boolean shouldVerifySlot() {
        return verifySlot;
    }

    public ItemStack getExpectedSlotBefore() {
        return expectedSlotBefore;
    }

    public boolean shouldVerifyCursor() {
        return verifyCursor;
    }

    public ItemStack getExpectedCursorBefore() {
        return expectedCursorBefore;
    }
}
