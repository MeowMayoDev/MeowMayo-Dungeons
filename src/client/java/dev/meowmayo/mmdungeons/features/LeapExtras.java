package dev.meowmayo.mmdungeons.features;

import dev.meowmayo.mmdungeons.config.DungeonConfig;
import dev.meowmayo.mmcore.config.settings.ToggleSetting;
import dev.meowmayo.mmcore.events.MMChatEvent;
import dev.meowmayo.mmdungeons.mixin.client.AbstractContainerScreenAccessor;
import dev.meowmayo.mmcore.utils.ChatUtils;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LeapExtras {
    private static ToggleSetting announceLeap = (ToggleSetting) DungeonConfig.config.getSetting("Announce Spirit Leap");

    private static String highlightedPlayer = "";

    public static void setHighlightedPlayer(String name) {
        highlightedPlayer = name.toLowerCase();
    }

    public static void clearHighlightedPlayer() {
        highlightedPlayer = "";
    }

    private static Pattern spiritLeap = Pattern.compile("You have teleported to (.+)!");

    public static void init() {
        MMChatEvent.SYSTEM.register(chat -> {
            String message = ChatFormatting.stripFormatting(chat.content().getString());

            Matcher matcher = spiritLeap.matcher(message);
            if (matcher.matches()) {
                if (announceLeap.getValue()) {
                    ChatUtils.partyChat("Leaped to " + matcher.group(1));
                }

                clearHighlightedPlayer();
            }
        });

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof AbstractContainerScreen<?> gui) {
                ScreenEvents.afterExtract(gui).register((screenInstance, drawContext, mouseX, mouseY, tickDelta) -> {
                    if (highlightedPlayer.isEmpty()) return;

                    String title = screenInstance.getTitle().getString();
                    if (title.equalsIgnoreCase("Spirit Leap")) {
                        AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) gui;
                        int left = accessor.getLeftPos();
                        int top = accessor.getTopPos();

                        for (var slot : gui.getMenu().slots) {
                            if (slot.index >= gui.getMenu().slots.size() - 36) continue;

                            var stack = slot.getItem();
                            if (!stack.isEmpty() && stack.getDisplayName().getString().toLowerCase().contains(highlightedPlayer.toLowerCase())) {
                                drawContext.fill(left + slot.x, top + slot.y, left + slot.x + 16, top + slot.y + 16, 0x80FF0000);
                            }
                        }
                    }
                });
            }
        });
    }
}
