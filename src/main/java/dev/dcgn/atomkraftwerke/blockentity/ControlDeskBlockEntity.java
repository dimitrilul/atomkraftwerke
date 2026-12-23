package dev.dcgn.atomkraftwerke.blockentity;

import dev.dcgn.atomkraftwerke.controls.ConsoleType;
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

/** Speichert Anlagen-ID, Konsolentyp, Schutzkappe und den letzten Tastendruck (für die Tastenbeleuchtung). */
public class ControlDeskBlockEntity extends BlockEntity {
	private ConsoleType consoleType = ConsoleType.STATION;
	private boolean coverOpen;
	private int pressedButton = -1;
	private int pressCount;
	/** Nur auf dem Client: Darstellungszustand des Renderers. */
	public @Nullable Object clientRenderCache;
	private int plantId;

	public ControlDeskBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CONTROL_DESK, pos, state);
	}

	public int plantId() {
		return plantId;
	}

	public void setPlantId(int plantId) {
		this.plantId = PlantManager.clampId(plantId);
		sync();
	}

	public ConsoleType consoleType() {
		return consoleType;
	}

	public boolean coverOpen() {
		return coverOpen;
	}

	public int pressedButton() {
		return pressedButton;
	}

	public int pressCount() {
		return pressCount;
	}

	public void setConsoleType(ConsoleType type) {
		consoleType = type;
		coverOpen = false;
		pressedButton = -1;
		sync();
	}

	public void setCoverOpen(boolean open) {
		if (coverOpen != open) {
			coverOpen = open;
			sync();
		}
	}

	public void markPressed(int button) {
		pressedButton = button;
		pressCount++;
		sync();
	}

	private void sync() {
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		plantId = PlantManager.clampId(input.getIntOr("plant", 0));
		consoleType = ConsoleType.byOrdinal(input.getIntOr("console", 0));
		coverOpen = input.getBooleanOr("cover_open", false);
		pressedButton = input.getIntOr("pressed", -1);
		pressCount = input.getIntOr("press_count", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("plant", plantId);
		output.putInt("console", consoleType.ordinal());
		output.putBoolean("cover_open", coverOpen);
		output.putInt("pressed", pressedButton);
		output.putInt("press_count", pressCount);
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
