package dev.dcgn.atomkraftwerke.demo;

import dev.dcgn.atomkraftwerke.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.ArrayList;
import java.util.List;

/** Nebengebäude beider Kraftwerksblöcke: Schaltanlage mit Freileitung, Notstromdiesel und Zwischenlager. */
final class PowerBuildings extends BuildArea {
	/** z-Lagen der drei Außenleiter der Freileitung. */
	private static final int[] PHASES = {-66, -62, -58};

	/** Gitter und Isolatoren, deren Verbindungen erst am Schluss berechnet werden. */
	private final List<BlockPos> joints = new ArrayList<>();

	private PowerBuildings(ServerLevel level, BlockPos origin) {
		super(level, origin, 0);
	}

	static void build(ServerLevel level, BlockPos origin) {
		PowerBuildings b = new PowerBuildings(level, origin);
		b.switchyard();
		b.dieselBuilding();
		b.caskStorage();
		b.connect();
	}

	// --- Schaltanlage und Freileitung ----------------------------------------------------------

	/** Umspannung und Freileitung zwischen den Maschinenhäusern. */
	private void switchyard() {
		// Die Masten ragen über den sonst geräumten Bereich hinaus.
		fill(8, 0, -74, 38, 20, -46, Blocks.AIR);
		fill(39, 0, -69, 68, 20, -55, Blocks.AIR);
		// Kiesfläche, Anschluss an die Querstraße und niedriger Zaun mit Tor im Westen
		fill(8, -1, -74, 38, -1, -46, Blocks.GRAVEL);
		fill(7, -1, -64, 7, -1, -60, Blocks.SMOOTH_STONE);
		for (int x = 8; x <= 38; x++) {
			yardFence(x, -74, (x - 8) % 6 == 0);
			yardFence(x, -46, (x - 8) % 6 == 0);
		}
		for (int z = -73; z <= -47; z++) {
			if (z < -64 || z > -60) {
				yardFence(8, z, z == -65 || z == -59 || (z + 74) % 7 == 0);
			}
			yardFence(38, z, (z + 74) % 7 == 0);
		}

		// Maschinentransformatoren: Oberspannung zur Sammelschiene, Unterspannung zum Maschinenhaus
		transformer(-50, -48, -43);
		transformer(-70, -72, -77);

		// Sammelschiene auf Portalen
		for (int x = 19; x <= 23; x += 2) {
			wire(x, 5, -69, -51, Direction.Axis.Z);
		}
		for (int z : new int[]{-68, -54}) {
			fill(17, 0, z, 17, 4, z, Blocks.IRON_BLOCK);
			fill(25, 0, z, 25, 4, z, Blocks.IRON_BLOCK);
			for (int x = 18; x <= 24; x++) {
				bars(x, 4, z);
			}
			for (int x = 19; x <= 23; x += 2) {
				insulators(x, 5, 5, z);
			}
		}

		// Endportal im Osten: unten Stützisolatoren, oben hängen die Abgänge zur Freileitung
		fill(36, 0, -68, 36, 14, -68, Blocks.IRON_BLOCK);
		fill(36, 0, -56, 36, 14, -56, Blocks.IRON_BLOCK);
		for (int z = -67; z <= -57; z++) {
			bars(36, 6, z);
			bars(36, 14, z);
		}

		// Abzweige mit Leistungsschaltern und Trennern, dann hinauf zur Freileitung
		for (int i = 0; i < PHASES.length; i++) {
			int bus = 19 + 2 * i;
			int z = PHASES[i];
			insulators(bus, 5, 7, z);
			wire(bus + 1, 7, z, 35, Direction.Axis.X);
			set(29, 0, z, facing(ModBlocks.SWITCHGEAR, Direction.WEST));
			set(29, 1, z, facing(ModBlocks.SWITCHGEAR, Direction.WEST));
			insulators(29, 2, 7, z);
			set(33, 0, z, Blocks.POLISHED_ANDESITE);
			insulators(33, 1, 7, z);
			insulators(36, 7, 7, z);
			for (int y = 8; y <= 12; y++) {
				set(36, y, z, chain(Direction.Axis.Y));
			}
			insulators(36, 13, 13, z);
			wire(37, 13, z, 63, Direction.Axis.X);
			insulators(64, 13, 13, z);
		}
		pylon(45);
		pylon(64);

		for (int x : new int[]{10, 34}) {
			for (int z : new int[]{-72, -48}) {
				fill(x, 0, z, x, 3, z, Blocks.ANDESITE_WALL);
				set(x, 4, z, Blocks.SEA_LANTERN);
			}
		}
	}

