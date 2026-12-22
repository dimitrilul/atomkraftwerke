package dev.dcgn.atomkraftwerke.gametest;

import dev.dcgn.atomkraftwerke.blockentity.ReactorControllerBlockEntity;
import dev.dcgn.atomkraftwerke.demo.DemoPlantBuilder;
import dev.dcgn.atomkraftwerke.multiblock.MultiblockState;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Baut die Demonstrationsanlage in einer Flachwelt, spielt die Videoszenen durch und speichert Screenshots.
 * Start: {@code ./gradlew runClientGameTest} (im Container unter Xvfb).
 */
public class ScreenshotGameTest implements FabricClientGameTest {
	private static final Logger LOGGER = LoggerFactory.getLogger("atomkraftwerke-screenshots");
	/** Oberkante der Standard-Flachwelt: Spieler stehen auf y = -60. */
	private static final int GROUND = -60;
	private static final int WIDTH = Integer.getInteger("akw.shotWidth", 1600);
	private static final int HEIGHT = Integer.getInteger("akw.shotHeight", 900);
	private final List<Path> shots = new ArrayList<>();

	@Override
	public void runTest(ClientGameTestContext ctx) {
		if (!enabled("screenshots")) {
			return;
		}
		ctx.runOnClient(mc -> {
			mc.options.hideGui = true;
			mc.options.fov().set(70);
			mc.options.gamma().set(1.0);
		});
		try (TestSingleplayerContext sp = ctx.worldBuilder().adjustSettings(ScreenshotGameTest::flatCreative).create()) {
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule advance_weather false");
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("gamemode creative @a");
			server.runCommand("execute in minecraft:overworld positioned 0 " + GROUND + " 0 run akw demo");
			fly(server);
			ctx.waitTicks(60);
			boolean formed = server.computeOnServer(s -> {
				BlockPos controller = new BlockPos(DemoPlantBuilder.REACTOR_CENTER.getX(), GROUND + 1, DemoPlantBuilder.REACTOR_CENTER.getZ() + 1);
				return s.overworld().getBlockEntity(controller) instanceof ReactorControllerBlockEntity be
						&& be.multiblockState() == MultiblockState.FORMED;
			});
			LOGGER.info("Reaktordruckbehälter gebildet: {}", formed);
			server.runCommand("akw szenario normalbetrieb");
			server.runCommand("akw zeitraffer 10");
			ctx.waitTicks(200);

			// Außenansichten
			lookAt(ctx, sp, "01_anlage_luftbild", 34, GROUND + 38, 26, 16, GROUND + 4, -30);
			lookAt(ctx, sp, "02_anlage_bodenansicht", -30, GROUND + 3, 8, 10, GROUND + 6, -30);
			lookAt(ctx, sp, "03_kuehlturm", 34, GROUND + 6, -4, 50, GROUND + 18, -34);
			// Innenansichten
			lookAt(ctx, sp, "04_reaktorgebaeude_innen", -6.5, GROUND + 6, -27.5, -15, GROUND + 1.5, -34);
			lookAt(ctx, sp, "05_reaktordruckbehaelter", -15.5, GROUND + 3.5, -28.5, -14.5, GROUND + 2, -33.5);
			lookAt(ctx, sp, "06_maschinenhaus_innen", 12.5, GROUND + 6, -24.5, 25, GROUND + 1, -32);
			lookAt(ctx, sp, "07_leitwarte_normalbetrieb", 0.5, GROUND + 1, -2.6, 0.5, GROUND + 2.6, -13);

			// Nahaufnahmen aller Bildschirmtypen im Normalbetrieb
			closeUps(ctx, sp, "normal");

			// Szene 5: Steuerstäbe einfahren
			server.runCommand("akw szenario staebe_einfahren");
			server.runCommand("akw zeitraffer 20");
			ctx.waitTicks(120);
			wall(ctx, sp, "20_staebe_eingefahren_reaktorkern", -5.5, GROUND + 4, 2, 3, 2);
			wall(ctx, sp, "21_staebe_eingefahren_stromerzeugung", 5.5, GROUND + 2, 2, 3, 2);

			// Szene 6: Störfall – Pumpenausfall mit Temperaturanstieg
			server.runCommand("akw szenario normalbetrieb");
			server.runCommand("akw zeitraffer 10");
			ctx.waitTicks(40);
			server.runCommand("akw szenario temperaturanstieg");
			ctx.waitTicks(30);
			wall(ctx, sp, "30_pumpenausfall_primaerkreislauf", -5.5, GROUND + 2, 2, 3, 2);
			ctx.waitTicks(400);
			lookAt(ctx, sp, "31_stoerfall_leitwarte", 0.5, GROUND + 1, -2.6, 0.5, GROUND + 2.6, -13);
			wall(ctx, sp, "32_stoerfall_alarme", 5.5, GROUND + 4, 2, 3, 2);
			wall(ctx, sp, "33_stoerfall_uebersicht", 0, GROUND + 2.5, 2, 4, 3);
			wall(ctx, sp, "34_stoerfall_reaktorkern", -5.5, GROUND + 4, 2, 3, 2);

			// Szene 7: Notabschaltung
			server.runCommand("akw notabschaltung");
			ctx.waitTicks(20);
			lookAt(ctx, sp, "40_notabschaltung_leitwarte", 0.5, GROUND + 1, -2.6, 0.5, GROUND + 2.6, -13);
			wall(ctx, sp, "41_notabschaltung_uebersicht", 0, GROUND + 2.5, 2, 4, 3);
			wall(ctx, sp, "42_notabschaltung_alarme", 5.5, GROUND + 4, 2, 3, 2);

			// Szene 8: Nachzerfallswärme im Zeitraffer
			server.runCommand("akw zeitraffer 60");
			ctx.waitTicks(200);
			wall(ctx, sp, "50_nachzerfallswaerme_reaktorkern", -5.5, GROUND + 4, 2, 3, 2);
			wall(ctx, sp, "51_nachzerfallswaerme_stromerzeugung", 5.5, GROUND + 2, 2, 3, 2);

			// Szene 9: Wiederherstellung der Kühlung
			server.runCommand("akw szenario kuehlung_wiederherstellen");
			server.runCommand("akw quittieren");
			ctx.waitTicks(60);
			wall(ctx, sp, "60_kuehlung_wiederhergestellt_primaerkreislauf", -5.5, GROUND + 2, 2, 3, 2);
			wall(ctx, sp, "61_kuehlung_wiederhergestellt_alarme", 5.5, GROUND + 4, 2, 3, 2);

			LOGGER.info("Screenshots gespeichert: {}", shots);
		}
	}

