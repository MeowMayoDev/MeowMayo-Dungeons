package dev.meowmayo.mmdungeons;

import dev.meowmayo.mmdungeons.commands.DungeonStatsCommands;
import dev.meowmayo.mmdungeons.commands.ResetDungeonCommands;
import dev.meowmayo.mmdungeons.config.DungeonConfig;
import dev.meowmayo.mmdungeons.features.*;
import dev.meowmayo.mmdungeons.tracker.DungeonStats;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;

public class MeowMayoDungeonsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
        DungeonConfig.init();

        File modSubDir = FabricLoader.getInstance().getConfigDir().resolve("meowmayo").toFile();

        DungeonStats.init(modSubDir);
        DungeonTrack.init();
        LeapExtras.init();
        Terminals.init();
        F5BossFeatures.init();
        F7BossFeatures.init();
        DungeonsExtras.init();
        CampHelper.init();
        ThreeWeirdoes.init();

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            DungeonStatsCommands.register(dispatcher);
            ResetDungeonCommands.register(dispatcher);
        });
	}
}