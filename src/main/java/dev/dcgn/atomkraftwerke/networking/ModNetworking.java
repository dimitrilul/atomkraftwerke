package dev.dcgn.atomkraftwerke.networking;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/** Registrierung der Netzwerkpakete. */
public final class ModNetworking {
	private ModNetworking() {
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(PlantSnapshotPayload.TYPE, PlantSnapshotPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(PlantHistoryPayload.TYPE, PlantHistoryPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(StartVideoPayload.TYPE, StartVideoPayload.CODEC);
	}
}
