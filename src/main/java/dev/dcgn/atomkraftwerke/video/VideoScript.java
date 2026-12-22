package dev.dcgn.atomkraftwerke.video;

import dev.dcgn.atomkraftwerke.controls.ConsoleAction;
import dev.dcgn.atomkraftwerke.controls.ConsoleType;
import dev.dcgn.atomkraftwerke.simulation.Scenario;

import java.util.List;

import static dev.dcgn.atomkraftwerke.video.VideoAction.press;
import static dev.dcgn.atomkraftwerke.video.VideoAction.scenario;
import static dev.dcgn.atomkraftwerke.video.VideoAction.timeScale;
import static dev.dcgn.atomkraftwerke.video.VideoScene.at;

/**
 * Drehbuch des Erklärvideos (siehe docs/project.md, Abschnitt 20) in einfacher Sprache für die 9. Klasse.
 * Der Sprechertext hier ist die einzige Quelle für Szenenlänge, Untertitel und das exportierte Drehbuch.
 */
public final class VideoScript {
	// Bildschirme der Leitwarte: Vorderseite bei z = -12
	private static final CameraPose OVERVIEW = wall(0, 2.5, -12, 2.35);
	private static final CameraPose CORE = wall(-5.5, 4, -12, 1.55);
	private static final CameraPose PRIMARY = wall(-5.5, 2, -12, 1.55);
	private static final CameraPose POWER = wall(5.5, 2, -12, 1.55);
	private static final CameraPose ALARMS = wall(5.5, 4, -12, 1.55);
	private static final CameraPose ROOM = new CameraPose(0.5, 3.9, -3.2, 0, 2.5, -13);
	private static final CameraPose ROOM_NEAR = new CameraPose(0, 3.4, -6.2, 0, 2.6, -13);
	/** Eingeschwungener Betrieb, damit die Trendkurven von Anfang an gefüllt sind. */
	private static final VideoAction HISTORY = new VideoAction.Advance(300);
	private static final CameraPose AERIAL = new CameraPose(46, 34, 28, 16, 8, -28);
	private static final CameraPose AERIAL_LEFT = new CameraPose(-28, 28, 26, 12, 8, -28);

