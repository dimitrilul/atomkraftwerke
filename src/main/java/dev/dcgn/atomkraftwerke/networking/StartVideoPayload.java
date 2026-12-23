package dev.dcgn.atomkraftwerke.networking;

import dev.dcgn.atomkraftwerke.Atomkraftwerke;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Auftrag an den Client, das Erklärvideo aufzunehmen. {@code scene}: Szenennummer oder 0 für alle. */
public record StartVideoPayload(int scene) implements CustomPacketPayload {
	public static final Type<StartVideoPayload> TYPE = new Type<>(Atomkraftwerke.id("start_video"));
	public static final StreamCodec<FriendlyByteBuf, StartVideoPayload> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeVarInt(p.scene), buf -> new StartVideoPayload(buf.readVarInt()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
