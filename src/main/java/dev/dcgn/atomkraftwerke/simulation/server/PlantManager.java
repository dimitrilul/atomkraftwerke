package dev.dcgn.atomkraftwerke.simulation.server;

import dev.dcgn.atomkraftwerke.Atomkraftwerke;
import dev.dcgn.atomkraftwerke.alarms.AlarmInstance;
import dev.dcgn.atomkraftwerke.networking.PlantHistoryPayload;
import dev.dcgn.atomkraftwerke.networking.PlantSnapshotPayload;
import dev.dcgn.atomkraftwerke.simulation.ControlCommand;
import dev.dcgn.atomkraftwerke.simulation.PlantSnapshot;
import dev.dcgn.atomkraftwerke.simulation.SimulationEngine;
import dev.dcgn.atomkraftwerke.simulation.SimulationParameters;
import dev.dcgn.atomkraftwerke.simulation.PlantState;
import dev.dcgn.atomkraftwerke.video.RecordingBackup;
import dev.dcgn.atomkraftwerke.video.RecordingSession;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Verbindet Simulationskern und Minecraft: hält die (einzige) Anlage der Welt, ruft die Simulation
 * im Server-Tick auf, speichert den Zustand und verteilt Snapshots (siehe docs/project.md, Abschnitt 14.3).
 */
public final class PlantManager {
	/** Eine Anlage pro Welt (Entscheidung E9); das Datenmodell trägt trotzdem eine Anlagen-ID. */
	public static final int PLANT_ID = 0;
	private static final int SIMULATION_INTERVAL_TICKS = 2;
	private static final int SNAPSHOT_INTERVAL_TICKS = 5;
	private static final int SAVE_INTERVAL_TICKS = 20;

	private static PlantManager instance;

	private final MinecraftServer server;
	private final PlantSavedData data;
	private SimulationEngine engine;
	private final Set<Long> formedControllers = new HashSet<>();
	/** Während einer Videoaufnahme: die eigentliche Anlage der Welt. */
	private @Nullable SimulationEngine stateBeforeRecording;
	private long sequence;
	private int tickCounter;