	public static final List<VideoScene> SCENES = List.of(
			new VideoScene(1, "aussenansicht", "Willkommen im Kraftwerk")
					.beat("Hallo! Das hier ist ein Atomkraftwerk. Wir haben es in Minecraft nachgebaut.",
							AERIAL_LEFT, AERIAL, 1.5)
					.beat("Im runden Gebäude steht der Reaktor. In der Halle daneben entsteht der Strom.",
							new CameraPose(4, 13, -4, -14.5, 9, -33.5), new CameraPose(8, 13, -6, 23, 5, -32), 0)
					.beat("Der große Turm ist der Kühlturm. Die weiße Wolke darüber ist kein Rauch. "
									+ "Es sind winzige Wassertropfen, und sie sind nicht radioaktiv.",
							new CameraPose(14, 16, 14, 50.5, 24, -33.5), new CameraPose(22, 10, 10, 50.5, 30, -33.5), 0)
					.beat("Aber wie wird aus Uran, einem Metall, elektrischer Strom? Das schauen wir uns jetzt an.",
							new CameraPose(6, 12, -8, -14.5, 9, -33.5), new CameraPose(-3, 10, -16, -14.5, 10, -33.5), 0),

			new VideoScene(2, "kernspaltung", "Was ist Kernspaltung?")
					.beat("Zuerst kurz zur Chemie: Wenn Kohle verbrennt, verbindet sich Kohlenstoff mit Sauerstoff. "
									+ "Es entsteht Kohlenstoffdioxid.",
							wall(-26.5, 3, -13, 3.5), wall(-26.5, 3, -13, 2.95), 0)
					.beat("Dabei ändern sich nur die Hüllen der Atome. Die Atomkerne bleiben gleich.",
							wall(-26.5, 3, -13, 2.95), wall(-26.5, 3, -13, 2.95), 0)
					.beat("Im Reaktor ist das anders: Hier wird der Atomkern selbst gespalten. "
									+ "Ein Neutron trifft auf einen Kern von Uran 235.",
							wall(-17.5, 3, -13, 3.5), wall(-17.5, 3, -13, 2.95), 0, at(0, new VideoAction.RestartLesson()))
					.beat("Der Kern zerbricht in zwei kleinere Kerne. Dabei werden zwei bis drei Neutronen frei "
									+ "und sehr viel Energie, vor allem als Wärme.",
							wall(-17.5, 3, -13, 2.95), wall(-17.5, 3, -13, 2.95), 0, at(0, new VideoAction.RestartLesson()))
					.beat("Die neuen Neutronen können weitere Kerne spalten. Das nennt man Kettenreaktion.",
							screenSouth(-17.5, 3, 3.5), screenSouth(-17.5, 3, 2.95), 1, at(0, new VideoAction.RestartLesson()))
					.beat("Pro Atom wird dabei viele Millionen Mal mehr Energie frei als beim Verbrennen von Kohle.",
							screenSouth(-17.5, 3, 2.95), screenSouth(-17.5, 3, 2.95), 0, at(0, new VideoAction.RestartLesson())),

			new VideoScene(3, "rundgang", "Drei Wasserkreisläufe")
					.beat("Das ist der Reaktordruckbehälter. Darin stehen die Brennelemente mit dem Uran. "
									+ "Sie erhitzen das Wasser auf rund 300 Grad.",
							new CameraPose(-12, 5.5, -25.5, -14.5, 2, -33.5), new CameraPose(-14, 3.6, -28, -14.5, 1.8, -33.5), 0)
					.beat("Trotzdem kocht das Wasser nicht, denn es steht unter sehr hohem Druck: etwa 155 bar.",
							new CameraPose(-14, 3.6, -28, -14.5, 1.8, -33.5), new CameraPose(-17.5, 4.5, -28, -15.5, 1.8, -33.5), 0)
					.beat("Im Dampferzeuger gibt es seine Wärme an einen zweiten Kreislauf ab. Dort entsteht Dampf. "
									+ "Das Wasser der beiden Kreisläufe vermischt sich nicht.",
							new CameraPose(-13.5, 5, -27.5, -8.5, 3, -33.5), new CameraPose(-11.5, 6, -28, -8.5, 4.5, -33.5), 0)
					.beat("Der Dampf strömt in die Turbine und dreht sie. Die Turbine treibt den Generator an, "
									+ "und der erzeugt den Strom.",
							new CameraPose(13, 5, -25.5, 17, 1.5, -31.5), new CameraPose(26, 5, -25.5, 28, 1.5, -31.5), 0)
					.beat("Danach wird der Dampf im Kondensator wieder zu Wasser. Dafür sorgt ein dritter Kreislauf "
									+ "mit Kühlwasser.",
							new CameraPose(29, 3.2, -24.5, 23, 0.6, -30.5), new CameraPose(24, 3.2, -24.5, 18, 0.6, -30.5), 0)
					.beat("Das Kühlwasser gibt seine Wärme im Kühlturm an die Luft ab.",
							new CameraPose(38, 5, -12, 50.5, 8, -33.5), new CameraPose(35, 9, -4, 50.5, 24, -33.5), 1),

			new VideoScene(4, "leitwarte", "Die Leitwarte", HISTORY)
					.beat("Das ist die Leitwarte. Von hier aus wird das Kraftwerk überwacht und gesteuert.",
							ROOM, ROOM_NEAR, 0)
					.beat("Der Reaktor liefert gerade 3000 Megawatt Wärme. Daraus werden 1000 Megawatt Strom.",
							back(OVERVIEW, 0.6), OVERVIEW, 0)
					.beat("Das ist nur ein Drittel. Der Rest geht als Abwärme an die Umgebung. "
									+ "Man sagt: Der Wirkungsgrad beträgt etwa 33 Prozent.",
							back(POWER, 0.4), POWER, 0)
					.beat("Die Zahlen sind vereinfacht. Sie passen aber ungefähr zu echten Kraftwerken.",
							back(PRIMARY, 0.4), PRIMARY, 0),

			new VideoScene(5, "steuerstaebe", "Die Leistung regeln", HISTORY)
					.beat("Wie regelt man einen Reaktor? Mit Steuerstäben. Sie fangen Neutronen ein.",
							back(CORE, 0.5), CORE, 0)
					.beat("Wir fahren die Stäbe jetzt ein Stück weiter in den Reaktor hinein.",
							desk(ConsoleType.RODS, 0.5), desk(ConsoleType.RODS, 0), 1, at(0, timeScale(4)),
							at(0.4, press(ConsoleType.RODS, ConsoleAction.ROD_INSERT)),
							at(0.65, press(ConsoleType.RODS, ConsoleAction.ROD_INSERT)))
					.beat("Jetzt gibt es weniger Spaltungen, und die Leistung sinkt.",
							CORE, CORE, 2)
					.beat("Nach einiger Zeit stellt sich ein neues Gleichgewicht ein: Jede Spaltung löst im Durchschnitt "
									+ "genau eine neue aus. Dann bleibt die Leistung gleich.",
							back(OVERVIEW, 0.6), OVERVIEW, 0, at(0, new VideoAction.Advance(900)), at(0, timeScale(1))),

			new VideoScene(6, "stoerfall", "Eine Störung", HISTORY)
					.beat("Was passiert, wenn etwas kaputtgeht? Zum Test lassen wir zwei der vier Kühlmittelpumpen ausfallen.",
							ROOM, ROOM_NEAR, 0, at(0.75, scenario(Scenario.TEMPERATURE_RISE)))
					.beat("Jetzt fließt weniger Wasser durch den Reaktor. Die Wärme wird schlechter abtransportiert.",
							back(PRIMARY, 0.4), PRIMARY, 0, at(0, timeScale(3)))
					.beat("Die Monitore zeigen sofort Warnungen an.",
							back(ALARMS, 0.4), ALARMS, 1)
					.beat("Die Leistung sinkt zwar etwas von selbst. Trotzdem steigt die Temperatur im Reaktorkern "
									+ "langsam an, bis zum kritischen Alarm.",
							back(CORE, 0.4), CORE, 2, at(0, timeScale(18))),

			new VideoScene(7, "notabschaltung", "Die Notabschaltung",
					HISTORY, scenario(Scenario.TEMPERATURE_RISE), new VideoAction.Advance(205))
					.beat("Jetzt hilft die Notabschaltung. Wir klappen die Schutzkappe auf und drücken den roten Knopf.",
							desk(ConsoleType.SCRAM, 0.6), desk(ConsoleType.SCRAM, 0), 0.5,
							at(0.55, press(ConsoleType.SCRAM, ConsoleAction.SCRAM_BUTTON)),
							at(0.88, press(ConsoleType.SCRAM, ConsoleAction.SCRAM_BUTTON)))
					.beat("Alle Steuerstäbe fallen in wenigen Sekunden in den Reaktor. Die Kettenreaktion stoppt.",
							CORE, CORE, 0)
					.beat("Die Turbine schaltet ab. Das Kraftwerk liefert jetzt keinen Strom mehr.",
							back(POWER, 0.5), POWER, 0)
					.beat("In echten Kraftwerken passiert das auch automatisch, wenn ein Grenzwert überschritten wird.",
							ROOM_NEAR, ROOM, 0),

			new VideoScene(8, "nachzerfallswaerme", "Wärme trotz Abschaltung",
					HISTORY, scenario(Scenario.TEMPERATURE_RISE), new VideoAction.Advance(205),
					scenario(Scenario.SCRAM), new VideoAction.Advance(12))
					.beat("Ist jetzt alles aus? Nein! Der Reaktor erzeugt immer noch Wärme.",
							back(POWER, 0.5), POWER, 0)
					.beat("Die Bruchstücke der Urankerne sind radioaktiv. Sie zerfallen weiter und geben dabei Wärme ab. "
									+ "Das heißt Nachzerfallswärme.",
							POWER, POWER, 0, at(0, timeScale(5)))
					.beat("Im Zeitraffer sieht man: Sie wird kleiner, aber nur langsam.",
							back(CORE, 0.4), CORE, 3, at(0, timeScale(60)))
					.beat("Deshalb muss ein Reaktor auch nach dem Abschalten noch lange gekühlt werden.",
							new CameraPose(-9, 6, -26, -14.5, 2, -33.5), new CameraPose(-11, 4.5, -28, -14.5, 2, -33.5), 0),

			new VideoScene(9, "wiederherstellung", "Die Kühlung läuft wieder",
					HISTORY, scenario(Scenario.TEMPERATURE_RISE), new VideoAction.Advance(205),
					scenario(Scenario.SCRAM), new VideoAction.Advance(120))
					.beat("Zum Glück lassen sich die beiden Pumpen wieder starten.",
							desk(ConsoleType.PUMPS, 0.5), desk(ConsoleType.PUMPS, 0), 2,
							at(0.5, new VideoAction.Press(ConsoleType.PUMPS, ConsoleAction.PUMP_START, 0)),
							at(0.75, new VideoAction.Press(ConsoleType.PUMPS, ConsoleAction.PUMP_START, 1)))
					.beat("Das Wasser fließt wieder mit voller Kraft durch den Reaktor und nimmt die Wärme mit.",
							back(PRIMARY, 0.4), PRIMARY, 0, at(0, timeScale(5)))
					.beat("Zum Schluss bestätigen wir die Alarme. Das nennt man Quittieren.",
							desk(ConsoleType.ALARMS, 0.5), desk(ConsoleType.ALARMS, 0), 0.5,
							at(0.7, press(ConsoleType.ALARMS, ConsoleAction.ACKNOWLEDGE_ALL)))
					.beat("Der Reaktor ist jetzt sicher abgeschaltet und wird weiter gekühlt.",
							back(CORE, 0.5), CORE, 0),

			new VideoScene(10, "abschluss", "Zusammenfassung")
					.beat("Fassen wir zusammen: Aus Kernenergie wird Wärme, aus Wärme wird Bewegung und aus Bewegung wird Strom.",
							screenSouth(-26.5, 3, 3.5), screenSouth(-26.5, 3, 2.95), 0.5)
					.beat("Ein Vorteil: Im Betrieb entsteht fast kein Kohlenstoffdioxid. Ein Nachteil: "
									+ "Der radioaktive Abfall muss sehr lange sicher gelagert werden.",
							new CameraPose(-4, 14, 16, -14.5, 9, -33.5), new CameraPose(12, 16, 18, 20, 7, -32), 0)
					.beat("Unser Modell ist stark vereinfacht. Ein echter Reaktor ist viel komplizierter. "
									+ "Danke fürs Zuschauen!",
							AERIAL, AERIAL_LEFT, 1));

