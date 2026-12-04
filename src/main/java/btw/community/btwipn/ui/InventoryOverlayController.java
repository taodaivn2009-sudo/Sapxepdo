package btw.community.btwipn.ui;

import btw.community.btwipn.BtwIpnClientMod;
import btw.community.btwipn.config.ModConfig;
import btw.community.btwipn.inventory.ContainerWhitelist;
import btw.community.btwipn.inventory.InventorySortPlanner;
import btw.community.btwipn.inventory.QuickTransferPlanner;
import btw.community.btwipn.queue.ClickAction;
import btw.community.btwipn.queue.ClickActionQueue;
import net.minecraft.src.Container;
import net.minecraft.src.FontRenderer;
import net.minecraft.src.Gui;
import net.minecraft.src.GuiContainer;
import net.minecraft.src.InventoryPlayer;
import net.minecraft.src.Minecraft;
import net.minecraft.src.RenderHelper;
import net.minecraft.src.Slot;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Renders compact inventory action buttons, locked-slot indicators, and hover tooltips on
 * whitelisted GuiContainer screens while strictly preserving OpenGL 1.5/2.1 render state.
 */
public final class InventoryOverlayController {
    private static final int BUTTON_SIZE = 11;
    private static final int BUTTON_GAP = 2;
    private static final int RIGHT_MARGIN = 7;

    private static boolean lockEditMode = false;

    private InventoryOverlayController() {
    }

    public static boolean isLockEditMode() {
        return lockEditMode;
    }

    public static void onGuiClosed() {
        lockEditMode = false;
        BtwIpnClientMod.getQueue().cancel();
        BtwIpnClientMod.getAutoRefill().onGuiClosed();
    }

