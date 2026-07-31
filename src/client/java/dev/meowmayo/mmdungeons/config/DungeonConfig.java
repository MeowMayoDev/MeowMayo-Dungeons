package dev.meowmayo.mmdungeons.config;


import dev.meowmayo.mmcore.config.ConfigSettings;
import dev.meowmayo.mmcore.config.HudManager;
import dev.meowmayo.mmcore.config.MeowModule;
import dev.meowmayo.mmcore.config.ModConfig;
import dev.meowmayo.mmcore.config.settings.HudElementSetting;
import dev.meowmayo.mmcore.config.settings.IntSliderSetting;
import dev.meowmayo.mmcore.config.settings.TextSetting;
import dev.meowmayo.mmcore.config.settings.ToggleSetting;

public class DungeonConfig {
    public static MeowModule mainModule = new MeowModule("Dungeons");
    public static ConfigSettings config;
    public static HudManager hud;

    public static void init() {
        mainModule.getConfig().register(new ToggleSetting("Announce Spirit Leap", "Announces when you spirit leap to someone", "Spirit Leap", false));
        mainModule.getConfig().register(new ToggleSetting("Mimic Dead Message", "Sends a message when a mimic dies (idk if this works properly yet)", "General", false));
        mainModule.getConfig().register(new ToggleSetting("Prince Dead Message", "Sends a message when a prince crypt dies", "General", false));
        mainModule.getConfig().register(new ToggleSetting("Blood Mob Timer", "Displays a timer for blood mob spawn times", "Blood Room", false));
        mainModule.getConfig().register(new ToggleSetting("Blood Mob Spawn Overview", "Says how much each mob takes to spawn", "Blood Room", false));
        mainModule.getConfig().register(new ToggleSetting("Blood Mob Kill Tracker", "Tracks how long each blood mob takes to kill", "Blood Room", false));
        mainModule.getConfig().register(new ToggleSetting("Dungeon Auto Requeue", "Automatically Requeue into a new run", "General", false));
        mainModule.getConfig().register(new IntSliderSetting("Dungeon Requeue Delay", "Time waited to Requeue into a new run", "General", 0, 0, 10));
        mainModule.getConfig().register(new ToggleSetting("Highlight Door Opener", "Highlights the door opener in spirit leap", "Spirit Leap", false));
        mainModule.getConfig().register(new ToggleSetting("Average Dungeon Run Time Tracker", "Tracks average dungeon run time per session | /dungeontime to view | Refreshes on game restart - /resetdungeontime to force reset", "Run Tracker", false));
        mainModule.getConfig().register(new ToggleSetting("Dungeon Run Lag Timing", "Sends message in party chat about how much lag occurred in run", "Run Tracker", false));
        mainModule.getConfig().register(new ToggleSetting("Reset Dungeon Tracker on Party Change", "Resets session tracker when party changes", "Run Tracker", false));
        mainModule.getConfig().register(new ToggleSetting("Prince Shard", "Assumes all players have prince shard", "General", false));
        mainModule.getConfig().register(new ToggleSetting("Dungeon B.T.T. Message", "Sends message in party chat containing split details and best theoretical time", "Run Tracker", false));
        mainModule.getConfig().register(new ToggleSetting("Blood Camp Overview Message", "Sends Blood Camp overview in party chat", "Blood Room", false));
        mainModule.getConfig().register(new ToggleSetting("Dungeon Splits", "Displays Dungeon Run Splits", "Run Tracker", false));

        mainModule.getConfig().register(new ToggleSetting("Livid Solver", "Draws a box around the correct livid", "Livid", false));

        mainModule.getConfig().register(new ToggleSetting("Phase 3 Death Warning", "Warns you when a death tick is about to happen in Terminal Phase", "Terminals", false));
        mainModule.getConfig().register(new ToggleSetting("Dragon Spawn Title", "Displays a title for what dragon to go to.", "Dragons", false));
        mainModule.getConfig().register(new ToggleSetting("Split Dragon", "Splits Dragons for first spawn. Currently assumes split on all power BMH + AT", "Dragons", false));
        mainModule.getConfig().register(new ToggleSetting("Dragon Spawn Timer", "Displays a timer for dragon spawn", "Dragons", false));
        mainModule.getConfig().register(new ToggleSetting("Terminals Breakdown", "Various Terminal Info", "Terminals", false));
        mainModule.getConfig().register(new ToggleSetting("Pre4 Reminder", "Alerts you when Pre4 is not done", "Terminals", false));
        mainModule.getConfig().register(new ToggleSetting("PY Pad Notifier", "Notifies when to pad on PY", "Storm", false));
        mainModule.getConfig().register(new ToggleSetting("Highlight Relic Leap", "Highlights who to leap to in p5", "Dragons", false));
        mainModule.getConfig().register(new ToggleSetting("Recore Notifier", "Alerts you when you can safely recore", "Terminals", false));
        mainModule.getConfig().register(new ToggleSetting("Starts With Solver", "Displays the best order to click for the starts with letter terminal", "Terminals", false));
        mainModule.getConfig().register(new ToggleSetting("All Colors Solver", "Displays the best order to click for the all colors terminal", "Terminals", false));
        mainModule.getConfig().register(new ToggleSetting("Announce Melody", "Announces when you get melody", "Terminals", false));
        mainModule.getConfig().register(new TextSetting("Announce Melody Message", "Message sent when you get melody", "Terminals", "Melody Opened!"));
        mainModule.getConfig().register(new ToggleSetting("Draw Line on Solvers", "Draws Lines connecting solver route", "Terminals", false));
        mainModule.getConfig().register(new ToggleSetting("Click In Order Solver", "Displays the item to click for the click in order terminal", "Terminals", false));
        mainModule.getConfig().register(new ToggleSetting("Rubiks Cube Solver", "Displays how many times to click for rubiks cube terminal", "Terminals", false));
        mainModule.getConfig().register(new ToggleSetting("Terminal Death Tick Timer", "Displays a tick timer for the death tick in p3", "Terminals", false));


        mainModule.getHud().register(new HudElementSetting("Dungeon Time Splits", "Dungeon Splits\nBlood Rush: 0.0s\nCamp: 0.0s"));
        mainModule.getHud().register(new HudElementSetting("Damage Tick Warning", "DAMAGE TICK INCOMING!"));
        mainModule.getHud().register(new HudElementSetting("Terminal Death Tick Timer", "60t"));
        mainModule.getHud().register(new HudElementSetting("Dragon Spawn Alert", "Red Dragon Spawning"));
        mainModule.getHud().register(new HudElementSetting("Recore Notifier", "RECORE NOW!"));
        mainModule.getHud().register(new HudElementSetting("PY Pad Notifier", "PAD NOW!"));

        mainModule.getConfig().register(new ToggleSetting("Three Weirdoes Solver", "Tells you which Weirdo is the right one", "Puzzles", false));

        ModConfig.register(mainModule);

        mainModule.init();

        config = mainModule.getConfig();
        hud = mainModule.getHud();
    }
}
