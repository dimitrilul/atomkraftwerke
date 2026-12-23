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
 * Verbindet Simulationskern und Minecraft: hält die beiden Kraftwerksblöcke der Welt (Anlagen-ID 0 = Block 1,
 * 1 = Block 2), ruft die Simulation im Server-Tick auf, speichert den Zustand und verteilt Snapshots
 * (siehe docs/project.md, Abschnitt 14.3). Methoden ohne Anlagen-ID meinen Block 1.
 */
public final class PlantManager {
	/** Anlagen-ID von Block 1; nur er erscheint im Video. */
	public static final int PLANT_ID = 0;
	public static final int PLANT_COUNT = 2;
	private static final int SIMULATION_INTERVAL_TICKS = 2;
	private static final int SNAPSHOT_INTERVAL_TICKS = 5;
	private static final int SAVE_INTERVAL_TICKS = 20;

	private static PlantManager instance;

	/** Zustand eines Kraftwerksblocks. */
	private static final class Plant {
		SimulationEngine engine;
		final Set<Long> formedControllers = new HashSet<>();
		long sequence;
		/**
		 * Block 2 ruht im Nennbetrieb, bis sein Reaktordruckbehälter gebildet oder er bedient wird. Sonst hätte er
		 * in Welten ohne zweite Anlage schon die Stäbe eingefahren, bevor er gebaut ist.
		 */
		boolean active;
	}

	private final MinecraftServer server;
	private final PlantSavedData data;
	private final Plant[] plants = new Plant[PLANT_COUNT];
	/** Während einer Videoaufnahme: die eigentliche Anlage von Block 1. */
	private @Nullable SimulationEngine stateBeforeRecording;
	private int tickCounter;

	private PlantManager(MinecraftServer server) {
		this.server = server;
		this.data = server.getDataStorage().computeIfAbsent(PlantSavedData.TYPE);
		for (int id = 0; id < PLANT_COUNT; id++) {
			plants[id] = loadPlant(id);
		}
	}

	private Plant loadPlant(int id) {
		SimulationParameters params = SimulationParameters.defaults();
		byte[] bytes = data.engineData(id);
		SimulationEngine loaded = null;
		if (bytes.length > 0) {
			try {
				loaded = SimulationEngine.load(params, bytes);
			} catch (IOException | RuntimeException e) {
				Atomkraftwerke.LOGGER.error("Anlagenzustand von Block {} konnte nicht geladen werden, starte im Nennbetrieb", id + 1, e);
			}
		}
		Plant plant = new Plant();
		plant.engine = loaded != null ? loaded : new SimulationEngine(params, PlantState.nominal(params));
		plant.engine.setLogger(Atomkraftwerke.LOGGER::warn);
		plant.formedControllers.addAll(data.controllers(id));
		plant.engine.setRpvFormed(!plant.formedControllers.isEmpty());
		plant.active = id == PLANT_ID || bytes.length > 0 || !plant.formedControllers.isEmpty();
		return plant;
	}

	/** Begrenzt eine Anlagen-ID auf die vorhandenen Kraftwerksblöcke. */
	public static int clampId(int plantId) {
		return Math.max(0, Math.min(PLANT_COUNT - 1, plantId));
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
		return engine(PLANT_ID);
	}

	public SimulationEngine engine(int plantId) {
		return plants[clampId(plantId)].engine;
	}

	public void submit(ControlCommand command) {
		submit(PLANT_ID, command);
	}

	public void submit(int plantId, ControlCommand command) {
		Plant plant = plants[clampId(plantId)];
		plant.active = true;
		plant.engine.submit(command);
	}

	/** Wendet einen Befehl sofort an (nur Server-Thread) und meldet, ob er angenommen wurde. */
	public boolean perform(ControlCommand command) {
		return perform(PLANT_ID, command);
	}

