package dev.dcgn.atomkraftwerke.demo;

import dev.dcgn.atomkraftwerke.blockentity.ControlDeskBlockEntity;
import dev.dcgn.atomkraftwerke.blockentity.MonitorBlockEntity;
import dev.dcgn.atomkraftwerke.blocks.MachineBlock;
import dev.dcgn.atomkraftwerke.blocks.MonitorBlock;
import dev.dcgn.atomkraftwerke.blocks.PipeBlock;
import dev.dcgn.atomkraftwerke.blocks.ReactorControllerBlock;
import dev.dcgn.atomkraftwerke.controls.ConsoleType;
import dev.dcgn.atomkraftwerke.monitors.ScreenType;
import dev.dcgn.atomkraftwerke.multiblock.ReactorVesselStructure;
import dev.dcgn.atomkraftwerke.registry.ModBlocks;
import dev.dcgn.atomkraftwerke.simulation.server.PlantManager;
import dev.dcgn.atomkraftwerke.video.VideoScript;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Baut eine Demonstrationsanlage für Unterricht, Video und Screenshots: Leitwarte mit Monitorwänden,
 * Reaktorgebäude mit Reaktordruckbehälter und Primärkreislauf, Maschinenhaus und Kühlturm.
 * Die Anlage wird nördlich (negative z-Richtung) des Ursprungs gebaut. Alle Maße sind in Blöcken.
 */
public final class DemoPlantBuilder {
	/** Positionen, die Tests und Screenshots als Kamerastandorte nutzen (relativ zum Ursprung). */
	public static final BlockPos CONTROL_ROOM_VIEW = new BlockPos(0, 0, -4);
	public static final BlockPos REACTOR_CENTER = new BlockPos(-15, 0, -34);
	public static final BlockPos TURBINE_HALL_CENTER = new BlockPos(22, 0, -32);
	public static final BlockPos COOLING_TOWER_CENTER = new BlockPos(50, 0, -34);

	/** Wird erhöht, wenn das Video neue Bauteile braucht; ältere Anlagen werden dann vor der Aufnahme erneuert. */
	public static final int VERSION = 1;
	/** z-Position der Bedienpulte in der Leitwarte. */
	public static final int DESK_Z = -9;
	/** Werksgelände innerhalb des Zauns (relativ zum Ursprung). */
	private static final int WEST = -38;
	private static final int EAST = 70;
	private static final int NORTH = -54;
	private static final int SOUTH = 8;
	/** Höhe des Kühlturms, des höchsten Bauwerks. */
	private static final int HEIGHT = 36;

	private final ServerLevel level;
	private final BlockPos origin;

	private DemoPlantBuilder(ServerLevel level, BlockPos origin) {
		this.level = level;
		this.origin = origin;
	}

	/** Position des Pults mit diesem Konsolentyp relativ zum Ursprung. */
	public static BlockPos desk(ConsoleType type) {
		return new BlockPos(VideoScript.deskX(type), 0, DESK_Z);
	}

	public static void build(ServerLevel level, BlockPos origin, Direction unused) {
		DemoPlantBuilder b = new DemoPlantBuilder(level, origin);
		b.ground();
		b.controlRoom();
		b.lessonHall();
		b.reactorBuilding();
		b.turbineHall();
		b.coolingTower();
		b.connectingPipes();
		b.landscaping();
		// Das Video wird immer in der Oberwelt aufgenommen.
		if (level.dimension() == Level.OVERWORLD) {
			PlantManager.get(level.getServer()).setDemo(origin, VERSION);
		}
	}

	/** Prüft, ob auf dem ganzen Werksgelände nichts steht (höchstens Gras und Ähnliches). */
	public static boolean isSiteClear(ServerLevel level, BlockPos origin) {
		for (BlockPos pos : BlockPos.betweenClosed(origin.offset(WEST, 0, NORTH), origin.offset(EAST, HEIGHT, SOUTH))) {
			if (!level.getBlockState(pos).canBeReplaced()) {
				return false;
			}
		}
		return true;
	}

	// --- Hilfsfunktionen ---------------------------------------------------------------------

	private BlockPos at(int x, int y, int z) {
		return origin.offset(x, y, z);
	}

	private void set(int x, int y, int z, BlockState state) {
		level.setBlock(at(x, y, z), state, Block.UPDATE_CLIENTS);
	}