	/** Transformator mit Brandwänden; hv und lv sind die Reihen der Durchführungen, end die Wand des Maschinenhauses. */
	private void transformer(int hv, int lv, int end) {
		int z1 = Math.min(hv, lv);
		int z2 = Math.max(hv, lv);
		Direction front = lv > hv ? Direction.SOUTH : Direction.NORTH;
		fill(18, -1, z1 - 1, 24, -1, z2 + 1, Blocks.SMOOTH_STONE);
		fill(17, -1, z1 - 1, 17, 3, z2 + 1, Blocks.LIGHT_GRAY_CONCRETE);
		fill(25, -1, z1 - 1, 25, 3, z2 + 1, Blocks.LIGHT_GRAY_CONCRETE);
		fill(19, 0, z1, 23, 1, z2, facing(ModBlocks.TRANSFORMER, front));
		int from = Math.min(lv + front.getStepZ(), end);
		int to = Math.max(lv + front.getStepZ(), end);
		for (int x = 19; x <= 23; x += 2) {
			insulators(x, 2, 5, hv);
			insulators(x, 2, 3, lv);
			fill(x, 3, from, x, 3, to, chain(Direction.Axis.Z));
		}
	}

	/** Gittermast, 19 hoch: unten breit, oben schmal; die Mitte bleibt für den mittleren Leiter frei. */
	private void pylon(int x) {
		int z = -62;
		for (int dx = -2; dx <= 2; dx += 4) {
			for (int dz = -2; dz <= 2; dz += 4) {
				set(x + dx, -1, z + dz, Blocks.SMOOTH_STONE);
				for (int y = 0; y < 7; y++) {
					bars(x + dx, y, z + dz);
				}
			}
		}
		ring(x, 3, z, 2);
		ring(x, 7, z, 2);
		ring(x, 7, z, 1);
		for (int y = 8; y <= 17; y++) {
			for (int dx = -1; dx <= 1; dx += 2) {
				for (int dz = -1; dz <= 1; dz += 2) {
					bars(x + dx, y, z + dz);
				}
			}
		}
		ring(x, 10, z, 1);
		ring(x, 15, z, 1);
		ring(x, 17, z, 1);
		bars(x, 17, z);
		bars(x, 18, z);
		// Querträger mit hängenden Isolatoren
		for (int dz = -5; dz <= 5; dz++) {
			bars(x, 15, z + dz);
		}
		for (int phase : PHASES) {
			insulators(x, 13, 14, phase);
		}
	}

	private void ring(int x, int y, int z, int r) {
		for (int i = -r; i <= r; i++) {
			bars(x + i, y, z - r);
			bars(x + i, y, z + r);
			bars(x - r, y, z + i);
			bars(x + r, y, z + i);
		}
	}

	private void yardFence(int x, int z, boolean post) {
		if (post) {
			fill(x, 0, z, x, 1, z, Blocks.POLISHED_ANDESITE);
		} else {
			bars(x, 0, z);
			bars(x, 1, z);
		}
	}

	private void bars(int x, int y, int z) {
		set(x, y, z, Blocks.IRON_BARS);
		joints.add(at(x, y, z));
	}

	private void insulators(int x, int y1, int y2, int z) {
		for (int y = y1; y <= y2; y++) {
			set(x, y, z, ModBlocks.INSULATOR);
			joints.add(at(x, y, z));
		}
	}

