package dev.dcgn.atomkraftwerke.gametest;

import dev.dcgn.atomkraftwerke.blockentity.ControlDeskBlockEntity;
import dev.dcgn.atomkraftwerke.client.ClientPlantCache;
import dev.dcgn.atomkraftwerke.client.video.VideoRecorder;
import dev.dcgn.atomkraftwerke.controls.ConsoleAction;
import dev.dcgn.atomkraftwerke.controls.ConsoleType;
import dev.dcgn.atomkraftwerke.demo.DemoPlantBuilder;
import dev.dcgn.atomkraftwerke.simulation.CommandType;
import dev.dcgn.atomkraftwerke.simulation.ControlCommand;
import dev.dcgn.atomkraftwerke.simulation.Measurement;
import dev.dcgn.atomkraftwerke.simulation.PlantSnapshot;
import dev.dcgn.atomkraftwerke.simulation.server.PlantManager;
import dev.dcgn.atomkraftwerke.video.RecordingSession;
import dev.dcgn.atomkraftwerke.video.VideoScript;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Bedient die Pulte mit echten Klicks und nimmt das Video über {@code /akw video} auf.
 * Szene wählen: {@code -Dakw.test.scene=7}. Im Container mit kleiner Auflösung und Bildrate starten.
 */
public class VideoGameTest implements FabricClientGameTest {
	private static final int GROUND = -60;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		if (!ScreenshotGameTest.enabled("video")) {
			return;
		}
		// Der Screenshot-Test blendet die Oberfläche aus und läuft unter Umständen vorher.
		ctx.runOnClient(mc -> mc.options.hideGui = false);
		try {
			crashDuringRecording(ctx);
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		try (TestSingleplayerContext sp = ctx.worldBuilder().adjustSettings(ScreenshotGameTest::flatCreative).create()) {
			TestServerContext server = sp.getServer();
			server.runCommand("execute in minecraft:overworld positioned 0 " + GROUND + " 0 run akw demo");
			server.runCommand("tp @a 0.5 " + GROUND + " -7");
			ctx.waitTicks(60);
			List<BlockState> first = server.computeOnServer(VideoGameTest::site);
			server.runCommand("execute in minecraft:overworld positioned 0 " + GROUND + " 0 run akw demo");
			ctx.waitTicks(60);
			List<BlockState> second = server.computeOnServer(VideoGameTest::site);
			List<String> different = IntStream.range(0, first.size()).filter(i -> first.get(i) != second.get(i))
					.mapToObj(i -> first.get(i) + " -> " + second.get(i)).distinct().toList();
			check(different.isEmpty(), "erneuter Bau ergibt dieselbe Anlage: " + different);
			outdatedPlant(ctx, server);
			separatePlants(ctx, server);
			desks(ctx, server);
			check(server.computeOnServer(s -> !PlantManager.get(s).engine(1).state().scramActive),
					"Notabschaltung in Block 1 lässt Block 2 laufen");
			record(ctx, server);
			check(ctx.computeOnClient(mc -> ClientPlantCache.current(1) != null), "Daten von Block 2 überstehen die Aufnahme");
		}
	}

