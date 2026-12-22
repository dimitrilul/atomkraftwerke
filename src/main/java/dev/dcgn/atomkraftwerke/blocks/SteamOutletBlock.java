package dev.dcgn.atomkraftwerke.blocks;

import com.mojang.serialization.MapCodec;
import dev.dcgn.atomkraftwerke.blockentity.SteamOutletBlockEntity;
import dev.dcgn.atomkraftwerke.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Dampfauslass für Kühltürme: weiße Schwaden, deren Stärke von der Abwärme der Anlage abhängt. */
public class SteamOutletBlock extends BaseEntityBlock {
	public static final MapCodec<SteamOutletBlock> CODEC = simpleCodec(SteamOutletBlock::new);

	public SteamOutletBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new SteamOutletBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? createTickerHelper(type, ModBlockEntities.STEAM_OUTLET, SteamOutletBlockEntity::clientTick) : null;
	}
}
