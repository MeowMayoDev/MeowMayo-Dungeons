package dev.meowmayo.mmdungeons.commands;

import dev.meowmayo.mmdungeons.tracker.DungeonStats;
import dev.meowmayo.mmcore.utils.tracker.Stats;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public class ResetDungeonCommands {
    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        var root = literal("rsdt").executes(ctx -> {
            ctx.getSource().sendError(Component.literal("§cPlease input which floor to reset!"));
            return 0;
        });

        root.then(createResetNode("F1", DungeonStats.sessionF1Stats, DungeonStats.globalF1Stats));
        root.then(createResetNode("F2", DungeonStats.sessionF2Stats, DungeonStats.globalF2Stats));
        root.then(createResetNode("F3", DungeonStats.sessionF3Stats, DungeonStats.globalF3Stats));
        root.then(createResetNode("F4", DungeonStats.sessionF4Stats, DungeonStats.globalF4Stats));
        root.then(createResetNode("F5", DungeonStats.sessionF5Stats, DungeonStats.globalF5Stats));
        root.then(createResetNode("F6", DungeonStats.sessionF6Stats, DungeonStats.globalF6Stats));
        root.then(createResetNode("F7", DungeonStats.sessionF7Stats, DungeonStats.globalF7Stats));
        root.then(createResetNode("M1", DungeonStats.sessionM1Stats, DungeonStats.globalM1Stats));
        root.then(createResetNode("M2", DungeonStats.sessionM2Stats, DungeonStats.globalM2Stats));
        root.then(createResetNode("M3", DungeonStats.sessionM3Stats, DungeonStats.globalM3Stats));
        root.then(createResetNode("M4", DungeonStats.sessionM4Stats, DungeonStats.globalM4Stats));
        root.then(createResetNode("M5", DungeonStats.sessionM5Stats, DungeonStats.globalM5Stats));
        root.then(createResetNode("M6", DungeonStats.sessionM6Stats, DungeonStats.globalM6Stats));
        root.then(createResetNode("M7", DungeonStats.sessionM7Stats, DungeonStats.globalM7Stats));

        dispatcher.register(root);

        var alias = literal("resetdungeontime").redirect(root.build());
        dispatcher.register(alias);
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<FabricClientCommandSource> createResetNode(String name, Stats session, Stats global) {
        return literal(name)
                .executes(ctx -> {
                    session.reset();
                    ctx.getSource().sendFeedback(Component.literal("§aReset " +name + " Session Stats!"));
                    return 1;
                })
                .then(literal("global").executes(ctx -> {
                    global.reset();
                    ctx.getSource().sendFeedback(Component.literal("§aReset " + name + " Global Stats!"));
                    return 1;
                }));
    }
}