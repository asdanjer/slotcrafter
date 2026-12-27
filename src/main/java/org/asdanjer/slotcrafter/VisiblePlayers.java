package org.asdanjer.slotcrafter;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// Refreshed on the main thread, read by the async server list ping event
public class VisiblePlayers {
    // The server reuses its player sample for up to 5 seconds, so it can still list players who left
    private static final long KEEP_HIDDEN_MILLIS = 10_000L;

    private final Map<UUID, Long> hiddenLeavers = new HashMap<>();
    private volatile Set<UUID> hidden = Collections.emptySet();
    private volatile int visibleCount = 0;

    // leaving: player who is quitting but still counted as online, or null
    // returns true if the number of visible players changed
    public boolean refresh(Player leaving) {
        long now = System.currentTimeMillis();
        // Also check the last known state: vanish plugins may clear the metadata earlier in the quit event
        if (leaving != null && (hidden.contains(leaving.getUniqueId()) || isVanished(leaving))) {
            hiddenLeavers.put(leaving.getUniqueId(), now + KEEP_HIDDEN_MILLIS);
        }
        Set<UUID> newHidden = new HashSet<>();
        int visible = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (leaving != null && player.getUniqueId().equals(leaving.getUniqueId())) {
                continue;
            }
            hiddenLeavers.remove(player.getUniqueId());
            if (isVanished(player)) {
                newHidden.add(player.getUniqueId());
            } else {
                visible++;
            }
        }
        hiddenLeavers.values().removeIf(until -> until <= now);
        newHidden.addAll(hiddenLeavers.keySet());
        boolean changed = visible != visibleCount;
        hidden = newHidden;
        visibleCount = visible;
        return changed;
    }

    // Vanish plugins mark vanished players with the "vanished" metadata
    private boolean isVanished(Player player) {
        for (MetadataValue value : player.getMetadata("vanished")) {
            if (value.asBoolean()) {
                return true;
            }
        }
        return false;
    }

    public int getVisibleCount() {
        return visibleCount;
    }

    public Set<UUID> getHidden() {
        return hidden;
    }
}
