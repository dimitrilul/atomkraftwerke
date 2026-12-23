package dev.dcgn.atomkraftwerke.demo;

import dev.dcgn.atomkraftwerke.blockentity.ControlDeskBlockEntity;
import dev.dcgn.atomkraftwerke.blockentity.MonitorBlockEntity;
import dev.dcgn.atomkraftwerke.blocks.MachineBlock;
import dev.dcgn.atomkraftwerke.blocks.MonitorBlock;
import dev.dcgn.atomkraftwerke.blocks.PipeBlock;
import dev.dcgn.atomkraftwerke.controls.ConsoleType;
import dev.dcgn.atomkraftwerke.monitors.ScreenType;
import dev.dcgn.atomkraftwerke.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bauhilfen für die Demonstrationsanlage. Alle Koordinaten sind relativ zum Ursprung dieses Bauplatzes;
 * Monitore, Pulte und Maschinen gehören zum Kraftwerksblock {@code plantId}.
 */
class BuildArea {
	final ServerLevel level;
	final BlockPos origin;
	final int plantId;

	BuildArea(ServerLevel level, BlockPos origin, int plantId) {
		this.level = level;
		this.origin = origin;
		this.plantId = plantId;
	}

	BlockPos at(int x, int y, int z) {
		return origin.offset(x, y, z);
	}

	void set(int x, int y, int z, BlockState state) {
		// Beim erneuten Bauen dürfen abgeräumte Türen, Leitern usw. nicht als Gegenstände liegen bleiben.
		level.setBlock(at(x, y, z), state, Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
	}

	void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
		for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
			for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
				for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
					set(x, y, z, state);
				}
			}
		}
	}

	void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
		fill(x1, y1, z1, x2, y2, z2, block.defaultBlockState());
	}

	/** Quader mit Wänden, Boden und Decke, innen leer. */
	void hollowBox(int x1, int y1, int z1, int x2, int y2, int z2, Block wall, Block floor, Block roof) {
		fill(x1, y1, z1, x2, y2, z2, Blocks.AIR);
		fill(x1, y1, z1, x2, y1, z2, floor);
		fill(x1, y2, z1, x2, y2, z2, roof);
		fill(x1, y1, z1, x1, y2, z2, wall);
		fill(x2, y1, z1, x2, y2, z2, wall);
		fill(x1, y1, z1, x2, y2, z1, wall);
		fill(x1, y1, z2, x2, y2, z2, wall);
	}

	BlockState facing(Block block, Direction dir) {
		return block.defaultBlockState().setValue(MachineBlock.FACING, dir);
	}

	BlockState pipe(Block block, Direction.Axis axis) {
		return block.defaultBlockState().setValue(PipeBlock.AXIS, axis);
	}

	void monitorWall(int x1, int y1, int z, int width, int height, Direction facing, ScreenType type) {
		Direction right = facing.getCounterClockWise();
		for (int dx = 0; dx < width; dx++) {
			for (int dy = 0; dy < height; dy++) {
				BlockPos pos = at(x1, y1 + dy, z).relative(right, dx);
				level.setBlock(pos, ModBlocks.MONITOR.defaultBlockState().setValue(MonitorBlock.FACING, facing), Block.UPDATE_CLIENTS);
				if (level.getBlockEntity(pos) instanceof MonitorBlockEntity be) {
					be.setPlantId(plantId);
					be.setScreenType(type);
				}
			}
		}
	}

	void desk(int x, int z, ConsoleType type) {
		set(x, 0, z, facing(ModBlocks.CONTROL_DESK, Direction.SOUTH));
		if (level.getBlockEntity(at(x, 0, z)) instanceof ControlDeskBlockEntity be) {
			be.setPlantId(plantId);
			be.setConsoleType(type);
		}
	}
}
