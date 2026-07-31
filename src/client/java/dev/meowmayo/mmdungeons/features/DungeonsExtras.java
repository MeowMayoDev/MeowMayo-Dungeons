package dev.meowmayo.mmdungeons.features;

import dev.meowmayo.mmdungeons.config.DungeonConfig;
import dev.meowmayo.mmcore.config.settings.ToggleSetting;
import dev.meowmayo.mmcore.events.MMChatEvent;
import dev.meowmayo.mmcore.events.MMPacketEvents;
import dev.meowmayo.mmdungeons.tracker.DungeonTracker;
import dev.meowmayo.mmcore.utils.ChatUtils;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.zombie.Zombie;

public class DungeonsExtras {
    private static ToggleSetting announceMimic = (ToggleSetting) DungeonConfig.config.getSetting("Mimic Dead Message");
    private static ToggleSetting announcePrince = (ToggleSetting) DungeonConfig.config.getSetting("Prince Dead Message");
    private static ToggleSetting assumePrinceShard = (ToggleSetting) DungeonConfig.config.getSetting("Prince Shard");

    private static final String princeTexture = "ewogICJ0aW1lc3RhbXAiIDogMTU5MDE3Njk2NjUxNywKICAicHJvZmlsZUlkIiA6ICJhMmY4MzQ1OTVjODk0YTI3YWRkMzA0OTcxNmNhOTEwYyIsCiAgInByb2ZpbGVOYW1lIiA6ICJiUHVuY2giLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNDk5OTEyM2NmMGE0MTQ3N2Y3MDZmYzZhNTA4OTE0NjNlOGNiNTBkY2JkZDJjODFjNjUyZmNlZjZmZGJkZTIxYyIKICAgIH0KICB9Cn0=";
//    private static final String mimicTexture = "ewogICJ0aW1lc3RhbXAiIDogMTY3Mjc2NTM1NTU0MCwKICAicHJvZmlsZUlkIiA6ICJhNWVmNzE3YWI0MjA0MTQ4ODlhOTI5ZDA5OTA0MzcwMyIsCiAgInByb2ZpbGVOYW1lIiA6ICJXaW5zdHJlYWtlcnoiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTE5YzEyNTQzYmM3NzkyNjA1ZWY2OGUxZjg3NDlhZThmMmEzODFkOTA4NWQ0ZDRiNzgwYmExMjgyZDM1OTdhMCIsCiAgICAgICJtZXRhZGF0YSIgOiB7CiAgICAgICAgIm1vZGVsIiA6ICJzbGltIgogICAgICB9CiAgICB9CiAgfQp9";

    private static boolean princeDead = false;
    private static boolean mimicDead = false;

    public static void init() {
        MMPacketEvents.RECEIVE.register(packet -> {
            if (packet instanceof ClientboundEntityEventPacket event) {
                if (event.getEventId() == 3) {
                    ClientLevel world = Minecraft.getInstance().level;
                    if (world == null) return;

                    Entity livingEntity = event.getEntity(world);

                    if (!(DungeonTracker.getPhase() <= 2 && DungeonTracker.runActive)) return;
                    if (!princeDead && announcePrince.getValue() && assumePrinceShard.getValue()) {
                        if (livingEntity instanceof RemotePlayer fake) {
                            GameProfile profile = fake.getGameProfile();
                            if (profile.properties().containsKey("textures")) {
                                Property textureProp = profile.properties().get("textures").iterator().next();
                                String base64 = textureProp.value();
                                if (base64.equals(princeTexture)) {
                                    ChatUtils.partyChat("Prince Dead!");
                                    princeDead = true;
                                }
                            }
                        }
                    }

                    if (!mimicDead && announceMimic.getValue()) {
                        if (livingEntity instanceof Zombie zmb) {
                            if (zmb.isBaby()) {
                                ChatUtils.partyChat("Mimic killed");
                                mimicDead = true;
                            }
                        }
                    }
                }
            }
        });

        MMChatEvent.SYSTEM.register(chat -> {
            String msg = ChatFormatting.stripFormatting(chat.content().getString());

            if (!princeDead && announcePrince.getValue() && msg.equals("A Prince falls. +1 Bonus Score")) {
                princeDead = true;
                ChatUtils.partyChat("Prince Dead!");
            }
        });

        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((a,b) -> {
            princeDead = false;
            mimicDead = false;
        });
    }
}
