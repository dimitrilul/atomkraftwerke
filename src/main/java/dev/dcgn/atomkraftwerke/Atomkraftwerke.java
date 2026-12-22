package dev.dcgn.atomkraftwerke;

import dev.dcgn.atomkraftwerke.command.AkwCommand;
import dev.dcgn.atomkraftwerke.networking.ModNetworking;
import dev.dcgn.atomkraftwerke.registry.ModBlockEntities;
import dev.dcgn.atomkraftwerke.registry.ModBlocks;
import dev.dcgn.atomkraftwerke.registry.ModCreativeTab;
import dev.dcgn.atomkraftwerke.registry.ModParticles;
import dev.dcgn.atomkraftwerke.simulation.server.PlantManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Gemeinsamer Einstiegspunkt (Server und Client). */
public class Atomkraftwerke implements ModInitializer {
	public static final String MOD_ID = "atomkraftwerke";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModBlocks.init();
		ModBlockEntities.init();
		ModParticles.init();
		ModCreativeTab.init();
		ModNetworking.init();
		PlantManager.init();
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> AkwCommand.register(dispatcher));
		LOGGER.info("Atomkraftwerke initialisiert");
	}
}