	/**
	 * Speichert die Welt mitten in einer Aufnahme und öffnet genau diesen Stand wieder, wie nach einem Absturz.
	 * Prüft nebenbei, wo die Anlage automatisch gebaut wird.
	 */
	private static void crashDuringRecording(ClientGameTestContext ctx) throws IOException {
		TestWorldSave save;
		Path copy;
		try (TestSingleplayerContext sp = ctx.worldBuilder().adjustSettings(ScreenshotGameTest::flatCreative).create()) {
			TestServerContext server = sp.getServer();
			save = sp.getWorldSave();
			// Unter einem Dach darf nicht automatisch gebaut werden, und eine Anlage im Nether zählt nicht.
			server.runCommand("setblock 0 " + (GROUND + 5) + " 0 minecraft:stone");
			server.runCommand("tp @a 0.5 " + GROUND + " 0.5");
			server.runCommand("execute as @a run akw video szene 1");
			ctx.waitTicks(20);
			check(!ctx.computeOnClient(mc -> VideoRecorder.isActive()), "keine Aufnahme auf bebautem Platz");
			check(server.computeOnServer(s -> DemoPlantBuilder.isUpgradeClear(s.overworld(), new BlockPos(0, GROUND, 0), 1)),
					"Blöcke innerhalb der alten Anlage verhindern das Vergrößern nicht");
			server.runCommand("execute in minecraft:the_nether positioned 0 60 0 run akw demo");
			check(server.computeOnServer(s -> PlantManager.get(s).demoOrigin() == null), "Anlage im Nether nicht für das Video gemerkt");
			server.runCommand("execute in minecraft:overworld positioned 0 " + GROUND + " 0 run akw demo");
			server.runCommand("time set 1000");
			server.runCommand("akw notabschaltung");
			ctx.waitTicks(20);
			copy = server.computeOnServer(s -> {
				// Fabrics Testwelten halten die Tageszeit an; hier soll sie laufen, damit der Unterschied sichtbar ist.
				s.overworld().getGameRules().set(GameRules.ADVANCE_TIME, true, s);
				RecordingSession session = RecordingSession.begin(s.getPlayerList().getPlayers().getFirst());
				check(session.startSnapshot().get(Measurement.HEAT_REJECTION) > 1900, "Vorlauf mit Nennbetrieb");
				s.saveEverything(true, true, true);
				Path target = Files.createTempDirectory("akw-absturz");
				copyTree(save.getSaveDirectory(), target);
				session.finish();
				return target;
			});
		}
		copyTree(copy, save.getSaveDirectory());
		try (TestSingleplayerContext sp = save.open()) {
			ctx.waitTicks(20);
			TestServerContext server = sp.getServer();
			check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().gameMode()) == GameType.CREATIVE,
					"Spielmodus nach Absturz wiederhergestellt");
			check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getY()) < GROUND + 2, "Position nach Absturz wiederhergestellt");
			check(server.computeOnServer(s -> s.overworld().getGameRules().get(GameRules.ADVANCE_TIME)), "Tageszeit läuft nach Absturz weiter");
			check(server.computeOnServer(s -> s.overworld().getOverworldClockTime()) < 2000, "Uhrzeit nach Absturz wiederhergestellt");
		}
	}

	private static void copyTree(Path from, Path to) throws IOException {
		try (Stream<Path> paths = Files.walk(from)) {
			for (Path p : paths.toList()) {
				Path target = to.resolve(from.relativize(p).toString());
				if (Files.isDirectory(p)) {
					Files.createDirectories(target);
				} else if (!p.getFileName().toString().equals("session.lock")) {
					Files.copy(p, target, StandardCopyOption.REPLACE_EXISTING);
				}
			}
		}
	}

	/** Eine Anlage alter Größe wird nicht automatisch vergrößert, wenn daneben schon etwas steht. */
	private static void outdatedPlant(ClientGameTestContext ctx, TestServerContext server) {
		BlockPos origin = new BlockPos(0, GROUND, 0);
		server.runOnServer(s -> PlantManager.get(s).setDemo(origin, 1));
		server.runCommand("execute as @a run akw video szene 1");
		ctx.waitTicks(20);
		check(!ctx.computeOnClient(mc -> VideoRecorder.isActive()), "keine Aufnahme, wenn der Platz zum Vergrößern belegt ist");
		check(server.computeOnServer(s -> PlantManager.get(s).demoVersion()) == 1, "alte Anlage nicht angetastet");
		server.runOnServer(s -> PlantManager.get(s).setDemo(origin, DemoPlantBuilder.VERSION));
	}

	/** Alle Blöcke des Werksgeländes; verdecktes Gras wird im Spiel von selbst zu Erde und zählt deshalb als Erde. */
	private static List<BlockState> site(MinecraftServer server) {
		List<BlockState> states = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(-60, GROUND - 3, -112, 70, GROUND + 36, 8)) {
			BlockState state = server.overworld().getBlockState(pos);
			states.add(state.is(Blocks.GRASS_BLOCK) ? Blocks.DIRT.defaultBlockState() : state);
		}
		return states;
	}

	/** Eine Notabschaltung in Block 2, per Schnittstelle und am Pult seiner Leitwarte, lässt Block 1 in Ruhe. */
	private static void separatePlants(ClientGameTestContext ctx, TestServerContext server) {
		server.runOnServer(s -> PlantManager.get(s).perform(1, ControlCommand.of(CommandType.SCRAM_TRIGGER)));
		check(server.computeOnServer(s -> PlantManager.get(s).engine(1).state().scramActive), "Block 2 abgeschaltet");
		check(server.computeOnServer(s -> !PlantManager.get(s).engine().state().scramActive), "Block 1 läuft weiter");
		server.runCommand("akw block 2 szenario normalbetrieb");
		ctx.waitTicks(10);
		check(server.computeOnServer(s -> !PlantManager.get(s).engine(1).state().scramActive), "Block 2 zurückgesetzt");

		// Die Leitwarte von Block 2 liegt westlich; wegen der Reichweite dorthin und danach zurück.
		int dx = DemoPlantBuilder.CONTROL_ROOM_TWO_X;
		server.runCommand("tp @a " + (dx + 0.5) + " " + GROUND + " -7");
		ctx.waitTicks(40);
		BlockPos scram = desk(ConsoleType.SCRAM).offset(dx, 0, 0);
		check(ctx.computeOnClient(mc -> mc.level.getBlockEntity(scram) instanceof ControlDeskBlockEntity be && be.plantId() == 1),
				"Pult von Block 2 kennt auf dem Client seine Anlage");
		click(ctx, scram, ConsoleType.SCRAM, ConsoleAction.SCRAM_BUTTON, 0);
		click(ctx, scram, ConsoleType.SCRAM, ConsoleAction.SCRAM_BUTTON, 0);
		check(server.computeOnServer(s -> PlantManager.get(s).engine(1).state().scramActive), "Pult von Block 2 löst in Block 2 aus");
		check(server.computeOnServer(s -> !PlantManager.get(s).engine().state().scramActive), "Block 1 läuft weiter");
		ctx.waitTicks(10);
		check(ctx.computeOnClient(mc -> ClientPlantCache.current(1).flag(PlantSnapshot.FLAG_SCRAM)
				&& !ClientPlantCache.current(0).flag(PlantSnapshot.FLAG_SCRAM)), "Client trennt die Blöcke");
		server.runCommand("akw block 2 szenario normalbetrieb");
		server.runCommand("tp @a 0.5 " + GROUND + " -7");
		ctx.waitTicks(40);
	}

	private static void desks(ClientGameTestContext ctx, TestServerContext server) {
		click(ctx, ConsoleType.PUMPS, ConsoleAction.PUMP_STOP, 1);
		check(server.computeOnServer(s -> !PlantManager.get(s).engine().state().pumpRunning[1]), "Pumpe 2 gestoppt");
		click(ctx, ConsoleType.PUMPS, ConsoleAction.PUMP_START, 1);
		check(server.computeOnServer(s -> PlantManager.get(s).engine().state().pumpRunning[1]), "Pumpe 2 gestartet");
		click(ctx, ConsoleType.RODS, ConsoleAction.ROD_INSERT, 0);
		check(server.computeOnServer(s -> PlantManager.get(s).engine().state().rodTarget > 0.39), "Stäbe fahren ein");
		click(ctx, ConsoleType.SCRAM, ConsoleAction.SCRAM_BUTTON, 0);
		check(server.computeOnServer(s -> !PlantManager.get(s).engine().state().scramActive), "erster Druck öffnet nur die Kappe");
		click(ctx, ConsoleType.SCRAM, ConsoleAction.SCRAM_BUTTON, 0);
		check(server.computeOnServer(s -> PlantManager.get(s).engine().state().scramActive), "zweiter Druck löst aus");
		click(ctx, ConsoleType.ALARMS, ConsoleAction.ACKNOWLEDGE_ALL, 0);
		check(server.computeOnServer(s -> PlantManager.get(s).engine().alarms().currentAlarms().stream()
				.noneMatch(a -> a.state.name().equals("ACTIVE_UNACKNOWLEDGED"))), "Alarme quittiert");
		// Kappe schließt sich nach 10 Sekunden von selbst.
		ctx.waitTicks(210);
		check(server.computeOnServer(s -> s.overworld().getBlockEntity(desk(ConsoleType.SCRAM)) instanceof ControlDeskBlockEntity be
				&& !be.coverOpen()), "Kappe geschlossen");
	}

	private static BlockPos desk(ConsoleType type) {
		return DemoPlantBuilder.desk(type).offset(0, GROUND, 0);
	}

	private static void click(ClientGameTestContext ctx, ConsoleType type, ConsoleAction action, int index) {
		click(ctx, desk(type), type, action, index);
	}

	private static void click(ClientGameTestContext ctx, BlockPos pos, ConsoleType type, ConsoleAction action, int index) {
		ConsoleType.Button b = type.buttons().get(type.indexOf(action, index));
		double size = ConsoleType.SURFACE;
		Vec3 hit = new Vec3(pos.getX() + (b.x() + b.w() / 2.0) / size, pos.getY() + 1, pos.getZ() + (b.y() + b.h() / 2.0) / size);
		ctx.runOnClient(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, Direction.UP, pos, false)));
		ctx.waitTicks(4);
	}

	/** Fenstergröße während der Aufnahme mehrfach ändern: Kein Bild darf in falscher Größe im Video landen. */
	private static void resizeDuringRecording(ClientGameTestContext ctx) {
		int[][] sizes = {{1280, 800}, {1024, 768}, {1001, 701}};
		int[] last = sizes[0];
		for (int i = 0; i < 90 && ctx.computeOnClient(mc -> VideoRecorder.isActive()); i++) {
			last = sizes[i % sizes.length];
			ctx.getInput().resizeWindow(last[0], last[1]);
			ctx.waitTicks(7);
		}
		int[] expected = last;
		ctx.waitFor(mc -> !VideoRecorder.isActive(), 1_000_000);
		check(ctx.computeOnClient(mc -> mc.getWindow().getWidth() == expected[0] && mc.getWindow().getHeight() == expected[1]
				&& mc.getMainRenderTarget().width == expected[0] && mc.getMainRenderTarget().height == expected[1]),
				"nach der Aufnahme gilt die aktuelle Fenstergröße");
	}

	private static void record(ClientGameTestContext ctx, TestServerContext server) {
		int scene = Integer.getInteger("akw.test.scene", 0);
		double timeBefore = server.computeOnServer(s -> PlantManager.get(s).engine().state().simulationTime);
		Path root = ctx.computeOnClient(mc -> mc.gameDirectory.toPath().resolve("atomkraftwerke-videos"));
		server.runCommand("execute as @a run akw video" + (scene == 0 ? "" : " szene " + scene));
		ctx.waitFor(mc -> VideoRecorder.isActive());
		resizeDuringRecording(ctx);
		ctx.waitTicks(10);
		check(server.computeOnServer(s -> PlantManager.get(s).engine().state().scramActive), "Anlagenzustand wiederhergestellt");
		check(server.computeOnServer(s -> PlantManager.get(s).engine().state().simulationTime) < timeBefore + 30, "Simulationszeit wiederhergestellt");
		check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().gameMode()) == GameType.CREATIVE, "Spielmodus wiederhergestellt");
		check(ctx.computeOnClient(mc -> !mc.options.hideGui), "Oberfläche wieder sichtbar");
		try (Stream<Path> runs = Files.list(root)) {
			Path newest = runs.max(Path::compareTo).orElseThrow();
			try (Stream<Path> files = Files.list(newest)) {
				List<String> names = files.map(p -> p.getFileName().toString()).sorted().toList();
				long videos = names.stream().filter(n -> n.endsWith(".mov") || n.endsWith(".mp4")).count();
				check(videos == (scene == 0 ? VideoScript.SCENES.size() : 1), "Videodateien: " + names);
			}
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	private static void check(boolean condition, String what) {
		if (!condition) {
			throw new AssertionError("Nicht erfüllt: " + what);
		}
	}
}
