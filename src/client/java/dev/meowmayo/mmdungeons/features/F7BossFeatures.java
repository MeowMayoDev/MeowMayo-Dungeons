package dev.meowmayo.mmdungeons.features;

import dev.meowmayo.mmdungeons.config.DungeonConfig;
import dev.meowmayo.mmcore.config.settings.HudElementSetting;
import dev.meowmayo.mmcore.config.settings.ToggleSetting;
import dev.meowmayo.mmcore.events.MMChatEvent;
import dev.meowmayo.mmcore.events.MMPacketEvents;
import dev.meowmayo.mmcore.events.MMServerTickEvent;
import dev.meowmayo.mmcore.rendering.MayoWorldRenderer;
import dev.meowmayo.mmcore.screen.MayoScreenRenderer;
import dev.meowmayo.mmdungeons.tracker.DungeonTracker;
import dev.meowmayo.mmcore.utils.*;
import dev.meowmayo.mmcore.utils.tracker.Events;
import dev.meowmayo.mmdungeons.utils.DungeonUtils;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class F7BossFeatures {
    private static ToggleSetting p3Death = (ToggleSetting) DungeonConfig.config.getSetting("Phase 3 Death Warning");
    private static ToggleSetting p3tick = (ToggleSetting) DungeonConfig.config.getSetting("Terminal Death Tick Timer");
    private static ToggleSetting dragonSpawnTitle = (ToggleSetting) DungeonConfig.config.getSetting("Dragon Spawn Title");
    private static ToggleSetting splitDragons = (ToggleSetting) DungeonConfig.config.getSetting("Split Dragon");
    private static ToggleSetting dragonSpawnTimer = (ToggleSetting) DungeonConfig.config.getSetting("Dragon Spawn Timer");
    private static ToggleSetting termBreakdown = (ToggleSetting) DungeonConfig.config.getSetting("Terminals Breakdown");
    private static ToggleSetting pre4Remind = (ToggleSetting) DungeonConfig.config.getSetting("Pre4 Reminder");
    private static ToggleSetting PyPad = (ToggleSetting) DungeonConfig.config.getSetting("PY Pad Notifier");
    private static ToggleSetting highlightRelicLeap = (ToggleSetting) DungeonConfig.config.getSetting("Highlight Relic Leap");
    private static ToggleSetting recore = (ToggleSetting) DungeonConfig.config.getSetting("Recore Notifier");

    private static HudElementSetting pyNotifier = DungeonConfig.hud.getLocation("PY Pad Notifier");
    private static HudElementSetting damageTickLocation = DungeonConfig.hud.getLocation("Damage Tick Warning");
    private static HudElementSetting tickTimer = DungeonConfig.hud.getLocation("Terminal Death Tick Timer");
    private static HudElementSetting dragonSpawn = DungeonConfig.hud.getLocation("Dragon Spawn Alert");
    private static HudElementSetting recoreNotifier = DungeonConfig.hud.getLocation("Recore Notifier");

    private static HashMap<String, Integer> prio;
    private static HashMap<String, Integer> noSplitPrio; // who isnt splitting in the big 2025?

    static {
        prio = new HashMap<>();
        prio.put("Purple", 1);
        prio.put("Blue", 2);
        prio.put("Red", 3);
        prio.put("Green", 4);
        prio.put("Orange", 5);

        noSplitPrio = new HashMap<>();
        noSplitPrio.put("Red", 1);
        noSplitPrio.put("Orange", 2);
        noSplitPrio.put("Blue", 3);
        noSplitPrio.put("Purple", 4);
        noSplitPrio.put("Green", 5);
    }

    private static HashMap<Character, String> relics = new HashMap<>();
    private static boolean grabbedRelic = false; // we use this to track if we picked up just for ease of use
    private static char playerRelic = 'A'; // not possible relic as placeholder?

    public static class DragonTimer {
        int time;
        String color;
        int renderId = -1;

        DragonTimer(String color) {
            this.time = 5000;
            this.color = color;
            if (dragonSpawnTimer.getValue()) {
                this.renderId = MayoWorldRenderer.addText(getDragTimerX(this.color), 16, getDragTimerZ(this.color), 0.3f, this.time + "ms");
            }
        }

        DragonTimer(String color, int time) {
            this.time = time;
            this.color = color;
        }
        
        void decrementTime(int time) {
            this.time -= time;
            if (this.renderId != -1) {
                MayoWorldRenderer.changeText(this.renderId, this.time + "ms");
            }
        }
    }

    private static ArrayList<DragonTimer> spawningDragons = new ArrayList<>();
    private static ArrayList<DragonTimer> recentlySpawned = new ArrayList<>();

    private static boolean firstDrag = false;

    private static int p2TickTimer = 0;
    private static boolean lightninged = false;

    private static int p3TickTimer = 0;
    private static int deathTickAlertId = -1;
    private static int tickTimerId = -1;

    private static long p3TotalTimer = 0;

    private static int termPhase = 0;
    private static boolean termsDone = false;
    private static boolean gateBoom = false;

    private static boolean pre4Done = false;

    private static boolean recored = false;

    private static Character playerClass = null;

    static Pattern device = Pattern.compile("^(.{2,16}) completed a device! \\((\\d+)/(\\d+)\\)$");
    static Pattern terminal = Pattern.compile("^(.{2,16}) activated a terminal! \\((\\d+)/(\\d+)\\)$");
    static Pattern lever = Pattern.compile("^(.{2,16}) activated a lever! \\((\\d+)/(\\d+)\\)$");

    static Pattern relic = Pattern.compile("^(.{2,16}) picked the Corrupted (.{3,6}) Relic!$");

    public static void init() {
        MMPacketEvents.RECEIVE.register(packet -> {
            if (packet instanceof ClientboundLevelParticlesPacket particlesPacket) {
                if (DungeonTracker.getPhase() == 8 && DungeonTracker.getTier().equals("M7")) {
                    if (splitDragons.getValue()) {
                        if (particlesPacket.getParticle().getType() == ParticleTypes.ENCHANT) {
                            String spawning = DungeonUtils.getDragonStatue(particlesPacket.getX(), particlesPacket.getY(), particlesPacket.getZ());
                            if (spawning == null) return;
                            if (spawningDragons.stream().noneMatch(dt -> dt.color.equals(spawning)) && recentlySpawned.stream().noneMatch(dt -> dt.color.equals(spawning))) {
                                spawningDragons.add(new DragonTimer(spawning));
                            } else {
                                return;
                            }

                            if (dragonSpawnTitle.getValue()) {
                                if (firstDrag) {
                                    if (spawningDragons.size() == 2) { // split
                                        String d1 = spawningDragons.get(0).color;
                                        String d2 = spawningDragons.get(1).color;
                                        if (splitDragons.getValue()) {
                                            int d1Prio = prio.get(d1);
                                            int d2Prio = prio.get(d2);

                                            if ((playerClass == 'A' || playerClass == 'T')) {
                                                if (d1Prio < d2Prio) {
                                                    int drag = MayoScreenRenderer.addText(DungeonUtils.getDragonPrefix(d1) + d1 + " Dragon Spawning", dragonSpawn.x, dragonSpawn.y, dragonSpawn.scale);
                                                    DelayUtils.scheduleTask(() -> { MayoScreenRenderer.removeText(drag); }, 2000);
                                                    ChatUtils.system(DungeonUtils.getDragonPrefix(d1) + d1 + " Dragon Spawning");
                                                } else {
                                                    int drag = MayoScreenRenderer.addText(DungeonUtils.getDragonPrefix(d2) + d2 + " Dragon Spawning", dragonSpawn.x, dragonSpawn.y, dragonSpawn.scale);
                                                    DelayUtils.scheduleTask(() -> { MayoScreenRenderer.removeText(drag); }, 2000);
                                                    ChatUtils.system(DungeonUtils.getDragonPrefix(d2) + d2 + " Dragon Spawning");
                                                }
                                            } else {
                                                if (d1Prio > d2Prio) {
                                                    int drag = MayoScreenRenderer.addText(DungeonUtils.getDragonPrefix(d1) + d1 + " Dragon Spawning", dragonSpawn.x, dragonSpawn.y, dragonSpawn.scale);
                                                    DelayUtils.scheduleTask(() -> { MayoScreenRenderer.removeText(drag); }, 2000);
                                                    ChatUtils.system(DungeonUtils.getDragonPrefix(d1) + d1 + " Dragon Spawning");
                                                } else {
                                                    int drag = MayoScreenRenderer.addText(DungeonUtils.getDragonPrefix(d2) + d2 + " Dragon Spawning", dragonSpawn.x, dragonSpawn.y, dragonSpawn.scale);
                                                    DelayUtils.scheduleTask(() -> { MayoScreenRenderer.removeText(drag); }, 2000);
                                                    ChatUtils.system(DungeonUtils.getDragonPrefix(d2) + d2 + " Dragon Spawning");
                                                }
                                            }
                                        } else { // no split prio
                                            int d1Prio = noSplitPrio.get(d1);
                                            int d2Prio = noSplitPrio.get(d2);

                                            if (d1Prio < d2Prio) {
                                                int drag = MayoScreenRenderer.addText(DungeonUtils.getDragonPrefix(d1) + d1 + " Dragon Spawning", dragonSpawn.x, dragonSpawn.y, dragonSpawn.scale);
                                                DelayUtils.scheduleTask(() -> { MayoScreenRenderer.removeText(drag); }, 2000);
                                                ChatUtils.system(DungeonUtils.getDragonPrefix(d1) + d1 + " Dragon Spawning");
                                            } else {
                                                int drag = MayoScreenRenderer.addText(DungeonUtils.getDragonPrefix(d2) + d2 + " Dragon Spawning", dragonSpawn.x, dragonSpawn.y, dragonSpawn.scale);
                                                DelayUtils.scheduleTask(() -> { MayoScreenRenderer.removeText(drag); }, 2000);
                                                ChatUtils.system(DungeonUtils.getDragonPrefix(d2) + d2 + " Dragon Spawning");
                                            }
                                        }

                                        firstDrag = false;
                                    }
                                } else {
                                    if (spawningDragons.size() == 1) { // skip
                                        int drag = MayoScreenRenderer.addText(DungeonUtils.getDragonPrefix(spawning) + spawning + " Dragon Spawning", dragonSpawn.x, dragonSpawn.y, dragonSpawn.scale);
                                        DelayUtils.scheduleTask(() -> { MayoScreenRenderer.removeText(drag); }, 2000);
                                        ChatUtils.system(DungeonUtils.getDragonPrefix(spawning) + spawning + " Dragon Spawning");
                                    }
                                }
                            }
                        }
                    }
                }
            }
        });

        MMServerTickEvent.TICK.register(tick -> {
            if (!(DungeonTracker.getTier().equals("M7") || DungeonTracker.getTier().equals("F7"))) return;
            if (DungeonTracker.getPhase() == 4 && PyPad.getValue()) {
                if (lightninged) {
                    p2TickTimer++;
                }
                if (playerClass != null && playerClass == 'M' && (p2TickTimer > 75)) { // technically early but its to give people time to react
                    int pad = MayoScreenRenderer.addText("PAD NOW!", pyNotifier.x, pyNotifier.y, pyNotifier.scale);
                    DelayUtils.scheduleTask(() -> { MayoScreenRenderer.removeText(pad); }, 1000);
//                    PlayerUtils.makeTextAlert("PAD!", "note.pling", 500);
                    p2TickTimer = 0;
                    lightninged = false;
                }
            }
            if (DungeonTracker.getPhase() == 5) {
                p3TotalTimer += 50;

                if (p3Death.getValue()) {
                    if (p3TickTimer == 15) {
                        if (deathTickAlertId != -1) {
                            MayoScreenRenderer.removeText(deathTickAlertId);
                            deathTickAlertId = -1;
                        }
                    }
                    if (p3TickTimer == 45) {
                        if (deathTickAlertId == -1) {
                            deathTickAlertId = MayoScreenRenderer.addText("DAMAGE TICK INCOMING!", damageTickLocation.x, damageTickLocation.y, damageTickLocation.scale);
                        }
                        Minecraft.getInstance().player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0F, 1.0F);
                    }
                    if (p3TickTimer > 45) {
                        Minecraft.getInstance().player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0F, 1.0F);
                    }
                    if (p3TickTimer >= 60) {
                        if (deathTickAlertId != -1) {
                            MayoScreenRenderer.updateText(deathTickAlertId, "DAMAGE TICK PASSED!");
                        }
                        p3TickTimer = 0;
                    }
                    p3TickTimer++;

                    MayoScreenRenderer.updateText(tickTimerId, 60-p3TickTimer + "t");
                }

                if (!recored && recore.getValue() && termPhase == 4) {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.level == null) return;

                    int total = 0;

                    for (Player e: mc.level.players()) {
                            if (e.getZ() < 54 && e.getY() < 135 && PartyUtils.isPlayerInParty(e.getName().getString())) {
                                total += 1;

                                if (total >= 5) {
                                    int rc = MayoScreenRenderer.addText("RECORE NOW!", recoreNotifier.x, recoreNotifier.y, recoreNotifier.scale);
                                    DelayUtils.scheduleTask(() -> { MayoScreenRenderer.removeText(rc); }, 2000);
                                    Minecraft.getInstance().player.playSound(SoundEvents.ANVIL_USE, 1.0F, 1.0F);
                                    recored = true;
                                }
                            }

                    }
                }
            }

            if (DungeonTracker.getPhase() == 8) {
                for (int i = spawningDragons.size() - 1; i >= 0; i--) {
                    spawningDragons.get(i).decrementTime(50);

                    if (spawningDragons.get(i).time <= 0) {
                        if (spawningDragons.get(i).renderId != -1) {
                            MayoWorldRenderer.removeText(spawningDragons.get(i).renderId);
                        }

                        recentlySpawned.add(new DragonTimer(spawningDragons.get(i).color, 2000));
                        spawningDragons.remove(i);
                    }
                }

                for (int i = recentlySpawned.size() - 1; i >= 0; i--) {
                    recentlySpawned.get(i).time -= 50;

                    if (recentlySpawned.get(i).time <= 0) {
                        recentlySpawned.remove(i);
                    }
                }

            }
        });

        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((a, b) -> {
            p2TickTimer = 0;
            lightninged = false;

            pre4Done = false;
            gateBoom = false;
            termsDone = false;
            termPhase = 0;

            recored = false;

            p3TotalTimer = 0;
            p3TickTimer = 0;

            if (deathTickAlertId != -1) {
                MayoScreenRenderer.removeText(deathTickAlertId);
                deathTickAlertId = -1;
            }

            if (tickTimerId != -1) {
                MayoScreenRenderer.removeText(tickTimerId);
                tickTimerId = -1;
            }

            relics.clear();
            grabbedRelic = false;
            playerRelic = 'A';
        });

        MMChatEvent.SYSTEM.register(chat -> {
            if (chat.overlay()) return;
            if (!(DungeonTracker.getTier().equals("M7") || DungeonTracker.getTier().equals("F7"))) return;

            String msg = ChatFormatting.stripFormatting(chat.content().getString());

            if (DungeonTracker.getPhase() == 4) {
                if (
                        msg.equalsIgnoreCase("[BOSS] Storm: ENERGY HEED MY CALL!")
                                || msg.equalsIgnoreCase("[BOSS] Storm: THUNDER LET ME BE YOUR CATALYST!")
                ) {
                    playerClass = DungeonUtils.getPlayerClass();
                    p2TickTimer = 0;
                    lightninged = true;
                }
            }

            if (DungeonTracker.getPhase() == 5) {
                if (msg.equals("The gate has been destroyed!")) {
                    gateBoom = true;
                }

                Matcher mDev = device.matcher(msg);
                if (mDev.matches()) {
                    int a = Integer.parseInt(mDev.group(2));
                    int b = Integer.parseInt(mDev.group(3));

                    if (a == b) {
                        termsDone = true;
                    }

                    Player termFinisher = WorldUtils.getPlayerByName(mDev.group(1));

                    if (termFinisher != null) {
                        if (termFinisher.getZ() < 98 && termFinisher.getZ() > 90 && termFinisher.getX() > 104) {
                            if (termBreakdown.getValue()) {
                                ChatUtils.system(mDev.group(1) + " has completed Simon Says in " + ChatUtils.formatTime(p3TotalTimer/1000.0) + "!");
                            }
                        }
                        if (termFinisher.getX() > 55 && termFinisher.getX() < 64 && termFinisher.getZ() > 135) {
                            if (termBreakdown.getValue()) {
                                ChatUtils.system(mDev.group(1) + " has completed Lights Device!");
                            }
                        }
                        if (termFinisher.getZ() < 82 && termFinisher.getZ() > 71 && termFinisher.getX() < 6) {
                            if (termBreakdown.getValue()) {
                                ChatUtils.system(mDev.group(1) + " has completed Arrow Align Device!");
                            }
                        }
                        if (termFinisher.getX() > 60 && termFinisher.getX() < 64 && termFinisher.getZ() < 38) {
                            if (termBreakdown.getValue()) {
                                ChatUtils.system(mDev.group(1) + " has completed Arrow Shooter Device!");
                            }
                            pre4Done = true;
                        }
                    }
                }

                Matcher mLev = lever.matcher(msg);
                if (mLev.matches()) {
                    int a = Integer.parseInt(mLev.group(2));
                    int b = Integer.parseInt(mLev.group(3));

                    if (a == b) {
                        termsDone = true;
                    }
                }

                Matcher mTerm = terminal.matcher(msg);
                if (mTerm.matches()) {
                    int a = Integer.parseInt(mTerm.group(2));
                    int b = Integer.parseInt(mTerm.group(3));

                    if (a == b) {
                        termsDone = true;
                    }
                }

                if (termsDone && gateBoom) {
                    termsDone = false;
                    gateBoom = false;
                    if (termBreakdown.getValue()) {
                        ChatUtils.system("Term Phase " + termPhase + " took: " + ChatUtils.formatTime(p3TotalTimer/1000.0));
                    }

                    p3TotalTimer = 0;
                    termPhase++;

                    if (termBreakdown.getValue()) {
                        ChatUtils.system("Entering Term Phase: " + termPhase);
                    }

                    if (termPhase == 4 && pre4Remind.getValue()) {
                        if (!pre4Done) {
                            if (playerClass == 'B') {
                                ChatUtils.system("PRE4 IS NOT DONE");
                            }
                        } else {
                            ChatUtils.system("PRE4 IS DONE");
                        }
                    }
                }
            }

            if (DungeonTracker.getPhase() == 8) {
                Matcher mRel = relic.matcher(msg);
                if (mRel.matches()) {
                    String ign = mRel.group(1);
                    char relic = mRel.group(2).charAt(0);

                    if (Minecraft.getInstance().player == null) return;
                    if (ign.equals(Minecraft.getInstance().player.getName().getString())) {
                        playerRelic = relic;
                        grabbedRelic = true;
                    }

                    relics.put(relic, ign);

                    if (highlightRelicLeap.getValue() && grabbedRelic) {
                        switch (playerRelic) {
                            case 'P':
                            case 'G':
                                if (relics.containsKey('R')) {
                                    LeapExtras.setHighlightedPlayer(relics.get('R'));
                                }
                                break;
                            case 'B':
                                if (relics.containsKey('O')) {
                                    LeapExtras.setHighlightedPlayer(relics.get('O'));
                                }
                                break;
                        }
                    }
                }
            }
        });
    }

    public static void signal(Events event) {
        switch (event) {
            case STORM_DEAD:
                p2TickTimer = 0;
                lightninged = false;

                pre4Done = false;
                gateBoom = false;
                termsDone = false;
                p3TotalTimer = 0;
                p3TickTimer = 0;
                termPhase = 1;

                if (p3tick.getValue()) {
                    tickTimerId = MayoScreenRenderer.addText(60 - p3TickTimer + "t", tickTimer.x, tickTimer.y, tickTimer.scale);
                }
                break;
            case CORE_OPEN:
                p3TotalTimer = 0;
                p3TickTimer = 0;

                if (deathTickAlertId != -1) {
                    MayoScreenRenderer.removeText(deathTickAlertId);
                    deathTickAlertId = -1;
                }

                if (tickTimerId != -1) {
                    MayoScreenRenderer.removeText(tickTimerId);
                    tickTimerId = -1;
                }

            case GOLDOR_DEAD:
                pre4Done = false;
                gateBoom = false;
                termsDone = false;
                termPhase = 0;

                recored = false;

                p3TotalTimer = 0;
                p3TickTimer = 0;

                if (deathTickAlertId != -1) {
                    MayoScreenRenderer.removeText(deathTickAlertId);
                    deathTickAlertId = -1;
                }

                if (tickTimerId != -1) {
                    MayoScreenRenderer.removeText(tickTimerId);
                    tickTimerId = -1;
                }
                break;
            case RELICS_DOWN:
                firstDrag = true;
                playerClass = DungeonUtils.getPlayerClass();
                LeapExtras.clearHighlightedPlayer();
                break;
            case DUNGEON_END:
                if (deathTickAlertId != -1) {
                    MayoScreenRenderer.removeText(deathTickAlertId);
                    deathTickAlertId = -1;
                }

                if (tickTimerId != -1) {
                    MayoScreenRenderer.removeText(tickTimerId);
                    tickTimerId = -1;
                }
        }
    }

    private static int getDragTimerX(String drag) {
        return switch (drag) {
            case "Red", "Green" -> 26;
            case "Blue" -> 85;
            case "Orange" -> 86;
            case "Purple" -> 56;
            default -> 0;
        };
    }

    private static int getDragTimerZ(String drag) {
        return switch (drag) {
            case "Blue", "Green" -> 94;
            case "Red" -> 59;
            case "Orange" -> 56;
            case "Purple" -> 126;
            default -> 0;
        };
    }
}
