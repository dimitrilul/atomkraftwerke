package dev.dcgn.atomkraftwerke.controls;

import java.util.List;

import static dev.dcgn.atomkraftwerke.controls.ConsoleAction.*;

/**
 * Konsolentypen mit ihren Trefferzonen (siehe docs/project.md, Abschnitt 9.2). Die Pultfläche ist
 * {@link #SURFACE} × {@link #SURFACE} virtuelle Pixel groß; Ursprung oben links aus Sicht des Bedieners.
 * Server (Trefferprüfung) und Client (Darstellung) nutzen dieselben Zonen. Enthält keine Minecraft-Klassen.
 */
public enum ConsoleType {
	/** Nur Anzeige, keine Bedienung. */
	STATION("Überwachungsstation"),
	RODS("Reaktorsteuerung",
			new Button(ROD_WITHDRAW, 0, "AUSFAHREN", 5, 56, 41, 32),
			new Button(ROD_INSERT, 0, "EINFAHREN", 50, 56, 41, 32)),
	SCRAM("Notabschaltung",
			new Button(SCRAM_BUTTON, 0, "NOT-AUS", 18, 18, 60, 44),
			new Button(SCRAM_RESET, 0, "RÜCKSETZEN", 18, 72, 60, 16)),
	PUMPS("Kühlmittelpumpen",
			new Button(PUMP_START, 0, "EIN", 44, 18, 22, 15), new Button(PUMP_STOP, 0, "AUS", 69, 18, 22, 15),
			new Button(PUMP_START, 1, "EIN", 44, 37, 22, 15), new Button(PUMP_STOP, 1, "AUS", 69, 37, 22, 15),
			new Button(PUMP_START, 2, "EIN", 44, 56, 22, 15), new Button(PUMP_STOP, 2, "AUS", 69, 56, 22, 15),
			new Button(PUMP_START, 3, "EIN", 44, 75, 22, 15), new Button(PUMP_STOP, 3, "AUS", 69, 75, 22, 15)),
	COOLING("Kühlwasser",
			new Button(COOLING_START, 0, "EIN", 5, 56, 41, 32),
			new Button(COOLING_STOP, 0, "AUS", 50, 56, 41, 32)),
	ALARMS("Alarmkonsole",
			new Button(ACKNOWLEDGE_ONE, 0, "EINZELN", 5, 56, 41, 32),
			new Button(ACKNOWLEDGE_ALL, 0, "ALLE", 50, 56, 41, 32));

	/** Kantenlänge der Pultfläche in virtuellen Pixeln. */
	public static final int SURFACE = 96;

	/**
	 * Trefferzone eines Bedienelements.
	 *
	 * @param index Pumpennummer (ab 0), sonst 0
	 */
	public record Button(ConsoleAction action, int index, String label, int x, int y, int w, int h) {
		boolean contains(double px, double py) {
			return px >= x && px < x + w && py >= y && py < y + h;
		}
	}

	private final String germanName;
	private final List<Button> buttons;

	ConsoleType(String germanName, Button... buttons) {
		this.germanName = germanName;
		this.buttons = List.of(buttons);
	}

	public String germanName() {
		return germanName;
	}

	public List<Button> buttons() {
		return buttons;
	}

	/** Nummer des Bedienelements an der Stelle (u, v) der Pultfläche (je 0 bis 1), oder -1. */
	public int hit(double u, double v) {
		for (int i = 0; i < buttons.size(); i++) {
			if (buttons.get(i).contains(u * SURFACE, v * SURFACE)) {
				return i;
			}
		}
		return -1;
	}

	/** Nummer des Bedienelements mit dieser Aktion. */
	public int indexOf(ConsoleAction action, int index) {
		for (int i = 0; i < buttons.size(); i++) {
			if (buttons.get(i).action() == action && buttons.get(i).index() == index) {
				return i;
			}
		}
		throw new IllegalArgumentException(this + " hat kein Bedienelement " + action + " " + index);
	}

	public ConsoleType next() {
		return values()[(ordinal() + 1) % values().length];
	}

	public static ConsoleType byOrdinal(int ordinal) {
		return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : STATION;
	}
}
