package dev.meowmayo.mmdungeons.features;

import dev.meowmayo.mmdungeons.tracker.DungeonListener;
import dev.meowmayo.mmdungeons.tracker.DungeonTiers;
import dev.meowmayo.mmdungeons.tracker.DungeonTimer;
import dev.meowmayo.mmdungeons.tracker.DungeonTracker;

public class DungeonTrack {
    public static void init() {
        DungeonTiers.init();
        DungeonListener.setRunEnd(DungeonTiers.runOver);
        DungeonTiers.runOver.enable();
        DungeonTracker.setCurrentTier(DungeonTiers.M7); // deefalt

        DungeonListener.init();
        DungeonTimer.init();
        DungeonTracker.init();
    }
}
