package dev.dcgn.atomkraftwerke.registry;

import dev.dcgn.atomkraftwerke.Atomkraftwerke;
import dev.dcgn.atomkraftwerke.blockentity.ControlDeskBlockEntity;
import dev.dcgn.atomkraftwerke.blockentity.MonitorBlockEntity;
import dev.dcgn.atomkraftwerke.blockentity.ReactorControllerBlockEntity;
import dev.dcgn.atomkraftwerke.blockentity.SteamOutletBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Registrierung der Block Entities. */
public final class ModBlockEntities {
	public static final BlockEntityType<MonitorBlockEntity> MONITOR = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			Atomkraftwerke.id("monitor"), FabricBlockEntityTypeBuilder.create(MonitorBlockEntity::new, ModBlocks.MONITOR).build());
	public static final BlockEntityType<ReactorControllerBlockEntity> REACTOR_CONTROLLER = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, Atomkraftwerke.id("reactor_controller"),
			FabricBlockEntityTypeBuilder.create(ReactorControllerBlockEntity::new, ModBlocks.REACTOR_CONTROLLER).build());

	public static final BlockEntityType<ControlDeskBlockEntity> CONTROL_DESK = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			Atomkraftwerke.id("control_desk"), FabricBlockEntityTypeBuilder.create(ControlDeskBlockEntity::new, ModBlocks.CONTROL_DESK).build());

	public static final BlockEntityType<SteamOutletBlockEntity> STEAM_OUTLET = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			Atomkraftwerke.id("steam_outlet"), FabricBlockEntityTypeBuilder.create(SteamOutletBlockEntity::new, ModBlocks.STEAM_OUTLET).build());

	private ModBlockEntities() {
	}

	public static void init() {
	}
}
