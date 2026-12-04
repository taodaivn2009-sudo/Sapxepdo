package btw.community.btwipn.config;

public enum SortMode {
    ID("ID vật phẩm"),
    NAME("Tên A-Z"),
    COUNT("Số lượng giảm dần");

    private final String displayName;

    SortMode(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public SortMode next() {
        SortMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static SortMode fromName(String raw) {
        if (raw == null) {
            return ID;
        }
        String trimmed = raw.trim().toUpperCase();
        for (SortMode mode : values()) {
            if (mode.name().equals(trimmed)) {
                return mode;
            }
        }
        return ID;
    }
}
