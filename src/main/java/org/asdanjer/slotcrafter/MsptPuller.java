package org.asdanjer.slotcrafter;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.LinkedList;
import java.util.List;




// Without the Paper API only the time between ticks is known. It is about 50 ms as long as the server
// keeps up and only grows once it is overloaded.
public class MsptPuller {
    private static final double KEEPING_UP_LIMIT = 51.0;
    private static final double KEEPING_UP_MSPT = 49.0;
    private final List<Long> timeList = new LinkedList<>();
    private static final int MAX_ENTRIES = 20;
    public MsptPuller(Plugin plugin) {
        Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            @Override
            public void run() {
                timeList.add(System.nanoTime());
                if (timeList.size() > MAX_ENTRIES) {
                    timeList.remove(0);
                }
            }
        }, 0L, 1L); // 0L initial delay, 1L period (1 tick)
    }
    double getmspt(){
        if (timeList.size() < 2) {
            return 0;
        }
        long lastTime = timeList.get(timeList.size() - 1);
        long firstTime = timeList.get(0);
        double interval = (lastTime - firstTime) / 1_000_000.0 / (timeList.size() - 1);
        // Small timing differences around 50 ms are no lag
        return interval <= KEEPING_UP_LIMIT ? KEEPING_UP_MSPT : interval;
    }
}
