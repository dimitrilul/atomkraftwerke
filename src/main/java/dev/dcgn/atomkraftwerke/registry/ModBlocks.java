package dev.dcgn.atomkraftwerke.registry;

import dev.dcgn.atomkraftwerke.Atomkraftwerke;
import dev.dcgn.atomkraftwerke.blocks.ControlDeskBlock;
import dev.dcgn.atomkraftwerke.blocks.InsulatorBlock;
import dev.dcgn.atomkraftwerke.blocks.MachineBlock;
import dev.dcgn.atomkraftwerke.blocks.MonitorBlock;
import dev.dcgn.atomkraftwerke.blocks.PipeBlock;
import dev.dcgn.atomkraftwerke.blocks.ReactorControllerBlock;
import dev.dcgn.atomkraftwerke.blocks.SteamOutletBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/** Zentrale Registrierung aller Blöcke und ihrer Items. */
public final class ModBlocks {
	private static final List<Block> ALL = new ArrayList<>();

	public static final Block REACTOR_VESSEL_CASING = register("reactor_vessel_casing", Block::new, metal(MapColor.COLOR_GRAY));
	public static final Block FUEL_ASSEMBLY = register("fuel_assembly", Block::new, metal(MapColor.COLOR_LIGHT_GREEN));
	public static final Block CONTROL_ROD_DRIVE = register("control_rod_drive", Block::new, metal(MapColor.METAL));
	public static final Block REACTOR_CONTROLLER = register("reactor_controller", ReactorControllerBlock::new,
			metal(MapColor.COLOR_GRAY).lightLevel(state -> state.getValue(ReactorControllerBlock.FORMED) ? 7 : 0));
	public static final Block COOLANT_PUMP = register("coolant_pump", MachineBlock::new, metal(MapColor.COLOR_RED));
	public static final Block PRESSURIZER = register("pressurizer", Block::new, metal(MapColor.METAL));
	public static final Block STEAM_GENERATOR = register("steam_generator", Block::new, metal(MapColor.METAL));
	public static final Block TURBINE = register("turbine", MachineBlock::new, metal(MapColor.COLOR_LIGHT_GRAY));
	public static final Block GENERATOR = register("generator", MachineBlock::new, metal(MapColor.COLOR_GREEN));
	public static final Block CONDENSER = register("condenser", Block::new, metal(MapColor.COLOR_LIGHT_BLUE));
	public static final Block COOLING_WATER_PUMP = register("cooling_water_pump", MachineBlock::new, metal(MapColor.COLOR_BLUE));
	public static final Block PIPE = register("pipe", PipeBlock::new, metal(MapColor.METAL).noOcclusion());
	public static final Block INSULATED_PIPE = register("insulated_pipe", PipeBlock::new, metal(MapColor.SNOW).noOcclusion());
	public static final Block MONITOR = register("monitor", MonitorBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.5f).sound(SoundType.METAL));
	public static final Block CONTROL_DESK = register("control_desk", ControlDeskBlock::new, metal(MapColor.COLOR_GRAY));

	public static final Block STEAM_OUTLET = register("steam_outlet", SteamOutletBlock::new, metal(MapColor.METAL));

	public static final Block TRANSFORMER = register("transformer", MachineBlock::new, metal(MapColor.COLOR_GREEN));
	public static final Block SWITCHGEAR = register("switchgear", MachineBlock::new, metal(MapColor.COLOR_LIGHT_GRAY));
	public static final Block INSULATOR = register("insulator", InsulatorBlock::new, metal(MapColor.COLOR_BROWN).noOcclusion());
	public static final Block DIESEL_GENERATOR = register("diesel_generator", MachineBlock::new, metal(MapColor.COLOR_YELLOW));
	public static final Block STORAGE_CASK = register("storage_cask", Block::new, metal(MapColor.COLOR_BLUE));

	private ModBlocks() {
	}

	private static BlockBehaviour.Properties metal(MapColor color) {
		return BlockBehaviour.Properties.of().mapColor(color).strength(3.0f, 6.0f).sound(SoundType.METAL).requiresCorrectToolForDrops();
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Atomkraftwerke.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, Atomkraftwerke.id(name));
		BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		ALL.add(block);
		return block;
	}

	public static List<Block> all() {
		return Collections.unmodifiableList(ALL);
	}

	public static void init() {
		// Lädt die Klasse und damit alle statischen Registrierungen.
	}
}