	private PlantManager(MinecraftServer server) {
		this.server = server;
		this.data = server.getDataStorage().computeIfAbsent(PlantSavedData.TYPE);
		SimulationParameters params = SimulationParameters.defaults();
		SimulationEngine loaded = null;
		if (data.engineData.length > 0) {
			try {
				loaded = SimulationEngine.load(params, data.engineData);
			} catch (IOException | RuntimeException e) {
				Atomkraftwerke.LOGGER.error("Anlagenzustand konnte nicht geladen werden, starte im Nennbetrieb", e);
			}
		}
		this.engine = loaded != null ? loaded : new SimulationEngine(params, PlantState.nominal(params));
		this.engine.setLogger(Atomkraftwerke.LOGGER::warn);
		this.formedControllers.addAll(data.controllers);
		this.engine.setRpvFormed(!formedControllers.isEmpty());
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> instance = new PlantManager(server));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			if (instance != null) {
				RecordingSession.abort();
				instance.writeData();
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> instance = null);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (instance != null && instance.server == server) {
				instance.tick();
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			if (instance != null) {
				instance.sendInitial(handler.getPlayer());
			}
		});
	}

	public static PlantManager get(MinecraftServer server) {
		if (instance == null || instance.server != server) {
			instance = new PlantManager(server);
		}
		return instance;
	}

	public SimulationEngine engine() {
		return engine;
	}

	public void submit(ControlCommand command) {
		engine.submit(command);
	}

	/** Wendet einen Befehl sofort an (nur Server-Thread) und meldet, ob er angenommen wurde. */
	public boolean perform(ControlCommand command) {
		return engine.apply(command);
	}

	// --- Demonstrationsanlage ----------------------------------------------------------------

	public @Nullable BlockPos demoOrigin() {
		return data.demoOrigin;
	}

	public int demoVersion() {
		return data.demoVersion;
	}

	public void setDemo(BlockPos origin, int version) {
		data.demoOrigin = origin.immutable();
		data.demoVersion = version;
		data.setDirty();
	}

	// --- Videoaufnahme -----------------------------------------------------------------------

	/**
	 * Übergibt die Zeitsteuerung an die Videoaufnahme: Der eigene Takt, das Speichern und das Verteilen von
	 * Snapshots ruhen, bis {@link #endRecording()} den vorherigen Anlagenzustand wiederherstellt.
	 */
	public void beginRecording() {
		if (stateBeforeRecording == null) {
			writeData();
			stateBeforeRecording = engine;
		}
		resetForRecording();
	}

	/** Neuer Nennbetrieb für den Anfang einer Szene. */
	public void resetForRecording() {
		SimulationParameters params = SimulationParameters.defaults();
		engine = new SimulationEngine(params, PlantState.nominal(params));
		engine.setLogger(Atomkraftwerke.LOGGER::info);
	}

	public void endRecording() {
		if (stateBeforeRecording != null) {
			engine = stateBeforeRecording;
			stateBeforeRecording = null;
			engine.setRpvFormed(!formedControllers.isEmpty());
			broadcastSnapshot();
			broadcastHistory();
		}
	}

	public boolean isRecording() {
		return stateBeforeRecording != null;
	}

	/** Merkt sich den Zustand vor der Aufnahme im Weltspeicher; {@code null} nach dem Wiederherstellen. */
	public void setRecordingBackup(@Nullable RecordingBackup backup) {
		data.recordingBackup = backup;
		data.setDirty();
	}

	/** Wurde das Spiel während einer Aufnahme beendet oder ist es abgestürzt, wird die Aufnahme hier zurückgenommen. */
	private void restoreAfterCrash() {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (server.isSingleplayerOwner(player.nameAndId())) {
				Atomkraftwerke.LOGGER.info("Unterbrochene Videoaufnahme: Zustand davor wird wiederhergestellt");
				data.recordingBackup.restore(player);
				setRecordingBackup(null);
				return;
			}
		}
	}

	/** Meldung eines RDB-Controllers über seinen Multiblock-Zustand. */
	public void reportReactorVessel(BlockPos controller, boolean formed) {
		boolean changed = formed ? formedControllers.add(controller.asLong()) : formedControllers.remove(controller.asLong());
		if (changed && isRecording()) {
			return;
		}
		if (changed) {
			engine.setRpvFormed(!formedControllers.isEmpty());
			writeData();
		}
	}

	private void tick() {
		if (isRecording()) {
			return;
		}
		if (data.recordingBackup != null) {
			restoreAfterCrash();
		}
		tickCounter++;
		if (tickCounter % SIMULATION_INTERVAL_TICKS == 0) {
			engine.tick(SIMULATION_INTERVAL_TICKS / 20.0);
		}
		List<AlarmInstance> events = engine.alarms().drainEvents();
		if (!events.isEmpty() || tickCounter % SNAPSHOT_INTERVAL_TICKS == 0) {
			// Alarmereignisse werden sofort mit einem vollständigen Snapshot übertragen.
			broadcastSnapshot();
		}
		if (tickCounter % SAVE_INTERVAL_TICKS == 0) {
			writeData();
		}
	}

	private void writeData() {
		if (isRecording()) {
			return;
		}
		data.engineData = engine.save();
		data.rpvFormed = engine.rpvFormed();
		data.controllers = new ArrayList<>(formedControllers);
		data.setDirty();
	}

	public PlantSnapshot snapshot() {
		return engine.snapshot(PLANT_ID, ++sequence);
	}

	private void broadcastSnapshot() {
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		if (players.isEmpty()) {
			return;
		}
		PlantSnapshotPayload payload = new PlantSnapshotPayload(snapshot());
		for (ServerPlayer player : players) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	private void sendInitial(ServerPlayer player) {
		ServerPlayNetworking.send(player, new PlantSnapshotPayload(snapshot()));
		ServerPlayNetworking.send(player, PlantHistoryPayload.of(PLANT_ID, engine));
	}

	/** Sendet allen Spielern den aktuellen Verlauf, z. B. nach einem Szenario-Reset. */
	public void broadcastHistory() {
		PlantHistoryPayload payload = PlantHistoryPayload.of(PLANT_ID, engine);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerPlayNetworking.send(player, payload);
		}
	}
}
