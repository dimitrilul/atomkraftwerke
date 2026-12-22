package dev.dcgn.atomkraftwerke.registry;

import dev.dcgn.atomkraftwerke.Atomkraftwerke;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/** Registrierung der Partikel. */
public final class ModParticles {
	public static final SimpleParticleType STEAM = Registry.register(BuiltInRegistries.PARTICLE_TYPE, Atomkraftwerke.id("steam"),
			FabricParticleTypes.simple(true));

	private ModParticles() {
	}

	public static void init() {
	}
}
