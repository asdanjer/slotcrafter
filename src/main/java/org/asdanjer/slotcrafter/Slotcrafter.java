package org.asdanjer.slotcrafter;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.bukkit.entity.Player;


public final class Slotcrafter extends JavaPlugin implements Listener {

    LinkedList<MsptValue> msptValues = new LinkedList<>();
    boolean mode = getConfig().getBoolean("autoMode");
    int manualCap = 1;
    private int originalMaxPlayers;
    Logger logger = Bukkit.getLogger();
    private YeetCommand yeetCommand;
    private BukkitTask task;
    Info info = new Info(this);
    HashMap<UUID, Long> recentLeavers = new HashMap<>();
    private boolean slotsoppen = true;
    private int realplayercap = 0;
    private final VisiblePlayers visiblePlayers = new VisiblePlayers();
    TakeMySlotCommand takeMySlotCommand;
    private MsptPuller msptPuller;
    private boolean paper = false;
    PaperMspt paperMspt;
    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        originalMaxPlayers = Bukkit.getMaxPlayers();
        manualCap = getConfig().getInt("minSlots");
        paper = hasPaperApi();
        Bukkit.getServer().getPluginManager().registerEvents(this, this);
        PersistentManager persistentManager = new PersistentManager(this);
        this.yeetCommand = new YeetCommand(this, persistentManager);
        SlotcrafterCommand slotcrafterCommand = new SlotcrafterCommand(this);
        getCommand("slotcrafter").setExecutor(slotcrafterCommand);
        getCommand("slotcrafter").setTabCompleter(slotcrafterCommand);
        getCommand("yeetme").setExecutor(yeetCommand);
        getCommand("yeetme").setTabCompleter(yeetCommand);
        getCommand("yeetthem").setExecutor(yeetCommand);
        SlotLimitCommand slotLimitCommand = new SlotLimitCommand(this);
        getCommand("setslots").setExecutor(slotLimitCommand);
        getCommand("setslots").setTabCompleter(slotLimitCommand);
        takeMySlotCommand = new TakeMySlotCommand(this, persistentManager);
        getCommand("takemyslot").setExecutor(takeMySlotCommand);
        getCommand("takemyslot").setTabCompleter(takeMySlotCommand);
        // Players are already online after a /reload
        for (Player player : Bukkit.getOnlinePlayers()) {
            loadSavedSettings(player);
        }
        realplayercap=getConfig().getInt("minSlots");
        if(paper){
            paperMspt = new PaperMspt(this);
            getServer().getPluginManager().registerEvents(paperMspt, this);
            getServer().getPluginManager().registerEvents(new ServerListListener(visiblePlayers), this);
        }else{
        msptPuller = new MsptPuller(this);
        }

