package btw.community.btwipn;

import btw.community.btwipn.config.ModConfig;
import btw.community.btwipn.queue.ClickActionQueue;
import btw.community.btwipn.refill.AutoRefillController;
import net.fabricmc.api.ClientModInitializer;

/**
 * Pure client-side Legacy Fabric entrypoint for BTW Inventory Profiles (MC 1.6.4 + BTW CE 3.1.1).
 * Registers zero blocks, items, entities, or custom network packets.
 */
public final class BtwIpnClientMod implements ClientModInitializer {
    public static final String MOD_ID = "btwipn";

    private static final ModConfig CONFIG = new ModConfig();
    private static final ClickActionQueue QUEUE = new ClickActionQueue(CONFIG);
    private static final AutoRefillController AUTO_REFILL = new AutoRefillController(CONFIG, QUEUE);
    private static boolean initialized = false;

    @Override
    public void onInitializeClient() {
        ensureInitialized();
    }

    public static synchronized void ensureInitialized() {
        if (!initialized) {
            CONFIG.load();
            initialized = true;
            System.out.println("[BTW-IPN] Initialized client-side inventory helper for BTW CE 3.1.1 (clicksPerTick="
                    + CONFIG.getClicksPerTick()
                    + ", sortMode=" + CONFIG.getSortMode().name()
                    + ", autoRefill=" + CONFIG.isAutoRefillEnabled() + ")");
        }
    }

    public static ModConfig getConfig() {
        ensureInitialized();
        return CONFIG;
    }

    public static ClickActionQueue getQueue() {
        ensureInitialized();
        return QUEUE;
    }

    public static AutoRefillController getAutoRefill() {
        ensureInitialized();
        return AUTO_REFILL;
    }
}
