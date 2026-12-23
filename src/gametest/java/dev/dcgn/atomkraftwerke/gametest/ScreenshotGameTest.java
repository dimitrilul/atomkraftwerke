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
import java.util.regex.Pattern;

/**
 * Baut die Demonstrationsanlage in einer Flachwelt, spielt die Videoszenen durch und speichert Screenshots.
 * Start: {@code ./gradlew runClientGameTest} (im Container unter Xvfb).
 * Nur einzelne Bilder: {@code -PgameArgs="-Dakw.test=screenshots -Dakw.test.shots=^7"} (regulärer Ausdruck auf den Namen).
 */
public class ScreenshotGameTest implements FabricClientGameTest {
	private static final Logger LOGGER = LoggerFactory.getLogger("atomkraftwerke-screenshots");
	/** Oberkante der Standard-Flachwelt: Spieler stehen auf y = -60. */
	private static final int GROUND = -60;
	private static final int WIDTH = Integer.getInteger("akw.shotWidth", 1600);
	private static final int HEIGHT = Integer.getInteger("akw.shotHeight", 900);
	private static final Pattern SHOTS = Pattern.compile(System.getProperty("akw.test.shots", ""));
	/** Bilder, für die die Störfallszenarien durchgespielt werden müssen. */
	private static final List<String> SCENARIO_SHOTS = List.of(
			"10_reaktoruebersicht_normal", "11_primaerkreislauf_normal", "12_reaktorkern_normal", "13_stromerzeugung_normal",
			"14_alarme_normal", "15_sekundaerkreislauf_normal", "16_turbine_generator_normal",
			"20_staebe_eingefahren_reaktorkern", "21_staebe_eingefahren_stromerzeugung", "30_pumpenausfall_primaerkreislauf",
			"31_stoerfall_leitwarte", "32_stoerfall_alarme", "33_stoerfall_uebersicht", "34_stoerfall_reaktorkern",
			"40_notabschaltung_leitwarte", "41_notabschaltung_uebersicht", "42_notabschaltung_alarme",
			"50_nachzerfallswaerme_reaktorkern", "51_nachzerfallswaerme_stromerzeugung",
			"60_kuehlung_wiederhergestellt_primaerkreislauf", "61_kuehlung_wiederhergestellt_alarme");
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
			// Das Gelände ist 131 × 121 Blöcke groß und soll aus der Luft vollständig zu sehen sein.
			mc.options.renderDistance().set(16);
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
			logVessel(server, 1, 0);
			logVessel(server, 2, DemoPlantBuilder.UNIT_TWO_Z);
			server.runCommand("akw szenario normalbetrieb");
			server.runCommand("akw zeitraffer 10");
			ctx.waitTicks(200);

			// Außenansichten
			lookAt(ctx, sp, "01_anlage_luftbild", 34, GROUND + 38, 26, 16, GROUND + 4, -30);
			lookAt(ctx, sp, "02_anlage_bodenansicht", 15, GROUND + 3, 16, 14, GROUND + 9, -30);
			lookAt(ctx, sp, "03_kuehlturm", 34, GROUND + 6, -4, 50, GROUND + 18, -34);
			// Innenansichten
			lookAt(ctx, sp, "04_reaktorgebaeude_innen", -6.5, GROUND + 6, -27.5, -15, GROUND + 1.5, -34);
			lookAt(ctx, sp, "05_reaktordruckbehaelter", -15.5, GROUND + 3.5, -28.5, -14.5, GROUND + 2, -33.5);
			lookAt(ctx, sp, "06_maschinenhaus_innen", 12.5, GROUND + 6, -24.5, 25, GROUND + 1, -32);
			lookAt(ctx, sp, "07_leitwarte_normalbetrieb", 0.5, GROUND + 1, -2.6, 0.5, GROUND + 2.6, -13);

			siteShots(ctx, sp);
			if (SCENARIO_SHOTS.stream().anyMatch(ScreenshotGameTest::wanted)) {
				scenarioShots(ctx, sp);
			}

