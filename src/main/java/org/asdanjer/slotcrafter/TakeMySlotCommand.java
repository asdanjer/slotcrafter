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

    // /takemyslot [hours] [save] or /takemyslot help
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
        if (args.length > 0 && args[0].equalsIgnoreCase("help")) {
            sendHelp(player);
            return true;
        }
        if (!persistentManager.isEnabled() && Arrays.stream(args).anyMatch("save"::equalsIgnoreCase)) {
            player.sendMessage("Saving is turned off on this server.");
            args = Arrays.stream(args).filter(arg -> !arg.equalsIgnoreCase("save")).toArray(String[]::new);
            if (args.length == 0) {
                return true;
            }
        }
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
                + (save ? "(saved)." : "(until you leave)." + (persistentManager.isEnabled() ? " Use /takemyslot save to keep it." : "")));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>();
            options.add(String.valueOf(defaultHours()));
            if (persistentManager.isEnabled()) {
                options.add("save");
            }
            options.add("help");
            return StringUtil.copyPartialMatches(args[0], options, new ArrayList<>());
        }
        if (args.length == 2 && persistentManager.isEnabled()
                && !args[0].equalsIgnoreCase("save") && !args[0].equalsIgnoreCase("help")) {
            return StringUtil.copyPartialMatches(args[1], Collections.singletonList("save"), new ArrayList<>());
        }
        return Collections.emptyList();
    }

    private void sendHelp(Player player) {
        player.sendMessage("§e/takemyslot§f - Offers your slot in " + defaultHours() + " hours. If the server is full then, you are kicked to let someone else in.");
        player.sendMessage("§e/takemyslot <hours>§f - Offers your slot after your own number of hours (0 to " + MAX_HOURS + ").");
        if (persistentManager.isEnabled()) {
            player.sendMessage("§e/takemyslot [hours] save§f - Keeps the offer after you leave, the time keeps running. §e/takemyslot save§f turns saving on or off.");
        }
        player.sendMessage("§cNote:§f To stop offering your slot, use §e/takemyslot§f again.");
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
