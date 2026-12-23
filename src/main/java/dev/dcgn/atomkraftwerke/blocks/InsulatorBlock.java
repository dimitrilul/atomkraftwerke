package dev.dcgn.atomkraftwerke.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Stabisolator: stapelbar; zu waagerechten Ketten (Leiterseilen) an den Seiten zeigt er eine Klemme. */
public class InsulatorBlock extends Block {
	public static final MapCodec<InsulatorBlock> CODEC = simpleCodec(InsulatorBlock::new);
	private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);

	public InsulatorBlock(BlockBehaviour.Properties properties) {
		super(properties);
		BlockState state = stateDefinition.any();
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			state = state.setValue(side(dir), false);
		}
		registerDefaultState(state);
	}

	private static BooleanProperty side(Direction dir) {
		return PipeBlock.PROPERTY_BY_DIRECTION.get(dir);
	}

	private static boolean isConductor(BlockState state, Direction dir) {
		return state.getBlock() instanceof ChainBlock && state.getValue(BlockStateProperties.AXIS) == dir.getAxis();
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
			BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		return dir.getAxis().isHorizontal() ? state.setValue(side(dir), isConductor(neighbourState, dir)) : state;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST);
	}
}