	private void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	private void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
		for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
			for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
				for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
					set(x, y, z, state);
				}
			}
		}
	}

	private void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
		fill(x1, y1, z1, x2, y2, z2, block.defaultBlockState());
	}

	/** Quader mit Wänden, Boden und Decke, innen leer. */
	private void hollowBox(int x1, int y1, int z1, int x2, int y2, int z2, Block wall, Block floor, Block roof) {
		fill(x1, y1, z1, x2, y2, z2, Blocks.AIR);
		fill(x1, y1, z1, x2, y1, z2, floor);
		fill(x1, y2, z1, x2, y2, z2, roof);
		fill(x1, y1, z1, x1, y2, z2, wall);
		fill(x2, y1, z1, x2, y2, z2, wall);
		fill(x1, y1, z1, x2, y2, z1, wall);
		fill(x1, y1, z2, x2, y2, z2, wall);
	}

	private BlockState facing(Block block, Direction dir) {
		return block.defaultBlockState().setValue(MachineBlock.FACING, dir);
	}

	private BlockState pipe(Block block, Direction.Axis axis) {
		return block.defaultBlockState().setValue(PipeBlock.AXIS, axis);
	}

	private void monitorWall(int x1, int y1, int z, int width, int height, Direction facing, ScreenType type) {
		Direction right = facing.getCounterClockWise();
		for (int dx = 0; dx < width; dx++) {
			for (int dy = 0; dy < height; dy++) {
				BlockPos pos = at(x1, y1 + dy, z).relative(right, dx);
				level.setBlock(pos, ModBlocks.MONITOR.defaultBlockState().setValue(MonitorBlock.FACING, facing), Block.UPDATE_CLIENTS);
				if (level.getBlockEntity(pos) instanceof MonitorBlockEntity be) {
					be.setScreenType(type);
				}
			}
		}
	}

	// --- Bauabschnitte ----------------------------------------------------------------------

	/** Rasen, Straßen und gepflasterte Flächen; die Gebäude werden danach daraufgesetzt. */
	private void ground() {
		fill(WEST, 0, NORTH, EAST, 6, SOUTH, Blocks.AIR);
		fill(WEST, -2, NORTH, EAST, -2, SOUTH, Blocks.DIRT);
		fill(WEST, -1, NORTH, EAST, -1, SOUTH, Blocks.GRASS_BLOCK);

		// Gepflasterte Ränder um die Gebäude
		disc(REACTOR_CENTER.getX(), REACTOR_CENTER.getZ(), 14, Blocks.POLISHED_ANDESITE);
		disc(COOLING_TOWER_CENTER.getX(), COOLING_TOWER_CENTER.getZ(), 15, Blocks.POLISHED_ANDESITE);
		fill(8, -1, -44, 38, -1, -21, Blocks.POLISHED_ANDESITE);
		fill(-34, -1, -15, 11, -1, 1, Blocks.POLISHED_ANDESITE);
		// Weg vom Eingang der Leitwarte zur Zufahrt
		fill(-1, -1, 2, 1, -1, 5, Blocks.POLISHED_ANDESITE);
		fill(-1, -1, 3, 12, -1, 5, Blocks.POLISHED_ANDESITE);

		// Werksstraße von West nach Ost und Zufahrt vom Tor im Süden, mit Bordstein und Mittellinie
		fill(WEST + 2, -1, -21, EAST - 2, -1, -15, Blocks.SMOOTH_STONE);
		fill(12, -1, -15, 18, -1, SOUTH, Blocks.SMOOTH_STONE);
		fill(WEST + 2, -1, -20, EAST - 2, -1, -16, Blocks.GRAY_CONCRETE);
		fill(13, -1, -16, 17, -1, SOUTH, Blocks.GRAY_CONCRETE);
		for (int x = WEST + 4; x <= EAST - 4; x++) {
			if (Math.floorMod(x, 5) < 3 && (x < 12 || x > 18)) {
				set(x, -1, -18, Blocks.WHITE_CONCRETE);
			}
		}
		for (int z = -14; z <= SOUTH; z++) {
			if (Math.floorMod(z, 5) < 3) {
				set(15, -1, z, Blocks.WHITE_CONCRETE);
			}
		}

		// Parkplatz östlich der Zufahrt
		fill(18, -1, -11, 35, -1, -1, Blocks.SMOOTH_STONE);
		fill(18, -1, -10, 34, -1, -2, Blocks.GRAY_CONCRETE);
		for (int x = 20; x <= 34; x += 3) {
			fill(x, -1, -10, x, -1, -8, Blocks.WHITE_CONCRETE);
			fill(x, -1, -4, x, -1, -2, Blocks.WHITE_CONCRETE);
		}
	}

	private void disc(int cx, int cz, int radius, Block block) {
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				if (x * x + z * z <= (radius + 0.5) * (radius + 0.5)) {
					set(cx + x, -1, cz + z, block);
				}
			}
		}
	}

	// --- Außenanlagen --------------------------------------------------------------------------

	/** Zaun, Bäume, Hecken, Laternen und Blumen. Bäume stehen so, dass sie keine Kamerafahrt des Videos verdecken. */
	private void landscaping() {
		fence();
		for (int x = -34; x <= 66; x += 8) {
			tree(x, NORTH + 3);
		}
		for (int z = -46; z <= -26; z += 7) {
			tree(WEST + 3, z);
		}
		for (int x : new int[]{-33, -26, -19, -12, -6, 7, 24, 31, 40, 48, 56, 64}) {
			tree(x, 5);
		}
		tree(66, -8);
		tree(58, -3);
		tree(3, -40);
		tree(3, -46);
		// Hecken vor Leitwarte und Infozentrum sowie am Parkplatz
		for (int x = -31; x <= 8; x++) {
			if (x < -13 || (x > -9 && x < -3) || x > 3) {
				hedge(x, 2);
			}
		}
		for (int z = -11; z <= -1; z++) {
			hedge(36, z);
		}
		int[][] lamps = {{-34, -14}, {-3, -21}, {5, -21}, {42, -21}, {56, -14}, {11, -11}, {11, -3}, {19, 0}, {19, -12}, {35, -12}};
		for (int[] l : lamps) {
			lamp(l[0], l[1]);
		}
		// Gras und Blumen locker verteilt, immer gleich (keine Zufallswelt)
		RandomSource random = RandomSource.create(26);
		Block[] plants = {Blocks.SHORT_GRASS, Blocks.SHORT_GRASS, Blocks.SHORT_GRASS, Blocks.DANDELION, Blocks.POPPY,
				Blocks.OXEYE_DAISY, Blocks.CORNFLOWER};
		for (int x = WEST + 1; x < EAST; x++) {
			for (int z = NORTH + 1; z < SOUTH; z++) {
				if (random.nextInt(12) == 0 && isLawn(x, z)) {
					set(x, 0, z, plants[random.nextInt(plants.length)]);
				}
			}
		}
	}

	private boolean isLawn(int x, int z) {
		return level.getBlockState(at(x, -1, z)).is(Blocks.GRASS_BLOCK) && level.getBlockState(at(x, 0, z)).isAir();
	}

	private void fence() {
		for (int x = WEST; x <= EAST; x++) {
			fenceSection(x, NORTH, Direction.Axis.X, (x - WEST) % 9 == 0);
			// Tor in der Zufahrt
			if (x < 12 || x > 18) {
				fenceSection(x, SOUTH, Direction.Axis.X, (x - WEST) % 9 == 0 || x == 11 || x == 19);
			}
		}
		for (int z = NORTH; z <= SOUTH; z++) {
			boolean post = (z - NORTH) % 9 == 0 || z == SOUTH;
			fenceSection(WEST, z, Direction.Axis.Z, post);
			fenceSection(EAST, z, Direction.Axis.Z, post);
		}
	}

	private void fenceSection(int x, int z, Direction.Axis axis, boolean post) {
		if (post) {
			fill(x, 0, z, x, 2, z, Blocks.POLISHED_ANDESITE);
			return;
		}
		boolean alongX = axis == Direction.Axis.X;
		BlockState bars = Blocks.IRON_BARS.defaultBlockState()
				.setValue(BlockStateProperties.EAST, alongX).setValue(BlockStateProperties.WEST, alongX)
				.setValue(BlockStateProperties.NORTH, !alongX).setValue(BlockStateProperties.SOUTH, !alongX);
		set(x, 0, z, Blocks.STONE_BRICKS);
		fill(x, 1, z, x, 2, z, bars);
	}

	private void tree(int x, int z) {
		if (!isLawn(x, z)) {
			return;
		}
		BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
		int trunk = 4 + Math.floorMod(x * 7 + z * 3, 2);
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				int d = dx * dx + dz * dz;
				for (int dy = -2; dy <= 1; dy++) {
					// unten breit, oben schmal, Ecken frei
					if (d <= (dy < 0 ? 5 : 1) && level.getBlockState(at(x + dx, trunk + dy, z + dz)).isAir()) {
						set(x + dx, trunk + dy, z + dz, leaves);
					}
				}
			}
		}
		fill(x, 0, z, x, trunk - 1, z, Blocks.OAK_LOG);
	}

	private void hedge(int x, int z) {
		if (isLawn(x, z)) {
			set(x, 0, z, Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true));
		}
	}

	private void lamp(int x, int z) {
		if (level.getBlockState(at(x, 0, z)).isAir()) {
			fill(x, 0, z, x, 3, z, Blocks.ANDESITE_WALL);
			set(x, 4, z, Blocks.SEA_LANTERN);
		}
	}

	private void controlRoom() {
		// Gebäude: innen x -8..8, z -13..-3, Höhe 6
		hollowBox(-9, -1, -14, 9, 6, -2, Blocks.LIGHT_GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE);
		// Fensterband und Tür in der Südwand
		fill(-8, 1, -2, 8, 3, -2, Blocks.GLASS);
		fill(-1, 0, -2, 1, 2, -2, Blocks.AIR);
		// Deckenbeleuchtung
		for (int x = -7; x <= 7; x += 3) {
			for (int z = -12; z <= -4; z += 3) {
				set(x, 6, z, Blocks.SEA_LANTERN);
			}
		}
		// Bodenbelag
		fill(-8, -1, -13, 8, -1, -3, Blocks.POLISHED_ANDESITE);
		fill(-8, -1, -9, 8, -1, -9, Blocks.GRAY_CONCRETE);

		// Monitorwände an der Nordwand (schauen nach Süden)
		monitorWall(-2, 1, -13, 4, 3, Direction.SOUTH, ScreenType.REACTOR_OVERVIEW);
		monitorWall(-7, 1, -13, 3, 2, Direction.SOUTH, ScreenType.PRIMARY_LOOP);
		monitorWall(-7, 3, -13, 3, 2, Direction.SOUTH, ScreenType.REACTOR_CORE);
		monitorWall(4, 1, -13, 3, 2, Direction.SOUTH, ScreenType.POWER_GENERATION);
		monitorWall(4, 3, -13, 3, 2, Direction.SOUTH, ScreenType.ALARMS);
		// Seitenwände
		monitorWall(-8, 1, -6, 3, 2, Direction.EAST, ScreenType.SECONDARY_LOOP);
		monitorWall(8, 1, -10, 3, 2, Direction.WEST, ScreenType.TURBINE_GENERATOR);

		// Bedienpulte
		for (int x = -5; x <= 5; x++) {
			if (x != 0) {
				desk(x, DESK_Z, ConsoleType.STATION);
			}
		}
		for (ConsoleType type : ConsoleType.values()) {
			if (type != ConsoleType.STATION) {
				desk(VideoScript.deskX(type), DESK_Z, type);
			}
		}
		// Schichtleiterpult mit kleinem Monitor
		desk(0, -6, ConsoleType.STATION);
		monitorWall(0, 1, -6, 1, 1, Direction.SOUTH, ScreenType.ALARMS);
	}

	private void desk(int x, int z, ConsoleType type) {
		set(x, 0, z, facing(ModBlocks.CONTROL_DESK, Direction.SOUTH));
		if (level.getBlockEntity(at(x, 0, z)) instanceof ControlDeskBlockEntity be) {
			be.setConsoleType(type);
		}
	}

	/** Infozentrum westlich der Leitwarte mit vier Erklärtafeln (je 7 × 4 Blöcke). */
	private void lessonHall() {
		hollowBox(-32, -1, -15, -12, 6, -1, Blocks.LIGHT_GRAY_CONCRETE, Blocks.POLISHED_ANDESITE, Blocks.LIGHT_GRAY_CONCRETE);
		for (int x = -30; x <= -14; x += 4) {
			for (int z = -12; z <= -4; z += 4) {
				set(x, 6, z, Blocks.SEA_LANTERN);
			}
		}
		// Eingang von der Leitwartenseite
		fill(-12, 0, -9, -12, 2, -7, Blocks.AIR);
		monitorWall(-30, 1, -14, 7, 4, Direction.SOUTH, ScreenType.LESSON_CHEMISTRY);
		monitorWall(-21, 1, -14, 7, 4, Direction.SOUTH, ScreenType.LESSON_FISSION);
		monitorWall(-15, 1, -2, 7, 4, Direction.NORTH, ScreenType.LESSON_CHAIN);
		monitorWall(-24, 1, -2, 7, 4, Direction.NORTH, ScreenType.LESSON_ENERGY);
	}

	private void reactorBuilding() {
		int cx = REACTOR_CENTER.getX();
		int cz = REACTOR_CENTER.getZ();
		int radius = 11;
		int wallHeight = 14;
		// Boden
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				double d = Math.sqrt(x * x + z * z);
				if (d <= radius + 0.5) {
					set(cx + x, -1, cz + z, Blocks.SMOOTH_STONE);
					for (int y = 0; y <= wallHeight + radius; y++) {
						set(cx + x, y, cz + z, Blocks.AIR);
					}
				}
			}
		}
		// Sicherheitsbehälter: Zylinder mit Kuppel, Fensterband zur Leitwarte hin
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				double d = Math.sqrt(x * x + z * z);
				if (d > radius - 0.5 && d <= radius + 0.5) {
					for (int y = 0; y < wallHeight; y++) {
						boolean window = y >= 3 && y <= 5 && z > 0;
						set(cx + x, y, cz + z, window ? Blocks.GLASS : Blocks.WHITE_CONCRETE);
					}
				}
			}
		}
		// Kuppel: jede Säule wird bis zur niedrigsten Nachbarhöhe aufgefüllt, damit keine Lücken entstehen.
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				int top = domeTop(radius, x, z);
				if (top < 0) {
					continue;
				}
				int lowest = Math.min(Math.min(domeTop(radius, x + 1, z), domeTop(radius, x - 1, z)),
						Math.min(domeTop(radius, x, z + 1), domeTop(radius, x, z - 1)));
				int from = Math.max(0, Math.min(top, lowest + 1));
				for (int y = from; y <= top; y++) {
					set(cx + x, wallHeight + y, cz + z, Blocks.WHITE_CONCRETE);
				}
			}
		}
		// Innenbeleuchtung
		for (int a = 0; a < 360; a += 30) {
			int x = (int) Math.round(Math.cos(Math.toRadians(a)) * (radius - 1));
			int z = (int) Math.round(Math.sin(Math.toRadians(a)) * (radius - 1));
			set(cx + x, 9, cz + z, Blocks.SEA_LANTERN);
		}
		fill(cx - 2, wallHeight + 6, cz - 2, cx + 2, wallHeight + 6, cz + 2, Blocks.SEA_LANTERN);
		// Betonsockel für den Reaktordruckbehälter
		fill(cx - 2, -1, cz - 2, cx + 2, -1, cz + 2, Blocks.GRAY_CONCRETE);

		// Reaktordruckbehälter (Controller schaut nach Süden zur Leitwarte)
		BlockPos controller = at(cx, 1, cz + 1);
		level.setBlock(controller, ModBlocks.REACTOR_CONTROLLER.defaultBlockState()
				.setValue(ReactorControllerBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
		ReactorVesselStructure.build(level, controller, Direction.SOUTH);

		// Dampferzeuger (5 hoch) links und rechts, Druckhalter (4 hoch) hinten
		for (int y = 0; y < 5; y++) {
			set(cx - 6, y, cz, ModBlocks.STEAM_GENERATOR);
			set(cx + 6, y, cz, ModBlocks.STEAM_GENERATOR);
		}
		for (int y = 0; y < 4; y++) {
			set(cx, y, cz - 5, ModBlocks.PRESSURIZER);
		}
		// Hauptkühlmittelpumpen
		set(cx - 6, 0, cz + 4, facing(ModBlocks.COOLANT_PUMP, Direction.SOUTH));
		set(cx + 6, 0, cz + 4, facing(ModBlocks.COOLANT_PUMP, Direction.SOUTH));
		set(cx - 6, 0, cz - 4, facing(ModBlocks.COOLANT_PUMP, Direction.NORTH));
		set(cx + 6, 0, cz - 4, facing(ModBlocks.COOLANT_PUMP, Direction.NORTH));

		// Heiße Stränge: RDB -> Dampferzeuger (oben)
		for (int x = 2; x <= 5; x++) {
			set(cx - x, 2, cz, pipe(ModBlocks.INSULATED_PIPE, Direction.Axis.X));
			set(cx + x, 2, cz, pipe(ModBlocks.INSULATED_PIPE, Direction.Axis.X));
		}
		// Kalte Stränge: Dampferzeuger -> Pumpen -> RDB (unten)
		for (int z = 1; z <= 3; z++) {
			set(cx - 6, 0, cz + z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
			set(cx + 6, 0, cz + z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
			set(cx - 6, 0, cz - z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
			set(cx + 6, 0, cz - z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
		}
		for (int x = 2; x <= 5; x++) {
			set(cx - x, 0, cz + 4, pipe(ModBlocks.PIPE, Direction.Axis.X));
			set(cx + x, 0, cz + 4, pipe(ModBlocks.PIPE, Direction.Axis.X));
			set(cx - x, 0, cz - 4, pipe(ModBlocks.PIPE, Direction.Axis.X));
			set(cx + x, 0, cz - 4, pipe(ModBlocks.PIPE, Direction.Axis.X));
		}
		for (int z = 2; z <= 4; z++) {
			set(cx - 1, 0, cz + z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
			set(cx + 1, 0, cz + z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
			set(cx - 1, 0, cz - z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
			set(cx + 1, 0, cz - z, pipe(ModBlocks.PIPE, Direction.Axis.Z));
		}
		// Druckhalter-Anschlussleitung
		for (int z = 2; z <= 4; z++) {
			set(cx, 2, cz - z, pipe(ModBlocks.INSULATED_PIPE, Direction.Axis.Z));
		}
		// Frischdampfleitungen aus den Dampferzeugern nach oben
		for (int y = 5; y <= 7; y++) {
			set(cx - 6, y, cz, pipe(ModBlocks.INSULATED_PIPE, Direction.Axis.Y));
			set(cx + 6, y, cz, pipe(ModBlocks.INSULATED_PIPE, Direction.Axis.Y));
		}
		for (int x = -5; x <= 5; x++) {
			set(cx + x, 7, cz, pipe(ModBlocks.INSULATED_PIPE, Direction.Axis.X));
		}
		// Rundlaufkran als Stahlträger
		for (int x = -radius + 1; x <= radius - 1; x++) {
			set(cx + x, 11, cz - 2, Blocks.IRON_BLOCK);
			set(cx + x, 11, cz + 2, Blocks.IRON_BLOCK);
		}
		fill(cx - 1, 11, cz - 1, cx + 1, 11, cz + 1, Blocks.YELLOW_CONCRETE);
	}

	/** Höhe der Kuppel über der Wandkrone an (x, z), oder -1 außerhalb. */
	private static int domeTop(int radius, int x, int z) {
		double h = radius * radius - x * x - z * z;
		if (h < 0) {
			return -1;
		}
		return (int) Math.round(Math.sqrt(h) * 0.8);
	}

	private void turbineHall() {
		int x1 = 10;
		int x2 = 36;
		int z1 = -42;
		int z2 = -22;
		hollowBox(x1, -1, z1, x2, 11, z2, Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_STONE, Blocks.GRAY_CONCRETE);
		// Oberlichtband und Fenster
		fill(x1 + 2, 11, -33, x2 - 2, 11, -31, Blocks.GLASS);
		fill(x1 + 1, 5, z2, x2 - 1, 8, z2, Blocks.GLASS);
		for (int x = x1 + 3; x < x2; x += 4) {
			set(x, 10, -27, Blocks.SEA_LANTERN);
			set(x, 10, -37, Blocks.SEA_LANTERN);
		}
		// Turbinentisch: Kondensatoren unten, Turbinen und Generator darauf
		int z = -32;
		for (int x = 14; x <= 29; x++) {
			set(x, 0, z, ModBlocks.CONDENSER);
			set(x, 0, z - 1, ModBlocks.CONDENSER);
			set(x, 0, z + 1, ModBlocks.CONDENSER);
		}
		for (int x = 14; x <= 25; x++) {
			set(x, 1, z, facing(ModBlocks.TURBINE, Direction.SOUTH));
			set(x, 1, z - 1, facing(ModBlocks.TURBINE, Direction.NORTH));
			set(x, 1, z + 1, facing(ModBlocks.TURBINE, Direction.SOUTH));
			if (x % 4 != 1) {
				set(x, 2, z, facing(ModBlocks.TURBINE, Direction.SOUTH));
			}
		}
		for (int x = 26; x <= 29; x++) {
			for (int dz = -1; dz <= 1; dz++) {
				set(x, 1, z + dz, facing(ModBlocks.GENERATOR, dz < 0 ? Direction.NORTH : Direction.SOUTH));
				set(x, 2, z + dz, facing(ModBlocks.GENERATOR, dz < 0 ? Direction.NORTH : Direction.SOUTH));
			}
		}
		// Kühlwasserpumpen und Leitungen
		for (int x = 15; x <= 27; x += 4) {
			set(x, 0, -25, facing(ModBlocks.COOLING_WATER_PUMP, Direction.SOUTH));
			for (int dz = -30; dz <= -26; dz++) {
				set(x, 0, dz, pipe(ModBlocks.PIPE, Direction.Axis.Z));
			}
		}
		// Kranbahn
		for (int x = x1 + 1; x < x2; x++) {
			set(x, 9, z1 + 1, Blocks.IRON_BLOCK);
			set(x, 9, z2 - 1, Blocks.IRON_BLOCK);
		}
		fill(20, 9, z1 + 1, 21, 9, z2 - 1, Blocks.YELLOW_CONCRETE);
		// Tor zur Leitwarte hin
		fill(20, 0, z2, 24, 4, z2, Blocks.AIR);
	}

	private void coolingTower() {
		int cx = COOLING_TOWER_CENTER.getX();
		int cz = COOLING_TOWER_CENTER.getZ();
		int height = 34;
		double throatRadius = 7.0;
		double throatHeight = 24.0;
		double baseRadius = 12.0;
		double c = throatHeight / Math.sqrt((baseRadius / throatRadius) * (baseRadius / throatRadius) - 1);
		int max = (int) Math.ceil(baseRadius) + 1;
		// Becken
		for (int x = -max; x <= max; x++) {
			for (int z = -max; z <= max; z++) {
				double d = Math.sqrt(x * x + z * z);
				if (d <= baseRadius + 0.5) {
					set(cx + x, -1, cz + z, d < baseRadius - 1 ? Blocks.WATER : Blocks.SMOOTH_STONE);
					for (int y = 0; y <= height + 2; y++) {
						set(cx + x, y, cz + z, Blocks.AIR);
					}
				}
			}
		}
		// Hyperboloid-Schale; unten Stützen mit Lufteinlass
		for (int y = 0; y <= height; y++) {
			double dy = (y - throatHeight) / c;
			double r = throatRadius * Math.sqrt(1 + dy * dy);
			double dyNext = (y + 1 - throatHeight) / c;
			double rNext = throatRadius * Math.sqrt(1 + dyNext * dyNext);
			// Die Schale muss so dick sein, dass sich benachbarte Ebenen überlappen.
			double tolerance = Math.max(0.6, Math.abs(rNext - r) / 2 + 0.55);
			for (int x = -max; x <= max; x++) {
				for (int z = -max; z <= max; z++) {
					double d = Math.sqrt(x * x + z * z);
					if (Math.abs(d - r) <= tolerance) {
						boolean inlet = y <= 2 && (Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(z, x))), 30) >= 8);
						if (!inlet) {
							boolean band = y == height || y == height - 1;
							set(cx + x, y, cz + z, band ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE);
						}
					}
				}
			}
		}
		// Dampfauslass auf einem Querträger knapp unter der Mündung
		int steamLevel = height - 5;
		fill(cx - 8, steamLevel - 1, cz, cx + 8, steamLevel - 1, cz, Blocks.SMOOTH_STONE);
		set(cx, steamLevel, cz, ModBlocks.STEAM_OUTLET);
	}

	private void connectingPipes() {
		// Frischdampf vom Reaktorgebäude ins Maschinenhaus (oberirdisch auf Stützen)
		int y = 7;
		int z = -34;
		for (int x = REACTOR_CENTER.getX() + 11; x <= 10; x++) {
			set(x, y, z, pipe(ModBlocks.INSULATED_PIPE, Direction.Axis.X));
			if (x % 4 == 0 && x > REACTOR_CENTER.getX() + 11) {
				for (int py = 0; py < y; py++) {
					set(x, py, z, Blocks.IRON_BARS);
				}
			}
		}
		// Kühlwasser zum Kühlturm
		for (int x = 36; x <= COOLING_TOWER_CENTER.getX() - 12; x++) {
			set(x, 0, -26, pipe(ModBlocks.PIPE, Direction.Axis.X));
			set(x, 0, -38, pipe(ModBlocks.PIPE, Direction.Axis.X));
		}
	}
}
