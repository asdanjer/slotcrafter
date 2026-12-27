# SlotCrafter Plugin Documentation

Welcome to the SlotCrafter plugin documentation! This guide provides detailed information on the commands, permissions, and configuration options available in SlotCrafter.


- **API Version Required:** `1.20`
- **Recommended Server:** Paper or a fork of it. Spigot only shows whether the server keeps up (counted as 49 MSPT) or is overloaded (above 50), so keep `lowerMSPTThreshold` at 50 or higher there. Hiding vanished players from the server list also needs Paper.

## Commands

SlotCrafter introduces several commands to manage slot limits, update configurations, and manage automatic player kicking based on server performance.

### `/setslots <new limit/auto>`

- **Description:** Sets the slot limit for the server. You can specify a number or set it to 'auto' for automatic adjustments.
- **Permission:** `slotcrafter.setslotlimit`
- **Tab-Completion:** Yes

### `/slotcrafter update <config setting> <value>`

- **Description:** Updates a specific SlotCrafter configuration setting to a new value.
- **Permission:** `slotcrafter.admin`
- **Tab-Completion:** Yes

### `/slotcrafter info `

- **Description:** Gives you some info from the Plugin.
- **Permission:** `slotcrafter.admin`
- **Tab-Completion:** Yes

### `/yeetme [mspt] [save]`

- **Description:** Toggles the automatic kick feature for the user if the server's Mean Tick Time (MSPT) gets too high. With `/yeetme <mspt>` you can set a custom value, otherwise `kickmspt` from the config is used. Add `save` to keep the setting after leaving or a server restart. `/yeetme save` turns saving on or off. A saved setting only kicks you once you have been online for 60 seconds. `/yeetme help` explains the command ingame.
- **Permission:** `slotcrafter.yeetme`
- **Tab-Completion:** Yes

### `/yeetthem`

- **Description:** Kicks all players who have enabled the automatic kick feature.
- **Permission:** `slotcrafter.yeetthem`

### `/takemyslot [time in hours] [save]`

- **Description:** Allows outhers to take your slots if the Server is full after the time specified (default in config). Add `save` to keep the offer after leaving or a server restart. The time keeps running while you are offline, and an offer whose time passed while you were away is removed when you rejoin. `/takemyslot save` turns saving on or off. `/takemyslot help` explains the command ingame.
- **Permission:** `slotcrafter.takemyslot`
- **Tab-Completion:** Yes

## Configuration (`config.yml`)

The `config.yml` file contains settings that control the behavior of the SlotCrafter plugin. Below are the available configuration options along with their descriptions:
MSPT = milliseconds per tick
- `minSlots`: The minimum number of slots the plugin will set. The plugin will not decrease the server slots below this number. (Default: `10`)
- `maxSlots`: The maximum number of slots the plugin will set. The plugin will not increase the server slots above this number. (Default: `100`)
- `lowerMSPTThreshold`: MSPT threshold below which the plugin will increase the server slots up to `maxSlots`. Above this Threshold the Playercap will stay the same till it hits `upperMSPTThreshold` (Default: `50.0`)
- `upperMSPTThreshold`: The MSPT threshold above which the plugin will start to reduce the playercap to the players online preventing joining down to `minSlots` (this does not invole kicking just preventing new joins)(Default: `60.0`)
- `updateInterval`: The time interval in seconds between each automatic update/check by the plugin. (Default: `60`)
- `averageMSPTInterval`: The time frame in seconds over which the rolling average MSPT is calculated. Set to `0` to use 1-minute average only. Note that the number of measurements may vary. (Default: `600`)
- `autoMode`: Determines whether the plugin starts in automatic mode, adjusting slots based on MSPT. When it is `false`, the limit starts at `minSlots`. Changing it ingame applies right away. (Default: `true`)
- `kickmspt`: The MSPT value at which players who have opted in without their own value will be kicked. Set to `0` or a negative number to turn this default off; players can still set their own value. (Default: `70`)
- `rejoinDelay`: The time people can still rejoin, ignoring player cap after disconnecting/losing connection. (Default: `120`)
- `defaultTakeMySlotTime`: Delay bevor people can take your slot in hours. (Default: `1`)
###Configuration that can't be changed ingame
- `kickCommands`: Commands to execute when a player is kicked. 

- `ReminderInterval`: Interval in seconds for reminders when `/yeetme` or `/takemyslot` commands are active. Set to `0` to disable reminders. (Default: `0`)

- `HighMSPTWarningInterval`: Interval in seconds to warn players when the Mean Server Tick Time (MSPT) is high. Set to `0` to disable warnings. (Default: `0`)

- `YeetmeMessage`: Message displayed for the `/yeetme` command reminder. (Default: `"Lag-Autokick active. /yeetme to toggle off"`)

- `TakemyslotMessage`: Message displayed for the `/takemyslot` command reminder. (Default: `"Slot-Surrender active. /takemyslot to toggle off"`)

- `HighMSPTWarningMessage`: Message to display when the MSPT is high, advising players to avoid laggy areas if possible. (Default: `"High MSPT. Avoid laggy areas if possible"`)

- `HighMSPTThreshold`: MSPT threshold to trigger the high MSPT warning. This setting overlaps with `kickmspt` for warning purposes. (Default: `70`)

- `Server_Full_MSG`: Message for players who can't join because the server is full. (Default: `"Server is full. Please try again later."`)

- `persistent`: Lets players keep `/yeetme` and `/takemyslot` with `save`. When `false`, settings that are already saved are ignored but not deleted. (Default: `true`)

## Placeholders (PlaceholderAPI)

- `%slotcrafter_yeetable%`: `true` if the player has `/yeetme` active, otherwise `false`.
- `%slotcrafter_slotdonor%`: Hours until the player's offered slot can be taken, `0` once it can, or `65000` if they don't offer it.
- `%slotcrafter_calculated_rolling_avg_mspt%`: The MSPT value the plugin currently uses.

## Other permissions

### `slotcrafter.ignorecap`

- **Description:** Allows people to ignore the slot cap.
