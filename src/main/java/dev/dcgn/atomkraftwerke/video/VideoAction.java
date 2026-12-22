package dev.dcgn.atomkraftwerke.video;

import dev.dcgn.atomkraftwerke.controls.ConsoleAction;
import dev.dcgn.atomkraftwerke.controls.ConsoleType;
import dev.dcgn.atomkraftwerke.simulation.CommandType;
import dev.dcgn.atomkraftwerke.simulation.ControlCommand;
import dev.dcgn.atomkraftwerke.simulation.Scenario;

/** Handlung während einer Videoszene. */
public sealed interface VideoAction {
	/** Befehl direkt an die Simulation. */
	record Command(ControlCommand command) implements VideoAction {
	}

	/** Tastendruck an einem Bedienpult der Leitwarte. */
	record Press(ConsoleType console, ConsoleAction action, int index) implements VideoAction {
	}

	/** Lässt Simulationszeit ohne Bild vergehen, zur Vorbereitung einer Szene oder als Zeitsprung bei einem Schnitt. */
	record Advance(double seconds) implements VideoAction {
	}

	/** Erklärtafeln beginnen von vorn. */
	record RestartLesson() implements VideoAction {
	}

	static VideoAction scenario(Scenario s) {
		return new Command(ControlCommand.scenario(s));
	}

	static VideoAction timeScale(double factor) {
		return new Command(ControlCommand.value(CommandType.SET_TIME_SCALE, factor));
	}

	static VideoAction press(ConsoleType console, ConsoleAction action) {
		return new Press(console, action, 0);
	}
}
