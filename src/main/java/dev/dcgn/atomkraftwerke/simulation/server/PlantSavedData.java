package dev.dcgn.atomkraftwerke.simulation.server;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.dcgn.atomkraftwerke.Atomkraftwerke;
import dev.dcgn.atomkraftwerke.video.RecordingBackup;
import net.minecraft.core.BlockPos;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import org.jspecify.annotations.Nullable;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Optional;

/**
 * Persistenter Weltspeicher der Anlage (Variante A aus docs/project.md, Abschnitt 12.2).
 * Der Simulationszustand liegt als versioniertes Byte-Format vor, das der Simulationskern selbst schreibt.
 */
public final class PlantSavedData extends SavedData {
	public static final Codec<PlantSavedData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.BYTE_BUFFER.optionalFieldOf("engine", ByteBuffer.allocate(0)).forGetter(d -> ByteBuffer.wrap(d.engineData)),
			Codec.BOOL.optionalFieldOf("rpv_formed", false).forGetter(d -> d.rpvFormed),
			Codec.LONG.listOf().optionalFieldOf("controllers", List.of()).forGetter(d -> d.controllers),
			BlockPos.CODEC.optionalFieldOf("demo_origin").forGetter(d -> Optional.ofNullable(d.demoOrigin)),
			Codec.INT.optionalFieldOf("demo_version", 0).forGetter(d -> d.demoVersion),
			RecordingBackup.CODEC.optionalFieldOf("recording_backup").forGetter(d -> Optional.ofNullable(d.recordingBackup))
	).apply(i, PlantSavedData::new));

	/**
	 * Der Datentyp „Befehlsspeicher“ wird nur für die Versionskennung genutzt; seine Datenkorrekturen
	 * berühren die eigenen Felder nicht.
	 */
	public static final SavedDataType<PlantSavedData> TYPE = new SavedDataType<>(
			Atomkraftwerke.id("plant"), PlantSavedData::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	byte[] engineData;
	boolean rpvFormed;
	List<Long> controllers;
	/** Ursprung und Bauversion der zuletzt gebauten Demonstrationsanlage. */
	@Nullable BlockPos demoOrigin;
	int demoVersion;
	/** Nur während einer Videoaufnahme gesetzt; nach einem Absturz wird daraus wiederhergestellt. */
	@Nullable RecordingBackup recordingBackup;

	public PlantSavedData() {
		this(ByteBuffer.allocate(0), false, List.of(), Optional.empty(), 0, Optional.empty());
	}

	private PlantSavedData(ByteBuffer engine, boolean rpvFormed, List<Long> controllers,
			Optional<BlockPos> demoOrigin, int demoVersion, Optional<RecordingBackup> recordingBackup) {
		byte[] bytes = new byte[engine.remaining()];
		engine.duplicate().get(bytes);
		this.engineData = bytes;
		this.rpvFormed = rpvFormed;
		this.controllers = List.copyOf(controllers);
		this.demoOrigin = demoOrigin.orElse(null);
		this.demoVersion = demoVersion;
		this.recordingBackup = recordingBackup.orElse(null);
	}
}