        // Pick up players vanishing or reappearing within a second and open or close slots accordingly
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (visiblePlayers.refresh(null)) {
                adjustPlayerCap(null);
            }
        }, 1L, 20L);

        // Schedule repeating task to check MSPT and adjust player cap and yeet people
        manageTaskRunner();
        setPlayerCap(getConfig().getInt("minSlots"));
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new SlotcrafterPlaceholderExpansion(this,yeetCommand,takeMySlotCommand,info).register();
        }
        if(getConfig().getInt("ReminderInterval")>0||getConfig().getInt("HighMSPTWarningInterval")>0){
            ReminderActionBar reminderActionBar = new ReminderActionBar(this,yeetCommand,takeMySlotCommand,info);
            reminderActionBar.start();
        }
        logger.info("Slotcrafter has been loaded!");

    }
    @Override
    public void onDisable() {
        // The server saves the player limit, so put its own value back
        Bukkit.setMaxPlayers(originalMaxPlayers);
    }

    // Checks for the API instead of the server name, so Paper forks are recognised too
    private static boolean hasPaperApi() {
        try {
            Class.forName("com.destroystokyo.paper.event.server.ServerTickEndEvent");
            Class.forName("com.destroystokyo.paper.event.server.PaperServerListPingEvent");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    // The server sets KICK_FULL before any plugin sees the login. Plugins that only check logins which are still allowed
    // (like the LiteBans lockdown) would skip their check, and onPlayerLogin could then let the player in anyway.
    // Slots are decided in onPlayerLogin, so clear KICK_FULL first and let the other plugins do their checks.
    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerLoginStart(PlayerLoginEvent event) {
        if (event.getResult() == PlayerLoginEvent.Result.KICK_FULL) {
            event.allow();
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerLogin(PlayerLoginEvent event) {
        // Only overrule "server is full", never bans, the whitelist or other plugins
        if (event.getResult() != PlayerLoginEvent.Result.ALLOWED
                && event.getResult() != PlayerLoginEvent.Result.KICK_FULL) {
            return;
        }
        Player player = event.getPlayer();
        UUID playerUUID = player.getUniqueId();
        if(slotsoppen){
            event.allow();
            //logger.info("Slots are open");
        }else if(player.hasPermission("slotcrafter.ignorecap") || isPlayerOnList(playerUUID)) {
                event.allow();
                //logger.info("Player is on list");
        }else {
            long currentTime = System.currentTimeMillis();
            List<Map.Entry<UUID, Long>> validEntries = takeMySlotCommand.getSlotOfferedPlayers().entrySet().stream()
                    .filter(entry -> entry.getValue() <= currentTime)
                    // Vanished players don't use a slot, so kicking them wouldn't free one
                    .filter(entry -> !visiblePlayers.getHidden().contains(entry.getKey()))
                    .collect(Collectors.toList());
            if (!validEntries.isEmpty()) {
                // Create a Random object
                Random random = new Random();

                // Get a random entry from the validEntries list
                Map.Entry<UUID, Long> randomEntry = validEntries.get(random.nextInt(validEntries.size()));

                // Now you have a random entry (player) who has offered their slot and their offer time is before the current time
                UUID randomPlayerId = randomEntry.getKey();
                try {
                    Player offering = Bukkit.getPlayer(randomPlayerId);
                    takeMySlotCommand.slotTaken(offering);
                    offering.kickPlayer("Your slot has been taken.");
                }catch (Exception e){
                    logger.warning("Coudn't kick player on list");
                }
                event.allow();
            }else {
                event.disallow(PlayerLoginEvent.Result.KICK_FULL,
                        getConfig().getString("Server_Full_MSG", "Server is full. Please try again later."));
            }
            //logger.info("Server is full");
        }
    }
    private boolean isPlayerOnList(UUID playerUUID) {
        Long leaveTime = recentLeavers.get(playerUUID);
        if (leaveTime != null) {
            long currentTime = System.currentTimeMillis();
            int delayInSeconds = getConfig().getInt("rejoinDelay");
            if (currentTime - leaveTime <= delayInSeconds * 1000L) {
                recentLeavers.remove(playerUUID);
                return true;
            }
        }
        return false;
    }
    private void clearRecentLeavers() {
        long currentTime = System.currentTimeMillis();
        recentLeavers.entrySet().removeIf(entry -> currentTime - entry.getValue() > getConfig().getInt("rejoinDelay") * 1000L);
    }

    // MONITOR: vanish plugins set the "vanished" metadata earlier in this event
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        loadSavedSettings(event.getPlayer());
        adjustPlayerCap(null);
    }

    private void loadSavedSettings(Player player) {
        yeetCommand.loadPlayer(player);
        takeMySlotCommand.loadPlayer(player);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID playerUUID = event.getPlayer().getUniqueId();
        recentLeavers.put(playerUUID, System.currentTimeMillis());
        yeetCommand.removeyeeter(event.getPlayer().getUniqueId());
        adjustPlayerCap(event.getPlayer());
        takeMySlotCommand.removePLayer(playerUUID);
    }
    public void manageTaskRunner() {
        int updateInterval = getConfig().getInt("updateInterval");

        if (task != null) {
            task.cancel();
        }
        if (updateInterval <= 0) {
            logger.warning("Config value for updateInterval is not a positive integer. Using default value: 60");
            updateInterval = 60;
        }

        task = Bukkit.getScheduler().runTaskTimer(this, new Runnable() {
            @Override
            public void run() {
                adjustPlayerCap(null);
                yeetCommand.checkyeetability();
                info.setYeetablePlayers(yeetCommand.getYeetablePlayers());
                clearRecentLeavers();
            }
        }, 0L, 20L * updateInterval);
    }

    private void adjustPlayerCap(Player leaving) {
        visiblePlayers.refresh(leaving);
        int newPlayerCap;
        info.setMode(mode);
        info.setManualCap(manualCap);
        double currentMSPT = getMspt();
        int currentPlayers = visiblePlayers.getVisibleCount();
        if (mode) {
            int minSlots = getConfig().getInt("minSlots");
            int maxSlots = getConfig().getInt("maxSlots");
            double lowerThreshold = getConfig().getDouble("lowerMSPTThreshold");
            double upperThreshold = getConfig().getDouble("upperMSPTThreshold");
            if (currentMSPT < lowerThreshold) {
                newPlayerCap = Math.min(currentPlayers + 1, maxSlots);
            } else if (currentMSPT > upperThreshold) {
                newPlayerCap = Math.max(currentPlayers, minSlots);
            } else {
                newPlayerCap = Math.min(realplayercap, maxSlots);
            }
            newPlayerCap = Math.max(newPlayerCap, minSlots);

        } else {
            newPlayerCap = manualCap;

        }
        if (newPlayerCap <= 0) {
            newPlayerCap = 1;
        }
        //logger.info("New player cap: " + newPlayerCap + " Current players: " + currentPlayers);
        slotsoppen= newPlayerCap> currentPlayers;
        realplayercap = newPlayerCap;
        if (Bukkit.getMaxPlayers() != realplayercap) {
            Bukkit.setMaxPlayers(realplayercap);
        }
    }
    private void setPlayerCap(int newPlayerCap) {
        newPlayerCap = Math.max(newPlayerCap, getConfig().getInt("minSlots"));
        try {
            Bukkit.setMaxPlayers(newPlayerCap);
        } catch (Exception e) {
            logger.severe("Failed to adjust player cap: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public double getMspt() {
            // Get the MSPT value and add it to the list with the current timestamp
            double currentMspt;
            if(!paper)  currentMspt = msptPuller.getmspt();
            else  currentMspt = paperMspt.getmspt();
            if(getConfig().getInt("averageMSPTInterval")<=0){
                info.setAverageMode(false);
                info.setCurentMspt((int) currentMspt);
                return currentMspt;
            }
            info.setAverageMode(true);
        return calculateMspt(currentMspt);



    }
    private double calculateMspt(double currentMspt) {

        // Remove MSPT values that are older than the desired timeframe
        long timeframeMillis = (long)getConfig().getInt("averageMSPTInterval") * 1000;
        while (!msptValues.isEmpty() && msptValues.getFirst().timestamp < System.currentTimeMillis() - timeframeMillis) {
            msptValues.removeFirst();
        }
        msptValues.add(new MsptValue(System.currentTimeMillis(), currentMspt));

        // Calculate the average MSPT over the remaining values
        double sum = 0;
        for (MsptValue value : msptValues) {
            sum += value.mspt;
        }
        double avaragemspt= sum / msptValues.size();
        info.setAverageMspt((int) avaragemspt);
        info.setMsptcount(msptValues.size());
        return avaragemspt;

    }
    public void fullAuto(boolean mode) {
        if (mode && !this.mode) {
            dropManualCap();
        }
        this.mode = mode;
        adjustPlayerCap(null);
    }
    // Between the MSPT thresholds auto mode keeps the last limit, and that must not be an old /setslots value
    private void dropManualCap() {
        visiblePlayers.refresh(null);
        int currentPlayers = visiblePlayers.getVisibleCount();
        realplayercap = Math.max(currentPlayers, Math.min(realplayercap, currentPlayers + 1));
    }
    public void setManualCap(int manualCap) {
        this.manualCap = manualCap;
        mode = false;
        adjustPlayerCap(null);
    }
    public void updateConfigValue(String setting, String value) {
        logger.info("Updating config setting: " + setting + " to " + value);
        switch (setting) {
            case "upperMSPTThreshold":
            case "lowerMSPTThreshold":
            case "kickmspt":
            case "minSlots":
            case "maxSlots":
            case "updateInterval":
            case "averageMSPTInterval":
                int number = Integer.parseInt(value);
                checkConfigValue(setting, number);
                getConfig().set(setting, number);
                logger.info("Setting int  " + setting + " to " + value);
                break;
            case "autoMode":
                if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
                    throw new IllegalArgumentException("Invalid value. autoMode must be true or false.");
                }
                boolean newMode = Boolean.parseBoolean(value);
                if (mode && !newMode) {
                    // Keep the current limit until someone uses /setslots
                    manualCap = realplayercap;
                } else if (!mode && newMode) {
                    dropManualCap();
                }
                mode = newMode;
                getConfig().set(setting, newMode);
                break;
            default:
                throw new IllegalArgumentException("Invalid config setting.");
        }

        this.saveConfig();
        manageTaskRunner();
    }
    private void checkConfigValue(String setting, int value) {
        boolean positive = setting.equals("minSlots") || setting.equals("maxSlots") || setting.equals("updateInterval");
        if (positive && value < 1) {
            throw new IllegalArgumentException("Invalid value. " + setting + " must be at least 1.");
        }
        if (setting.equals("minSlots") && value > getConfig().getInt("maxSlots")) {
            throw new IllegalArgumentException("Invalid value. minSlots can't be higher than maxSlots (" + getConfig().getInt("maxSlots") + ").");
        }
        if (setting.equals("maxSlots") && value < getConfig().getInt("minSlots")) {
            throw new IllegalArgumentException("Invalid value. maxSlots can't be lower than minSlots (" + getConfig().getInt("minSlots") + ").");
        }
    }
    public String getInfo() {

        return info.getfulldebugstring();
    }

    public int getRealplayercap() {
        return realplayercap;
    }
}