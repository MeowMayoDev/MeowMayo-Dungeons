package dev.meowmayo.mmdungeons.tracker;

import dev.meowmayo.mmdungeons.config.DungeonConfig;
import dev.meowmayo.mmcore.config.settings.HudElementSetting;
import dev.meowmayo.mmcore.config.settings.IntSliderSetting;
import dev.meowmayo.mmcore.config.settings.ToggleSetting;
import dev.meowmayo.mmcore.events.InternalGuiMove;
import dev.meowmayo.mmcore.events.MMChatEvent;
import dev.meowmayo.mmdungeons.features.F7BossFeatures;
import dev.meowmayo.mmdungeons.features.LeapExtras;
import dev.meowmayo.mmcore.screen.MayoScreenRenderer;
import dev.meowmayo.mmcore.utils.ChatUtils;
import dev.meowmayo.mmcore.utils.DelayUtils;
import dev.meowmayo.mmcore.utils.PartyUtils;
import dev.meowmayo.mmcore.utils.ScoreboardUtils;
import dev.meowmayo.mmcore.utils.tracker.Events;
import dev.meowmayo.mmcore.utils.tracker.Tiers;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DungeonTracker {
    private static ToggleSetting autoRequeue = (ToggleSetting) DungeonConfig.config.getSetting("Dungeon Auto Requeue");
    private static IntSliderSetting autoRequeueDelay = (IntSliderSetting) DungeonConfig.config.getSetting("Dungeon Requeue Delay");

    private static ToggleSetting highlightDoorOpener = (ToggleSetting) DungeonConfig.config.getSetting("Highlight Door Opener");

    private static ToggleSetting dungeonTrack = (ToggleSetting) DungeonConfig.config.getSetting("Average Dungeon Run Time Tracker");
    private static ToggleSetting resetOnParty = (ToggleSetting) DungeonConfig.config.getSetting("Reset Dungeon Tracker on Party Change");
    private static ToggleSetting lagMessage = (ToggleSetting) DungeonConfig.config.getSetting("Dungeon Run Lag Timing");
    private static ToggleSetting btt = (ToggleSetting) DungeonConfig.config.getSetting("Dungeon B.T.T. Message");

    private static ToggleSetting splits = (ToggleSetting) DungeonConfig.config.getSetting("Dungeon Splits");

    private static HudElementSetting splitLocation = DungeonConfig.hud.getLocation("Dungeon Time Splits");

    private static boolean renderingSplits = false;
    private static int splitId = 0;

    private static final List<String> cachedSplits = new ArrayList<>();
    private static String activeSplitLine = null;

    private static Tiers currentTier;
    private static int currentPhase = -1;

    private static long startTime = 0;

    private static List<Long> rt = new ArrayList<>();
    private static List<Long> lt = new ArrayList<>();

    private static boolean runPrimed = false;

    public static boolean runActive = false;

    private static boolean bossDead = false;

    public static String getTier() {
        return currentTier.getTierName();
    }

    public static int getPhase() {
        return currentPhase;
    }

    public static String getFormattedSplitTime() {
        return ChatUtils.formatTime(DungeonTimer.getCurrentSplit() / 1000.0);
    }

    public static double getUnformattedLagSplitTime() {
        return (DungeonTimer.getCurrentLaglessSplit() / 1000.0);
    }

    static Pattern location = Pattern.compile("^⏣ The Catacombs \\((\\w\\d)\\)$");

    public static void init() {
        MMChatEvent.SYSTEM.register(event -> {
            String msg = ChatFormatting.stripFormatting(event.content().getString());
            LocalPlayer player = Minecraft.getInstance().player;
            if (player == null) return;
            if (msg.equals(player.getName().getString() + " is now ready!")) {
                if (!runPrimed) {
                    Matcher matcher = location.matcher(ScoreboardUtils.getLocation());

                    if (matcher.matches()) {
                        switch (matcher.group(1)) {
                            case "F1":
                                setCurrentTier(DungeonTiers.F1);
                                prepRun();
                                break;
                            case "F2":
                                setCurrentTier(DungeonTiers.F2);
                                prepRun();
                                break;
                            case "F3":
                                setCurrentTier(DungeonTiers.F3);
                                prepRun();
                                break;
                            case "F4":
                                setCurrentTier(DungeonTiers.F4);
                                prepRun();
                                break;
                            case "F5":
                                setCurrentTier(DungeonTiers.F5);
                                prepRun();
                                break;
                            case "F6":
                                setCurrentTier(DungeonTiers.F6);
                                prepRun();
                                break;
                            case "F7":
                                setCurrentTier(DungeonTiers.F7);
                                prepRun();
                                break;
                            case "M1":
                                setCurrentTier(DungeonTiers.M1);
                                prepRun();
                                break;
                            case "M2":
                                setCurrentTier(DungeonTiers.M2);
                                prepRun();
                                break;
                            case "M3":
                                setCurrentTier(DungeonTiers.M3);
                                prepRun();
                                break;
                            case "M4":
                                setCurrentTier(DungeonTiers.M4);
                                prepRun();
                                break;
                            case "M5":
                                setCurrentTier(DungeonTiers.M5);
                                prepRun();
                                break;
                            case "M6":
                                setCurrentTier(DungeonTiers.M6);
                                prepRun();
                                break;
                            case "M7":
                                setCurrentTier(DungeonTiers.M7);
                                prepRun();
                                break;
                        }
                    }
                }
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (renderingSplits && runActive) {
                activeSplitLine = currentTier.getPhases().get(currentPhase).getName() + ": " +
                        ChatUtils.formatTime(DungeonTimer.getCurrentSplit()/1000.0) + " (" +
                        ChatUtils.formatTime(DungeonTimer.getCurrentLaglessSplit()/1000.0) + ")";

                MayoScreenRenderer.updateText(splitId, buildSplits());
            }
        });

        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((c, w) -> {
            if (renderingSplits) {
                MayoScreenRenderer.removeText(splitId);
                renderingSplits = false;
            }

            endRun();
        });

        InternalGuiMove.GUI.register(event -> {
            if (renderingSplits) {
                MayoScreenRenderer.moveText(splitId, splitLocation.x, splitLocation.y);
                MayoScreenRenderer.scaleText(splitId, splitLocation.scale);
            }
        });
    }

    public static String buildSplits() {
        String split = "";
        for (String s : cachedSplits) {
            split += s + "\n";
        }
        if (activeSplitLine != null) {
            split += activeSplitLine;
        }
        return split;
    }

    public static void startRun() {
        currentPhase = 0;

        int numPhases = currentTier.getTierCount();
        rt.clear();
        lt.clear();

        for (int i = 0; i < numPhases; i++) {
            rt.add(-1L);
            lt.add(0L);
        }

        DungeonTimer.enable();

        startTime = System.currentTimeMillis();

        runActive = true;
        if (splits.getValue()) {
            renderingSplits = true;
            splitId = MayoScreenRenderer.addText(activeSplitLine, splitLocation.x, splitLocation.y, splitLocation.scale);
        }
        runPrimed = false;
    }

    public static void endRun() {
        if (runActive || runPrimed) {
            currentTier.getPhases().get(currentPhase).exitPhase();
        }

        runActive = false;
        runPrimed = false;
        currentPhase = -1;
        startTime = 0;
        rt.clear();
        lt.clear();

        cachedSplits.clear();
        activeSplitLine = null;
    }

    public static void setCurrentTier(Tiers tier) {
        if (currentTier == null) {
            currentTier = tier;
        }
        if (!tier.getTierName().equals(currentTier.getTierName())) {
            currentTier = tier;
        }
    }

    public static void signal(Events event) {
        if (!runActive && !runPrimed) return;

        double bttAmount;

        switch (event) {
            case DUNGEON_START:
                startRun();
                break;
            case BLOOD_OPEN:
                LeapExtras.clearHighlightedPlayer();
                advancePhase();
                bttAmount = DungeonStats.getRemaining(currentTier.getTierName(), currentPhase);
                if (dungeonTrack.getValue())
                    ChatUtils.system("Blood Rush Took: " + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + " (Lag: " + ChatUtils.formatTime((lt.get(0)) / 1000.0) + ") | Best Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(0) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                if (btt.getValue())
                    ChatUtils.partyChat("Best Theoretical Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(0) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                break;
            case BLOOD_DONE:
                advancePhase();
                bttAmount = DungeonStats.getRemaining(currentTier.getTierName(), currentPhase);
                if (dungeonTrack.getValue())
                    ChatUtils.system("Blood Camp Took: " + ChatUtils.formatTime((rt.get(1) - rt.get(0))/1000.0) + " (Lag: " + ChatUtils.formatTime((lt.get(1))/1000.0) + ") | Best Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(1) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                if (btt.getValue())
                    ChatUtils.partyChat("Best Theoretical Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(1) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                break;
            case BOSS_ENTER:
                advancePhase();
                bttAmount = DungeonStats.getRemaining(currentTier.getTierName(), currentPhase);
                if (dungeonTrack.getValue())
                    ChatUtils.system("Boss Enter Took: " + ChatUtils.formatTime((rt.get(2) - rt.get(1))/1000.0) + " (Lag: " + ChatUtils.formatTime((lt.get(2))/1000.0) + ") | Best Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(2) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                if (btt.getValue())
                    ChatUtils.partyChat("Best Theoretical Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(2) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                break;
            case SCARF_CRYPTS_DEAD:
                advancePhase();
                bttAmount = DungeonStats.getRemaining(currentTier.getTierName(), currentPhase);
                if (dungeonTrack.getValue())
                    ChatUtils.system("Scarf Undead Took: " + ChatUtils.formatTime((rt.get(3) - rt.get(2))/1000.0) + " (Lag: " + ChatUtils.formatTime((lt.get(3))/1000.0) + ") | Best Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(3) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                if (btt.getValue())
                    ChatUtils.partyChat("Best Theoretical Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(3) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                break;
            case GUARDIANS_DEAD:
                advancePhase();
                bttAmount = DungeonStats.getRemaining(currentTier.getTierName(), currentPhase);
                if (dungeonTrack.getValue())
                    ChatUtils.system("Guardians Took: " + ChatUtils.formatTime((rt.get(3) - rt.get(2))/1000.0) + " (Lag: " + ChatUtils.formatTime((lt.get(3))/ 1000.0) + ") | Best Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(3) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                if (btt.getValue())
                    ChatUtils.partyChat("Best Theoretical Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(3) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                break;
            case PROFESSOR_1_DEAD:
                advancePhase();
                bttAmount = DungeonStats.getRemaining(currentTier.getTierName(), currentPhase);
                if (dungeonTrack.getValue())
                    ChatUtils.system("Human Professor Took: " + ChatUtils.formatTime((rt.get(4) - rt.get(3))/1000.0) + " (Lag: " + ChatUtils.formatTime((lt.get(4))/1000.0) + ") | Best Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(4) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                if (btt.getValue())
                    ChatUtils.partyChat("Best Theoretical Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(4) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                break;
            case TERRACOTTAS_DEAD:
                advancePhase();
                bttAmount = DungeonStats.getRemaining(currentTier.getTierName(), currentPhase);
                if (dungeonTrack.getValue())
                    ChatUtils.system("Terracottas Took: " + ChatUtils.formatTime((rt.get(3) - rt.get(2))/1000.0) + " (Lag: " + ChatUtils.formatTime((lt.get(3))/1000.0) + ") | Best Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(3) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                if (btt.getValue())
                    ChatUtils.partyChat("Best Theoretical Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(3) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                break;
            case GIANTS_DEAD:
                advancePhase();
                bttAmount = DungeonStats.getRemaining(currentTier.getTierName(), currentPhase);
                if (dungeonTrack.getValue())
                    ChatUtils.system("Giants Took: " + ChatUtils.formatTime((rt.get(4) - rt.get(3))/1000.0) + " (Lag: " + ChatUtils.formatTime((lt.get(4))/1000.0) + ") | Best Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(4) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                if (btt.getValue())
                    ChatUtils.partyChat("Best Theoretical Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(4) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                break;
            case CRYSTAL_PLACED:
//                ChatUtils.system("The Beam is Charging Up!");
                break;
            case MAXOR_DEAD:
                advancePhase();
                bttAmount = DungeonStats.getRemaining(currentTier.getTierName(), currentPhase);
                if (dungeonTrack.getValue())
                    ChatUtils.system("Maxor Took: " + ChatUtils.formatTime((rt.get(3) - rt.get(2))/1000.0) + " (Lag: " + ChatUtils.formatTime((lt.get(3))/1000.0) + ") | Best Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(3) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                if (btt.getValue())
                    ChatUtils.partyChat("Best Theoretical Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(3) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                break;
            case STORM_LIGHTNING:
                break;
            case STORM_DEAD:
                F7BossFeatures.signal(Events.STORM_DEAD);
                advancePhase();
                bttAmount = DungeonStats.getRemaining(currentTier.getTierName(), currentPhase);
                if (dungeonTrack.getValue())
                    ChatUtils.system("Storm Took: " + ChatUtils.formatTime((rt.get(4) - rt.get(3))/1000.0) + " (Lag: " + ChatUtils.formatTime((lt.get(4))/1000.0) + ") | Best Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(4) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                if (btt.getValue())
                    ChatUtils.partyChat("Best Theoretical Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(4) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                break;
            case CORE_OPEN:
                F7BossFeatures.signal(Events.CORE_OPEN);
                advancePhase();
                bttAmount = DungeonStats.getRemaining(currentTier.getTierName(), currentPhase);
                if (dungeonTrack.getValue())
                    ChatUtils.system("Terminals Took: " + ChatUtils.formatTime((rt.get(5) - rt.get(4))/1000.0) + " (Lag: " + ChatUtils.formatTime((lt.get(5))/1000.0) + ") | Best Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(5) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                if (btt.getValue())
                    ChatUtils.partyChat("Best Theoretical Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(5) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                break;
            case GOLDOR_DEAD:
                F7BossFeatures.signal(Events.GOLDOR_DEAD);
                advancePhase();
                bttAmount = DungeonStats.getRemaining(currentTier.getTierName(), currentPhase);
                if (dungeonTrack.getValue())
                    ChatUtils.system("Goldor Kill Took: " + ChatUtils.formatTime((rt.get(6) - rt.get(5))/1000.0) + " (Lag: " + ChatUtils.formatTime((lt.get(6))/1000.0) + ") | Best Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(6) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                if (btt.getValue())
                    ChatUtils.partyChat("Best Theoretical Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(6) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                break;
            case NECRON_DEAD:
                if (currentTier.getTierName().equals("M7")) {
                    advancePhase();
                    bttAmount = DungeonStats.getRemaining(currentTier.getTierName(), currentPhase);
                    if (dungeonTrack.getValue())
                        ChatUtils.system("Necron Took: " + ChatUtils.formatTime((rt.get(7) - rt.get(6)) / 1000.0) + " (Lag: " + ChatUtils.formatTime((lt.get(7)) / 1000.0) + ") | Best Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(7) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                    if (btt.getValue())
                        ChatUtils.partyChat("Best Theoretical Time: " + (bttAmount == 0.0 ? "Unknown" : ChatUtils.formatTime(((rt.get(7) - startTime) / 1000.0) + (DungeonStats.getRemaining(currentTier.getTierName(), currentPhase)))));
                }
                break;
            case RELICS_DOWN:
                F7BossFeatures.signal(Events.RELICS_DOWN);
                break;
        }
    }

    public static void signal(Events event, Matcher matcher) {
        if (!runActive && !runPrimed) return;

        switch (event) {
            case DUNGEON_BOSS_DEAD:
//                ChatUtils.system("Boss Killed!");
                bossDead = true;
                break;
            case WITHER_DOOR:
                if (dungeonTrack.getValue())
                    ChatUtils.system("A Wither Door has been opened!");
                if (highlightDoorOpener.getValue()) {
                    LeapExtras.setHighlightedPlayer(matcher.group(1));
                }
                break;
            case DUNGEON_END: // this can always proc!!
                F7BossFeatures.signal(Events.DUNGEON_END);

                if (bossDead) {
                    DungeonTimer.split(rt, lt, currentPhase);

                    switch (currentTier.getTierName()) {
                        case "F1":
                            DungeonStats.sessionF1Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.globalF1Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.saveConfig("F1");

                            if (dungeonTrack.getValue()) {
                                long totalLag = 0;
                                for (long lag : lt) {
                                    totalLag += lag;
                                }

                                double runTime = ((System.currentTimeMillis() - startTime) / 1000.0);

                                double sumOfBest = 0.0;

                                for (double time : DungeonStats.globalF1Stats.bestSplits) {
                                    sumOfBest += time;
                                }

                                ChatUtils.system(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(runTime - (totalLag / 1000.0)));
                                ChatUtils.system("§fTotal Run Time: §a§l" + ChatUtils.formatTime(runTime) + " §r| " + ChatUtils.formatTime(runTime - sumOfBest) + " behind sum of best\n" +
                                        "§2||§r§f Blood Rush took §a§l" + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(0) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Blood Camp took §a§l" + ChatUtils.formatTime((rt.get(1) - rt.get(0)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(1) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Portal took §a§l" + ChatUtils.formatTime((rt.get(2) - rt.get(1)) / 1000.0) + "§r§f to enter\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(2) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Bonzo took §a§l" + ChatUtils.formatTime((rt.get(3) - rt.get(2)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(3) / 1000.0) + "§r§f to lag\n"
                                );

                                if (lagMessage.getValue()) {
                                    ChatUtils.partyChat(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(((System.currentTimeMillis() - startTime) / 1000.0) - (totalLag / 1000.0)));
                                }
                            }
                            break;
                        case "F2":
                            DungeonStats.sessionF2Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.globalF2Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.saveConfig("F2");

                            if (dungeonTrack.getValue()) {
                                long totalLag = 0;
                                for (long lag : lt) {
                                    totalLag += lag;
                                }

                                double runTime = ((System.currentTimeMillis() - startTime) / 1000.0);

                                double sumOfBest = 0.0;

                                for (double time : DungeonStats.globalF2Stats.bestSplits) {
                                    sumOfBest += time;
                                }

                                ChatUtils.system(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(runTime - (totalLag / 1000.0)));
                                ChatUtils.system("§fTotal Run Time: §a§l" + ChatUtils.formatTime(runTime) + " §r| " + ChatUtils.formatTime(runTime - sumOfBest) + " behind sum of best\n" +
                                        "§2||§r§f Blood Rush took §a§l" + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(0) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Blood Camp took §a§l" + ChatUtils.formatTime((rt.get(1) - rt.get(0)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(1) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Portal took §a§l" + ChatUtils.formatTime((rt.get(2) - rt.get(1)) / 1000.0) + "§r§f to enter\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(2) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Scarf Undeads took §a§l" + ChatUtils.formatTime((rt.get(3) - rt.get(2)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(3) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Scarf took §a§l" + ChatUtils.formatTime((rt.get(4) - rt.get(3)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(4) / 1000.0) + "§r§f to lag\n"
                                );

                                if (lagMessage.getValue()) {
                                    ChatUtils.partyChat(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(((System.currentTimeMillis() - startTime) / 1000.0) - (totalLag / 1000.0)));
                                }
                            }
                            break;
                        case "F3":
                            DungeonStats.sessionF3Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.globalF3Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.saveConfig("F3");

                            if (dungeonTrack.getValue()) {
                                long totalLag = 0;
                                for (long lag : lt) {
                                    totalLag += lag;
                                }

                                double runTime = ((System.currentTimeMillis() - startTime) / 1000.0);

                                double sumOfBest = 0.0;

                                for (double time : DungeonStats.globalF3Stats.bestSplits) {
                                    sumOfBest += time;
                                }

                                ChatUtils.system(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(runTime - (totalLag / 1000.0)));
                                ChatUtils.system("§fTotal Run Time: §a§l" + ChatUtils.formatTime(runTime) + " §r| " + ChatUtils.formatTime(runTime - sumOfBest) + " behind sum of best\n" +
                                        "§2||§r§f Blood Rush took §a§l" + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(0) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Blood Camp took §a§l" + ChatUtils.formatTime((rt.get(1) - rt.get(0)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(1) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Portal took §a§l" + ChatUtils.formatTime((rt.get(2) - rt.get(1)) / 1000.0) + "§r§f to enter\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(2) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Guardians took §a§l" + ChatUtils.formatTime((rt.get(3) - rt.get(2)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(3) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Human Professor took §a§l" + ChatUtils.formatTime((rt.get(4) - rt.get(3)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(4) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Guardian Professor took §a§l" + ChatUtils.formatTime((rt.get(5) - rt.get(4)) / 1000.0) + "§r§f to kill\n"
                                );

                                if (lagMessage.getValue()) {
                                    ChatUtils.partyChat(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(((System.currentTimeMillis() - startTime) / 1000.0) - (totalLag / 1000.0)));
                                }
                            }
                            break;
                        case "F4":
                            DungeonStats.sessionF4Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.globalF4Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.saveConfig("F4");

                            if (dungeonTrack.getValue()) {
                                long totalLag = 0;
                                for (long lag : lt) {
                                    totalLag += lag;
                                }

                                double runTime = ((System.currentTimeMillis() - startTime) / 1000.0);

                                double sumOfBest = 0.0;

                                for (double time : DungeonStats.globalF4Stats.bestSplits) {
                                    sumOfBest += time;
                                }

                                ChatUtils.system(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(runTime - (totalLag / 1000.0)));
                                ChatUtils.system("§fTotal Run Time: §a§l" + ChatUtils.formatTime(runTime) + " §r| " + ChatUtils.formatTime(runTime - sumOfBest) + " behind sum of best\n" +
                                        "§2||§r§f Blood Rush took §a§l" + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(0) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Blood Camp took §a§l" + ChatUtils.formatTime((rt.get(1) - rt.get(0)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(1) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Portal took §a§l" + ChatUtils.formatTime((rt.get(2) - rt.get(1)) / 1000.0) + "§r§f to enter\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(2) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Thorn took §a§l" + ChatUtils.formatTime((rt.get(3) - rt.get(2)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(3) / 1000.0) + "§r§f to lag\n"
                                );

                                if (lagMessage.getValue()) {
                                    ChatUtils.partyChat(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(((System.currentTimeMillis() - startTime) / 1000.0) - (totalLag / 1000.0)));
                                }
                            }
                            break;
                        case "F5":
                            DungeonStats.sessionF5Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.globalF5Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.saveConfig("F5");

                            if (dungeonTrack.getValue()) {
                                long totalLag = 0;
                                for (long lag : lt) {
                                    totalLag += lag;
                                }

                                double runTime = ((System.currentTimeMillis() - startTime) / 1000.0);

                                double sumOfBest = 0.0;

                                for (double time : DungeonStats.globalF5Stats.bestSplits) {
                                    sumOfBest += time;
                                }

                                ChatUtils.system(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(runTime - (totalLag / 1000.0)));
                                ChatUtils.system("§fTotal Run Time: §a§l" + ChatUtils.formatTime(runTime) + " §r| " + ChatUtils.formatTime(runTime - sumOfBest) + " behind sum of best\n" +
                                        "§2||§r§f Blood Rush took §a§l" + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(0) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Blood Camp took §a§l" + ChatUtils.formatTime((rt.get(1) - rt.get(0)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(1) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Portal took §a§l" + ChatUtils.formatTime((rt.get(2) - rt.get(1)) / 1000.0) + "§r§f to enter\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(2) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Livid took §a§l" + ChatUtils.formatTime((rt.get(3) - rt.get(2)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(3) / 1000.0) + "§r§f to lag\n"
                                );

                                if (lagMessage.getValue()) {
                                    ChatUtils.partyChat(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(((System.currentTimeMillis() - startTime) / 1000.0) - (totalLag / 1000.0)));
                                }
                            }
                            break;
                        case "F6":
                            DungeonStats.sessionF6Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.globalF6Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.saveConfig("F6");

                            if (dungeonTrack.getValue()) {
                                long totalLag = 0;
                                for (long lag : lt) {
                                    totalLag += lag;
                                }

                                double runTime = ((System.currentTimeMillis() - startTime) / 1000.0);

                                double sumOfBest = 0.0;

                                for (double time : DungeonStats.globalF6Stats.bestSplits) {
                                    sumOfBest += time;
                                }

                                ChatUtils.system(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(runTime - (totalLag / 1000.0)));
                                ChatUtils.system("§fTotal Run Time: §a§l" + ChatUtils.formatTime(runTime) + " §r| " + ChatUtils.formatTime(runTime - sumOfBest) + " behind sum of best\n" +
                                        "§2||§r§f Blood Rush took §a§l" + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(0) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Blood Camp took §a§l" + ChatUtils.formatTime((rt.get(1) - rt.get(0)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(1) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Portal took §a§l" + ChatUtils.formatTime((rt.get(2) - rt.get(1)) / 1000.0) + "§r§f to enter\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(2) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Terracottas took §a§l" + ChatUtils.formatTime((rt.get(3) - rt.get(2)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(3) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Giants took §a§l" + ChatUtils.formatTime((rt.get(4) - rt.get(3)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(4) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Sadan took §a§l" + ChatUtils.formatTime((rt.get(5) - rt.get(4)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(5) / 1000.0) + "§r§f to lag\n"
                                );

                                if (lagMessage.getValue()) {
                                    ChatUtils.partyChat(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(((System.currentTimeMillis() - startTime) / 1000.0) - (totalLag / 1000.0)));
                                }
                            }
                            break;
                        case "F7":
                            DungeonStats.sessionF7Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.globalF7Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.saveConfig("F7");

                            if (dungeonTrack.getValue()) {
                                long totalLag = 0;
                                for (long lag : lt) {
                                    totalLag += lag;
                                }

                                double runTime = ((System.currentTimeMillis() - startTime) / 1000.0);

                                double sumOfBest = 0.0;

                                for (double time : DungeonStats.globalF7Stats.bestSplits) {
                                    sumOfBest += time;
                                }

                                ChatUtils.system(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(runTime - (totalLag / 1000.0)));
                                ChatUtils.system("§fTotal Run Time: §a§l" + ChatUtils.formatTime(runTime) + " §r| " + ChatUtils.formatTime(runTime - sumOfBest) + " behind sum of best\n" +
                                        "§2||§r§f Blood Rush took §a§l" + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(0) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Blood Camp took §a§l" + ChatUtils.formatTime((rt.get(1) - rt.get(0)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(1) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Portal took §a§l" + ChatUtils.formatTime((rt.get(2) - rt.get(1)) / 1000.0) + "§r§f to enter\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(2) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Maxor took §a§l" + ChatUtils.formatTime((rt.get(3) - rt.get(2)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(3) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Storm took §a§l" + ChatUtils.formatTime((rt.get(4) - rt.get(3)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(4) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Terminals took §a§l" + ChatUtils.formatTime((rt.get(5) - rt.get(4)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(5) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Goldor took §a§l" + ChatUtils.formatTime((rt.get(6) - rt.get(5)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(6) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Necron took §a§l" + ChatUtils.formatTime((rt.get(7) - rt.get(6)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(7) / 1000.0) + "§r§f to lag\n"
                                );

                                if (lagMessage.getValue()) {
                                    ChatUtils.partyChat(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(((System.currentTimeMillis() - startTime) / 1000.0) - (totalLag / 1000.0)));
                                }
                            }
                            break;
                        case "M1":
                            DungeonStats.sessionM1Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.globalM1Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.saveConfig("M1");

                            if (dungeonTrack.getValue()) {
                                long totalLag = 0;
                                for (long lag : lt) {
                                    totalLag += lag;
                                }

                                double runTime = ((System.currentTimeMillis() - startTime) / 1000.0);

                                double sumOfBest = 0.0;

                                for (double time : DungeonStats.globalM1Stats.bestSplits) {
                                    sumOfBest += time;
                                }

                                ChatUtils.system(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(runTime - (totalLag / 1000.0)));
                                ChatUtils.system("§fTotal Run Time: §a§l" + ChatUtils.formatTime(runTime) + " §r| " + ChatUtils.formatTime(runTime - sumOfBest) + " behind sum of best\n" +
                                        "§2||§r§f Blood Rush took §a§l" + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(0) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Blood Camp took §a§l" + ChatUtils.formatTime((rt.get(1) - rt.get(0)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(1) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Portal took §a§l" + ChatUtils.formatTime((rt.get(2) - rt.get(1)) / 1000.0) + "§r§f to enter\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(2) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Bonzo took §a§l" + ChatUtils.formatTime((rt.get(3) - rt.get(2)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(3) / 1000.0) + "§r§f to lag\n"
                                );

                                if (lagMessage.getValue()) {
                                    ChatUtils.partyChat(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(((System.currentTimeMillis() - startTime) / 1000.0) - (totalLag / 1000.0)));
                                }
                            }
                            break;
                        case "M2":
                            DungeonStats.sessionM2Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.globalM2Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.saveConfig("M2");

                            if (dungeonTrack.getValue()) {
                                long totalLag = 0;
                                for (long lag : lt) {
                                    totalLag += lag;
                                }

                                double runTime = ((System.currentTimeMillis() - startTime) / 1000.0);

                                double sumOfBest = 0.0;

                                for (double time : DungeonStats.globalM2Stats.bestSplits) {
                                    sumOfBest += time;
                                }

                                ChatUtils.system(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(runTime - (totalLag / 1000.0)));
                                ChatUtils.system("§fTotal Run Time: §a§l" + ChatUtils.formatTime(runTime) + " §r| " + ChatUtils.formatTime(runTime - sumOfBest) + " behind sum of best\n" +
                                        "§2||§r§f Blood Rush took §a§l" + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(0) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Blood Camp took §a§l" + ChatUtils.formatTime((rt.get(1) - rt.get(0)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(1) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Portal took §a§l" + ChatUtils.formatTime((rt.get(2) - rt.get(1)) / 1000.0) + "§r§f to enter\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(2) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Scarf Undeads took §a§l" + ChatUtils.formatTime((rt.get(3) - rt.get(2)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(3) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Scarf took §a§l" + ChatUtils.formatTime((rt.get(4) - rt.get(3)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(4) / 1000.0) + "§r§f to lag\n"
                                );

                                if (lagMessage.getValue()) {
                                    ChatUtils.partyChat(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(((System.currentTimeMillis() - startTime) / 1000.0) - (totalLag / 1000.0)));
                                }
                            }
                            break;
                        case "M3":
                            DungeonStats.sessionM3Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.globalM3Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.saveConfig("M3");

                            if (dungeonTrack.getValue()) {
                                long totalLag = 0;
                                for (long lag : lt) {
                                    totalLag += lag;
                                }

                                double runTime = ((System.currentTimeMillis() - startTime) / 1000.0);

                                double sumOfBest = 0.0;

                                for (double time : DungeonStats.globalM3Stats.bestSplits) {
                                    sumOfBest += time;
                                }

                                ChatUtils.system(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(runTime - (totalLag / 1000.0)));
                                ChatUtils.system("§fTotal Run Time: §a§l" + ChatUtils.formatTime(runTime) + " §r| " + ChatUtils.formatTime(runTime - sumOfBest) + " behind sum of best\n" +
                                        "§2||§r§f Blood Rush took §a§l" + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(0) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Blood Camp took §a§l" + ChatUtils.formatTime((rt.get(1) - rt.get(0)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(1) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Portal took §a§l" + ChatUtils.formatTime((rt.get(2) - rt.get(1)) / 1000.0) + "§r§f to enter\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(2) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Guardians took §a§l" + ChatUtils.formatTime((rt.get(3) - rt.get(2)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(3) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Human Professor took §a§l" + ChatUtils.formatTime((rt.get(4) - rt.get(3)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(4) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Guardian Professor took §a§l" + ChatUtils.formatTime((rt.get(5) - rt.get(4)) / 1000.0) + "§r§f to kill\n"
                                );

                                if (lagMessage.getValue()) {
                                    ChatUtils.partyChat(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(((System.currentTimeMillis() - startTime) / 1000.0) - (totalLag / 1000.0)));
                                }
                            }
                            break;
                        case "M4":
                            DungeonStats.sessionM4Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.globalM4Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.saveConfig("M4");

                            if (dungeonTrack.getValue()) {
                                long totalLag = 0;
                                for (long lag : lt) {
                                    totalLag += lag;
                                }

                                double runTime = ((System.currentTimeMillis() - startTime) / 1000.0);

                                double sumOfBest = 0.0;

                                for (double time : DungeonStats.globalM4Stats.bestSplits) {
                                    sumOfBest += time;
                                }

                                ChatUtils.system(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(runTime - (totalLag / 1000.0)));
                                ChatUtils.system("§fTotal Run Time: §a§l" + ChatUtils.formatTime(runTime) + " §r| " + ChatUtils.formatTime(runTime - sumOfBest) + " behind sum of best\n" +
                                        "§2||§r§f Blood Rush took §a§l" + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(0) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Blood Camp took §a§l" + ChatUtils.formatTime((rt.get(1) - rt.get(0)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(1) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Portal took §a§l" + ChatUtils.formatTime((rt.get(2) - rt.get(1)) / 1000.0) + "§r§f to enter\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(2) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Thorn took §a§l" + ChatUtils.formatTime((rt.get(3) - rt.get(2)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(3) / 1000.0) + "§r§f to lag\n"
                                );

                                if (lagMessage.getValue()) {
                                    ChatUtils.partyChat(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(((System.currentTimeMillis() - startTime) / 1000.0) - (totalLag / 1000.0)));
                                }
                            }
                            break;
                        case "M5":
                            DungeonStats.sessionM5Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.globalM5Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.saveConfig("M5");

                            if (dungeonTrack.getValue()) {
                                long totalLag = 0;
                                for (long lag : lt) {
                                    totalLag += lag;
                                }

                                double runTime = ((System.currentTimeMillis() - startTime) / 1000.0);

                                double sumOfBest = 0.0;

                                for (double time : DungeonStats.globalM5Stats.bestSplits) {
                                    sumOfBest += time;
                                }

                                ChatUtils.system(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(runTime - (totalLag / 1000.0)));
                                ChatUtils.system("§fTotal Run Time: §a§l" + ChatUtils.formatTime(runTime) + " §r| " + ChatUtils.formatTime(runTime - sumOfBest) + " behind sum of best\n" +
                                        "§2||§r§f Blood Rush took §a§l" + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(0) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Blood Camp took §a§l" + ChatUtils.formatTime((rt.get(1) - rt.get(0)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(1) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Portal took §a§l" + ChatUtils.formatTime((rt.get(2) - rt.get(1)) / 1000.0) + "§r§f to enter\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(2) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Livid took §a§l" + ChatUtils.formatTime((rt.get(3) - rt.get(2)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(3) / 1000.0) + "§r§f to lag\n"
                                );

                                if (lagMessage.getValue()) {
                                    ChatUtils.partyChat(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(((System.currentTimeMillis() - startTime) / 1000.0) - (totalLag / 1000.0)));
                                }
                            }
                            break;
                        case "M6":
                            DungeonStats.sessionM6Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.globalM6Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.saveConfig("M6");

                            if (dungeonTrack.getValue()) {
                                long totalLag = 0;
                                for (long lag : lt) {
                                    totalLag += lag;
                                }

                                double runTime = ((System.currentTimeMillis() - startTime) / 1000.0);

                                double sumOfBest = 0.0;

                                for (double time : DungeonStats.globalM6Stats.bestSplits) {
                                    sumOfBest += time;
                                }

                                ChatUtils.system(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(runTime - (totalLag / 1000.0)));
                                ChatUtils.system("§fTotal Run Time: §a§l" + ChatUtils.formatTime(runTime) + " §r| " + ChatUtils.formatTime(runTime - sumOfBest) + " behind sum of best\n" +
                                        "§2||§r§f Blood Rush took §a§l" + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(0) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Blood Camp took §a§l" + ChatUtils.formatTime((rt.get(1) - rt.get(0)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(1) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Portal took §a§l" + ChatUtils.formatTime((rt.get(2) - rt.get(1)) / 1000.0) + "§r§f to enter\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(2) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Terracottas took §a§l" + ChatUtils.formatTime((rt.get(3) - rt.get(2)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(3) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Giants took §a§l" + ChatUtils.formatTime((rt.get(4) - rt.get(3)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(4) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Sadan took §a§l" + ChatUtils.formatTime((rt.get(5) - rt.get(4)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(5) / 1000.0) + "§r§f to lag\n"
                                );

                                if (lagMessage.getValue()) {
                                    ChatUtils.partyChat(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(((System.currentTimeMillis() - startTime) / 1000.0) - (totalLag / 1000.0)));
                                }
                            }
                            break;
                        case "M7":
                            DungeonStats.sessionM7Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.globalM7Stats.addSuccess(startTime, rt, lt);
                            DungeonStats.saveConfig("M7");

                            if (dungeonTrack.getValue()) {
                                long totalLag = 0;
                                for (long lag : lt) {
                                    totalLag += lag;
                                }

                                double runTime = ((System.currentTimeMillis() - startTime) / 1000.0);

                                double sumOfBest = 0.0;

                                for (double time : DungeonStats.globalM7Stats.bestSplits) {
                                    sumOfBest += time;
                                }

                                ChatUtils.system(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(runTime - (totalLag / 1000.0)));
                                ChatUtils.system("§fTotal Run Time: §a§l" + ChatUtils.formatTime(runTime) + " §r| " + ChatUtils.formatTime(runTime - sumOfBest) + " behind sum of best\n" +
                                        "§2||§r§f Blood Rush took §a§l" + ChatUtils.formatTime((rt.get(0) - startTime) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(0) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Blood Camp took §a§l" + ChatUtils.formatTime((rt.get(1) - rt.get(0)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(1) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Portal took §a§l" + ChatUtils.formatTime((rt.get(2) - rt.get(1)) / 1000.0) + "§r§f to enter\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(2) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Maxor took §a§l" + ChatUtils.formatTime((rt.get(3) - rt.get(2)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(3) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Storm took §a§l" + ChatUtils.formatTime((rt.get(4) - rt.get(3)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(4) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Terminals took §a§l" + ChatUtils.formatTime((rt.get(5) - rt.get(4)) / 1000.0) + "§r§f to complete\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(5) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Goldor took §a§l" + ChatUtils.formatTime((rt.get(6) - rt.get(5)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(6) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Necron took §a§l" + ChatUtils.formatTime((rt.get(7) - rt.get(6)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(7) / 1000.0) + "§r§f to lag\n" +
                                        "§2||§r§f Dragons took §a§l" + ChatUtils.formatTime((rt.get(8) - rt.get(7)) / 1000.0) + "§r§f to kill\n" +
                                        "§2||==§r§f Lost §c§l" + ChatUtils.formatTime(lt.get(8) / 1000.0) + "§r§f to lag\n"
                                );

                                if (lagMessage.getValue()) {
                                    ChatUtils.partyChat(ChatUtils.formatTime(totalLag/1000.0) + " Lost to server lag | No lag time: " + ChatUtils.formatTime(((System.currentTimeMillis() - startTime) / 1000.0) - (totalLag / 1000.0)));
                                }
                            }
                            break;
                    }
                } else {
                    switch (currentTier.getTierName()) {
                        case "F1":
                            DungeonStats.sessionF1Stats.addFailure(startTime);
                            DungeonStats.globalF1Stats.addFailure(startTime);
                            break;
                        case "F2":
                            DungeonStats.sessionF2Stats.addFailure(startTime);
                            DungeonStats.globalF2Stats.addFailure(startTime);
                            break;
                        case "F3":
                            DungeonStats.sessionF3Stats.addFailure(startTime);
                            DungeonStats.globalF3Stats.addFailure(startTime);
                            break;
                        case "F4":
                            DungeonStats.sessionF4Stats.addFailure(startTime);
                            DungeonStats.globalF4Stats.addFailure(startTime);
                            break;
                        case "F5":
                            DungeonStats.sessionF5Stats.addFailure(startTime);
                            DungeonStats.globalF5Stats.addFailure(startTime);
                            break;
                        case "F6":
                            DungeonStats.sessionF6Stats.addFailure(startTime);
                            DungeonStats.globalF6Stats.addFailure(startTime);
                            break;
                        case "F7":
                            DungeonStats.sessionF7Stats.addFailure(startTime);
                            DungeonStats.globalF7Stats.addFailure(startTime);
                            break;
                        case "M1":
                            DungeonStats.sessionM1Stats.addFailure(startTime);
                            DungeonStats.globalM1Stats.addFailure(startTime);
                            break;
                        case "M2":
                            DungeonStats.sessionM2Stats.addFailure(startTime);
                            DungeonStats.globalM2Stats.addFailure(startTime);
                            break;
                        case "M3":
                            DungeonStats.sessionM3Stats.addFailure(startTime);
                            DungeonStats.globalM3Stats.addFailure(startTime);
                            break;
                        case "M4":
                            DungeonStats.sessionM4Stats.addFailure(startTime);
                            DungeonStats.globalM4Stats.addFailure(startTime);
                            break;
                        case "M5":
                            DungeonStats.sessionM5Stats.addFailure(startTime);
                            DungeonStats.globalM5Stats.addFailure(startTime);
                            break;
                        case "M6":
                            DungeonStats.sessionM6Stats.addFailure(startTime);
                            DungeonStats.globalM6Stats.addFailure(startTime);
                            break;
                        case "M7":
                            DungeonStats.sessionM7Stats.addFailure(startTime);
                            DungeonStats.globalM7Stats.addFailure(startTime);
                            break;
                    }
                }

                endRun();

                if (autoRequeue.getValue() && PartyUtils.isLeader()) {
                    if (PartyUtils.getDowntimeFlag()) {
                        DelayUtils.scheduleTask(() -> ChatUtils.partyChat("Taking Downtime!"), 2500);
                        PartyUtils.useDowntimeFlag();
                    } else {
                        switch (currentTier.getTierName()) {
                            case "F1":
                                DelayUtils.scheduleTask(() -> ChatUtils.command("joindungeon catacombs_floor_one"), autoRequeueDelay.getValue() * 1000);
                                break;
                            case "F2":
                                DelayUtils.scheduleTask(() -> ChatUtils.command("joindungeon catacombs_floor_two"), autoRequeueDelay.getValue() * 1000);
                                break;
                            case "F3":
                                DelayUtils.scheduleTask(() -> ChatUtils.command("joindungeon catacombs_floor_three"), autoRequeueDelay.getValue() * 1000);
                                break;
                            case "F4":
                                DelayUtils.scheduleTask(() -> ChatUtils.command("joindungeon catacombs_floor_four"), autoRequeueDelay.getValue() * 1000);
                                break;
                            case "F5":
                                DelayUtils.scheduleTask(() -> ChatUtils.command("joindungeon catacombs_floor_five"), autoRequeueDelay.getValue() * 1000);
                                break;
                            case "F6":
                                DelayUtils.scheduleTask(() -> ChatUtils.command("joindungeon catacombs_floor_six"), autoRequeueDelay.getValue() * 1000);
                                break;
                            case "F7":
                                DelayUtils.scheduleTask(() -> ChatUtils.command("joindungeon catacombs_floor_seven"), autoRequeueDelay.getValue() * 1000);
                                break;
                            case "M1":
                                DelayUtils.scheduleTask(() -> ChatUtils.command("joindungeon master_catacombs_floor_one"), autoRequeueDelay.getValue() * 1000);
                                break;
                            case "M2":
                                DelayUtils.scheduleTask(() -> ChatUtils.command("joindungeon master_catacombs_floor_two"), autoRequeueDelay.getValue() * 1000);
                                break;
                            case "M3":
                                DelayUtils.scheduleTask(() -> ChatUtils.command("joindungeon master_catacombs_floor_three"), autoRequeueDelay.getValue() * 1000);
                                break;
                            case "M4":
                                DelayUtils.scheduleTask(() -> ChatUtils.command("joindungeon master_catacombs_floor_four"), autoRequeueDelay.getValue() * 1000);
                                break;
                            case "M5":
                                DelayUtils.scheduleTask(() -> ChatUtils.command("joindungeon master_catacombs_floor_five"), autoRequeueDelay.getValue() * 1000);
                                break;
                            case "M6":
                                DelayUtils.scheduleTask(() -> ChatUtils.command("joindungeon master_catacombs_floor_six"), autoRequeueDelay.getValue() * 1000);
                                break;
                            case "M7":
                                DelayUtils.scheduleTask(() -> ChatUtils.command("joindungeon master_catacombs_floor_seven"), autoRequeueDelay.getValue() * 1000);
                                break;
                        }}
                }
                break;
        }
    }

    public static void prepRun() {
        DungeonTimer.flush();
        currentPhase = 0;
        currentTier.getPhases().get(currentPhase).enterPhase();

        DungeonListener.setActiveListeners(currentTier.getPhases().get(currentPhase).getTriggers());
        runPrimed = true;

        if (resetOnParty.getValue()) {
            if (PartyUtils.getDungeonFlag()) {
                DungeonStats.sessionF1Stats.reset();
                DungeonStats.sessionF2Stats.reset();
                DungeonStats.sessionF3Stats.reset();
                DungeonStats.sessionF4Stats.reset();
                DungeonStats.sessionF5Stats.reset();
                DungeonStats.sessionF6Stats.reset();
                DungeonStats.sessionF7Stats.reset();
                DungeonStats.sessionM1Stats.reset();
                DungeonStats.sessionM2Stats.reset();
                DungeonStats.sessionM3Stats.reset();
                DungeonStats.sessionM4Stats.reset();
                DungeonStats.sessionM5Stats.reset();
                DungeonStats.sessionM6Stats.reset();
                DungeonStats.sessionM7Stats.reset();
            }
        }

        PartyUtils.useDungeonFlag();
        PartyUtils.useDowntimeFlag();
    }

    public static void advancePhase() {
        DungeonTimer.split(rt, lt, currentPhase);

        if (currentPhase <= 0) {
            cachedSplits.add(currentTier.getPhases().getFirst().getName() + ": " + ChatUtils.formatTime((rt.getFirst() - startTime) / 1000.0) + " (" + ChatUtils.formatTime(((rt.getFirst() - startTime) / 1000.0) - ((lt.getFirst()) / 1000.0)) + ")");
        } else {
            cachedSplits.add(currentTier.getPhases().get(currentPhase).getName() + ": " + ChatUtils.formatTime((rt.get(currentPhase) - rt.get(currentPhase-1)) / 1000.0) + " (" + ChatUtils.formatTime(((rt.get(currentPhase) - rt.get(currentPhase-1)) / 1000.0) - ((lt.get(currentPhase)) / 1000.0)) + ")");
        }

        currentTier.getPhases().get(currentPhase).exitPhase();
        currentPhase++;
        currentTier.getPhases().get(currentPhase).enterPhase();
        DungeonListener.setActiveListeners(currentTier.getPhases().get(currentPhase).getTriggers());
    }
}
