package org.asdanjer.slotcrafter;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class SlotcrafterPlaceholderExpansion extends PlaceholderExpansion {

    private  JavaPlugin plugin;
    private YeetCommand yeetCommand;
    private TakeMySlotCommand takeMySlotCommand;
    private Info info;

    public SlotcrafterPlaceholderExpansion(JavaPlugin plugin, YeetCommand yeetCommand, TakeMySlotCommand takeMySlotCommand, Info info) {

        this.plugin = plugin;
        this.yeetCommand = yeetCommand;
        this.takeMySlotCommand = takeMySlotCommand;
        this.info = info;
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public boolean canRegister() {
        return true;
    }

    @Override
    public String getAuthor() {
        return plugin.getDescription().getAuthors().toString();
    }

    @Override
    public String getIdentifier() {
        return plugin.getDescription().getName();
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public String onPlaceholderRequest(Player player, String identifier) {

        // %slotcrafter_yeetable%
        if (identifier.equals("yeetable") && player != null) {

            return Boolean.toString(yeetCommand.getYeetablePlayers().contains(player.getUniqueId()));
        }

        // %slotcrafter_slotdonor%
        if (identifier.equals("slotdonor") && player != null) {
            Long startTime = takeMySlotCommand.getSlotOfferedPlayers().get(player.getUniqueId());
            if (startTime == null) {
                return "65000";
            }
            // Hours until the slot can be taken, 0 once it can
            long remaining = startTime - System.currentTimeMillis();
            return remaining <= 0 ? "0" : String.valueOf(remaining / 3600000 + 1);
        }
        // %slotcrafter_calculated_rolling_avg_mspt%
        // The misspelled name was the only one before 0.13 and is kept for existing setups
        if(identifier.equals("calculated_rolling_avg_mspt") || identifier.equals("calulcated_rolling_avg_mspt")){
            return String.valueOf(info.getCurrentlyUsedMSPT());
        }

        return null;
    }
}