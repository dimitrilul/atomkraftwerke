package dev.dcgn.atomkraftwerke.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.dcgn.atomkraftwerke.blockentity.ControlDeskBlockEntity;
import dev.dcgn.atomkraftwerke.blockentity.MonitorBlockEntity;
import dev.dcgn.atomkraftwerke.blockentity.ReactorControllerBlockEntity;
import dev.dcgn.atomkraftwerke.blockentity.SteamOutletBlockEntity;
import dev.dcgn.atomkraftwerke.demo.DemoPlantBuilder;
import dev.dcgn.atomkraftwerke.networking.StartVideoPayload;
import dev.dcgn.atomkraftwerke.simulation.CommandType;
import dev.dcgn.atomkraftwerke.simulation.ControlCommand;
import dev.dcgn.atomkraftwerke.simulation.DerivedValues;
import dev.dcgn.atomkraftwerke.simulation.PlantState;
import dev.dcgn.atomkraftwerke.simulation.Scenario;
import dev.dcgn.atomkraftwerke.simulation.SimulationEngine;
import dev.dcgn.atomkraftwerke.simulation.server.PlantManager;
import dev.dcgn.atomkraftwerke.util.GermanFormat;
import dev.dcgn.atomkraftwerke.video.VideoScene;
import dev.dcgn.atomkraftwerke.video.VideoScript;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Arrays;

/**
 * Operator-Befehl {@code /akw} für Szenarien, Zeitraffer und Bedienung ohne Konsole
 * (siehe docs/project.md, Abschnitt 6.9).
 */
