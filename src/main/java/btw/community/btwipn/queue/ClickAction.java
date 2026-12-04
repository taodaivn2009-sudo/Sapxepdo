package btw.community.btwipn.queue;

import btw.community.btwipn.inventory.ItemStackHelper;
import net.minecraft.src.ItemStack;

/**
 * Immutable click command executed through PlayerControllerMP.windowClick.
 * Supports modes 0 (normal), 1 (shift-click), and 2 (atomic hotbar swap)
 * with pre-click slot, cursor, and hotbar state verification to prevent desync.
 */
public final class ClickAction {
    public static final int MODE_NORMAL = 0;
    public static final int MODE_SHIFT_CLICK = 1;
    public static final int MODE_HOTBAR_SWAP = 2;

    private final int slotNumber;
    private final int mouseButton;
    private final int mode;
    private final boolean verifySlot;
    private final ItemStack expectedSlotBefore;
    private final boolean verifyCursor;
    private final ItemStack expectedCursorBefore;
    private final boolean verifyHotbar;
    private final int expectedHotbarIndex;
    private final ItemStack expectedHotbarBefore;

    public ClickAction(
            int slotNumber,
            int mouseButton,
            int mode,
            boolean verifySlot,
            ItemStack expectedSlotBefore,
            boolean verifyCursor,
            ItemStack expectedCursorBefore
    ) {
        this(slotNumber, mouseButton, mode, verifySlot, expectedSlotBefore,
                verifyCursor, expectedCursorBefore, false, -1, null);
    }

    public ClickAction(
            int slotNumber,
            int mouseButton,
            int mode,
            boolean verifySlot,
            ItemStack expectedSlotBefore,
            boolean verifyCursor,
            ItemStack expectedCursorBefore,
            boolean verifyHotbar,
            int expectedHotbarIndex,
            ItemStack expectedHotbarBefore
    ) {
        this.slotNumber = slotNumber;
        this.mouseButton = mouseButton;
        this.mode = mode;
        this.verifySlot = verifySlot;
        this.expectedSlotBefore = ItemStackHelper.copyOrNull(expectedSlotBefore);
        this.verifyCursor = verifyCursor;
        this.expectedCursorBefore = ItemStackHelper.copyOrNull(expectedCursorBefore);
        this.verifyHotbar = verifyHotbar;
        this.expectedHotbarIndex = expectedHotbarIndex;
        this.expectedHotbarBefore = ItemStackHelper.copyOrNull(expectedHotbarBefore);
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

    public boolean shouldVerifyHotbar() {
        return verifyHotbar;
    }

    public int getExpectedHotbarIndex() {
        return expectedHotbarIndex;
    }

    public ItemStack getExpectedHotbarBefore() {
        return expectedHotbarBefore;
    }
}
