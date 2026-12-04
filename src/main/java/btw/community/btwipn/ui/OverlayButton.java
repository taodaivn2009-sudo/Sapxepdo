package btw.community.btwipn.ui;

import java.util.List;

/**
 * Compact icon button positioned purely relative to GuiContainer (guiLeft, guiTop, xSize, ySize).
 */
public final class OverlayButton {

    public enum ActionType {
        SORT_PLAYER,
        TOGGLE_LOCK_MODE,
        TOGGLE_AUTO_REFILL,
        SORT_CONTAINER,
        MOVE_MATCHING_TO_CONTAINER,
        MOVE_ALL_TO_CONTAINER,
        MOVE_ALL_TO_PLAYER
    }

    private final ActionType type;
    private final int screenX;
    private final int screenY;
    private final int width;
    private final int height;
    private final boolean active;
    private final List<String> tooltipLines;

    public OverlayButton(
            ActionType type,
            int screenX,
            int screenY,
            int width,
            int height,
            boolean active,
            List<String> tooltipLines
    ) {
        this.type = type;
        this.screenX = screenX;
        this.screenY = screenY;
        this.width = width;
        this.height = height;
        this.active = active;
        this.tooltipLines = tooltipLines;
    }

    public ActionType getType() {
        return type;
    }

    public int getScreenX() {
        return screenX;
    }

    public int getScreenY() {
        return screenY;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean isActive() {
        return active;
    }

    public List<String> getTooltipLines() {
        return tooltipLines;
    }

    public boolean isHovered(int mouseX, int mouseY) {
        return mouseX >= screenX && mouseX < screenX + width
                && mouseY >= screenY && mouseY < screenY + height;
    }
}
