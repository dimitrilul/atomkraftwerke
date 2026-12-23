package dev.dcgn.atomkraftwerke.blockentity;

import dev.dcgn.atomkraftwerke.registry.ModBlockEntities;
import dev.dcgn.atomkraftwerke.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.DoubleSupplier;

/** Erzeugt auf dem Client Dampfschwaden über einem Kühlturm. Hat keinen gespeicherten Zustand. */
public class SteamOutletBlockEntity extends BlockEntity {
	private static final double RADIUS = 4.5;
	private static final double MAX_PER_TICK = 4;
	/** Dampfmenge von 0 bis 1; der Client setzt hier die Abwärme der Anlage ein. */
	public static DoubleSupplier intensity = () -> 1;
	private int plantId;

	public SteamOutletBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.STEAM_OUTLET, pos, state);
	}

	public int plantId() {
		return plantId;
	}

	public void setPlantId(int plantId) {
		this.plantId = plantId;
		setChanged();
	}

	public static void clientTick(Level level, BlockPos pos, BlockState state, SteamOutletBlockEntity be) {
		RandomSource random = level.getRandom();
		double amount = MAX_PER_TICK * intensity.getAsDouble();
		int count = (int) amount + (random.nextDouble() < amount - (int) amount ? 1 : 0);
		for (int i = 0; i < count; i++) {
			double r = RADIUS * Math.sqrt(random.nextDouble());
			double a = random.nextDouble() * 2 * Math.PI;
			level.addAlwaysVisibleParticle(ModParticles.STEAM, true, pos.getX() + 0.5 + r * Math.cos(a), pos.getY() + 1.5,
					pos.getZ() + 0.5 + r * Math.sin(a), 0, 0.1 + 0.03 * random.nextDouble(), 0);
		}
	}
}
