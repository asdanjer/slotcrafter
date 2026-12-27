package org.asdanjer.slotcrafter;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.Set;
import java.util.UUID;

// Paper only: hides vanished players from the server list
public class ServerListListener implements Listener {
    private final VisiblePlayers visiblePlayers;

    public ServerListListener(VisiblePlayers visiblePlayers) {
        this.visiblePlayers = visiblePlayers;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onServerListPing(PaperServerListPingEvent event) {
        Set<UUID> hidden = visiblePlayers.getHidden();
        event.setNumPlayers(visiblePlayers.getVisibleCount());
        event.getPlayerSample().removeIf(profile -> hidden.contains(profile.getId()));
    }
}
