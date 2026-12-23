package dev.dcgn.atomkraftwerke.video;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * Alles, was eine Videoaufnahme an Welt und Spieler verändert. Liegt während der Aufnahme im Weltspeicher,
 * damit der alte Zustand auch nach einem Absturz zurückkommt.
 */
public record RecordingBackup(GameType gameMode, ResourceKey<Level> dimension, Vec3 position, float yaw, float pitch,
		boolean advanceTime, boolean advanceWeather, long clockTime) {
	public static final Codec<RecordingBackup> CODEC = RecordCodecBuilder.create(i -> i.group(
			GameType.CODEC.fieldOf("game_mode").forGetter(RecordingBackup::gameMode),
			ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(RecordingBackup::dimension),
			Vec3.CODEC.fieldOf("position").forGetter(RecordingBackup::position),
			Codec.FLOAT.fieldOf("yaw").forGetter(RecordingBackup::yaw),
			Codec.FLOAT.fieldOf("pitch").forGetter(RecordingBackup::pitch),
			Codec.BOOL.fieldOf("advance_time").forGetter(RecordingBackup::advanceTime),
			Codec.BOOL.fieldOf("advance_weather").forGetter(RecordingBackup::advanceWeather),
			Codec.LONG.fieldOf("clock_time").forGetter(RecordingBackup::clockTime)
	).apply(i, RecordingBackup::new));

	static RecordingBackup of(ServerPlayer player) {
		ServerLevel overworld = player.level().getServer().overworld();
		return new RecordingBackup(player.gameMode(), player.level().dimension(), player.position(), player.getYRot(), player.getXRot(),
				overworld.getGameRules().get(GameRules.ADVANCE_TIME), overworld.getGameRules().get(GameRules.ADVANCE_WEATHER),
				overworld.getOverworldClockTime());
	}

	public void restore(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		ServerLevel overworld = server.overworld();
		overworld.getGameRules().set(GameRules.ADVANCE_TIME, advanceTime, server);
		overworld.getGameRules().set(GameRules.ADVANCE_WEATHER, advanceWeather, server);
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "time set " + clockTime);
		ServerLevel level = server.getLevel(dimension);
		if (level != null) {
			player.teleportTo(level, position.x, position.y, position.z, Set.of(), yaw, pitch, true);
		}
		player.setGameMode(gameMode);
	}
}
