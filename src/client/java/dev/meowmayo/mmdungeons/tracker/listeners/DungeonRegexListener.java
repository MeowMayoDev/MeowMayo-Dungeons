package dev.meowmayo.mmdungeons.tracker.listeners;

import dev.meowmayo.mmdungeons.tracker.DungeonTracker;
import dev.meowmayo.mmcore.utils.tracker.Events;
import dev.meowmayo.mmcore.utils.tracker.listeners.ChatMatchListener;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DungeonRegexListener extends ChatMatchListener {
    Events event;
    Pattern pattern;

    public DungeonRegexListener(String regex, Events event)  {
        super(regex, event);
        this.event = event;
        this.pattern = Pattern.compile(regex);
    }

    @Override
    public void onChatMessage(String msg) {
        if (isActive()) {
            Matcher matcher = pattern.matcher(msg);
            if (matcher.matches()) {
                DungeonTracker.signal(event, matcher);
            }
        }
    }
}