	public boolean perform(int plantId, ControlCommand command) {
		Plant plant = plants[clampId(plantId)];
		plant.active = true;
		return plant.engine.apply(command);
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
	 * Snapshots ruhen, bis {@link #endRecording()} den vorherigen Anlagenzustand wiederherstellt. Aufgenommen
	 * wird nur Block 1; Block 2 steht so lange still.
	 */
	public void beginRecording() {
		if (stateBeforeRecording == null) {
			writeData();
			stateBeforeRecording = engine();
		}
		resetForRecording();
	}

	/** Neuer Nennbetrieb für den Anfang einer Szene. */
	public void resetForRecording() {
		SimulationParameters params = SimulationParameters.defaults();
		SimulationEngine engine = new SimulationEngine(params, PlantState.nominal(params));
		plants[PLANT_ID].engine = engine;
		engine.setLogger(Atomkraftwerke.LOGGER::info);
	}

	public void endRecording() {
		if (stateBeforeRecording != null) {
			plants[PLANT_ID].engine = stateBeforeRecording;
			stateBeforeRecording = null;
			for (int id = 0; id < PLANT_COUNT; id++) {
				plants[id].engine.setRpvFormed(!plants[id].formedControllers.isEmpty());
				broadcastSnapshot(id);
				broadcastHistory(id);
			}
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

	/**
	 * Meldung eines RDB-Controllers über seinen Multiblock-Zustand. Ein Controller zählt nur zu einem Block; nach
	 * einem Wechsel wird er beim bisherigen ausgetragen.
	 */
	public void reportReactorVessel(int plantId, BlockPos controller, boolean formed) {
		boolean anyChanged = false;
		for (int id = 0; id < PLANT_COUNT; id++) {
			Plant plant = plants[id];
			boolean member = formed && id == clampId(plantId);
			boolean changed = member ? plant.formedControllers.add(controller.asLong())
					: plant.formedControllers.remove(controller.asLong());
			if (!changed) {
				continue;
			}
			anyChanged = true;
			plant.active |= member;
			// Während der Aufnahme übernimmt endRecording() den Stand.
			if (!isRecording()) {
				plant.engine.setRpvFormed(!plant.formedControllers.isEmpty());
			}
		}
		if (anyChanged) {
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
		for (int id = 0; id < PLANT_COUNT; id++) {
			Plant plant = plants[id];
			if (plant.active && tickCounter % SIMULATION_INTERVAL_TICKS == 0) {
				plant.engine.tick(SIMULATION_INTERVAL_TICKS / 20.0);
			}
			List<AlarmInstance> events = plant.engine.alarms().drainEvents();
			if (!events.isEmpty() || tickCounter % SNAPSHOT_INTERVAL_TICKS == 0) {
				// Alarmereignisse werden sofort mit einem vollständigen Snapshot übertragen.
				broadcastSnapshot(id);
			}
		}
		if (tickCounter % SAVE_INTERVAL_TICKS == 0) {
			writeData();
		}
	}

	private void writeData() {
		if (isRecording()) {
			return;
		}
		for (int id = 0; id < PLANT_COUNT; id++) {
			Plant plant = plants[id];
			data.setPlant(id, plant.active ? plant.engine.save() : new byte[0], new ArrayList<>(plant.formedControllers));
		}
		data.rpvFormed = engine().rpvFormed();
		data.setDirty();
	}

	public PlantSnapshot snapshot() {
		return snapshot(PLANT_ID);
	}

	public PlantSnapshot snapshot(int plantId) {
		int id = clampId(plantId);
		return plants[id].engine.snapshot(id, ++plants[id].sequence);
	}

	private void broadcastSnapshot(int plantId) {
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		if (players.isEmpty()) {
			return;
		}
		PlantSnapshotPayload payload = new PlantSnapshotPayload(snapshot(plantId));
		for (ServerPlayer player : players) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	private void sendInitial(ServerPlayer player) {
		for (int id = 0; id < PLANT_COUNT; id++) {
			ServerPlayNetworking.send(player, new PlantSnapshotPayload(snapshot(id)));
			ServerPlayNetworking.send(player, PlantHistoryPayload.of(id, engine(id)));
		}
	}

	/** Sendet allen Spielern den aktuellen Verlauf, z. B. nach einem Szenario-Reset. */
	public void broadcastHistory() {
		broadcastHistory(PLANT_ID);
	}

	public void broadcastHistory(int plantId) {
		PlantHistoryPayload payload = PlantHistoryPayload.of(clampId(plantId), engine(plantId));
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerPlayNetworking.send(player, payload);
		}
	}
}
