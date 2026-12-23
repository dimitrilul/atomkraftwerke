package dev.dcgn.atomkraftwerke.controls;

import dev.dcgn.atomkraftwerke.simulation.CommandType;
import dev.dcgn.atomkraftwerke.simulation.ControlCommand;

/** Bedienhandlungen der Konsolen mit Rückmeldetexten. */
public enum ConsoleAction {
	ROD_INSERT(CommandType.ROD_INSERT_STEP, "Steuerstäbe fahren ein", ""),
	ROD_WITHDRAW(CommandType.ROD_WITHDRAW_STEP, "Steuerstäbe fahren aus", "Verriegelt: Ausfahren ist jetzt nicht möglich"),
	/** Erster Druck öffnet die Schutzkappe, der zweite löst aus. */
	SCRAM_BUTTON(CommandType.SCRAM_TRIGGER, "NOTABSCHALTUNG ausgelöst", ""),
	SCRAM_RESET(CommandType.SCRAM_RESET, "Notabschaltung zurückgesetzt",
			"Verriegelt: Rücksetzen geht erst, wenn die Nachzerfallswärme niedrig genug ist"),
	PUMP_START(CommandType.PRIMARY_PUMP_START, "Kühlmittelpumpe %d gestartet", "Pumpe nicht vorhanden"),
	PUMP_STOP(CommandType.PRIMARY_PUMP_STOP, "Kühlmittelpumpe %d gestoppt", "Pumpe nicht vorhanden"),
	COOLING_START(CommandType.COOLING_PUMP_START, "Kühlwasserpumpe gestartet", ""),
	COOLING_STOP(CommandType.COOLING_PUMP_STOP, "Kühlwasserpumpe gestoppt", ""),
	ACKNOWLEDGE_ONE(CommandType.ALARM_ACKNOWLEDGE, "Alarm quittiert", "Kein Alarm zu quittieren"),
	ACKNOWLEDGE_ALL(CommandType.ALARM_ACKNOWLEDGE_ALL, "Alle Alarme quittiert", "");

	private final CommandType command;
	private final String accepted;
	private final String rejected;

	ConsoleAction(CommandType command, String accepted, String rejected) {
		this.command = command;
		this.accepted = accepted;
		this.rejected = rejected;
	}

	public ControlCommand command(int index) {
		return ControlCommand.of(command, index);
	}

	public String message(boolean ok, int index) {
		return ok ? accepted.formatted(index + 1) : rejected;
	}
}