			LOGGER.info("Screenshots gespeichert: {}", shots);
		}
	}

	private static void logVessel(TestServerContext server, int unit, int dz) {
		boolean formed = server.computeOnServer(s -> {
			BlockPos controller = new BlockPos(DemoPlantBuilder.REACTOR_CENTER.getX(), GROUND + 1,
					DemoPlantBuilder.REACTOR_CENTER.getZ() + 1 + dz);
			return s.overworld().getBlockEntity(controller) instanceof ReactorControllerBlockEntity be
					&& be.multiblockState() == MultiblockState.FORMED;
		});
		LOGGER.info("Reaktordruckbehälter Block {} gebildet: {}", unit, formed);
	}

	private static boolean wanted(String name) {
		return SHOTS.matcher(name).find();
	}

	/** Gesamtgelände, zweiter Block, Nebengebäude und Einrichtung. */
	private void siteShots(ClientGameTestContext ctx, TestSingleplayerContext sp) {
		lookAt(ctx, sp, "70_gelaende_suedwest", -90, GROUND + 65, 55, 5, GROUND, -55);
		lookAt(ctx, sp, "71_gelaende_nordost", 105, GROUND + 65, -160, 0, GROUND, -50);
		lookAt(ctx, sp, "72_block2_von_weststrasse", -34.5, GROUND + 4, -55, 0, GROUND + 6, -95);
		lookAt(ctx, sp, "73_block2_nummer", -14.5, GROUND + 6, -56, -14.5, GROUND + 9, -79);
		lookAt(ctx, sp, "74_block1_nummer", -14.5, GROUND + 9, 2, -14.5, GROUND + 9, -23);
		lookAt(ctx, sp, "75_leitwarte_block2", -47.5, GROUND + 2.3, -3.2, -48, GROUND + 2.5, -13);
		lookAt(ctx, sp, "76_schaltanlage", 4, GROUND + 12, -45, 26, GROUND + 2, -63);
		lookAt(ctx, sp, "77_leitungstrasse", 36, GROUND + 14, -46, 56, GROUND + 6, -64);
		lookAt(ctx, sp, "78_notstromdiesel_aussen", -30, GROUND + 6, -22, -49, GROUND + 2, -37);
		lookAt(ctx, sp, "79_notstromdiesel_innen", -43, GROUND + 2.5, -37, -53, GROUND + 0.5, -38.5);
		lookAt(ctx, sp, "80_zwischenlager_aussen", -30, GROUND + 8, -62, -50, GROUND + 3, -85);
		lookAt(ctx, sp, "81_zwischenlager_innen", -43, GROUND + 2, -72, -52, GROUND + 1, -90);
		lookAt(ctx, sp, "82_reaktorgebaeude_galerie", -9.5, GROUND + 4, -27.5, -19, GROUND + 7, -41);
		lookAt(ctx, sp, "83_reaktorgebaeude_von_der_galerie", -16.5, GROUND + 9, -25, -15, GROUND + 1, -40);
		lookAt(ctx, sp, "84_abklingbecken", -19.5, GROUND + 3, -38.5, -14, GROUND - 1, -42);
		lookAt(ctx, sp, "85_personenschleuse", -13, GROUND + 2, -27.5, -14.5, GROUND + 1, -25);
		lookAt(ctx, sp, "86_maschinenhaus_wartung", 17, GROUND + 4, -39.5, 33, GROUND, -35);
		lookAt(ctx, sp, "87_maschinenhaus_laufsteg", 31, GROUND + 2, -23.5, 18, GROUND + 2, -40);
		lookAt(ctx, sp, "88_infozentrum", -13.5, GROUND + 2, -7.5, -27, GROUND + 1, -8);
		lookAt(ctx, sp, "89_leitwarte_einrichtung", -6.5, GROUND + 2.5, -3.5, 4, GROUND, -10);
	}

	/** Nahaufnahmen der Bildschirme und die Szenen des Störfalls; die Wartezeiten gehören zur Simulation. */
	private void scenarioShots(ClientGameTestContext ctx, TestSingleplayerContext sp) {
		TestServerContext server = sp.getServer();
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
		if (!wanted(name)) {
			return;
		}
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
			sp.getClientLevel().waitForChunksRender(false, 200);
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
