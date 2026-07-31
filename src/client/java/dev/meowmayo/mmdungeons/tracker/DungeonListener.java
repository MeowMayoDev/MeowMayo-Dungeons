package dev.meowmayo.mmdungeons.tracker;

import dev.meowmayo.mmcore.events.MMChatEvent;
import dev.meowmayo.mmdungeons.tracker.listeners.*;
import dev.meowmayo.mmcore.utils.tracker.PhaseListener;
import dev.meowmayo.mmdungeons.tracker.listeners.DungeonChatListener;
import dev.meowmayo.mmdungeons.tracker.listeners.DungeonRegexListener;
import net.minecraft.ChatFormatting;

import java.util.HashSet;
import java.util.Set;

public class DungeonListener {
    private static Set<PhaseListener> activeListeners = new HashSet<>();

    private static DungeonRegexListener runEnd;

    public static void setActiveListeners(Set<PhaseListener> listeners) {
        activeListeners = listeners;
    }

    public static void setRunEnd(DungeonRegexListener listener) {
        runEnd = listener;
    }

    public static void init() {
        MMChatEvent.SYSTEM.register(event -> {
            String msg = ChatFormatting.stripFormatting(event.content().getString());

            runEnd.onChatMessage(msg);

            for (PhaseListener listener : activeListeners) {
                switch (listener) {
                    case DungeonChatListener dcl -> dcl.onChatMessage(msg);
                    case DungeonRegexListener drl -> drl.onChatMessage(msg);
                    default -> {}
                }
            }
        });
    }
}