	/** Mit {@code -Dakw.test=screenshots} oder {@code video} läuft nur einer der beiden Tests. */
	static boolean enabled(String test) {
		return System.getProperty("akw.test", test).equals(test);
	}

	static void flatCreative(WorldCreationUiState state) {
		Predicate<WorldCreationUiState.WorldTypeEntry> flat = e -> e.preset() != null && e.preset().is(WorldPresets.FLAT);
		state.getNormalPresetList().stream().filter(flat).findFirst()
				.or(() -> state.getAltPresetList().stream().filter(flat).findFirst())
				.ifPresent(state::setWorldType);
		state.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
	}

	private void closeUps(ClientGameTestContext ctx, TestSingleplayerContext sp, String suffix) {
		wall(ctx, sp, "10_reaktoruebersicht_" + suffix, 0, GROUND + 2.5, 2, 4, 3);
		wall(ctx, sp, "11_primaerkreislauf_" + suffix, -5.5, GROUND + 2, 2, 3, 2);
		wall(ctx, sp, "12_reaktorkern_" + suffix, -5.5, GROUND + 4, 2, 3, 2);
		wall(ctx, sp, "13_stromerzeugung_" + suffix, 5.5, GROUND + 2, 2, 3, 2);
		wall(ctx, sp, "14_alarme_" + suffix, 5.5, GROUND + 4, 2, 3, 2);
		// Seitenwände
		lookAt(ctx, sp, "15_sekundaerkreislauf_" + suffix, -5.0, GROUND + 0.4, -6.5, -7, GROUND + 2.0, -6.5);
		lookAt(ctx, sp, "16_turbine_generator_" + suffix, 6.0, GROUND + 0.4, -8.5, 8, GROUND + 2.0, -8.5);
	}

	/** Nahaufnahme einer Monitorwand an der Nordwand der Leitwarte (Vorderseite bei z = -12). */
	private void wall(ClientGameTestContext ctx, TestSingleplayerContext sp, String name, double centerX, double centerY,
			int unused, int width, int height) {
		double distance = Math.max(width * 0.62, height * 0.82) + 0.15;
		double eyeZ = -12 + distance;
		lookAt(ctx, sp, name, centerX, centerY - 1.62, eyeZ, centerX, centerY, -12);
	}

	private static void fly(TestServerContext server) {
		server.runOnServer(s -> s.getPlayerList().getPlayers().forEach(p -> {
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
		}));
	}

	/** Teleportiert den Spieler (Füße an x, y, z) mit Blick auf einen Zielpunkt und speichert einen Screenshot. */
	private void lookAt(ClientGameTestContext ctx, TestSingleplayerContext sp, String name, double x, double y, double z,
			double tx, double ty, double tz) {
		double eyeY = y + 1.62;
		double dx = tx - x;
		double dy = ty - eyeY;
		double dz = tz - z;
		double yaw = Math.toDegrees(Math.atan2(-dx, dz));
		double pitch = -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		TestServerContext server = sp.getServer();
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @a %.3f %.3f %.3f %.2f %.2f", x, y, z, yaw, pitch));
		fly(server);
		ctx.waitTicks(10);
		try {
			sp.getClientLevel().waitForChunksRender(200);
		} catch (AssertionError e) {
			// Der Software-Renderer im Container ist langsam; ein Bild mit wenigen fehlenden Chunks ist besser als keins.
			LOGGER.warn("Chunks für {} nicht vollständig gerendert", name);
		}
		ctx.waitTicks(5);
		Path path = ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(WIDTH, HEIGHT).disableCounterPrefix());
		shots.add(path);
		LOGGER.info("Screenshot {} -> {}", name, path);
	}
}
