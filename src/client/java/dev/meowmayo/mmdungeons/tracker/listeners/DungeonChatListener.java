package dev.meowmayo.mmdungeons.tracker.listeners;

import dev.meowmayo.mmcore.utils.tracker.Events;
import dev.meowmayo.mmcore.utils.tracker.listeners.ChatMatchListener;
import dev.meowmayo.mmdungeons.tracker.DungeonTracker;

public class DungeonChatListener extends ChatMatchListener {
    String check;
    Events event;

    public DungeonChatListener(String msg, Events event) {
        super(msg, event);
        this.check = msg;
        this.event = event;
    }

    @Override
    public void onChatMessage(String msg) {
        if (isActive()) {
            if (msg.equals(check)) {
                DungeonTracker.signal(event);
            }
        }
    }
}
