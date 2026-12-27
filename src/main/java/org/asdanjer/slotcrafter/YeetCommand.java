package org.asdanjer.slotcrafter;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.util.*;

public class YeetCommand implements CommandExecutor, TabCompleter {
    private Slotcrafter plugin;
    private final PersistentManager persistentManager;
    private HashSet<UUID> yeetablePlayers;
    private HashMap<UUID, Integer> customMsptThresholds;
    // Players with a restored setting aren't kicked right after joining
    private static final long JOIN_COOLDOWN_MILLIS = 60_000L;
    private final HashMap<UUID, Long> cooldowns = new HashMap<>();

    public YeetCommand(Slotcrafter plugin, PersistentManager persistentManager) {
        this.plugin = plugin;
        this.persistentManager = persistentManager;
        this.yeetablePlayers = new HashSet<>();
        this.customMsptThresholds = new HashMap<>();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("yeetme")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("This command can only be used by a player.");
                return true;
            }
            if (!sender.hasPermission("slotcrafter.yeetme")) {
                sender.sendMessage("You do not have permission to use this command.");
                return true;
            }
            yeetMe((Player) sender, args);
            return true;
        } else if (command.getName().equalsIgnoreCase("yeetthem")) {
            if (!sender.hasPermission("slotcrafter.yeetthem")) {
                sender.sendMessage("You do not have permission to use this command.");
                return true;
            }
            int yeetlist=yeetPlayers();
            sender.sendMessage(yeetlist+ " Players have been yeeted!");
            return true;
        }
        return false;
    }

    // /yeetme [mspt] [save] or /yeetme help
    private void yeetMe(Player player, String[] args) {
        UUID playerId = player.getUniqueId();
        if (args.length > 0 && args[0].equalsIgnoreCase("help")) {
            sendHelp(player);
            return;
        }
        if (!persistentManager.isEnabled() && Arrays.stream(args).anyMatch("save"::equalsIgnoreCase)) {
            player.sendMessage("Saving is turned off on this server.");
            args = Arrays.stream(args).filter(arg -> !arg.equalsIgnoreCase("save")).toArray(String[]::new);
            if (args.length == 0) {
                return;
            }
        }
        boolean active = yeetablePlayers.contains(playerId);
        boolean saved = persistentManager.loadYeet(player) != null;

        if (args.length == 0 && active) {
            removeyeeter(playerId);
            persistentManager.clearYeet(player);
            player.sendMessage("You will not be automatically kicked anymore.");
            return;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("save") && active) {
            // Only switch saving, the MSPT value stays the same
            if (saved) {
                persistentManager.clearYeet(player);
                player.sendMessage("Your automatic kick is no longer saved. It ends when you leave.");
            } else {
                persistentManager.saveYeet(player, customMsptThresholds.getOrDefault(playerId, PersistentManager.DEFAULT_MSPT));
                player.sendMessage("Your automatic kick is now saved.");
            }
            return;
        }

        boolean save = saved;
        int mspt = PersistentManager.DEFAULT_MSPT;
        // The value and "save" work in any order
        for (String arg : args) {
            if (arg.equalsIgnoreCase("save")) {
                save = true;
                continue;
            }
            try {
                int value = Integer.parseInt(arg);
                if (value > 200 || value < 1) {
                    player.sendMessage("Invalid MSPT value. Using default.");
                } else {
                    mspt = value;
                }
            } catch (NumberFormatException e) {
                player.sendMessage("Invalid MSPT value. Using default.");
            }
        }

        activate(playerId, mspt);
        cooldowns.remove(playerId);
        if (save) {
            persistentManager.saveYeet(player, mspt);
        }
        player.sendMessage("You will be automatically kicked when MSPT gets "
                + (mspt == PersistentManager.DEFAULT_MSPT ? "too high " : "to " + mspt + " ")
                + (save ? "(saved)." : "(until you leave)." + (persistentManager.isEnabled() ? " Use /yeetme save to keep it." : "")));
        if (mspt == PersistentManager.DEFAULT_MSPT && plugin.getConfig().getInt("kickmspt") <= 0) {
            player.sendMessage("The default is turned off on this server. Use /yeetme <mspt> to set your own value.");
        }
    }

    private void sendHelp(Player player) {
        int kickmspt = plugin.getConfig().getInt("kickmspt");
        player.sendMessage("§e/yeetme§f - Kicks you automatically when the server is lagging "
                + (kickmspt > 0 ? "(MSPT above " + kickmspt + ")." : "(the default is turned off on this server, set your own value)."));
        player.sendMessage("§e/yeetme <mspt>§f - Uses your own MSPT value (1 to 200).");
        if (persistentManager.isEnabled()) {
            player.sendMessage("§e/yeetme [mspt] save§f - Keeps it after you leave. §e/yeetme save§f turns saving on or off.");
        }
        player.sendMessage("§cNote:§f To stop being kicked automatically, use §e/yeetme§f again.");
    }

    private void activate(UUID playerId, int mspt) {
        yeetablePlayers.add(playerId);
        if (mspt == PersistentManager.DEFAULT_MSPT) {
            customMsptThresholds.remove(playerId);
        } else {
            customMsptThresholds.put(playerId, mspt);
        }
    }

    // Restores the setting if the player saved it
    public void loadPlayer(Player player) {
        Integer mspt = persistentManager.loadYeet(player);
        if (mspt != null) {
            activate(player.getUniqueId(), mspt);
            cooldowns.put(player.getUniqueId(), System.currentTimeMillis() + JOIN_COOLDOWN_MILLIS);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!command.getName().equalsIgnoreCase("yeetme")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            int kickmspt = plugin.getConfig().getInt("kickmspt");
            List<String> options = new ArrayList<>();
            if (kickmspt > 0) {
                options.add(String.valueOf(kickmspt));
            }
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

    public void removeyeeter(UUID player) {
        cooldowns.remove(player);
        if (yeetablePlayers.contains(player)) {
            yeetablePlayers.remove(player);
            customMsptThresholds.remove(player);
        }
    }

    public void checkyeetability() {
        double mspt = plugin.getMspt();
        Set<UUID> yeetablePlayersCopy = new HashSet<>(yeetablePlayers);
        long now = System.currentTimeMillis();
        for (UUID playerId : yeetablePlayersCopy) {
            if (cooldowns.getOrDefault(playerId, 0L) > now) {
                continue;
            }
            int kickmspt = customMsptThresholds.getOrDefault(playerId, plugin.getConfig().getInt("kickmspt"));
            // 0 or less in the config turns the default off
            if (kickmspt > 0 && mspt > kickmspt) {
                yeetPlayer(playerId);
            }
        }
    }

    private void yeetPlayer(UUID playerId) {
        Player yeetablePlayer = Bukkit.getPlayer(playerId);
        if (yeetablePlayer != null) {
            List<String> commands = plugin.getConfig().getStringList("kickCommands");
            for (String command : commands) {
                command = command.replace("<player>", yeetablePlayer.getName());
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            }
            customMsptThresholds.remove(playerId);
        }
        yeetablePlayers.remove(playerId);
    }


    private int yeetPlayers() {
        int yeetedPlayers = 0;
        Set<UUID> yeetablePlayersCopy = new HashSet<>(yeetablePlayers);
        for (UUID playerId : yeetablePlayersCopy) {
            yeetPlayer(playerId);
            yeetedPlayers++;
        }
        return yeetedPlayers;
    }

    public HashSet<UUID> getYeetablePlayers() {
        return yeetablePlayers;
    }
}