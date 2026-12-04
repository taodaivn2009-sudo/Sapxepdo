package btw.community.btwipn.config;

import net.minecraft.src.Minecraft;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

/**
 * Local client-side configuration stored in <mcDataDir>/config/btwipn.properties.
 * Persists click queue speed, sort mode, locked player inventory slots (9..35),
 * and Auto-Refill settings.
 */
public final class ModConfig {
    public static final int MIN_CLICKS_PER_TICK = 1;
    public static final int MAX_CLICKS_PER_TICK = 10;
    public static final int DEFAULT_CLICKS_PER_TICK = 2;

    public static final int MIN_REFILL_DELAY_TICKS = 1;
    public static final int MAX_REFILL_DELAY_TICKS = 10;
    public static final int DEFAULT_REFILL_DELAY_TICKS = 2;

    private static final String CONFIG_FILE_NAME = "btwipn.properties";
    private static final String KEY_CLICKS_PER_TICK = "clicksPerTick";
    private static final String KEY_SORT_MODE = "sortMode";
    private static final String KEY_LOCKED_SLOTS = "lockedSlots";

    private static final String KEY_AUTO_REFILL_ENABLED = "autoRefillEnabled";
    private static final String KEY_AUTO_REFILL_TOOLS = "autoRefillTools";
    private static final String KEY_AUTO_REFILL_BLOCKS_AND_ITEMS = "autoRefillBlocksAndItems";
    private static final String KEY_AUTO_REFILL_SAME_TOOL_GROUP = "autoRefillSameToolGroup";
    private static final String KEY_AUTO_REFILL_DELAY_TICKS = "autoRefillDelayTicks";
    private static final String KEY_AUTO_REFILL_IGNORE_LOCKED_SLOTS = "autoRefillIgnoreLockedSlots";
    private static final String KEY_AUTO_REFILL_PREFER_HIGHEST_DURABILITY = "autoRefillPreferHighestDurability";

    private int clicksPerTick = DEFAULT_CLICKS_PER_TICK;
    private SortMode sortMode = SortMode.ID;
    private final Set<Integer> lockedPlayerSlots = new TreeSet<>();

    private boolean autoRefillEnabled = true;
    private boolean autoRefillTools = true;
    private boolean autoRefillBlocksAndItems = true;
    private boolean autoRefillSameToolGroup = true;
    private int autoRefillDelayTicks = DEFAULT_REFILL_DELAY_TICKS;
    private boolean autoRefillIgnoreLockedSlots = true;
    private boolean autoRefillPreferHighestDurability = true;

    private File configFile;

    public synchronized void load() {
        File file = resolveConfigFile();
        if (file == null) {
            return;
        }
        this.configFile = file;

        if (!file.exists()) {
            save();
            return;
        }

        Properties props = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            props.load(in);
        } catch (IOException e) {
            System.err.println("[BTW-IPN] Failed to read config file: " + e.getMessage());
            return;
        }

        this.clicksPerTick = clamp(
                parseIntOrDefault(props.getProperty(KEY_CLICKS_PER_TICK), DEFAULT_CLICKS_PER_TICK),
                MIN_CLICKS_PER_TICK,
                MAX_CLICKS_PER_TICK
        );
        this.sortMode = SortMode.fromName(props.getProperty(KEY_SORT_MODE));

        this.autoRefillEnabled = parseBooleanOrDefault(props.getProperty(KEY_AUTO_REFILL_ENABLED), true);
        this.autoRefillTools = parseBooleanOrDefault(props.getProperty(KEY_AUTO_REFILL_TOOLS), true);
        this.autoRefillBlocksAndItems = parseBooleanOrDefault(props.getProperty(KEY_AUTO_REFILL_BLOCKS_AND_ITEMS), true);
        this.autoRefillSameToolGroup = parseBooleanOrDefault(props.getProperty(KEY_AUTO_REFILL_SAME_TOOL_GROUP), true);
        this.autoRefillDelayTicks = clamp(
                parseIntOrDefault(props.getProperty(KEY_AUTO_REFILL_DELAY_TICKS), DEFAULT_REFILL_DELAY_TICKS),
                MIN_REFILL_DELAY_TICKS,
                MAX_REFILL_DELAY_TICKS
        );
        this.autoRefillIgnoreLockedSlots = parseBooleanOrDefault(props.getProperty(KEY_AUTO_REFILL_IGNORE_LOCKED_SLOTS), true);
        this.autoRefillPreferHighestDurability = parseBooleanOrDefault(props.getProperty(KEY_AUTO_REFILL_PREFER_HIGHEST_DURABILITY), true);

        this.lockedPlayerSlots.clear();
        String lockedRaw = props.getProperty(KEY_LOCKED_SLOTS, "").trim();
        if (!lockedRaw.isEmpty()) {
            String[] parts = lockedRaw.split(",");
            for (String part : parts) {
                int idx = parseIntOrDefault(part.trim(), -1);
                if (idx >= 9 && idx <= 35) {
                    this.lockedPlayerSlots.add(idx);
                }
            }
        }

