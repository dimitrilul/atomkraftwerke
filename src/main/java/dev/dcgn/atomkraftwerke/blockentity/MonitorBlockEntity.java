package dev.dcgn.atomkraftwerke.blockentity;

import dev.dcgn.atomkraftwerke.monitors.ScreenType;
import dev.dcgn.atomkraftwerke.registry.ModBlockEntities;
import dev.dcgn.atomkraftwerke.simulation.server.PlantManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Speichert nur Anlagen-ID und Bildschirmtyp; keine Simulationslogik (Architekturprinzip 4). */
public class MonitorBlockEntity extends BlockEntity {
	private int plantId;
	private ScreenType screenType = ScreenType.REACTOR_OVERVIEW;
	/** Nur auf dem Client: zwischengespeicherter Bildschirminhalt des Renderers. */
	public @Nullable Object clientRenderCache;

	public MonitorBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.MONITOR, pos, state);
	}

	public ScreenType screenType() {
		return screenType;
	}

	public int plantId() {
		return plantId;
	}

	public void setPlantId(int plantId) {
		this.plantId = PlantManager.clampId(plantId);
		setChangedAndSync();
	}

	public void setScreenType(ScreenType type) {
		this.screenType = type;
		setChangedAndSync();
	}

	public void cycleScreenType() {
		setScreenType(screenType.next());
	}

	private void setChangedAndSync() {
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		plantId = PlantManager.clampId(input.getIntOr("plant", 0));
		screenType = ScreenType.byOrdinal(input.getIntOr("screen", 0));
		clientRenderCache = null;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("plant", plantId);
		output.putInt("screen", screenType.ordinal());
	}

	@Override
	public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveCustomOnly(registries);
	}
}