	private VideoScript() {
	}

	public static double totalDuration() {
		return SCENES.stream().mapToDouble(VideoScene::duration).sum();
	}

	/** Blick nach Norden auf einen Bildschirm mit Vorderseite bei {@code front}. */
	private static CameraPose wall(double x, double y, double front, double distance) {
		return new CameraPose(x, y, front + distance, x, y, front);
	}

	/** Blick nach Süden auf eine Tafel an der Südwand des Infozentrums. */
	private static CameraPose screenSouth(double x, double y, double distance) {
		return new CameraPose(x, y, -2 - distance, x, y, -2);
	}

	/** Gleicher Blick aus größerer Entfernung (Ausgangspunkt einer langsamen Annäherung). */
	private static CameraPose back(CameraPose p, double distance) {
		return new CameraPose(p.x(), p.y(), p.z() + distance, p.targetX(), p.targetY(), p.targetZ());
	}

	/** Nahaufnahme eines Bedienpults schräg von oben. */
	private static CameraPose desk(ConsoleType type, double distance) {
		double x = deskX(type) + 0.5;
		return new CameraPose(x, 1.95 + distance * 0.5, -7.75 + distance, x, 1.0, -8.55);
	}

	/** x-Position der Pulte in der Leitwarte. */
	public static int deskX(ConsoleType type) {
		return switch (type) {
			case PUMPS -> -5;
			case COOLING -> -4;
			case RODS -> -2;
			case SCRAM -> 2;
			case ALARMS -> 4;
			case STATION -> 0;
		};
	}
}
