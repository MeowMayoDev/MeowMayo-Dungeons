package dev.meowmayo.mmdungeons.features;

import dev.meowmayo.mmdungeons.config.DungeonConfig;
import dev.meowmayo.mmcore.config.settings.ToggleSetting;
import dev.meowmayo.mmcore.events.MMChatEvent;
import dev.meowmayo.mmcore.events.MMServerTickEvent;
import dev.meowmayo.mmcore.rendering.MayoWorldRenderer;
import dev.meowmayo.mmdungeons.tracker.DungeonTracker;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.HashMap;

public class F5BossFeatures {
    private static ToggleSetting highlightLivid = (ToggleSetting) DungeonConfig.config.getSetting("Livid Solver");

    private static boolean active = false;

    private static int renderId = -1;
    private static RemotePlayer livid = null;

    private static HashMap<net.minecraft.world.level.block.Block, String> names = new HashMap<>();

    static {
        names.put(Blocks.WOOL.white(), "ewogICJ0aW1lc3RhbXAiIDogMTU5ODk3NzMyNzkxMiwKICAicHJvZmlsZUlkIiA6ICIzZmM3ZmRmOTM5NjM0YzQxOTExOTliYTNmN2NjM2ZlZCIsCiAgInByb2ZpbGVOYW1lIiA6ICJZZWxlaGEiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZmEwNGM4Yzg4N2UzOThkMzMyMGQzOTUwNTdjODdiMWUwMmI3OTViMTBiYmIzOGY3ZTJhOGNmYmZjMDc4YTE2OCIKICAgIH0KICB9Cn0=");
        names.put(Blocks.WOOL.magenta(), "ewogICJ0aW1lc3RhbXAiIDogMTU5ODk3NzM0ODg4MSwKICAicHJvZmlsZUlkIiA6ICIxNzhmMTJkYWMzNTQ0ZjRhYjExNzkyZDc1MDkzY2JmYyIsCiAgInByb2ZpbGVOYW1lIiA6ICJzaWxlbnRkZXRydWN0aW9uIiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzdmMWFiZmQwNzE3NTExMTVmYTEwMDBjOWQ3NmQxMDk3M2ZmMzI3NzMxNDZjZDE0MDY4NjRiYWFmMzc4MTZlOWEiCiAgICB9CiAgfQp9");
        names.put(Blocks.WOOL.yellow(), "ewogICJ0aW1lc3RhbXAiIDogMTU5ODk3NzMwMjU4MSwKICAicHJvZmlsZUlkIiA6ICJiYWE1Yjg0YzA2NGM0NTBlYjU2NTU4ZDQxOWVmYTkzMSIsCiAgInByb2ZpbGVOYW1lIiA6ICJDYW1lbGxpYWFkYW1zIiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzMxY2M2NDA4ZTVhMjY4ZTZjZWIyZjhiOWFmYjZlZWZkNGE5NGI3ZWI0Nzg4MzgyNmJkNmMzNTRmYzNkY2E5NzMiCiAgICB9CiAgfQp9");
        names.put(Blocks.WOOL.lime(), "ewogICJ0aW1lc3RhbXAiIDogMTU5ODk3NzM5MTM5NCwKICAicHJvZmlsZUlkIiA6ICI2ZmQyNGJlNDk4ZjA0MDJlOTZhYWQ2MWUzY2VmYjZmMCIsCiAgInByb2ZpbGVOYW1lIiA6ICJBbmdlbGFsbHhfIiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzRjM2MwMjQ4OGU2M2I1ZTY3NTg0YWE5Nzc2ZDVlYTU2YmFhNjk2NWE3MzNhNjhmNzAwY2E4YjA4ODkxMWEyYjciCiAgICB9CiAgfQp9");
        names.put(Blocks.WOOL.gray(), "ewogICJ0aW1lc3RhbXAiIDogMTU5ODk3NzQzNjUwMSwKICAicHJvZmlsZUlkIiA6ICI3ZGEyYWIzYTkzY2E0OGVlODMwNDhhZmMzYjgwZTY4ZSIsCiAgInByb2ZpbGVOYW1lIiA6ICJHb2xkYXBmZWwiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNDQ4ZTQzZjg0MmYzMTY2NTFlNTFhNTc5N2NhYTMyYmZhOWRlODFhOGMyMzg0YmQ2YzBkMWM0N2M0NDgwM2M5MSIKICAgIH0KICB9Cn0=");
        names.put(Blocks.WOOL.purple(), "ewogICJ0aW1lc3RhbXAiIDogMTU5ODk3NzQxNTQyNSwKICAicHJvZmlsZUlkIiA6ICJmYThiNGRmYWMxZTg0Mzg5YmFkZTIzYTE0Zjk1ZTRkNyIsCiAgInByb2ZpbGVOYW1lIiA6ICJkZXZ2YXJhcmdzIiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzJmMDVmYjRiZGI1NzgwNzc4ZmU0NDYxMjgzZWRkZmFiNzI3M2I5NmQ0Njc1NDdlOGJjYTdlYzEwMTM1N2U2NmYiCiAgICB9CiAgfQp9");
        names.put(Blocks.WOOL.blue(), "ewogICJ0aW1lc3RhbXAiIDogMTU5ODk3NzM2ODIxMiwKICAicHJvZmlsZUlkIiA6ICJmNWQwYjFhZTQxNmU0YTE5ODEyMTRmZGQzMWU3MzA1YiIsCiAgInByb2ZpbGVOYW1lIiA6ICJDYXRjaFRoZVdhdmUxMCIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS82MTA4ODU0Mzk0YzgwZmVkNDE4OTU4Mjg3ZGU1ODEyMDlmZDY5ZmZmM2U2M2NiM2M4ODFjMzRiZmE4MThjOWUiCiAgICB9CiAgfQp9");
        names.put(Blocks.WOOL.green(), "ewogICJ0aW1lc3RhbXAiIDogMTU5ODk3NzIzNjA1MiwKICAicHJvZmlsZUlkIiA6ICIyNmM1MmQzZjgxMzQ0ZjUzYmNhYzA0Mjc4ODBiZDVjNCIsCiAgInByb2ZpbGVOYW1lIiA6ICJBbWJpZ3VvdXNCaXZhbHZlIiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzliZmY0ZDY1OWQ5ODVlNTFmNDIxOTU1YWM4NzcwNGE5YjYxMjJjYjZhMTY5ZDliMDQ4Y2RkNmFiMWUxYjBiNTciCiAgICB9CiAgfQp9");
        names.put(Blocks.WOOL.red(), "ewogICJ0aW1lc3RhbXAiIDogMTU5ODk3NzI4MzQ1NiwKICAicHJvZmlsZUlkIiA6ICI5MWYwNGZlOTBmMzY0M2I1OGYyMGUzMzc1Zjg2ZDM5ZSIsCiAgInByb2ZpbGVOYW1lIiA6ICJTdG9ybVN0b3JteSIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS9hMTE2ZGJhYmQ3Njk1N2E1MDBkYjhmMzQ2NDcwZDc5NjQ3M2YyNDU1N2Y3ZjlkM2Y0ZTJhYzNmN2M4NDM5ZWEzIgogICAgfQogIH0KfQ==");
    }

