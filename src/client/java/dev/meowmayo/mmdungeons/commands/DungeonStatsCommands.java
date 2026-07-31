package dev.meowmayo.mmdungeons.commands;

import dev.meowmayo.mmdungeons.config.DungeonConfig;
import dev.meowmayo.mmcore.config.settings.ToggleSetting;
import dev.meowmayo.mmdungeons.tracker.DungeonStats;
import dev.meowmayo.mmcore.utils.ChatUtils;
import dev.meowmayo.mmcore.utils.tracker.Stats;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public class DungeonStatsCommands {
    public static ToggleSetting tracker = (ToggleSetting) DungeonConfig.config.getSetting("Average Dungeon Run Time Tracker");

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        var root = literal("dungeontime").executes(ctx -> {
            ctx.getSource().sendError(Component.literal("§cPlease input a floor to view!"));
            return 0;
        });

        dispatcher.register(root.then(createTierNode("F1", DungeonStats.sessionF1Stats, DungeonStats.globalF1Stats)));
        dispatcher.register(root.then(createTierNode("F2", DungeonStats.sessionF2Stats, DungeonStats.globalF2Stats)));
        dispatcher.register(root.then(createTierNode("F3", DungeonStats.sessionF3Stats, DungeonStats.globalF3Stats)));
        dispatcher.register(root.then(createTierNode("F4", DungeonStats.sessionF4Stats, DungeonStats.globalF4Stats)));
        dispatcher.register(root.then(createTierNode("F5", DungeonStats.sessionF5Stats, DungeonStats.globalF5Stats)));
        dispatcher.register(root.then(createTierNode("F6", DungeonStats.sessionF6Stats, DungeonStats.globalF6Stats)));
        dispatcher.register(root.then(createTierNode("F7", DungeonStats.sessionF7Stats, DungeonStats.globalF7Stats)));
        dispatcher.register(root.then(createTierNode("M1", DungeonStats.sessionM1Stats, DungeonStats.globalM1Stats)));
        dispatcher.register(root.then(createTierNode("M2", DungeonStats.sessionM2Stats, DungeonStats.globalM2Stats)));
        dispatcher.register(root.then(createTierNode("M3", DungeonStats.sessionM3Stats, DungeonStats.globalM3Stats)));
        dispatcher.register(root.then(createTierNode("M4", DungeonStats.sessionM4Stats, DungeonStats.globalM4Stats)));
        dispatcher.register(root.then(createTierNode("M5", DungeonStats.sessionM5Stats, DungeonStats.globalM5Stats)));
        dispatcher.register(root.then(createTierNode("M6", DungeonStats.sessionM6Stats, DungeonStats.globalM6Stats)));
        dispatcher.register(root.then(createTierNode("M7", DungeonStats.sessionM7Stats, DungeonStats.globalM7Stats)));

        dispatcher.register(root);

        var alias = literal("dt").redirect(root.build());
        dispatcher.register(alias);
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> createTierNode(String name, Stats session, Stats global) {
        return literal(name)
                .executes(ctx -> displayStats(ctx.getSource(), name, session, false))
                .then(literal("help").executes(ctx -> displayHelp(ctx.getSource(), name)))
                .then(literal("global").executes(ctx -> displayStats(ctx.getSource(), name, global, true)))
                .then(literal("fastest")
                        .executes(ctx -> displaySplits(ctx.getSource(), name, session, "Fastest", false))
                        .then(literal("global").executes(ctx -> displaySplits(ctx.getSource(), name, global, "Fastest", true))))
                .then(literal("slowest")
                        .executes(ctx -> displaySplits(ctx.getSource(), name, session, "Slowest", false))
                        .then(literal("global").executes(ctx -> displaySplits(ctx.getSource(), name, global, "Slowest", true))))
                .then(literal("phases")
                        .executes(ctx -> displayBreakdown(ctx.getSource(), name, session, false))
                        .then(literal("global").executes(ctx -> displayBreakdown(ctx.getSource(), name, global, true))))
                .then(literal("lag")
                        .executes(ctx -> displayLag(ctx.getSource(), name, session, false))
                        .then(literal("global").executes(ctx -> displayLag(ctx.getSource(), name, global, true))));
    }

    private static int displayStats(FabricClientCommandSource source, String tier, Stats stats, boolean isGlobal) {
        if (!tracker.getValue()) {
            source.sendFeedback(Component.literal("§cYou are not currently tracking run data!"));
            return 0;
        }

        if (stats.totalRuns == 0) {
            String msg = isGlobal ? "You have no global runs tracked!" : "You have no session runs tracked!";
            source.sendFeedback(Component.literal("§c" + msg));
            return 0;
        }

        double avgComp = stats.totalComps == 0 ? 0 : stats.totalCompTime / stats.totalComps;
        double wastedTime = stats.totalTime - stats.totalCompTime;
        double avgRun = stats.totalTime / stats.totalRuns;

        String tierName = tier.substring(0, 1).toUpperCase() + tier.substring(1).toLowerCase();
        String typeName = isGlobal ? "Total" : "Session";

        String output = "§4Dungeon " + tierName + typeName + " Run Stats:\n" +
                " §2| §r§fRuns Tracked: §a§l" + stats.totalRuns + "\n" +
                " §2| §r§fRuns Completed: §a§l" + stats.totalComps + "\n" +
                " §2| §r§fAverage Comp Time: §a§l" + ChatUtils.formatTime(avgComp) + "\n" +
                " §2| §r§fTotal Comp Time: §a§l" + ChatUtils.formatTime(stats.totalCompTime) + "\n" +
                " §2| §r§fTotal Lag Time: §a§l" + ChatUtils.formatTime(stats.totalLag) + "\n" +
                " §2| §r§fFailed Run Wasted Time: §a§l" + ChatUtils.formatTime(wastedTime) + "\n" +
                " §2| §r§fAverage Run Time: §a§l" + ChatUtils.formatTime(avgRun) + "\n" +
                " §2| §r§fFastest Run Time: §a§l" + ChatUtils.formatTime(stats.fastest) + "\n" +
                " §2| §r§fSlowest Run Time: §a§l" + ChatUtils.formatTime(stats.slowest);

        source.sendFeedback(Component.literal(output));
        return 1;
    }

    private static int displaySplits(FabricClientCommandSource source, String tier, Stats stats, String type, boolean isGlobal) {
        if (stats.totalComps == 0) {
            String msg = isGlobal ? "You have no global runs tracked!" : "You have no session runs tracked!";
            source.sendFeedback(Component.literal("§c" + msg));
            return 0;
        }

        double totalTime = type.equals("Fastest") ? stats.fastest : stats.slowest;
        double totalLag = type.equals("Fastest") ? stats.fastestLag : stats.slowestLag;
        double[] splits = type.equals("Fastest") ? stats.fastestSplits : stats.slowestSplits;
        double[] lagSplits = type.equals("Fastest") ? stats.fastestLagSplits : stats.slowestLagSplits;

        String tierName = tier.substring(0, 1).toUpperCase() + tier.substring(1).toLowerCase();
        String context = isGlobal ? "Global" : "Session";

        StringBuilder sb = new StringBuilder();
        sb.append("§4").append(context).append(" ").append(type).append(" ").append(tierName).append(" Run:\n");
        sb.append(" §2| §r§fTotal Run Time: §a§l").append(ChatUtils.formatTime(totalTime)).append(" §r§f(§a§l").append(ChatUtils.formatTime(totalLag)).append(" §r§flost to lag)\n");

        String[] titles = getPhaseNames(tier);
        for (int i = 0; i < titles.length; i++) {
            sb.append(" §2| §r§f").append(titles[i]).append(" Took: §a§l").append(ChatUtils.formatTime(splits[i])).append(" §r§f(§a§l").append(ChatUtils.formatTime(lagSplits[i])).append(" §rlost to lag)\n");
            // What are the chances that i messed up and this causes something to break!
        }

        source.sendFeedback(Component.literal(sb.toString()));
        return 1;
    }

    private static int displayBreakdown(FabricClientCommandSource source, String tier, Stats stats, boolean isGlobal) {
        if (stats.totalComps == 0) {
            String msg = isGlobal ? "You have no global runs tracked!" : "You have no session runs tracked!";
            source.sendFeedback(Component.literal("§c" + msg));
            return 0;
        }

        String context = isGlobal ? "Global" : "Session";
        long total = Math.max(1, stats.totalComps);

        StringBuilder sb = new StringBuilder();
        sb.append("§4").append(context).append(" ").append(tier).append(" Splits Breakdown:\n");
        String[] titles = getPhaseNames(tier);
        for (int i = 0; i < titles.length; i++) {
            sb.append(" §2| §r§fAverage ").append(titles[i]).append(": §a§l").append(ChatUtils.formatTime(stats.compSplitTimes[i] / total))
                    .append(" §r§f(Average Lag: §a§l").append(ChatUtils.formatTime(stats.compLagTimes[i] / total)).append("§r§f)\n");
            // What are the chances that i messed up and this causes something to break!
        }

        source.sendFeedback(Component.literal(sb.toString()));
        return 1;
    }

    private static int displayHelp(FabricClientCommandSource source, String tier) {
        String tierName = tier.substring(0, 1).toUpperCase() + tier.substring(1).toLowerCase();

        String helpMessage = "§6Dungeon " + tierName + " Tier Run Tracker Help:\n" +
                "§2=§r§f View General stats with /dungeontime " + tier + "\n" +
                "§2=§r View fastest run splits with /dungeontime " + tier + " fastest\n" +
                "§2=§r View slowest run splits with /dungeontime " + tier + " slowest\n" +
                "§2=§r View total run split times with /dungeontime " + tier + " phases\n" +
                "§2=§r View total times lost to lag with /dungeontime " + tier + " lag\n" +
                "§2=§r View global tracker times with /dungeontime " + tier + " <key> global";

        source.sendFeedback(Component.literal(helpMessage));
        return 1;
    }

    private static int displayLag(FabricClientCommandSource source, String tier, Stats stats, boolean isGlobal) {
        if (!(tracker).getValue()) {
            source.sendFeedback(Component.literal("§cYou are not currently tracking run data!"));
            return 0;
        }

        if (stats.totalComps == 0) {
            String error = isGlobal ? "You have no global runs tracked!" : "You have no session runs tracked!";
            source.sendFeedback(Component.literal("§c" + error));
            return 0;
        }

        String tierName = tier.substring(0, 1).toUpperCase() + tier.substring(1).toLowerCase();
        String context = isGlobal ? "Global" : "Session";

        double avgLag = stats.totalLag / stats.totalComps;

        source.sendFeedback(Component.literal(
                "§4" + context + " " + tierName + " Lag Breakdown:\n" +
                        " §2| §r§fTotal Time Lost to Lag: §a§l" + ChatUtils.formatTime(stats.totalLag) +
                        " §r§f(Average Lag Per Run: §a§l" + ChatUtils.formatTime(avgLag) + ")"
        ));

        return 1;
    }

    private static String[] getPhaseNames(String name) {
        return switch (name) {
            case "F1", "M1" -> new String[]{"Blood Rush", "Blood Camp", "Boss Enter", "Bonzo"};
            case "F2", "M2" -> new String[]{"Blood Rush", "Blood Camp", "Boss Enter", "Minions", "Scarf"};
            case "F3", "M3" -> new String[]{"Blood Rush", "Blood Camp", "Boss Enter", "Guardians", "Professor", "Super Professor"};
            case "F4", "M4" -> new String[]{"Blood Rush", "Blood Camp", "Boss Enter", "Thorn"};
            case "F5", "M5" -> new String[]{"Blood Rush", "Blood Camp", "Boss Enter", "Livid"};
            case "F6", "M6" -> new String[]{"Blood Rush", "Blood Camp", "Boss Enter", "Terracottas", "Giants", "Sadan"};
            case "F7" -> new String[]{"Blood Rush", "Blood Camp", "Boss Enter", "Maxor", "Storm", "Terminals", "Goldor", "Necron"};
            case "M7" -> new String[]{"Blood Rush", "Blood Camp", "Boss Enter", "Maxor", "Storm", "Terminals", "Goldor", "Necron", "Dragons"};
            default -> new String[]{"yeah idk how you managed to do this"};
        };
    }
}