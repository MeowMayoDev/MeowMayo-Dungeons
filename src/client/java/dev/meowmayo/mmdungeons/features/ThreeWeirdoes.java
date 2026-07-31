package dev.meowmayo.mmdungeons.features;

import dev.meowmayo.mmcore.config.settings.ToggleSetting;
import dev.meowmayo.mmcore.events.MMChatEvent;
import dev.meowmayo.mmcore.utils.ChatUtils;
import dev.meowmayo.mmdungeons.config.DungeonConfig;
import net.minecraft.ChatFormatting;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ThreeWeirdoes {
    private static ToggleSetting weirdoesSolver = (ToggleSetting) DungeonConfig.config.getSetting("Three Weirdoes Solver");

    private static Pattern[] corrects = new Pattern[]{
            Pattern.compile("^\\[NPC] (.+): The reward is not in my chest!$"),
            Pattern.compile("^\\[NPC] (.+): The reward isn't in any of our chests.$"),
            Pattern.compile("^\\[NPC] (.+): My chest doesn't have the reward. We are all telling the truth.$"),
            Pattern.compile("^\\[NPC] (.+): My chest has the reward and I'm telling the truth!$"),
            Pattern.compile("^\\[NPC] (.+): At least one of them is lying, and the reward is not in (.+)'s chest!$"),
            Pattern.compile("^\\[NPC] (.+): Both of them are telling the truth. Also, (.+) has the reward in their chest!")
    };

    public static void init() {
        MMChatEvent.SYSTEM.register(packet -> {
            if (packet.overlay()) return;
            if (!weirdoesSolver.getValue()) return;
            for (Pattern p : corrects) {
                Matcher matcher = p.matcher(ChatFormatting.stripFormatting(packet.content().getString()));
                if (matcher.matches()) {
                    ChatUtils.system(matcher.group(1) + " has the blessing!");
                    return;
                }
            }
        });
    }
}