public final class AkwCommand {
	private AkwCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> block = Commands.literal("block");
		for (int id = 0; id < PlantManager.PLANT_COUNT; id++) {
			block.then(plantCommands(Commands.literal(Integer.toString(id + 1)), id));
		}
		// Ohne „block <Nummer>“ gelten die Befehle für Block 1.
		dispatcher.register(plantCommands(Commands.literal("akw"), PlantManager.PLANT_ID)
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(block)
				.then(Commands.literal("zuordnen")
						.then(Commands.argument("pos", BlockPosArgument.blockPos())
								.then(Commands.argument("block", IntegerArgumentType.integer(1, PlantManager.PLANT_COUNT))
										.executes(AkwCommand::assign))))
				.then(Commands.literal("demo").executes(AkwCommand::demo))
				.then(Commands.literal("video").executes(c -> video(c, 0))
						.then(Commands.literal("liste").executes(AkwCommand::videoList))
						.then(Commands.literal("szene")
								.then(Commands.argument("nummer", IntegerArgumentType.integer(1, VideoScript.SCENES.size()))
										.executes(c -> video(c, IntegerArgumentType.getInteger(c, "nummer")))))));
	}

	/** Hängt die Befehle zur Bedienung eines Kraftwerksblocks an. */
	private static LiteralArgumentBuilder<CommandSourceStack> plantCommands(LiteralArgumentBuilder<CommandSourceStack> node, int plant) {
		return node
				.then(Commands.literal("status").executes(c -> status(c, plant)))
				.then(Commands.literal("szenario")
						.then(Commands.argument("name", StringArgumentType.word())
								.suggests((c, b) -> SharedSuggestionProvider.suggest(
										Arrays.stream(Scenario.values()).map(Scenario::commandName), b))
								.executes(c -> scenario(c, plant))))
				.then(Commands.literal("zeitraffer")
						.then(Commands.argument("faktor", DoubleArgumentType.doubleArg(1, 60))
								.executes(c -> send(c, plant, ControlCommand.value(CommandType.SET_TIME_SCALE,
										DoubleArgumentType.getDouble(c, "faktor")), "Zeitraffer gesetzt"))))
				.then(Commands.literal("staebe")
						.then(Commands.argument("einfahrgrad", DoubleArgumentType.doubleArg(0, 1))
								.executes(c -> send(c, plant, ControlCommand.value(CommandType.ROD_SET_TARGET,
										DoubleArgumentType.getDouble(c, "einfahrgrad")), "Stabsollwert gesetzt"))))
				.then(Commands.literal("notabschaltung")
						.executes(c -> send(c, plant, ControlCommand.of(CommandType.SCRAM_TRIGGER), "Notabschaltung ausgelöst")))
				.then(Commands.literal("ruecksetzen")
						.executes(c -> send(c, plant, ControlCommand.of(CommandType.SCRAM_RESET), "Rücksetzen angefordert")))
				.then(Commands.literal("quittieren")
						.executes(c -> send(c, plant, ControlCommand.of(CommandType.ALARM_ACKNOWLEDGE_ALL), "Alle Alarme quittiert")))
				.then(Commands.literal("pumpe")
						.then(Commands.argument("nummer", IntegerArgumentType.integer(1, 4))
								.then(Commands.literal("start").executes(c -> send(c, plant, ControlCommand.of(
										CommandType.PRIMARY_PUMP_START, IntegerArgumentType.getInteger(c, "nummer") - 1), "Pumpe gestartet")))
								.then(Commands.literal("stopp").executes(c -> send(c, plant, ControlCommand.of(
										CommandType.PRIMARY_PUMP_STOP, IntegerArgumentType.getInteger(c, "nummer") - 1), "Pumpe gestoppt")))))
				.then(Commands.literal("kuehlwasser")
						.then(Commands.literal("start").executes(c -> send(c, plant, ControlCommand.of(CommandType.COOLING_PUMP_START),
								"Kühlwasserpumpe gestartet")))
						.then(Commands.literal("stopp").executes(c -> send(c, plant, ControlCommand.of(CommandType.COOLING_PUMP_STOP),
								"Kühlwasserpumpe gestoppt"))));
	}

	/** Zusatz für Rückmeldungen; Block 1 ist der Normalfall und wird nicht genannt. */
	private static String suffix(int plant) {
		return plant == PlantManager.PLANT_ID ? "" : " (Block " + (plant + 1) + ")";
	}

	private static int send(CommandContext<CommandSourceStack> c, int plant, ControlCommand command, String message) {
		PlantManager.get(c.getSource().getServer()).submit(plant, command);
		c.getSource().sendSuccess(() -> Component.literal(message + suffix(plant)), true);
		return 1;
	}

	private static int scenario(CommandContext<CommandSourceStack> c, int plant) {
		String name = StringArgumentType.getString(c, "name");
		Scenario scenario = Scenario.byCommandName(name);
		if (scenario == null) {
			c.getSource().sendFailure(Component.literal("Unbekanntes Szenario: " + name));
			return 0;
		}
		PlantManager manager = PlantManager.get(c.getSource().getServer());
		manager.submit(plant, ControlCommand.scenario(scenario));
		c.getSource().sendSuccess(() -> Component.literal("Szenario gestartet: " + scenario.commandName() + suffix(plant)), true);
		return 1;
	}

	private static int status(CommandContext<CommandSourceStack> c, int plant) {
		SimulationEngine e = PlantManager.get(c.getSource().getServer()).engine(plant);
		PlantState s = e.state();
		DerivedValues d = e.derived();
		String text = "Block " + (plant + 1)
				+ "\nBetriebszustand: " + s.mode.germanName()
				+ "\nThermische Leistung: " + GermanFormat.number(d.thermalPowerMw, 1) + " MW (thermisch)"
				+ "\nElektrische Leistung: " + GermanFormat.number(d.electricalPowerMw, 1) + " MW (elektrisch)"
				+ "\nKerntemperatur: " + GermanFormat.number(s.coreTemperature, 1) + " °C"
				+ "\nPrimärdruck: " + GermanFormat.number(d.primaryPressureBar, 1) + " bar"
				+ "\nSteuerstäbe: " + GermanFormat.number(s.rodInsertion * 100, 1) + " % eingefahren"
				+ "\nReaktordruckbehälter: " + (e.rpvFormed() ? "gebildet" : "fehlt")
				+ "\nSimulationszeit: " + GermanFormat.duration(s.simulationTime) + ", Zeitraffer "
				+ GermanFormat.number(s.timeScale, 0) + "×";
		c.getSource().sendSuccess(() -> Component.literal(text), false);
		return 1;
	}

	/** Ordnet einen Monitor, ein Pult, einen RDB-Controller oder Dampfauslass einem Kraftwerksblock zu. */
	private static int assign(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		CommandSourceStack source = c.getSource();
		BlockPos pos = BlockPosArgument.getLoadedBlockPos(c, "pos");
		int number = IntegerArgumentType.getInteger(c, "block");
		int plant = number - 1;
		switch (source.getLevel().getBlockEntity(pos)) {
			case MonitorBlockEntity be -> be.setPlantId(plant);
			case ControlDeskBlockEntity be -> be.setPlantId(plant);
			case ReactorControllerBlockEntity be -> be.setPlantId(plant);
			case SteamOutletBlockEntity be -> be.setPlantId(plant);
			case null, default -> {
				source.sendFailure(Component.literal("Bei " + pos.toShortString()
						+ " steht kein Monitor, Bedienpult, RDB-Controller oder Dampfauslass."));
				return 0;
			}
		}
		source.sendSuccess(() -> Component.literal("Bei " + pos.toShortString() + " gehört jetzt zu Block " + number), true);
		return 1;
	}

	/** Startet die Videoaufnahme auf dem Client des Spielers; bei Bedarf wird vorher die Demonstrationsanlage gebaut. */
	private static int video(CommandContext<CommandSourceStack> c, int scene) throws CommandSyntaxException {
		CommandSourceStack source = c.getSource();
		ServerPlayer player = source.getPlayerOrException();
		if (!source.getServer().isSingleplayerOwner(player.nameAndId()) || source.getServer().isPublished()) {
			source.sendFailure(Component.literal("Die Videoaufnahme geht nur im Einzelspielermodus, nicht in einer für das LAN geöffneten Welt."));
			return 0;
		}
		PlantManager plant = PlantManager.get(source.getServer());
		ServerLevel level = source.getServer().overworld();
		BlockPos origin = plant.demoOrigin();
		if (origin == null) {
			// Außerhalb einer Flachwelt würde der Bau ungefragt Gelände zerstören.
			if (!level.isFlat() || player.level() != level) {
				source.sendFailure(Component.literal("Es gibt noch keine Demonstrationsanlage. Bitte zuerst /akw demo an einer "
						+ "ebenen Stelle der Oberwelt ausführen (am besten in einer Flachwelt)."));
				return 0;
			}
			BlockPos feet = player.blockPosition();
			// Höhe des unbebauten Geländes, nicht des Dachs, unter dem der Spieler vielleicht steht
			int ground = level.getChunkSource().getGenerator().getBaseHeight(feet.getX(), feet.getZ(),
					Heightmap.Types.MOTION_BLOCKING, level, level.getChunkSource().randomState());
			origin = feet.atY(ground);
			if (!DemoPlantBuilder.isSiteClear(level, origin)) {
				source.sendFailure(Component.literal("Hier ist nicht genug freier Platz für die Demonstrationsanlage (131 × 121 Blöcke). "
						+ "Bitte an eine freie Stelle gehen. /akw demo baut auch hier, ersetzt aber alles, was dort steht."));
				return 0;
			}
			DemoPlantBuilder.build(level, origin, Direction.NORTH);
		} else if (plant.demoVersion() < DemoPlantBuilder.VERSION) {
			// Die neue Anlage ist größer als die alte: nicht ungefragt Gebautes daneben ersetzen.
			if (!DemoPlantBuilder.isUpgradeClear(level, origin, plant.demoVersion())) {
				source.sendFailure(Component.literal("Die vergrößerte Demonstrationsanlage (131 × 121 Blöcke) braucht freien Platz "
						+ "nördlich und westlich der bisherigen Anlage. /akw demo baut trotzdem, ersetzt aber alles, was dort steht."));
				return 0;
			}
			DemoPlantBuilder.build(level, origin, Direction.NORTH);
		}
		ServerPlayNetworking.send(player, new StartVideoPayload(scene));
		return 1;
	}

	private static int videoList(CommandContext<CommandSourceStack> c) {
		StringBuilder text = new StringBuilder("Szenen des Erklärvideos:");
		for (VideoScene s : VideoScript.SCENES) {
			text.append("\n").append(s.number()).append(". ").append(s.title()).append(" (")
					.append(Math.round(s.duration())).append(" s)");
		}
		text.append("\nGesamt: ").append(GermanFormat.number(VideoScript.totalDuration() / 60, 1)).append(" Minuten");
		c.getSource().sendSuccess(() -> Component.literal(text.toString()), false);
		return 1;
	}

	private static int demo(CommandContext<CommandSourceStack> c) {
		CommandSourceStack source = c.getSource();
		BlockPos origin = BlockPos.containing(source.getPosition());
		DemoPlantBuilder.build(source.getLevel(), origin, Direction.NORTH);
		source.sendSuccess(() -> Component.literal("Demonstrationsanlage gebaut bei " + origin.toShortString()), true);
		return 1;
	}
}