    /**
     * Computes compact button positions dynamically using guiLeft, guiTop, xSize, and slot Y positions.
     */
    public static List<OverlayButton> computeButtons(GuiContainer gui, Minecraft mc) {
        if (gui == null || mc == null || mc.thePlayer == null) {
            return Collections.emptyList();
        }
        Container container = gui.inventorySlots;
        ContainerWhitelist.SupportLevel support = ContainerWhitelist.classify(gui, container);
        if (support == ContainerWhitelist.SupportLevel.UNSUPPORTED) {
            return Collections.emptyList();
        }

        InventoryPlayer playerInv = mc.thePlayer.inventory;
        List<Slot> playerMainSlots = ContainerWhitelist.getPlayerMainSlots(container, playerInv);
        if (playerMainSlots.isEmpty()) {
            return Collections.emptyList();
        }

        int guiLeft = gui.getGuiLeft();
        int guiTop = gui.getGuiTop();
        int xSize = gui.getxSize();
        int rightEdge = guiLeft + xSize - RIGHT_MARGIN;

        int minPlayerSlotY = Integer.MAX_VALUE;
        for (Slot slot : playerMainSlots) {
            if (slot.yDisplayPosition < minPlayerSlotY) {
                minPlayerSlotY = slot.yDisplayPosition;
            }
        }
        int playerRowY = guiTop + minPlayerSlotY - BUTTON_SIZE - 2;
        if (playerRowY < guiTop + 3) {
            playerRowY = guiTop + 3;
        }

        ModConfig config = BtwIpnClientMod.getConfig();
        String sortModeHint = "\u00A77Ki\u1EC3u: " + config.getSortMode().getDisplayName() + " (Chu\u1ED9t ph\u1EA3i \u0111\u1ED5i)";

        List<OverlayButton> buttons = new ArrayList<>(6);

        // Player row (right-to-left: Sort Player, Toggle Lock Mode)
        int px = rightEdge - BUTTON_SIZE;
        buttons.add(new OverlayButton(
                OverlayButton.ActionType.SORT_PLAYER,
                px,
                playerRowY,
                BUTTON_SIZE,
                BUTTON_SIZE,
                false,
                Arrays.asList("S\u1EAFp x\u1EBFp t\u00FAi \u0111\u1ED3", sortModeHint)
        ));

        px -= (BUTTON_SIZE + BUTTON_GAP);
        buttons.add(new OverlayButton(
                OverlayButton.ActionType.TOGGLE_LOCK_MODE,
                px,
                playerRowY,
                BUTTON_SIZE,
                BUTTON_SIZE,
                lockEditMode,
                Arrays.asList(
                        lockEditMode ? "Ch\u1EBF \u0111\u1ED9 kh\u00F3a \u00F4: \u00A7eB\u1EACT" : "Kh\u00F3a / M\u1EDF kh\u00F3a \u00F4 \u0111\u1ED3",
                        "\u00A77Ho\u1EB7c gi\u1EEF Alt + Click v\u00E0o \u00F4 t\u00FAi \u0111\u1ED3"
                )
        ));

        px -= (BUTTON_SIZE + BUTTON_GAP);
        boolean autoRefillOn = config.isAutoRefillEnabled();
        buttons.add(new OverlayButton(
                OverlayButton.ActionType.TOGGLE_AUTO_REFILL,
                px,
                playerRowY,
                BUTTON_SIZE,
                BUTTON_SIZE,
                autoRefillOn,
                Arrays.asList(
                        autoRefillOn
                                ? "T\u1EF1 n\u1EA1p \u0111\u1ED3 (Auto-Refill): \u00A7aB\u1EACT"
                                : "T\u1EF1 n\u1EA1p \u0111\u1ED3 (Auto-Refill): \u00A7cT\u1EAET",
                        "\u00A77Ph\u00EDm t\u1EAFt ngo\u00E0i GUI: Alt + R"
                )
        ));

        // Container row (shown ONLY for whitelisted storage containers; hidden on player inventory)
        if (support == ContainerWhitelist.SupportLevel.STORAGE_CONTAINER) {
            int containerRowY = guiTop + 4;
            int cx = rightEdge - BUTTON_SIZE;

            buttons.add(new OverlayButton(
                    OverlayButton.ActionType.SORT_CONTAINER,
                    cx,
                    containerRowY,
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    false,
                    Arrays.asList("S\u1EAFp x\u1EBFp r\u01B0\u01A1ng / kho", sortModeHint)
            ));

            cx -= (BUTTON_SIZE + BUTTON_GAP);
            buttons.add(new OverlayButton(
                    OverlayButton.ActionType.MOVE_MATCHING_TO_CONTAINER,
                    cx,
                    containerRowY,
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    false,
                    Arrays.asList("Chuy\u1EC3n \u0111\u1ED3 tr\u00F9ng kh\u1EDBp", "\u00A77T\u1EEB t\u00FAi v\u00E0o kho (b\u1ECF qua \u00F4 kh\u00F3a)")
            ));

            cx -= (BUTTON_SIZE + BUTTON_GAP);
            buttons.add(new OverlayButton(
                    OverlayButton.ActionType.MOVE_ALL_TO_CONTAINER,
                    cx,
                    containerRowY,
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    false,
                    Arrays.asList("Chuy\u1EC3n h\u1EBFt v\u00E0o kho", "\u00A77Tr\u1EEB hotbar & \u00F4 \u0111\u00E3 kh\u00F3a")
            ));

            cx -= (BUTTON_SIZE + BUTTON_GAP);
            buttons.add(new OverlayButton(
                    OverlayButton.ActionType.MOVE_ALL_TO_PLAYER,
                    cx,
                    containerRowY,
                    BUTTON_SIZE,
                    BUTTON_SIZE,
                    false,
                    Arrays.asList("L\u1EA5y h\u1EBFt v\u1EC1 t\u00FAi", "\u00A77Chuy\u1EC3n to\u00E0n b\u1ED9 t\u1EEB kho sang t\u00FAi")
            ));
        }

        return buttons;
    }

