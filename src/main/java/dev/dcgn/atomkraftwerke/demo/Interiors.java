package dev.dcgn.atomkraftwerke.demo;

import dev.dcgn.atomkraftwerke.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Einrichtung der Gebäude, wird jeweils nach dem Rohbau aufgerufen. Alles steht so, dass die Kamerafahrten
 * und Bildschirme des Videos frei bleiben: Möbel an den Rändern und niedrig, Laufstege über den Kameras.
 */
final class Interiors extends BuildArea {
	Interiors(ServerLevel level, BlockPos origin, int plantId) {
		super(level, origin, plantId);
	}

	/** Stühle an den Pulten, Aktenschränke, Pflanzen und eine Uhr über der Tür. */
	void controlRoom() {
		// Nur an den Pulten ohne Nahaufnahme im Video, damit kein Stuhl ins Bild ragt
		for (int x : new int[]{-3, -1, 1, 3}) {
			stair(x, 0, -8, Blocks.DARK_OAK_STAIRS, Direction.SOUTH);
		}
		stair(0, 0, -5, Blocks.DARK_OAK_STAIRS, Direction.SOUTH);
		// Aktenschränke an den Seitenwänden, neben den Monitoren
		for (int[] shelf : new int[][]{{-8, -12, -10}, {-8, -4, -3}, {8, -13, -11}, {8, -5, -3}}) {
			fill(shelf[0], 0, shelf[1], shelf[0], 1, shelf[2], Blocks.BOOKSHELF);
			set(shelf[0], 2, shelf[1], Blocks.POTTED_FERN);
		}
		// Niedrige Schränke unter dem Fensterband
		for (int x : new int[]{-7, -6, -5, -4, 4, 5, 6, 7}) {
			set(x, 0, -3, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
		}
		set(-6, 1, -3, Blocks.POTTED_AZALEA);
		set(6, 1, -3, Blocks.POTTED_AZALEA);
		clock(0, 4, -3, Direction.NORTH);
	}

	/** Uhr im Rahmen; vorhandene Rahmen an dieser Stelle werden beim erneuten Bauen ersetzt. */
	private void clock(int x, int y, int z, Direction facing) {
		BlockPos pos = at(x, y, z);
		level.getEntitiesOfClass(ItemFrame.class, new AABB(pos)).forEach(ItemFrame::discard);
		ItemFrame frame = new ItemFrame(level, pos, facing);
		frame.setItem(new ItemStack(Items.CLOCK), false);
		level.addFreshEntity(frame);
	}

	/** Sitzbänke vor den vier Erklärtafeln (niedriger als die Tafeln) und Pflanzen in den Ecken. */
	void lessonHall() {
		for (int x = -29; x <= -16; x++) {
			if (x <= -25 || x >= -20) {
				stair(x, 0, -9, Blocks.OAK_STAIRS, Direction.SOUTH);
				stair(x, 0, -7, Blocks.OAK_STAIRS, Direction.NORTH);
			}
		}
		for (int x : new int[]{-31, -13}) {
			for (int z : new int[]{-14, -2}) {
				set(x, 0, z, Blocks.BARREL);
				set(x, 1, z, Blocks.POTTED_AZALEA);
			}
		}
	}

	/** Umlaufende Galerie mit Geländer und Leiter, Abklingbecken und Personenschleuse im Süden. */
	void reactorBuilding() {
		int cx = DemoPlantBuilder.REACTOR_CENTER.getX();
		int cz = DemoPlantBuilder.REACTOR_CENTER.getZ();
		// Galerie auf 9 Blöcken Höhe, über allen Kamerafahrten
		List<BlockPos> rail = new ArrayList<>();
		BlockState slab = Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP);
		for (int x = -10; x <= 10; x++) {
			for (int z = -10; z <= 10; z++) {
				if (inside(x, z, 10.5) && !inside(x, z, 7.5)) {
					set(cx + x, 8, cz + z, slab);
					// Geländer an allen Feldern, die (auch über Eck) an die Öffnung grenzen
					if (inside(Math.abs(x) - 1, Math.abs(z) - 1, 7.5)) {
						rail.add(new BlockPos(cx + x, 9, cz + z));
					}
				}
			}
		}
		railing(rail);
		fill(cx - 10, 0, cz - 1, cx - 10, 8, cz - 1,
				Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
		fuelPool(cx, cz - 8);
		airlock(cx, cz);
	}

	private static boolean inside(int x, int z, double radius) {
		return x * x + z * z <= radius * radius;
	}

	/** Abklingbecken: abgebrannte Brennelemente kühlen unter Wasser ab. Liegt nördlich des Reaktors im Boden. */
	private void fuelPool(int cx, int cz) {
		fill(cx - 4, -1, cz - 2, cx + 4, -1, cz + 2, Blocks.LIGHT_GRAY_CONCRETE);
		fill(cx - 3, -3, cz - 1, cx + 3, -3, cz + 1, Blocks.PRISMARINE_BRICKS);
		fill(cx - 4, -2, cz - 2, cx + 4, -2, cz + 2, Blocks.PRISMARINE_BRICKS);
		for (int x = -2; x <= 2; x += 2) {
			set(cx + x, -3, cz, Blocks.SEA_LANTERN);
		}
		fill(cx - 3, -2, cz - 1, cx + 3, -1, cz + 1, Blocks.WATER);
		for (int x = -3; x <= 3; x += 2) {
			set(cx + x, -2, cz - 1, ModBlocks.FUEL_ASSEMBLY);
			set(cx + x, -2, cz + 1, ModBlocks.FUEL_ASSEMBLY);
		}
		List<BlockPos> rail = new ArrayList<>();
		for (int x = -4; x <= 4; x++) {
			rail.add(new BlockPos(cx + x, 0, cz + 2));
		}
		for (int z = -1; z <= 1; z++) {
			rail.add(new BlockPos(cx - 4, 0, cz + z));
			rail.add(new BlockPos(cx + 4, 0, cz + z));
		}
		railing(rail);
	}

	/** Zwei eiserne Türen mit Druckplatten und eine gelbe Kammer dazwischen. */
	private void airlock(int cx, int cz) {
		for (int side : new int[]{-1, 1}) {
			fill(cx + side, 0, cz + 8, cx + side, 1, cz + 11, Blocks.YELLOW_CONCRETE);
		}
		fill(cx - 1, 2, cz + 8, cx + 1, 2, cz + 11, Blocks.YELLOW_CONCRETE);
		set(cx, 2, cz + 9, Blocks.SEA_LANTERN);
		door(cx, cz + 8);
		door(cx, cz + 11);
		for (int z : new int[]{7, 9, 10, 12}) {
			set(cx, 0, cz + z, Blocks.STONE_PRESSURE_PLATE);
		}
	}

	private void door(int x, int z) {
		BlockState door = Blocks.IRON_DOOR.defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
		set(x, 0, z, door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
		set(x, 1, z, door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
	}

	/** Laufsteg an der Nordwand, Werkstatt darunter, Wartungsfläche im Osten und Bodenmarkierungen. */
	void turbineHall() {
		// Laufsteg in 4 Blöcken Höhe mit Treppe am Westende
		fill(11, 3, -41, 35, 3, -39,
				Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP));
		for (int step = 0; step < 4; step++) {
			stair(12 + step, step, -38, Blocks.SPRUCE_STAIRS, Direction.EAST);
		}
		List<BlockPos> rail = new ArrayList<>();
		for (int x = 11; x <= 35; x++) {
			if (x != 15) {
				rail.add(new BlockPos(x, 4, -39));
			}
		}
		for (int x = 17; x <= 35; x += 6) {
			for (int y = 0; y < 3; y++) {
				rail.add(new BlockPos(x, y, -39));
			}
		}
		railing(rail);
		// Werkzeugschränke und Werkbänke unter dem Laufsteg
		for (int x : new int[]{18, 19, 20, 27, 28, 29}) {
			fill(x, 0, -41, x, 1, -41, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
		}
		set(22, 0, -41, Blocks.CRAFTING_TABLE);
		set(23, 0, -41, Blocks.SMITHING_TABLE);
		set(24, 0, -41, Blocks.ANVIL);
		set(25, 0, -41, Blocks.GRINDSTONE);
		// Wartungsfläche mit gelbem Rahmen und abgestellten Ersatzteilen
		frame(30, -37, 34, -34, Blocks.YELLOW_CONCRETE);
		set(32, 0, -36, Blocks.IRON_BLOCK);
		set(33, 0, -36, Blocks.BARREL);
		set(32, 0, -35, Blocks.CAULDRON);
		// Sicherheitslinie um den Turbinentisch und Warnstreifen am Tor
		frame(12, -35, 29, -29, Blocks.YELLOW_CONCRETE);
		for (int x = 20; x <= 24; x++) {
			set(x, -1, -23, x % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
		}
	}

	/** Rechteckiger Rahmen im Boden. */
	private void frame(int x1, int z1, int x2, int z2, Block block) {
		fill(x1, -1, z1, x2, -1, z1, block);
		fill(x1, -1, z2, x2, -1, z2, block);
		fill(x1, -1, z1, x1, -1, z2, block);
		fill(x2, -1, z1, x2, -1, z2, block);
	}

	private void stair(int x, int y, int z, Block block, Direction facing) {
		set(x, y, z, block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
	}

	/** Eisengitter; die Verbindungen werden erst berechnet, wenn alle stehen. */
	private void railing(List<BlockPos> positions) {
		for (BlockPos p : positions) {
			set(p.getX(), p.getY(), p.getZ(), Blocks.IRON_BARS);
		}
		for (BlockPos p : positions) {
			BlockState state = level.getBlockState(at(p.getX(), p.getY(), p.getZ()));
			set(p.getX(), p.getY(), p.getZ(), Block.updateFromNeighbourShapes(state, level, at(p.getX(), p.getY(), p.getZ())));
		}
	}
}
