package dev.dcgn.atomkraftwerke.client;

import dev.dcgn.atomkraftwerke.blockentity.SteamOutletBlockEntity;
import dev.dcgn.atomkraftwerke.client.rendering.ControlDeskRenderer;
import dev.dcgn.atomkraftwerke.client.rendering.MonitorBlockEntityRenderer;
import dev.dcgn.atomkraftwerke.client.rendering.SteamParticle;
import dev.dcgn.atomkraftwerke.client.video.VideoRecorder;
import dev.dcgn.atomkraftwerke.networking.PlantHistoryPayload;
import dev.dcgn.atomkraftwerke.networking.PlantSnapshotPayload;
import dev.dcgn.atomkraftwerke.networking.StartVideoPayload;
import dev.dcgn.atomkraftwerke.registry.ModBlockEntities;
import dev.dcgn.atomkraftwerke.registry.ModParticles;
import dev.dcgn.atomkraftwerke.simulation.Measurement;
import dev.dcgn.atomkraftwerke.simulation.PlantSnapshot;
import dev.dcgn.atomkraftwerke.simulation.server.PlantManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

/** Einstiegspunkt auf dem Client: Netzwerkempfang, Datencache und Monitor-Renderer. */
public class AtomkraftwerkeClient implements ClientModInitializer {
	/** Dampfmenge am Kühlturm: Abwärme bezogen auf den Nennbetrieb (rund 2000 MW). */
	private static double steamIntensity(int plantId) {
		if (plantId != PlantManager.PLANT_ID && VideoRecorder.isActive()) {
			// Block 2 steht während der Aufnahme still; voller Dampf hält das Video wiederholbar.
			return 1;
		}
		PlantSnapshot s = ClientPlantCache.current(plantId);
		return s == null ? 0 : Math.max(0, Math.min(1, s.get(Measurement.HEAT_REJECTION) / 2000));
	}

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(PlantSnapshotPayload.TYPE,
				(payload, context) -> {
					// Während der Aufnahme liefert der Recorder die Werte; verspätete Pakete zeigen noch die alte Anlage.
					if (!VideoRecorder.isActive()) {
						ClientPlantCache.accept(payload.snapshot());
					}
				});
		ClientPlayNetworking.registerGlobalReceiver(PlantHistoryPayload.TYPE,
				(payload, context) -> {
					if (!VideoRecorder.isActive()) {
						ClientPlantCache.acceptHistory(payload);
					}
				});
		ClientPlayNetworking.registerGlobalReceiver(StartVideoPayload.TYPE,
				(payload, context) -> VideoRecorder.start(payload.scene()));
		ParticleProviderRegistry.getInstance().register(ModParticles.STEAM, sprites ->
				(type, level, x, y, z, xd, yd, zd, random) -> new SteamParticle(level, x, y, z, yd, sprites, random));
		SteamOutletBlockEntity.intensity = AtomkraftwerkeClient::steamIntensity;
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			VideoRecorder.onDisconnect();
			ClientPlantCache.clear();
		}));
		BlockEntityRendererRegistry.register(ModBlockEntities.MONITOR, MonitorBlockEntityRenderer::new);
		BlockEntityRendererRegistry.register(ModBlockEntities.CONTROL_DESK, ControlDeskRenderer::new);
	}
}
