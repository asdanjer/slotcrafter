package org.asdanjer.slotcrafter;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

// Keeps the settings players chose to save in their own player data
public class PersistentManager {
    // Saved instead of a custom MSPT when the player uses the default from the config
    public static final int DEFAULT_MSPT = 0;

    private final Plugin plugin;
    private final NamespacedKey yeetKey;
    private final NamespacedKey slotKey;

    public PersistentManager(Plugin plugin) {
        this.plugin = plugin;
        yeetKey = new NamespacedKey(plugin, "yeetme");
        slotKey = new NamespacedKey(plugin, "takemyslot");
    }

    // Saved settings are ignored but not deleted while this is off
    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("persistent", true);
    }

    // null if nothing is saved
    public Integer loadYeet(Player player) {
        if (!isEnabled()) {
            return null;
        }
        return player.getPersistentDataContainer().get(yeetKey, PersistentDataType.INTEGER);
    }

    public void saveYeet(Player player, int mspt) {
        player.getPersistentDataContainer().set(yeetKey, PersistentDataType.INTEGER, mspt);
    }

    public void clearYeet(Player player) {
        player.getPersistentDataContainer().remove(yeetKey);
    }

    // Time the offer starts in milliseconds, null if nothing is saved
    public Long loadSlotOffer(Player player) {
        if (!isEnabled()) {
            return null;
        }
        return player.getPersistentDataContainer().get(slotKey, PersistentDataType.LONG);
    }

    public void saveSlotOffer(Player player, long startTime) {
        player.getPersistentDataContainer().set(slotKey, PersistentDataType.LONG, startTime);
    }

    public void clearSlotOffer(Player player) {
        player.getPersistentDataContainer().remove(slotKey);
    }
}
