package org.asdanjer.slotcrafter;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public class TakeMySlotCommand implements CommandExecutor, TabCompleter {
    private static final int MAX_HOURS = 24;
    private final Slotcrafter plugin;
    private final PersistentManager persistentManager;
    private final HashMap<UUID, Long> slotOfferedPlayers;

    public TakeMySlotCommand(Slotcrafter plugin, PersistentManager persistentManager) {
        this.plugin = plugin;
        this.persistentManager = persistentManager;
        this.slotOfferedPlayers = new HashMap<>();
    }

    // /takemyslot [hours] [save]
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by a player.");
            return true;
        }
        if (!(sender.hasPermission("slotcrafter.takemyslot"))) {
            sender.sendMessage("Invalid Permission.");
            return true;
        }

        Player player = (Player) sender;
        boolean active = slotOfferedPlayers.containsKey(player.getUniqueId());
        boolean saved = persistentManager.loadSlotOffer(player) != null;

        if (args.length == 0 && active) {
            slotOfferedPlayers.remove(player.getUniqueId());
            persistentManager.clearSlotOffer(player);
            player.sendMessage("You do no longer offer your slot.");
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("save") && active) {
            // Only switch saving, the time stays the same
            if (saved) {
                persistentManager.clearSlotOffer(player);
                player.sendMessage("Your slot offer is no longer saved. It ends when you leave.");
            } else {
                persistentManager.saveSlotOffer(player, slotOfferedPlayers.get(player.getUniqueId()));
                player.sendMessage("Your slot offer is now saved. The time keeps running while you are offline.");
            }
            return true;
        }

        boolean save = saved;
        int hours = defaultHours();
        // The time and "save" work in any order
        for (String arg : args) {
            if (arg.equalsIgnoreCase("save")) {
                save = true;
                continue;
            }
            try {
                int value = Integer.parseInt(arg);
                if (value > MAX_HOURS) {
                    player.sendMessage("Can't offer slot after more than " + MAX_HOURS + " hours. Using default time!");
                } else if (value < 0) {
                    player.sendMessage("Wrong value. Using default time!");
                } else {
                    hours = value;
                }
            } catch (NumberFormatException e) {
                player.sendMessage("Wrong value. Using default time!");
            }
        }

        long startTime = System.currentTimeMillis() + hours * 3600000L;
        slotOfferedPlayers.put(player.getUniqueId(), startTime);
        if (save) {
            persistentManager.saveSlotOffer(player, startTime);
        }
        player.sendMessage("You offer your slot starting in " + hours + " hours "
                + (save ? "(saved)." : "(until you leave). Use /takemyslot save to keep it."));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return StringUtil.copyPartialMatches(args[0],
                    Arrays.asList(String.valueOf(defaultHours()), "save"), new ArrayList<>());
        }
        if (args.length == 2 && !args[0].equalsIgnoreCase("save")) {
            return StringUtil.copyPartialMatches(args[1], Collections.singletonList("save"), new ArrayList<>());
        }
        return Collections.emptyList();
    }

    private int defaultHours() {
        return plugin.getConfig().getInt("defaultTakeMySlotTime", 1);
    }

    // Restores a saved offer, or drops it if its time passed while the player was away
    public void loadPlayer(Player player) {
        Long startTime = persistentManager.loadSlotOffer(player);
        if (startTime == null) {
            return;
        }
        if (startTime > System.currentTimeMillis()) {
            slotOfferedPlayers.put(player.getUniqueId(), startTime);
        } else {
            persistentManager.clearSlotOffer(player);
        }
    }

    // The offer has been used, so it must not come back when the player rejoins
    public void slotTaken(Player player) {
        slotOfferedPlayers.remove(player.getUniqueId());
        persistentManager.clearSlotOffer(player);
    }

    public HashMap<UUID, Long> getSlotOfferedPlayers() {
        return slotOfferedPlayers;
    }
    public void removePLayer(UUID playerId){
        slotOfferedPlayers.remove(playerId);
    }
}