    /**
     * Renders locked-slot borders/icons and action buttons in GUI-local coordinates
     * (called right after drawGuiContainerForegroundLayer, before the dragged cursor item renders).
     */
    public static void renderForegroundOverlay(GuiContainer gui, Minecraft mc, int mouseX, int mouseY) {
        if (gui == null || mc == null || mc.thePlayer == null) {
            return;
        }
        Container container = gui.inventorySlots;
        ContainerWhitelist.SupportLevel support = ContainerWhitelist.classify(gui, container);
        if (support == ContainerWhitelist.SupportLevel.UNSUPPORTED) {
            return;
        }

        int guiLeft = gui.getGuiLeft();
        int guiTop = gui.getGuiTop();
        ModConfig config = BtwIpnClientMod.getConfig();
        InventoryPlayer playerInv = mc.thePlayer.inventory;
        List<Slot> playerMainSlots = ContainerWhitelist.getPlayerMainSlots(container, playerInv);
        List<OverlayButton> buttons = computeButtons(gui, mc);

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        try {
            RenderHelper.disableStandardItemLighting();
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

            // 1. Draw locked-slot borders & tiny top-left padlock glyph (never hides bottom-right stack count)
            for (Slot slot : playerMainSlots) {
                int invIndex = slot.getSlotIndex();
                boolean locked = config.isPlayerSlotLocked(invIndex);
                int sx = slot.xDisplayPosition;
                int sy = slot.yDisplayPosition;

                if (locked) {
                    drawSlotLockHighlight(sx, sy);
                } else if (lockEditMode) {
                    // Subtle guide border when Lock Edit Mode is toggled ON
                    drawBorder(sx, sy, 16, 16, 0x55E6B84C);
                }
            }

            // 2. Draw compact buttons in GUI-local coordinates
            for (OverlayButton btn : buttons) {
                int localX = btn.getScreenX() - guiLeft;
                int localY = btn.getScreenY() - guiTop;
                boolean hovered = btn.isHovered(mouseX, mouseY);
                drawCompactButton(btn, localX, localY, hovered);
            }
        } finally {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glPopAttrib();
            // Restore exact state expected by GuiContainer for rendering the cursor-held ItemStack
            RenderHelper.enableGUIStandardItemLighting();
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    /**
     * Renders tooltip for the hovered button in screen coordinates (called at TAIL of drawScreen).
     */
    public static void renderButtonTooltips(GuiContainer gui, Minecraft mc, int mouseX, int mouseY) {
        if (gui == null || mc == null || mc.thePlayer == null || mc.fontRenderer == null) {
            return;
        }
        // Do not draw button tooltips while player is holding an item stack on cursor
        if (mc.thePlayer.inventory.getItemStack() != null) {
            return;
        }
        List<OverlayButton> buttons = computeButtons(gui, mc);
        if (buttons.isEmpty()) {
            return;
        }

        OverlayButton hoveredButton = null;
        for (OverlayButton btn : buttons) {
            if (btn.isHovered(mouseX, mouseY)) {
                hoveredButton = btn;
                break;
            }
        }
        if (hoveredButton == null) {
            return;
        }

        List<String> lines = hoveredButton.getTooltipLines();
        if (lines == null || lines.isEmpty()) {
            return;
        }

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        try {
            RenderHelper.disableStandardItemLighting();
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

            drawTooltipBox(mc.fontRenderer, lines, mouseX, mouseY, gui.width, gui.height);
        } finally {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glPopAttrib();
            RenderHelper.enableStandardItemLighting();
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    /**
     * Handles button clicks and Alt+Click / Lock-Mode slot locking.
     * Returns true if the click was consumed and should be cancelled.
     */
    public static boolean handleMouseClicked(GuiContainer gui, Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        if (gui == null || mc == null || mc.thePlayer == null) {
            return false;
        }
        Container container = gui.inventorySlots;
        ContainerWhitelist.SupportLevel support = ContainerWhitelist.classify(gui, container);
        if (support == ContainerWhitelist.SupportLevel.UNSUPPORTED) {
            return false;
        }

        // 1. Check overlay buttons first
        List<OverlayButton> buttons = computeButtons(gui, mc);
        for (OverlayButton btn : buttons) {
            if (btn.isHovered(mouseX, mouseY)) {
                if (mouseButton == 0) {
                    executeButtonAction(gui, mc, btn.getType());
                    playClickSound(mc, 1.0F);
                    return true;
                }
                if (mouseButton == 1 && (btn.getType() == OverlayButton.ActionType.SORT_PLAYER
                        || btn.getType() == OverlayButton.ActionType.SORT_CONTAINER)) {
                    BtwIpnClientMod.getConfig().cycleSortMode();
                    playClickSound(mc, 1.15F);
                    return true;
                }
                return true;
            }
        }

        // 2. Check slot locking (Alt + Left Click, or Lock Edit Mode + Left Click)
        boolean altHeld = Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU);
        if (mouseButton == 0 && (altHeld || lockEditMode)) {
            Slot hovered = findHoveredSlot(gui, mouseX, mouseY);
            if (hovered != null && ContainerWhitelist.isPlayerMainSlot(hovered, mc.thePlayer.inventory)) {
                boolean nowLocked = BtwIpnClientMod.getConfig().togglePlayerSlotLock(hovered.getSlotIndex());
                playClickSound(mc, nowLocked ? 1.25F : 0.85F);
                return true;
            }
        }

        return false;
    }

    private static void executeButtonAction(GuiContainer gui, Minecraft mc, OverlayButton.ActionType type) {
        Container container = gui.inventorySlots;
        InventoryPlayer playerInv = mc.thePlayer.inventory;
        ModConfig config = BtwIpnClientMod.getConfig();
        ClickActionQueue queue = BtwIpnClientMod.getQueue();

        switch (type) {
            case TOGGLE_LOCK_MODE:
                lockEditMode = !lockEditMode;
                break;

            case TOGGLE_AUTO_REFILL:
                BtwIpnClientMod.getAutoRefill().toggleWithChatNotification(mc);
                break;

            case SORT_PLAYER: {
                if (queue.isRunning() || playerInv.getItemStack() != null) {
                    return;
                }
                List<Slot> allPlayerMain = ContainerWhitelist.getPlayerMainSlots(container, playerInv);
                List<Slot> unlockedSlots = new ArrayList<>(allPlayerMain.size());
                for (Slot slot : allPlayerMain) {
                    if (!config.isPlayerSlotLocked(slot.getSlotIndex())) {
                        unlockedSlots.add(slot);
                    }
                }
                List<ClickAction> actions = InventorySortPlanner.planSort(unlockedSlots, config.getSortMode());
                queue.enqueueBatch(mc, container, actions);
                break;
            }

            case SORT_CONTAINER: {
                if (queue.isRunning() || playerInv.getItemStack() != null) {
                    return;
                }
                List<Slot> storageSlots = ContainerWhitelist.getStorageSlots(container, playerInv);
                List<ClickAction> actions = InventorySortPlanner.planSort(storageSlots, config.getSortMode());
                queue.enqueueBatch(mc, container, actions);
                break;
            }

            case MOVE_MATCHING_TO_CONTAINER: {
                if (queue.isRunning() || playerInv.getItemStack() != null) {
                    return;
                }
                List<ClickAction> actions = QuickTransferPlanner.planMoveMatchingToContainer(container, playerInv, config);
                queue.enqueueBatch(mc, container, actions);
                break;
            }

            case MOVE_ALL_TO_CONTAINER: {
                if (queue.isRunning() || playerInv.getItemStack() != null) {
                    return;
                }
                List<ClickAction> actions = QuickTransferPlanner.planMoveAllToContainer(container, playerInv, config);
                queue.enqueueBatch(mc, container, actions);
                break;
            }

            case MOVE_ALL_TO_PLAYER: {
                if (queue.isRunning() || playerInv.getItemStack() != null) {
                    return;
                }
                List<ClickAction> actions = QuickTransferPlanner.planMoveAllToPlayer(container, playerInv);
                queue.enqueueBatch(mc, container, actions);
                break;
            }
        }
    }

    private static Slot findHoveredSlot(GuiContainer gui, int mouseX, int mouseY) {
        Container container = gui.inventorySlots;
        if (container == null || container.inventorySlots == null) {
            return null;
        }
        int guiLeft = gui.getGuiLeft();
        int guiTop = gui.getGuiTop();
        for (Object obj : container.inventorySlots) {
            if (!(obj instanceof Slot)) {
                continue;
            }
            Slot slot = (Slot) obj;
            int left = guiLeft + slot.xDisplayPosition;
            int top = guiTop + slot.yDisplayPosition;
            if (mouseX >= left - 1 && mouseX < left + 17 && mouseY >= top - 1 && mouseY < top + 17) {
                return slot;
            }
        }
        return null;
    }

    private static void playClickSound(Minecraft mc, float pitch) {
        if (mc != null && mc.sndManager != null) {
            mc.sndManager.playSoundFX("random.click", 0.7F, pitch);
        }
    }

    // ---- Low-level pixel-crisp OpenGL 1.5/2.1 drawing helpers (no custom textures required) ----

    private static void drawSlotLockHighlight(int x, int y) {
        // Warm amber border around locked slot
        drawBorder(x, y, 16, 16, 0xCCE5A93B);
        // Tiny 5x6 padlock icon in top-left corner (keeps bottom-right stack count 100% readable)
        int lx = x + 1;
        int ly = y + 1;
        // Shackle
        Gui.drawRect(lx + 1, ly, lx + 4, ly + 1, 0xFFFFE082);
        Gui.drawRect(lx + 1, ly + 1, lx + 2, ly + 3, 0xFFFFE082);
        Gui.drawRect(lx + 3, ly + 1, lx + 4, ly + 3, 0xFFFFE082);
        // Padlock body
        Gui.drawRect(lx, ly + 3, lx + 5, ly + 6, 0xFFD98B1F);
        Gui.drawRect(lx + 2, ly + 4, lx + 3, ly + 5, 0xFF3E260A);
    }

    private static void drawCompactButton(OverlayButton btn, int x, int y, boolean hovered) {
        int w = btn.getWidth();
        int h = btn.getHeight();
        boolean active = btn.isActive();

        boolean isGreenActive = active && btn.getType() == OverlayButton.ActionType.TOGGLE_AUTO_REFILL;
        int bg = isGreenActive ? 0xFF285936 : (active ? 0xFF6B5320 : (hovered ? 0xFF9EA2AB : 0xFF8B8B8B));
        int topEdge = isGreenActive ? 0xFF5CE07E : (active ? 0xFFE6B84C : (hovered ? 0xFFFFFFFF : 0xFFC6C6C6));
        int bottomEdge = isGreenActive ? 0xFF14331D : (active ? 0xFF3D2E0E : 0xFF555555);
        int iconColor = isGreenActive ? 0xFFA7F3BC : (active ? 0xFFFFE082 : (hovered ? 0xFFFFFFFF : 0xFF2B2B2B));

        // Classic Minecraft 3D bevel button
        Gui.drawRect(x, y, x + w, y + h, bg);
        Gui.drawRect(x, y, x + w, y + 1, topEdge);
        Gui.drawRect(x, y, x + 1, y + h, topEdge);
        Gui.drawRect(x, y + h - 1, x + w, y + h, bottomEdge);
        Gui.drawRect(x + w - 1, y, x + w, y + h, bottomEdge);

        switch (btn.getType()) {
            case SORT_PLAYER:
            case SORT_CONTAINER:
                // Three descending sort bars
                Gui.drawRect(x + 2, y + 3, x + 9, y + 4, iconColor);
                Gui.drawRect(x + 2, y + 5, x + 7, y + 6, iconColor);
                Gui.drawRect(x + 2, y + 7, x + 5, y + 8, iconColor);
                break;

            case TOGGLE_LOCK_MODE:
                // Mini padlock icon
                Gui.drawRect(x + 4, y + 2, x + 7, y + 3, iconColor);
                Gui.drawRect(x + 4, y + 3, x + 5, y + 5, iconColor);
                Gui.drawRect(x + 6, y + 3, x + 7, y + 5, iconColor);
                Gui.drawRect(x + 3, y + 5, x + 8, y + 9, iconColor);
                break;

            case TOGGLE_AUTO_REFILL:
                // Circular refill loop icon
                Gui.drawRect(x + 3, y + 2, x + 8, y + 3, iconColor);
                Gui.drawRect(x + 7, y + 3, x + 9, y + 4, iconColor);
                Gui.drawRect(x + 2, y + 3, x + 3, y + 6, iconColor);
                Gui.drawRect(x + 8, y + 5, x + 9, y + 8, iconColor);
                Gui.drawRect(x + 3, y + 8, x + 8, y + 9, iconColor);
                Gui.drawRect(x + 2, y + 7, x + 4, y + 8, iconColor);
                break;

            case MOVE_MATCHING_TO_CONTAINER:
                // Single upward arrow + horizontal base line
                Gui.drawRect(x + 5, y + 2, x + 6, y + 7, iconColor);
                Gui.drawRect(x + 4, y + 3, x + 7, y + 4, iconColor);
                Gui.drawRect(x + 3, y + 4, x + 8, y + 5, iconColor);
                Gui.drawRect(x + 3, y + 8, x + 8, y + 9, iconColor);
                break;

            case MOVE_ALL_TO_CONTAINER:
                // Double upward chevron
                Gui.drawRect(x + 5, y + 2, x + 6, y + 3, iconColor);
                Gui.drawRect(x + 4, y + 3, x + 7, y + 4, iconColor);
                Gui.drawRect(x + 3, y + 4, x + 5, y + 5, iconColor);
                Gui.drawRect(x + 6, y + 4, x + 8, y + 5, iconColor);

                Gui.drawRect(x + 5, y + 6, x + 6, y + 7, iconColor);
                Gui.drawRect(x + 4, y + 7, x + 7, y + 8, iconColor);
                Gui.drawRect(x + 3, y + 8, x + 5, y + 9, iconColor);
                Gui.drawRect(x + 6, y + 8, x + 8, y + 9, iconColor);
                break;

            case MOVE_ALL_TO_PLAYER:
                // Double downward chevron
                Gui.drawRect(x + 3, y + 2, x + 5, y + 3, iconColor);
                Gui.drawRect(x + 6, y + 2, x + 8, y + 3, iconColor);
                Gui.drawRect(x + 4, y + 3, x + 7, y + 4, iconColor);
                Gui.drawRect(x + 5, y + 4, x + 6, y + 5, iconColor);

                Gui.drawRect(x + 3, y + 6, x + 5, y + 7, iconColor);
                Gui.drawRect(x + 6, y + 6, x + 8, y + 7, iconColor);
                Gui.drawRect(x + 4, y + 7, x + 7, y + 8, iconColor);
                Gui.drawRect(x + 5, y + 8, x + 6, y + 9, iconColor);
                break;
        }
    }

    private static void drawBorder(int x, int y, int w, int h, int color) {
        Gui.drawRect(x, y, x + w, y + 1, color);
        Gui.drawRect(x, y + h - 1, x + w, y + h, color);
        Gui.drawRect(x, y + 1, x + 1, y + h - 1, color);
        Gui.drawRect(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    private static void drawTooltipBox(FontRenderer font, List<String> lines, int mouseX, int mouseY, int screenW, int screenH) {
        int maxWidth = 0;
        for (String line : lines) {
            int w = font.getStringWidth(line);
            if (w > maxWidth) {
                maxWidth = w;
            }
        }

        int x = mouseX + 10;
        int y = mouseY - 12;
        int boxHeight = 8 + (lines.size() > 1 ? (lines.size() - 1) * 10 + 2 : 0);

        if (x + maxWidth + 6 > screenW) {
            x = Math.max(4, mouseX - 12 - maxWidth);
        }
        if (y + boxHeight + 6 > screenH) {
            y = Math.max(4, screenH - boxHeight - 6);
        }
        if (y < 4) {
            y = 4;
        }

        int bg = 0xF0100010;
        int border = 0x505000FF;

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        // Vanilla-styled dark purple tooltip frame
        Gui.drawRect(x - 3, y - 4, x + maxWidth + 3, y - 3, bg);
        Gui.drawRect(x - 3, y + boxHeight + 3, x + maxWidth + 3, y + boxHeight + 4, bg);
        Gui.drawRect(x - 3, y - 3, x + maxWidth + 3, y + boxHeight + 3, bg);
        Gui.drawRect(x - 4, y - 3, x - 3, y + boxHeight + 3, bg);
        Gui.drawRect(x + maxWidth + 3, y - 3, x + maxWidth + 4, y + boxHeight + 3, bg);

        drawBorder(x - 3, y - 3, maxWidth + 6, boxHeight + 6, border);

        GL11.glEnable(GL11.GL_TEXTURE_2D);
        int textY = y;
        for (int i = 0; i < lines.size(); i++) {
            font.drawStringWithShadow(lines.get(i), x, textY, 0xFFFFFF);
            textY += (i == 0 ? 12 : 10);
        }
    }
}