        // Write back newly added keys if upgrading from an older config file
        if (!props.containsKey(KEY_AUTO_REFILL_ENABLED)
                || !props.containsKey(KEY_AUTO_REFILL_SAME_TOOL_GROUP)) {
            save();
        }
    }

    public synchronized void save() {
        File file = this.configFile != null ? this.configFile : resolveConfigFile();
        if (file == null) {
            return;
        }
        this.configFile = file;

        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        Properties props = new Properties();
        props.setProperty(KEY_CLICKS_PER_TICK, Integer.toString(this.clicksPerTick));
        props.setProperty(KEY_SORT_MODE, this.sortMode.name());
        props.setProperty(KEY_LOCKED_SLOTS, serializeLockedSlots());

        props.setProperty(KEY_AUTO_REFILL_ENABLED, Boolean.toString(this.autoRefillEnabled));
        props.setProperty(KEY_AUTO_REFILL_TOOLS, Boolean.toString(this.autoRefillTools));
        props.setProperty(KEY_AUTO_REFILL_BLOCKS_AND_ITEMS, Boolean.toString(this.autoRefillBlocksAndItems));
        props.setProperty(KEY_AUTO_REFILL_SAME_TOOL_GROUP, Boolean.toString(this.autoRefillSameToolGroup));
        props.setProperty(KEY_AUTO_REFILL_DELAY_TICKS, Integer.toString(this.autoRefillDelayTicks));
        props.setProperty(KEY_AUTO_REFILL_IGNORE_LOCKED_SLOTS, Boolean.toString(this.autoRefillIgnoreLockedSlots));
        props.setProperty(KEY_AUTO_REFILL_PREFER_HIGHEST_DURABILITY, Boolean.toString(this.autoRefillPreferHighestDurability));

        try (FileOutputStream out = new FileOutputStream(file)) {
            props.store(out, "BTW Inventory Profiles (Client-Side) Configuration\n"
                    + "clicksPerTick: 1..10 (default 2)\n"
                    + "sortMode: ID | NAME | COUNT\n"
                    + "lockedSlots: comma-separated InventoryPlayer slot indices (9..35)\n"
                    + "autoRefillEnabled: true/false (default true, toggle in-world with Alt+R or GUI button)\n"
                    + "autoRefillTools: true/false (refill broken tools/weapons)\n"
                    + "autoRefillBlocksAndItems: true/false (refill depleted blocks/food/consumables)\n"
                    + "autoRefillSameToolGroup: true/false (fallback to same BTW/vanilla tool group)\n"
                    + "autoRefillDelayTicks: 1..10 (default 2 ticks anti-rollback delay)\n"
                    + "autoRefillIgnoreLockedSlots: true/false (default true)\n"
                    + "autoRefillPreferHighestDurability: true/false (default true)");
        } catch (IOException e) {
            System.err.println("[BTW-IPN] Failed to save config file: " + e.getMessage());
        }
    }

    public synchronized int getClicksPerTick() {
        return clicksPerTick;
    }

    public synchronized void setClicksPerTick(int value) {
        this.clicksPerTick = clamp(value, MIN_CLICKS_PER_TICK, MAX_CLICKS_PER_TICK);
        save();
    }

    public synchronized SortMode getSortMode() {
        return sortMode;
    }

    public synchronized void setSortMode(SortMode mode) {
        this.sortMode = mode != null ? mode : SortMode.ID;
        save();
    }

    public synchronized SortMode cycleSortMode() {
        this.sortMode = this.sortMode.next();
        save();
        return this.sortMode;
    }

    public synchronized boolean isPlayerSlotLocked(int inventoryPlayerIndex) {
        return lockedPlayerSlots.contains(inventoryPlayerIndex);
    }

    public synchronized boolean togglePlayerSlotLock(int inventoryPlayerIndex) {
        if (inventoryPlayerIndex < 9 || inventoryPlayerIndex > 35) {
            return false;
        }
        boolean locked;
        if (lockedPlayerSlots.contains(inventoryPlayerIndex)) {
            lockedPlayerSlots.remove(inventoryPlayerIndex);
            locked = false;
        } else {
            lockedPlayerSlots.add(inventoryPlayerIndex);
            locked = true;
        }
        save();
        return locked;
    }

    public synchronized Set<Integer> getLockedPlayerSlotsSnapshot() {
        return Collections.unmodifiableSet(new TreeSet<>(lockedPlayerSlots));
    }

    public synchronized boolean isAutoRefillEnabled() {
        return autoRefillEnabled;
    }

    public synchronized boolean toggleAutoRefillEnabled() {
        this.autoRefillEnabled = !this.autoRefillEnabled;
        save();
        return this.autoRefillEnabled;
    }

    public synchronized boolean isAutoRefillTools() {
        return autoRefillTools;
    }

    public synchronized boolean isAutoRefillBlocksAndItems() {
        return autoRefillBlocksAndItems;
    }

    public synchronized boolean isAutoRefillSameToolGroup() {
        return autoRefillSameToolGroup;
    }

    public synchronized int getAutoRefillDelayTicks() {
        return autoRefillDelayTicks;
    }

    public synchronized boolean isAutoRefillIgnoreLockedSlots() {
        return autoRefillIgnoreLockedSlots;
    }

    public synchronized boolean isAutoRefillPreferHighestDurability() {
        return autoRefillPreferHighestDurability;
    }

    private String serializeLockedSlots() {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Integer idx : lockedPlayerSlots) {
            if (!first) {
                sb.append(',');
            }
            sb.append(idx);
            first = false;
        }
        return sb.toString();
    }

    private static File resolveConfigFile() {
        Minecraft mc = Minecraft.getMinecraft();
        File baseDir = (mc != null && mc.mcDataDir != null) ? mc.mcDataDir : new File(".");
        return new File(new File(baseDir, "config"), CONFIG_FILE_NAME);
    }

    private static int clamp(int value, int min, int max) {
        if (value < min) return min;
        if (value > max) return max;
        return value;
    }

    private static int parseIntOrDefault(String raw, int fallback) {
        if (raw == null) return fallback;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static boolean parseBooleanOrDefault(String raw, boolean fallback) {
        if (raw == null) return fallback;
        String trimmed = raw.trim().toLowerCase();
        if ("true".equals(trimmed)) return true;
        if ("false".equals(trimmed)) return false;
        return fallback;
    }
}
