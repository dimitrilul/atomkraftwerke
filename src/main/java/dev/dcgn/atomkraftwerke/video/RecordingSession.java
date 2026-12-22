package dev.dcgn.atomkraftwerke.video;

import dev.dcgn.atomkraftwerke.blockentity.ControlDeskBlockEntity;
import dev.dcgn.atomkraftwerke.blocks.ControlDeskBlock;
import dev.dcgn.atomkraftwerke.controls.ConsoleType;
import dev.dcgn.atomkraftwerke.demo.DemoPlantBuilder;
import dev.dcgn.atomkraftwerke.networking.PlantHistoryPayload;
import dev.dcgn.atomkraftwerke.simulation.PlantSnapshot;
import dev.dcgn.atomkraftwerke.simulation.server.PlantManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;

/**
 * Serverseite einer Videoaufnahme: hält Welt und Spieler in einem festen Zustand und führt die Anlage in
 * Videozeit weiter. Alle Methoden laufen auf dem Server-Thread. {@link #finish()} stellt alles wieder her.
 */
public final class RecordingSession {
	private static RecordingSession current;

	/** Anlagenzustand am Anfang einer Szene. */
	public record SceneStart(PlantSnapshot snapshot, PlantHistoryPayload history) {
	}

	private final MinecraftServer server;
	private final ServerPlayer player;
	private final PlantManager plant;
	private final BlockPos origin;
	private final ServerLevel level;
	private final GameType gameMode;
	private final ServerLevel playerLevel;
	private final Vec3 position;
	private final float yaw;
	private final float pitch;
	private final boolean advanceTime;
	private final boolean advanceWeather;
	private final long clockTime;

	private RecordingSession(ServerPlayer player, BlockPos origin) {
		this.player = player;
		this.server = player.level().getServer();
		this.plant = PlantManager.get(server);
		this.origin = origin;
		this.level = server.overworld();
		this.gameMode = player.gameMode();
		this.playerLevel = player.level();
		this.position = player.position();
		this.yaw = player.getYRot();
		this.pitch = player.getXRot();
		this.advanceTime = level.getGameRules().get(GameRules.ADVANCE_TIME);
		this.advanceWeather = level.getGameRules().get(GameRules.ADVANCE_WEATHER);
		this.clockTime = level.getOverworldClockTime();
	}

	/** Beginnt die Aufnahme oder liefert {@code null}, wenn es keine Demonstrationsanlage gibt. */
	public static RecordingSession begin(ServerPlayer player) {
		PlantManager plant = PlantManager.get(player.level().getServer());
		if (current != null || plant.demoOrigin() == null) {
			return null;
		}
		RecordingSession s = new RecordingSession(player, plant.demoOrigin());
		current = s;
		plant.beginRecording();
		player.setGameMode(GameType.SPECTATOR);
		// Mitte der Anlage, damit alle Chunks geladen bleiben; die Kamera bewegt sich unabhängig davon.
		player.teleportTo(s.level, s.origin.getX() + 15, s.origin.getY() + 45, s.origin.getZ() - 22, Set.of(), 0, 90, true);
		s.level.getGameRules().set(GameRules.ADVANCE_TIME, false, s.server);
		s.level.getGameRules().set(GameRules.ADVANCE_WEATHER, false, s.server);
		s.command("time set noon");
		s.command("weather clear");
		return s;
	}

	/** Beendet eine laufende Aufnahme beim Schließen der Welt, bevor gespeichert wird. */
	public static void abort() {
		if (current != null) {
			current.finish();
		}
	}

	public BlockPos origin() {
		return origin;
	}

	public SceneStart startScene(VideoScene scene) {
		plant.resetForRecording();
		for (ConsoleType type : ConsoleType.values()) {
			if (type != ConsoleType.STATION && desk(type) instanceof ControlDeskBlockEntity desk) {
				desk.setCoverOpen(false);
			}
		}
		scene.setup().forEach(this::run);
		return new SceneStart(plant.snapshot(), PlantHistoryPayload.of(PlantManager.PLANT_ID, plant.engine()));
	}

	/** Führt die Handlungen aus und lässt die Anlage um eine Videozeitspanne weiterlaufen. */
	public PlantSnapshot step(double seconds, List<VideoAction> actions) {
		actions.forEach(this::run);
		if (seconds > 0) {
			plant.engine().tick(seconds);
		}
		return plant.snapshot();
	}

	private void run(VideoAction action) {
		switch (action) {
			case VideoAction.Command c -> plant.perform(c.command());
			case VideoAction.Advance a -> plant.engine().advanceSimulationTime(a.seconds());
			case VideoAction.RestartLesson ignored -> {
				// betrifft nur die Anzeige auf dem Client
			}
			case VideoAction.Press p -> {
				ControlDeskBlockEntity desk = desk(p.console());
				if (desk != null) {
					ControlDeskBlock.press(level, desk.getBlockPos(), desk, p.console().indexOf(p.action(), p.index()));
				} else {
					// Pult wurde abgebaut: Handlung trotzdem ausführen, damit die Szene stimmt.
					plant.perform(p.action().command(p.index()));
				}
			}
		}
	}

	private ControlDeskBlockEntity desk(ConsoleType type) {
		return level.getBlockEntity(origin.offset(DemoPlantBuilder.desk(type))) instanceof ControlDeskBlockEntity desk
				&& desk.consoleType() == type ? desk : null;
	}

	public void finish() {
		if (current != this) {
			return;
		}
		current = null;
		plant.endRecording();
		level.getGameRules().set(GameRules.ADVANCE_TIME, advanceTime, server);
		level.getGameRules().set(GameRules.ADVANCE_WEATHER, advanceWeather, server);
		command("time set " + clockTime);
		player.teleportTo(playerLevel, position.x, position.y, position.z, Set.of(), yaw, pitch, true);
		player.setGameMode(gameMode);
	}

	private void command(String command) {
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
	}
}
