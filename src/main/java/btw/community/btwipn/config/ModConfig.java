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
 * Persists click queue speed, sort mode, and locked player inventory slots (indices 9..35).
 */
public final class ModConfig {
    public static final int MIN_CLICKS_PER_TICK = 1;
    public static final int MAX_CLICKS_PER_TICK = 10;
    public static final int DEFAULT_CLICKS_PER_TICK = 2;

    private static final String CONFIG_FILE_NAME = "btwipn.properties";
    private static final String KEY_CLICKS_PER_TICK = "clicksPerTick";
    private static final String KEY_SORT_MODE = "sortMode";
    private static final String KEY_LOCKED_SLOTS = "lockedSlots";

    private int clicksPerTick = DEFAULT_CLICKS_PER_TICK;
    private SortMode sortMode = SortMode.ID;
    private final Set<Integer> lockedPlayerSlots = new TreeSet<>();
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

        this.clicksPerTick = clampClicks(parseIntOrDefault(
                props.getProperty(KEY_CLICKS_PER_TICK),
                DEFAULT_CLICKS_PER_TICK
        ));
        this.sortMode = SortMode.fromName(props.getProperty(KEY_SORT_MODE));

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

        try (FileOutputStream out = new FileOutputStream(file)) {
            props.store(out, "BTW Inventory Profiles (Client-Side) Configuration\n"
                    + "clicksPerTick: 1..10 (default 2, lower is safer on high-latency servers)\n"
                    + "sortMode: ID | NAME | COUNT\n"
                    + "lockedSlots: comma-separated InventoryPlayer slot indices (9..35)");
        } catch (IOException e) {
            System.err.println("[BTW-IPN] Failed to save config file: " + e.getMessage());
        }
    }

    public synchronized int getClicksPerTick() {
        return clicksPerTick;
    }

    public synchronized void setClicksPerTick(int value) {
        this.clicksPerTick = clampClicks(value);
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
        File baseDir = null;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc != null && mc.mcDataDir != null) {
            baseDir = mc.mcDataDir;
        } else {
            baseDir = new File(".");
        }
        return new File(new File(baseDir, "config"), CONFIG_FILE_NAME);
    }

    private static int clampClicks(int value) {
        if (value < MIN_CLICKS_PER_TICK) {
            return MIN_CLICKS_PER_TICK;
        }
        if (value > MAX_CLICKS_PER_TICK) {
            return MAX_CLICKS_PER_TICK;
        }
        return value;
    }

    private static int parseIntOrDefault(String raw, int fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
