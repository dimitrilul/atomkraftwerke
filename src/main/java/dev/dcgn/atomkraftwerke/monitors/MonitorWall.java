package dev.dcgn.atomkraftwerke.monitors;

import dev.dcgn.atomkraftwerke.blockentity.MonitorBlockEntity;
import dev.dcgn.atomkraftwerke.blocks.MonitorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Rechteckige Gruppe von Monitoren gleicher Ausrichtung, gleichen Bildschirmtyps und desselben Kraftwerksblocks.
 * Der Monitor unten links (aus Sicht des Betrachters) ist der Master und zeichnet die ganze Fläche.
 *
 * @param width  Breite in Blöcken (0, wenn der Monitor kein Master ist)
 * @param height Höhe in Blöcken
 */
public record MonitorWall(boolean master, int width, int height) {
	public static final int MAX_SIZE = 8;
	public static final MonitorWall NOT_MASTER = new MonitorWall(false, 0, 0);

	/** Richtung „rechts“ aus Sicht eines Betrachters, der auf einen Monitor mit dieser Ausrichtung schaut. */
	public static Direction right(Direction facing) {
		return facing.getCounterClockWise();
	}

	public static MonitorWall compute(BlockGetter level, BlockPos pos, Direction facing, ScreenType type, int plantId) {
		Direction right = right(facing);
		if (matches(level, pos.relative(right.getOpposite()), facing, type, plantId) || matches(level, pos.below(), facing, type, plantId)) {
			return NOT_MASTER;
		}
		int width = 1;
		while (width < MAX_SIZE && matches(level, pos.relative(right, width), facing, type, plantId)) {
			width++;
		}
		int height = 1;
		outer:
		while (height < MAX_SIZE) {
			BlockPos row = pos.above(height);
			for (int x = 0; x < width; x++) {
				if (!matches(level, row.relative(right, x), facing, type, plantId)) {
					break outer;
				}
			}
			height++;
		}
		return new MonitorWall(true, width, height);
	}

	private static boolean matches(BlockGetter level, BlockPos pos, Direction facing, ScreenType type, int plantId) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof MonitorBlock) || state.getValue(MonitorBlock.FACING) != facing) {
			return false;
		}
		return level.getBlockEntity(pos) instanceof MonitorBlockEntity be && be.screenType() == type && be.plantId() == plantId;
	}
}
