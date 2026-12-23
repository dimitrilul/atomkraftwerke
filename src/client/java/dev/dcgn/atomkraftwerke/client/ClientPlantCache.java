package dev.dcgn.atomkraftwerke.client;

import dev.dcgn.atomkraftwerke.networking.PlantHistoryPayload;
import dev.dcgn.atomkraftwerke.simulation.Measurement;
import dev.dcgn.atomkraftwerke.simulation.PlantSnapshot;
import dev.dcgn.atomkraftwerke.simulation.SimulationEngine;
import dev.dcgn.atomkraftwerke.simulation.TrendHistory;
import dev.dcgn.atomkraftwerke.simulation.server.PlantManager;
import org.jspecify.annotations.Nullable;

/**
 * Clientseitiger Datencache je Kraftwerksblock: aktueller und vorheriger Snapshot sowie Verlaufsdaten für
 * Trendkurven (siehe docs/project.md, Abschnitt 7.2). Renderer lesen nur von hier.
 */
public final class ClientPlantCache {
	/** Daten eines Kraftwerksblocks. */
	private static final class Plant {
		@Nullable PlantSnapshot current;
		@Nullable PlantSnapshot previous;
		final TrendHistory[] trends = new TrendHistory[SimulationEngine.TREND_MEASUREMENTS.length];
		double nextSampleTime = -1;
		long version;

		Plant() {
			for (int i = 0; i < trends.length; i++) {
				trends[i] = new TrendHistory(SimulationEngine.TREND_CAPACITY);
			}
		}

		void clearTrends() {
			for (TrendHistory t : trends) {
				t.clear();
			}
			nextSampleTime = -1;
		}
	}

	private static final Plant[] PLANTS = new Plant[PlantManager.PLANT_COUNT];

	static {
		for (int i = 0; i < PLANTS.length; i++) {
			PLANTS[i] = new Plant();
		}
	}

	private ClientPlantCache() {
	}

	private static Plant plant(int plantId) {
		return PLANTS[PlantManager.clampId(plantId)];
	}

	public static void accept(PlantSnapshot snapshot) {
		Plant p = plant(snapshot.plantId());
		PlantSnapshot current = p.current;
		if (current != null && snapshot.sequence() <= current.sequence() && snapshot.simulationTime() >= current.simulationTime()) {
			return;
		}
		if (current != null && snapshot.simulationTime() + 1e-6 < current.simulationTime()) {
			// Zeitsprung rückwärts (neue Welt): Verlauf verwerfen.
			p.clearTrends();
		}
		p.previous = current;
		p.current = snapshot;
		if (p.nextSampleTime < 0 || snapshot.simulationTime() >= p.nextSampleTime) {
			for (int i = 0; i < p.trends.length; i++) {
				p.trends[i].add(snapshot.get(SimulationEngine.TREND_MEASUREMENTS[i]));
			}
			p.nextSampleTime = Math.floor(snapshot.simulationTime()) + 1.0;
		}
		p.version++;
	}

	public static void acceptHistory(PlantHistoryPayload payload) {
		Plant p = plant(payload.plantId());
		for (int i = 0; i < p.trends.length && i < payload.series().length; i++) {
			p.trends[i].clear();
			for (float v : payload.series()[i]) {
				p.trends[i].add(v);
			}
		}
		p.version++;
	}

	/** Verwirft die Daten aller Blöcke (beim Verlassen der Welt). */
	public static void clear() {
		for (int i = 0; i < PLANTS.length; i++) {
			clear(i);
		}
	}

	public static void clear(int plantId) {
		Plant p = plant(plantId);
		p.current = null;
		p.previous = null;
		p.clearTrends();
		p.version++;
	}

	public static @Nullable PlantSnapshot current(int plantId) {
		return plant(plantId).current;
	}

	public static @Nullable PlantSnapshot previous(int plantId) {
		return plant(plantId).previous;
	}

	/** Zählt bei jeder Änderung hoch; Renderer bauen ihren Bildschirminhalt nur bei Änderungen neu auf. */
	public static long version(int plantId) {
		return plant(plantId).version;
	}

	public static @Nullable TrendHistory trend(int plantId, Measurement m) {
		Measurement[] ms = SimulationEngine.TREND_MEASUREMENTS;
		for (int i = 0; i < ms.length; i++) {
			if (ms[i] == m) {
				return plant(plantId).trends[i];
			}
		}
		return null;
	}
}
