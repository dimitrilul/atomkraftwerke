package dev.dcgn.atomkraftwerke.blockentity;

import dev.dcgn.atomkraftwerke.blocks.ReactorControllerBlock;
import dev.dcgn.atomkraftwerke.multiblock.MultiblockState;
import dev.dcgn.atomkraftwerke.multiblock.ReactorVesselStructure;
import dev.dcgn.atomkraftwerke.registry.ModBlockEntities;
import dev.dcgn.atomkraftwerke.simulation.server.PlantManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

/**
 * Block Entity des RDB-Controllers. Prüft das Muster höchstens einmal pro Sekunde und meldet den
 * Zustand an den {@link PlantManager}. Enthält keine Simulationslogik.
 */
public class ReactorControllerBlockEntity extends BlockEntity {
	private static final int CHECK_INTERVAL_TICKS = 20;
	private MultiblockState multiblockState = MultiblockState.INCOMPLETE;
	private int missingCount = -1;
	private int cooldown;
	private int plantId;

	public ReactorControllerBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.REACTOR_CONTROLLER, pos, state);
	}

	public int plantId() {
		return plantId;
	}

	public void setPlantId(int plantId) {
		this.plantId = plantId;
		setChanged();
	}

	public MultiblockState multiblockState() {
		return multiblockState;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, ReactorControllerBlockEntity be) {
		if (--be.cooldown > 0) {
			return;
		}
		be.cooldown = CHECK_INTERVAL_TICKS;
		be.validateNow();
	}

	public void validateNow() {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		BlockState state = getBlockState();
		List<BlockPos> wrong = ReactorVesselStructure.check(level, worldPosition, state.getValue(ReactorControllerBlock.FACING));
		if (wrong == null) {
			// Chunk nicht vollständig geladen: Prüfung verschieben, Zustand behalten.
			return;
		}
		missingCount = wrong.size();
		MultiblockState next;
		if (wrong.isEmpty()) {
			next = MultiblockState.FORMED;
		} else {
			next = multiblockState == MultiblockState.FORMED || multiblockState == MultiblockState.INVALID
					? MultiblockState.INVALID : MultiblockState.INCOMPLETE;
		}
		if (next != multiblockState) {
			multiblockState = next;
			setChanged();
		}
		boolean formed = next == MultiblockState.FORMED;
		if (state.getValue(ReactorControllerBlock.FORMED) != formed) {
			level.setBlockAndUpdate(worldPosition, state.setValue(ReactorControllerBlock.FORMED, formed));
		}
		PlantManager.get(serverLevel.getServer()).reportReactorVessel(worldPosition, formed);
	}

	public Component statusMessage() {
		if (multiblockState == MultiblockState.FORMED) {
			return Component.literal("Reaktordruckbehälter: gebildet");
		}
		return Component.literal("Reaktordruckbehälter: " + multiblockState.germanName()
				+ (missingCount > 0 ? " (" + missingCount + " Blöcke fehlen oder sind falsch)" : ""));
	}

	/** Wird nur beim Abbau aufgerufen, nicht beim Entladen des Chunks. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (level instanceof ServerLevel serverLevel) {
			PlantManager.get(serverLevel.getServer()).reportReactorVessel(worldPosition, false);
		}
		super.preRemoveSideEffects(pos, state);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		int ordinal = input.getIntOr("multiblock", 0);
		MultiblockState[] all = MultiblockState.values();
		multiblockState = all[Math.max(0, Math.min(all.length - 1, ordinal))];
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("multiblock", multiblockState.ordinal());
	}
}