    private static BlockPos blockPos = new BlockPos(5, 108, 59);
    private static Block blockState = null;
    // 4 - yellow - &e
    // 11 - blue - &9
    // 13 - green - &2
    // 5 - lime - &a
    // 14 - red - &c
    // 10 - purple - &5
    // 2 - magenta - &d
    // 8 - gray - &7
    // 0 - white - &f

    public static void init() {
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((a,b) -> {
            active = false;
            livid = null;
            blockState = null;

            if (renderId != -1) {
                MayoWorldRenderer.removeBox(renderId);
                renderId = -1;
            }
        });

        MMServerTickEvent.TICK.register(tick -> {
            if (active) {
                ClientLevel world = Minecraft.getInstance().level;
                if (world == null) return;

                Block block = world.getBlockState(blockPos).getBlock();

                if (block != blockState) {
                    blockState = block;

                    livid = null;

                    if (renderId != -1) {
                        MayoWorldRenderer.removeBox(renderId);
                        renderId = -1;
                    }
                }

                if (livid == null) {
                    for (Entity e : world.entitiesForRendering()) {
                        if (e instanceof RemotePlayer fake) {
                            GameProfile profile = fake.getGameProfile();
                            if (profile.properties().containsKey("textures")) {
                                Property textureProp = profile.properties().get("textures").iterator().next();
                                String base64 = textureProp.value();
                                if (base64.equals(names.get(blockState))) {
                                    livid = fake;

                                    if (renderId == -1 && highlightLivid.getValue()) {
                                        renderId = MayoWorldRenderer.addBox(livid.getX(), livid.getY()+1.0, livid.getZ(), 1.0f, 0xFF00FFFF, true, true);
                                    } else {
                                        if (renderId != -1) MayoWorldRenderer.moveBox(renderId, livid.getX(), livid.getY()+1.0, livid.getZ());
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (renderId != -1) MayoWorldRenderer.moveBox(renderId, livid.getX(), livid.getY()+1.0, livid.getZ());
                }
            }
        });

        MMChatEvent.SYSTEM.register(chat -> {
            String msg = ChatFormatting.stripFormatting(chat.content().getString());

            if (!(DungeonTracker.getTier().equals("M5") || DungeonTracker.getTier().equals("F5"))) return;

            if (DungeonTracker.getPhase() == 3) {
                if (msg.equalsIgnoreCase("[BOSS] Livid: I respect you for making it to here, but I'll be your undoing.")) {
                    active = true;
                }
            }
        });
    }

    // change to this eventually
//    @SubscribeEvent
//    public void onBlockChange(S23BlockChangeEvent event) {
//        if (!(DungeonTracker.getTier().equals("M5") || DungeonTracker.getTier().equals("F5"))) return;
//
//        if (DungeonTracker.getPhase() == 2) {
//            if (event.getPacket().getBlockPosition().equals(blockPos)) {
//                int nbs = event.getPacket().getBlockState().getBlock().getMetaFromState(event.getPacket().getBlockState());
//                ChatUtils.system("Searching for livid " + nbs);
//
//                if (nbs != blockState) {
//                    blockState = nbs;
//                }
//            }
//        }
//    }
}
