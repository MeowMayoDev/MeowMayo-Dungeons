package dev.meowmayo.mmdungeons.tracker;

import dev.meowmayo.mmcore.events.MMServerTickEvent;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import java.util.List;

public class DungeonTimer {
    public static boolean enabled = false;
    public static long serverMs = 0;
    public static long clientMs = 0;

    public static void enable() {
        enabled = true;
    }
    public static void disable() {
        enabled = false;
    }

    public static void flush() {
        disable();
        clientMs = 0;
        serverMs = 0;
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (enabled) {
                clientMs += 50;
            }
        });

        MMServerTickEvent.TICK.register(client -> {
            if (enabled) {
                serverMs += 50;
            }
        });
    }

    public static void split(List<Long> rt, List<Long> lt, int index) {
        lt.set(index, Math.max(0, clientMs - serverMs));
        rt.set(index, Math.max(0, System.currentTimeMillis()));
        clientMs = 0;
        serverMs = 0;
    }

    public static long getCurrentSplit() {
        return clientMs;
    }

    public static long getCurrentLaglessSplit() {
        return serverMs;
    }
}
