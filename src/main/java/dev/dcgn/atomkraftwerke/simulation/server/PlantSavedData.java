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
 * Die ursprünglichen Felder gehören zu Block 1, die Felder mit „_2“ sind für Block 2 dazugekommen.
 */
public final class PlantSavedData extends SavedData {
	public static final Codec<PlantSavedData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.BYTE_BUFFER.optionalFieldOf("engine", ByteBuffer.allocate(0)).forGetter(d -> ByteBuffer.wrap(d.engineData)),
			Codec.BOOL.optionalFieldOf("rpv_formed", false).forGetter(d -> d.rpvFormed),
			Codec.LONG.listOf().optionalFieldOf("controllers", List.of()).forGetter(d -> d.controllers),
			BlockPos.CODEC.optionalFieldOf("demo_origin").forGetter(d -> Optional.ofNullable(d.demoOrigin)),
			Codec.INT.optionalFieldOf("demo_version", 0).forGetter(d -> d.demoVersion),
			RecordingBackup.CODEC.optionalFieldOf("recording_backup").forGetter(d -> Optional.ofNullable(d.recordingBackup)),
			Codec.BYTE_BUFFER.optionalFieldOf("engine_2", ByteBuffer.allocate(0)).forGetter(d -> ByteBuffer.wrap(d.engineData2)),
			Codec.LONG.listOf().optionalFieldOf("controllers_2", List.of()).forGetter(d -> d.controllers2)
	).apply(i, PlantSavedData::new));

	/**
	 * Der Datentyp „Befehlsspeicher“ wird nur für die Versionskennung genutzt; seine Datenkorrekturen
	 * berühren die eigenen Felder nicht.
	 */
	public static final SavedDataType<PlantSavedData> TYPE = new SavedDataType<>(
			Atomkraftwerke.id("plant"), PlantSavedData::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	private byte[] engineData;
	boolean rpvFormed;
	private List<Long> controllers;
	private byte[] engineData2;
	private List<Long> controllers2;
	/** Ursprung und Bauversion der zuletzt gebauten Demonstrationsanlage. */
	@Nullable BlockPos demoOrigin;
	int demoVersion;
	/** Nur während einer Videoaufnahme gesetzt; nach einem Absturz wird daraus wiederhergestellt. */
	@Nullable RecordingBackup recordingBackup;

	public PlantSavedData() {
		this(ByteBuffer.allocate(0), false, List.of(), Optional.empty(), 0, Optional.empty(), ByteBuffer.allocate(0), List.of());
	}

	private PlantSavedData(ByteBuffer engine, boolean rpvFormed, List<Long> controllers,
			Optional<BlockPos> demoOrigin, int demoVersion, Optional<RecordingBackup> recordingBackup,
			ByteBuffer engine2, List<Long> controllers2) {
		this.engineData = bytes(engine);
		this.engineData2 = bytes(engine2);
		this.controllers2 = List.copyOf(controllers2);
		this.rpvFormed = rpvFormed;
		this.controllers = List.copyOf(controllers);
		this.demoOrigin = demoOrigin.orElse(null);
		this.demoVersion = demoVersion;
		this.recordingBackup = recordingBackup.orElse(null);
	}

	private static byte[] bytes(ByteBuffer buffer) {
		byte[] bytes = new byte[buffer.remaining()];
		buffer.duplicate().get(bytes);
		return bytes;
	}

	byte[] engineData(int plantId) {
		return plantId == 0 ? engineData : engineData2;
	}

	List<Long> controllers(int plantId) {
		return plantId == 0 ? controllers : controllers2;
	}

	void setPlant(int plantId, byte[] engine, List<Long> formed) {
		if (plantId == 0) {
			engineData = engine;
			controllers = formed;
		} else {
			engineData2 = engine;
			controllers2 = formed;
		}
		setDirty();
	}
}