	private BlockState chain(Direction.Axis axis) {
		return Blocks.IRON_CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, axis);
	}

	/** Gerades Leiterseil von (x, y, z) bis zur Koordinate end entlang der Achse; Isolatoren dazwischen kommen später. */
	private void wire(int x, int y, int z, int end, Direction.Axis axis) {
		if (axis == Direction.Axis.X) {
			fill(x, y, z, end, y, z, chain(axis));
		} else {
			fill(x, y, z, x, y, end, chain(axis));
		}
	}

	private void connect() {
		for (BlockPos pos : joints) {
			BlockState state = level.getBlockState(pos);
			level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_CLIENTS);
		}
	}

	// --- Notstromdiesel ------------------------------------------------------------------------

	/** Notstromdiesel: versorgen die Kühlpumpen, wenn das Netz ausfällt. */
	private void dieselBuilding() {
		fill(-57, 8, -47, -41, 14, -27, Blocks.AIR);
		hollowBox(-57, -1, -47, -41, 7, -27, Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_STONE, Blocks.GRAY_CONCRETE);
		// Fensterbänder rundum
		fill(-54, 2, -47, -44, 4, -47, Blocks.GLASS);
		fill(-54, 2, -27, -44, 4, -27, Blocks.GLASS);
		for (int x : new int[]{-57, -41}) {
			fill(x, 2, -45, x, 4, -40, Blocks.GLASS);
			fill(x, 2, -34, x, 4, -29, Blocks.GLASS);
		}
		for (int x = -54; x <= -44; x += 5) {
			for (int z = -45; z <= -29; z += 4) {
				set(x, 7, z, Blocks.SEA_LANTERN);
			}
		}
		// Offene Doppeltür im Osten und Weg zur Werksstraße
		door(-41, -38, DoorHingeSide.LEFT);
		door(-41, -37, DoorHingeSide.RIGHT);
		fill(-40, -1, -39, -38, -1, -36, Blocks.SMOOTH_STONE);

		// Vier Aggregate mit Abgaskaminen durch das Dach
		for (int z : new int[]{-44, -40, -35, -31}) {
			fill(-55, -1, z, -49, -1, z + 1, Blocks.GRAY_CONCRETE);
			fill(-54, 0, z, -50, 0, z + 1, facing(ModBlocks.DIESEL_GENERATOR, Direction.EAST));
			fill(-53, 1, z, -51, 1, z + 1, facing(ModBlocks.DIESEL_GENERATOR, Direction.EAST));
			fill(-53, 2, z, -53, 9, z, pipe(ModBlocks.PIPE, Direction.Axis.Y));
			set(-53, 10, z, Blocks.COBBLED_DEEPSLATE_WALL);
		}
		// Tagestank auf Stützen mit Brennstoffleitung
		for (int x : new int[]{-45, -43}) {
			set(x, 0, -31, Blocks.ANDESITE_WALL);
			set(x, 0, -29, Blocks.ANDESITE_WALL);
		}
		fill(-45, 1, -31, -43, 2, -29, Blocks.IRON_BLOCK);
		fill(-49, 1, -30, -46, 1, -30, pipe(ModBlocks.PIPE, Direction.Axis.X));
		set(-50, 1, -30, facing(ModBlocks.DIESEL_GENERATOR, Direction.EAST));
	}

	/** Offene Eisentür in der Ostwand. */
	private void door(int x, int z, DoorHingeSide hinge) {
		BlockState door = Blocks.IRON_DOOR.defaultBlockState()
				.setValue(DoorBlock.FACING, Direction.WEST).setValue(DoorBlock.HINGE, hinge).setValue(DoorBlock.OPEN, true);
		set(x, 0, z, door);
		set(x, 1, z, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
	}

	// --- Zwischenlager -------------------------------------------------------------------------

	/** Zwischenlager für abgebrannte Brennelemente in Behältern. */
	private void caskStorage() {
		fill(-57, 11, -101, -41, 14, -70, Blocks.AIR);
		// Zwei Blöcke dicke Wände
		hollowBox(-57, -1, -101, -41, 10, -70, Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_STONE, Blocks.GRAY_CONCRETE);
		for (int y = 0; y <= 9; y++) {
			fill(-56, y, -100, -56, y, -71, Blocks.LIGHT_GRAY_CONCRETE);
			fill(-42, y, -100, -42, y, -71, Blocks.LIGHT_GRAY_CONCRETE);
			fill(-55, y, -100, -43, y, -100, Blocks.LIGHT_GRAY_CONCRETE);
			fill(-55, y, -71, -43, y, -71, Blocks.LIGHT_GRAY_CONCRETE);
		}
		// Lüftung: Zuluft unten, Abluft oben, außen mit Gitter (Naturzug kühlt die Behälter)
		for (int z = -97; z <= -73; z += 4) {
			if (z < -89 || z > -81) {
				vent(-57, -56, 0, z);
				vent(-41, -42, 0, z);
			}
			vent(-57, -56, 8, z);
			vent(-41, -42, 8, z);
		}

		// Behälter in Reihen mit weitem Abstand
		for (int x : new int[]{-53, -49, -45}) {
			for (int z : new int[]{-97, -93, -89, -81, -77, -74}) {
				set(x, -1, z, Blocks.GRAY_CONCRETE);
				fill(x, 0, z, x, x == -49 ? 1 : 2, z, ModBlocks.STORAGE_CASK.defaultBlockState());
			}
		}

		// Hallenkran: Bahnen an den Längswänden, Brücke mit Katze und Haken
		fill(-55, 6, -99, -55, 6, -72, Blocks.IRON_BLOCK);
		fill(-43, 6, -99, -43, 6, -72, Blocks.IRON_BLOCK);
		fill(-55, 7, -85, -43, 7, -85, Blocks.YELLOW_CONCRETE);
		set(-49, 6, -85, Blocks.YELLOW_CONCRETE);
		set(-49, 5, -85, chain(Direction.Axis.Y));
		set(-49, 4, -85, chain(Direction.Axis.Y));
		set(-49, 3, -85, Blocks.IRON_BLOCK);

		// Großes Tor im Osten mit Rahmen und Weg zur Werksstraße
		fill(-41, 0, -88, -41, 5, -82, Blocks.GRAY_CONCRETE);
		fill(-42, 0, -87, -41, 4, -83, Blocks.AIR);
		fill(-42, -1, -87, -38, -1, -83, Blocks.SMOOTH_STONE);

		for (int z = -96; z <= -74; z += 5) {
			for (int x = -53; x <= -45; x += 4) {
				set(x, 10, z, Blocks.SEA_LANTERN);
			}
			set(-56, 4, z, Blocks.SEA_LANTERN);
			// nicht über dem Tor
			if (z < -87 || z > -83) {
				set(-42, 4, z, Blocks.SEA_LANTERN);
			}
		}
	}

	/** Lüftungsöffnung durch beide Wandschichten, zwei Blöcke breit und hoch. */
	private void vent(int outer, int inner, int y, int z) {
		fill(inner, y, z, inner, y + 1, z + 1, Blocks.AIR);
		for (int dy = 0; dy < 2; dy++) {
			for (int dz = 0; dz < 2; dz++) {
				bars(outer, y + dy, z + dz);
			}
		}
	}
}
