package dev.dcgn.atomkraftwerke.video;

import dev.dcgn.atomkraftwerke.alarms.AlarmId;
import dev.dcgn.atomkraftwerke.alarms.AlarmSeverity;
import dev.dcgn.atomkraftwerke.controls.ConsoleAction;
import dev.dcgn.atomkraftwerke.simulation.SimulationEngine;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.*;

/** Prüft, dass die Simulation in jeder Szene wirklich zeigt, was der Sprechertext sagt. */
class VideoScriptTest {
	/** Spielt eine Szene ohne Minecraft durch. Rückruf: (Abschnitt, Anlage) am Ende jedes Abschnitts. */
	private static SimulationEngine play(int number, BiConsumer<Integer, SimulationEngine> beatEnd) {
		VideoScene scene = VideoScript.SCENES.get(number - 1);
		SimulationEngine e = SimulationEngine.nominal();
		boolean[] cover = {false};
		scene.setup().forEach(a -> run(e, a, cover));
		double dt = 0.1;
		int beat = 0;
		for (double t = 0; t < scene.duration(); t += dt) {
			scene.actionsBetween(t - dt, t).forEach(a -> run(e, a, cover));
			e.tick(dt);
			if (scene.beatAt(t + dt) != beat) {
				beatEnd.accept(beat, e);
				beat = scene.beatAt(t + dt);
			}
		}
		beatEnd.accept(beat, e);
		return e;
	}

	private static void run(SimulationEngine e, VideoAction action, boolean[] cover) {
		switch (action) {
			case VideoAction.Command c -> assertTrue(e.apply(c.command()));
			case VideoAction.Advance a -> e.advanceSimulationTime(a.seconds());
			case VideoAction.RestartLesson ignored -> {
			}
			case VideoAction.Press p -> {
				p.console().indexOf(p.action(), p.index());
				if (p.action() == ConsoleAction.SCRAM_BUTTON && !cover[0]) {
					cover[0] = true;
				} else {
					assertTrue(e.apply(p.action().command(p.index())), "abgelehnt: " + p);
				}
			}
		}
	}

	@Test
	void laengeZwischenZweiUndSechsMinuten() {
		double total = VideoScript.totalDuration();
		System.out.println("Videolänge: " + total + " s");
		assertTrue(total > 120 && total < 360, "Länge " + total);
		for (int i = 0; i < VideoScript.SCENES.size(); i++) {
			assertEquals(i + 1, VideoScript.SCENES.get(i).number());
		}
	}

	@Test
	void leitwarteZeigtGenannteWerte() {
		play(4, (b, e) -> {
			assertEquals(3000, e.derived().thermalPowerMw, 30);
			assertEquals(1000, e.derived().electricalPowerMw, 10);
		});
	}

	@Test
	void steuerstaebeSenkenLeistung() {
		play(5, (b, e) -> {
			if (b == 2) {
				assertTrue(e.derived().thermalPowerMw < 2700, "Leistung " + e.derived().thermalPowerMw);
			}
			if (b == 3) {
				assertEquals(0, e.derived().reactivity, 1e-4, "neues Gleichgewicht");
				assertTrue(e.derived().thermalPowerMw < 2700 && e.derived().electricalPowerMw < e.derived().thermalPowerMw / 2.9);
			}
		});
	}

	@Test
	void stoerfallErreichtKritischenAlarmErstAmSchluss() {
		double[] temperature = new double[4];
		SimulationEngine end = play(6, (b, e) -> {
			temperature[b] = e.state().coreTemperature;
			if (b == 2) {
				assertEquals(AlarmSeverity.WARNING, e.alarms().overallSeverity());
			}
			assertFalse(e.state().scramActive, "keine automatische Abschaltung");
		});
		assertTrue(end.alarms().isActive(AlarmId.REACTOR_TEMPERATURE_CRITICAL));
		assertTrue(temperature[3] > temperature[2]);
	}

	@Test
	void notabschaltungStopptStrom() {
		play(7, (b, e) -> {
			assertTrue(e.state().scramActive, "ausgelöst bis zum Ende des ersten Abschnitts");
			if (b >= 2) {
				assertEquals(0, e.derived().electricalPowerMw, 1);
				assertTrue(e.state().rodInsertion > 0.999);
			}
		});
	}

	@Test
	void nachzerfallswaermeSinktLangsam() {
		double[] heat = new double[4];
		play(8, (b, e) -> heat[b] = e.derived().decayHeatMw);
		assertTrue(heat[0] > heat[1] && heat[1] > heat[2] && heat[2] > 20, java.util.Arrays.toString(heat));
	}

	@Test
	void kuehlungWirdWiederhergestellt() {
		SimulationEngine e = play(9, (b, en) -> {
			if (b == 1) {
				assertTrue(en.derived().primaryFlow > 0.95, "Durchfluss " + en.derived().primaryFlow);
			}
		});
		assertTrue(e.alarms().currentAlarms().stream().noneMatch(a -> a.state.name().endsWith("UNACKNOWLEDGED")),
				() -> e.alarms().currentAlarms().stream().map(a -> a.id + ":" + a.state).toList().toString());
	}

	@Test
	void drehbuchInDerDokumentationIstAktuell() throws java.io.IOException {
		String doc = java.nio.file.Files.readString(java.nio.file.Path.of("docs/drehbuch.md")).replace("\r\n", "\n");
		assertEquals(Subtitles.screenplay(VideoScript.SCENES), doc, "docs/drehbuch.md aus einem neuen Export übernehmen");
	}

	@Test
	void untertitelSindLesbarUndVollstaendig() {
		String srt = Subtitles.srt(VideoScript.SCENES);
		for (String line : srt.split("\r\n")) {
			assertTrue(line.length() <= 50, line);
		}
		String text = "Kurz. " + "Wort ".repeat(40).trim() + ".";
		assertEquals(text, String.join(" ", Subtitles.split(text)));
		assertTrue(srt.startsWith("1\r\n00:00:01,000 --> "));
		assertEquals("01:02:03,456", Subtitles.time(3723.456));
		assertEquals(List.of("Ja. Nein."), Subtitles.split("Ja. Nein."));
	}
}
