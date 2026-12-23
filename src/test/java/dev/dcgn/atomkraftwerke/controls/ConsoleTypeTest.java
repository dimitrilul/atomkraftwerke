package dev.dcgn.atomkraftwerke.controls;

import dev.dcgn.atomkraftwerke.simulation.SimulationEngine;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConsoleTypeTest {
	@Test
	void jedesBedienelementIstEindeutigTreffbar() {
		for (ConsoleType type : ConsoleType.values()) {
			for (int i = 0; i < type.buttons().size(); i++) {
				ConsoleType.Button b = type.buttons().get(i);
				assertTrue(b.x() >= 0 && b.y() >= 0 && b.x() + b.w() <= ConsoleType.SURFACE && b.y() + b.h() <= ConsoleType.SURFACE);
				double s = ConsoleType.SURFACE;
				// Mitte und Ecken gehören zu genau diesem Element, also überlappt sich nichts.
				assertEquals(i, type.hit((b.x() + b.w() / 2.0) / s, (b.y() + b.h() / 2.0) / s), type + " " + i);
				assertEquals(i, type.hit((b.x() + 0.1) / s, (b.y() + 0.1) / s), type + " " + i);
				assertEquals(i, type.hit((b.x() + b.w() - 0.1) / s, (b.y() + b.h() - 0.1) / s), type + " " + i);
			}
			assertEquals(-1, type.hit(0.001, 0.001));
		}
	}

	@Test
	void verriegelungenWerdenGemeldet() {
		SimulationEngine e = SimulationEngine.nominal();
		assertTrue(e.apply(ConsoleAction.SCRAM_BUTTON.command(0)));
		e.advanceSimulationTime(10);
		assertFalse(e.apply(ConsoleAction.ROD_WITHDRAW.command(0)), "Ausfahren während der Notabschaltung");
		assertFalse(e.apply(ConsoleAction.SCRAM_RESET.command(0)), "Rücksetzen bei hoher Nachzerfallswärme");
		assertFalse(e.apply(ConsoleAction.ACKNOWLEDGE_ONE.command(-1)), "Quittieren ohne Alarm");
		assertTrue(e.apply(ConsoleAction.PUMP_STOP.command(2)));
		assertFalse(e.state().pumpRunning[2]);
		assertEquals("Kühlmittelpumpe 3 gestoppt", ConsoleAction.PUMP_STOP.message(true, 2));
	}
}
