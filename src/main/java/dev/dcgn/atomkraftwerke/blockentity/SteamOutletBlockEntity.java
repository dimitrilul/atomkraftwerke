package dev.dcgn.atomkraftwerke.blockentity;

import dev.dcgn.atomkraftwerke.registry.ModBlockEntities;
import dev.dcgn.atomkraftwerke.registry.ModParticles;
import dev.dcgn.atomkraftwerke.simulation.server.PlantManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.function.IntToDoubleFunction;

/** Erzeugt auf dem Client Dampfschwaden über einem Kühlturm. Gespeichert wird nur die Anlagen-ID. */
public class SteamOutletBlockEntity extends BlockEntity {
	private static final double RADIUS = 4.5;
	private static final double MAX_PER_TICK = 4;
	/** Dampfmenge von 0 bis 1 je Anlagen-ID; der Client setzt hier die Abwärme der Anlage ein. */
	public static IntToDoubleFunction intensity = plantId -> 1;
	private int plantId;

	public SteamOutletBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.STEAM_OUTLET, pos, state);
	}

	public int plantId() {
		return plantId;
	}

	public void setPlantId(int plantId) {
		this.plantId = PlantManager.clampId(plantId);
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		plantId = PlantManager.clampId(input.getIntOr("plant", 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("plant", plantId);
	}

	@Override
	public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveCustomOnly(registries);
	}

	public static void clientTick(Level level, BlockPos pos, BlockState state, SteamOutletBlockEntity be) {
		RandomSource random = level.getRandom();
		double amount = MAX_PER_TICK * intensity.applyAsDouble(be.plantId);
		int count = (int) amount + (random.nextDouble() < amount - (int) amount ? 1 : 0);
		for (int i = 0; i < count; i++) {
			double r = RADIUS * Math.sqrt(random.nextDouble());
			double a = random.nextDouble() * 2 * Math.PI;
			level.addAlwaysVisibleParticle(ModParticles.STEAM, true, pos.getX() + 0.5 + r * Math.cos(a), pos.getY() + 1.5,
					pos.getZ() + 0.5 + r * Math.sin(a), 0, 0.1 + 0.03 * random.nextDouble(), 0);
		}
	}
}
