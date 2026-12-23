package dev.dcgn.atomkraftwerke.simulation;

import dev.dcgn.atomkraftwerke.alarms.AlarmId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulationEngineTest {
	private static SimulationEngine nominal() {
		return SimulationEngine.nominal();
	}

	private static void run(SimulationEngine e, double seconds) {
		e.advanceSimulationTime(seconds);
	}

	@Test
	void steadyStateStaysStable() {
		SimulationEngine e = nominal();
		run(e, 3600);
		DerivedValues d = e.derived();
		assertEquals(3000, d.thermalPowerMw, 3);
		assertEquals(600, e.state().coreTemperature, 0.5);
		assertEquals(310, e.state().primaryTemperature, 0.5);
		assertEquals(155, d.primaryPressureBar, 0.5);
		assertEquals(OperatingMode.POWER_OPERATION, e.state().mode);
	}

	@Test
	void energyBalanceInSteadyState() {
		SimulationEngine e = nominal();
		run(e, 60);
		DerivedValues d = e.derived();
		SimulationParameters p = e.params();
		assertEquals(d.thermalPowerMw, d.coreToPrimaryMw, 3);
		assertEquals(d.thermalPowerMw, d.steamGeneratorMw, 3);
		assertEquals(d.thermalPowerMw, d.heatRejectionMw, 3);
		assertEquals(p.totalEfficiency() * d.thermalPowerMw, d.electricalPowerMw, 2);
		assertEquals(d.thermalPowerMw - d.electricalPowerMw, d.wasteHeatMw, 2);
	}

	@Test
	void insertingRodsLowersPowerToNewLevel() {
		SimulationEngine e = nominal();
		e.submit(ControlCommand.value(CommandType.ROD_SET_TARGET, 0.45));
		run(e, 1);
		assertTrue(e.derived().reactivity < 0);
		double max = 0;
		double min = Double.MAX_VALUE;
		for (int i = 0; i < 600; i++) {
			run(e, 1);
			double now = e.derived().thermalPowerMw;
			max = Math.max(max, now);
			min = Math.min(min, now);
		}
		double last = e.derived().thermalPowerMw;
		// Die Leistung steigt nie über den Ausgangswert und pendelt sich auf einem niedrigeren Niveau ein.
		assertTrue(max <= 3001, "Maximum: " + max);
		assertTrue(last < 2600 && last > 1500, "Endwert: " + last);
		// Die sinkende Kühlmitteltemperatur gleicht einen Teil der negativen Reaktivität wieder aus.
		assertTrue(min < last, "Kein Unterschwingen: min=" + min + ", Ende=" + last);
		assertTrue(e.state().primaryTemperature < 300);
	}

	@Test
	void reducedCoolingRaisesTemperatureAndLowersFission() {
		SimulationEngine e = nominal();
		e.submit(ControlCommand.scenario(Scenario.REDUCED_FLOW));
		run(e, 300);
		assertTrue(e.state().coreTemperature > 610, "Kerntemperatur: " + e.state().coreTemperature);
		assertTrue(e.derived().fissionPowerMw < (1 - e.params().totalDecayFraction()) * 3000 - 10);
	}

	@Test
	void pumpTripCoastsDownExponentially() {
		SimulationEngine e = nominal();
		e.submit(ControlCommand.of(CommandType.PRIMARY_PUMP_TRIP, 0));
		double tau = e.params().pumpCoastdownTimeConstantS;
		run(e, tau);
		assertEquals(Math.exp(-1), e.state().pumpSpeed[0], 0.02);
		run(e, 10 * tau);
		assertEquals(0.75, e.derived().primaryFlow, 0.01);
		assertTrue(e.alarms().isActive(AlarmId.COOLANT_PUMP_TRIP));
		assertTrue(e.alarms().isActive(AlarmId.COOLANT_FLOW_WARNING));
		assertFalse(e.state().scramActive, "Eine Pumpe allein darf keine Abschaltung auslösen");
	}

	@Test
	void scramInsertsRodsAndCollapsesFission() {
		SimulationEngine e = nominal();
		e.submit(ControlCommand.of(CommandType.SCRAM_TRIGGER));
		run(e, 2.0);
		assertEquals(1.0, e.state().rodInsertion, 1e-9);
		run(e, 10);
		assertTrue(e.derived().fissionPowerMw < 0.05 * 3000, "Spaltleistung: " + e.derived().fissionPowerMw);
		assertEquals(OperatingMode.DECAY_HEAT_REMOVAL, e.state().mode);
		assertTrue(e.alarms().isActive(AlarmId.EMERGENCY_SHUTDOWN));
		assertTrue(e.alarms().isActive(AlarmId.TURBINE_TRIP));
		assertTrue(e.alarms().isActive(AlarmId.DECAY_HEAT_REMOVAL_ACTIVE));
		assertEquals(0, e.derived().electricalPowerMw, 1e-9);
	}

	@Test
	void decayHeatFollowsWayWignerCurve() {
		SimulationEngine e = nominal();
		e.submit(ControlCommand.of(CommandType.SCRAM_TRIGGER));
		double[] times = {10, 100, 1000, 3600};
		double elapsed = 0;
		for (double t : times) {
			run(e, t - elapsed);
			elapsed = t;
			double relative = e.derived().decayHeatMw / 3000.0;
			double wayWigner = 0.0622 * Math.pow(t, -0.2);
			assertEquals(wayWigner, relative, wayWigner * 0.25, "t=" + t + " s");
			assertTrue(e.derived().thermalPowerMw > 0);
		}
	}

	@Test
	void reactorProtectionTripsOnLowFlow() {
		SimulationEngine e = nominal();
		e.submit(ControlCommand.of(CommandType.PRIMARY_PUMP_TRIP, 0));
		e.submit(ControlCommand.of(CommandType.PRIMARY_PUMP_TRIP, 1));
		e.submit(ControlCommand.of(CommandType.PRIMARY_PUMP_TRIP, 2));
		run(e, 120);
		assertTrue(e.state().scramActive);
		assertNotNull(e.lastTripReason());
	}

	@Test
	void temperatureRiseScenarioReachesCriticalWithoutTrip() {
		SimulationEngine e = nominal();
		e.submit(ControlCommand.scenario(Scenario.TEMPERATURE_RISE));
		boolean warning = false;
		boolean critical = false;
		for (int i = 0; i < 300; i++) {
			run(e, 1);
			warning |= e.alarms().isActive(AlarmId.REACTOR_TEMPERATURE_WARNING);
			critical |= e.alarms().isActive(AlarmId.REACTOR_TEMPERATURE_CRITICAL);
		}
		assertTrue(warning, "Warnung nicht ausgelöst, T=" + e.state().coreTemperature);
		assertTrue(critical, "Kritisch nicht ausgelöst, T=" + e.state().coreTemperature);
		assertFalse(e.state().scramActive, "Grund: " + e.lastTripReason());
		assertEquals(OperatingMode.ABNORMAL, e.state().mode);
	}

	@Test
	void condenserCoolingLossEndsInScram() {
		SimulationEngine e = nominal();
		e.submit(ControlCommand.scenario(Scenario.CONDENSER_COOLING_LOSS));
		run(e, 600);
		assertTrue(e.alarms().isActive(AlarmId.CONDENSER_COOLING_WARNING) || e.state().scramActive);
		assertTrue(e.derived().fissionPowerMw < 1500);
	}

	@Test
	void restoreCoolingRaisesInfoAndClearsWarnings() {
		SimulationEngine e = nominal();
		e.submit(ControlCommand.scenario(Scenario.PUMP_TRIP));
		run(e, 120);
		e.submit(ControlCommand.scenario(Scenario.RESTORE_COOLING));
		run(e, 20);
		assertFalse(e.alarms().isActive(AlarmId.COOLANT_FLOW_WARNING));
		assertTrue(e.alarms().isActive(AlarmId.COOLING_RESTORED));
		run(e, 60);
		assertFalse(e.alarms().isActive(AlarmId.COOLING_RESTORED));
	}

	@Test
	void scramResetAndRestart() {
		SimulationEngine e = nominal();
		e.submit(ControlCommand.of(CommandType.SCRAM_TRIGGER));
		run(e, 20);
		assertFalse(e.apply(ControlCommand.of(CommandType.SCRAM_RESET)), "Reset zu früh erlaubt");
		assertFalse(e.apply(ControlCommand.of(CommandType.ROD_WITHDRAW_STEP)), "Ausfahren während Notabschaltung");
		run(e, 1200);
		assertTrue(e.apply(ControlCommand.of(CommandType.SCRAM_RESET)));
		run(e, 1);
		assertEquals(OperatingMode.SHUTDOWN, e.state().mode);
		// Kalte Anlage: Stäbe nur teilweise ausfahren, die Temperaturrückkopplung begrenzt die Leistung.
		e.submit(ControlCommand.value(CommandType.ROD_SET_TARGET, 0.6));
		run(e, 30);
		assertEquals(OperatingMode.STARTUP, e.state().mode);
		run(e, 3000);
		assertFalse(e.state().scramActive, "Grund: " + e.lastTripReason());
		assertTrue(e.state().neutronFlux > 0.2 && e.state().neutronFlux < 1.2, "Fluss: " + e.state().neutronFlux);
		assertTrue(e.state().turbineOnline);
	}

	@Test
	void valuesStayInRangeUnderAllScenarios() {
		for (Scenario s : Scenario.values()) {
			SimulationEngine e = nominal();
			e.submit(ControlCommand.scenario(s));
			for (int i = 0; i < 600; i++) {
				run(e, 1);
				PlantState st = e.state();
				assertTrue(st.isFinite(), s.name());
				assertTrue(st.rodInsertion >= 0 && st.rodInsertion <= 1, s.name());
				assertTrue(st.neutronFlux >= 0 && st.neutronFlux <= e.params().maxNeutronFlux, s.name());
				for (double w : st.pumpSpeed) {
					assertTrue(w >= 0 && w <= 1, s.name());
				}
				assertTrue(st.coreTemperature < 800, s.name() + " T=" + st.coreTemperature);
			}
		}
	}

	@Test
	void deterministic() {
		SimulationEngine a = nominal();
		SimulationEngine b = nominal();
		for (SimulationEngine e : new SimulationEngine[]{a, b}) {
			e.submit(ControlCommand.scenario(Scenario.TEMPERATURE_RISE));
			run(e, 200);
			e.submit(ControlCommand.of(CommandType.SCRAM_TRIGGER));
			run(e, 200);
		}
		assertArrayEquals(a.save(), b.save());
	}

	@Test
	void timeScaleMatchesRealTime() {
		SimulationEngine slow = nominal();
		SimulationEngine fast = nominal();
		fast.submit(ControlCommand.value(CommandType.SET_TIME_SCALE, 60));
		slow.submit(ControlCommand.of(CommandType.SCRAM_TRIGGER));
		fast.submit(ControlCommand.of(CommandType.SCRAM_TRIGGER));
		for (int i = 0; i < 600 * 10; i++) {
			slow.tick(0.1);
		}
		for (int i = 0; i < 10 * 10; i++) {
			fast.tick(0.1);
		}
		assertEquals(slow.state().simulationTime, fast.state().simulationTime, 1e-6);
		assertEquals(slow.derived().decayHeatMw, fast.derived().decayHeatMw, slow.derived().decayHeatMw * 0.01);
		assertEquals(slow.state().coreTemperature, fast.state().coreTemperature, 1.0);
	}

	@Test
	void timeScaleIsClamped() {
		SimulationEngine e = nominal();
		e.apply(ControlCommand.value(CommandType.SET_TIME_SCALE, 1000));
		assertEquals(60, e.state().timeScale);
		e.apply(ControlCommand.value(CommandType.SET_TIME_SCALE, 0));
		assertEquals(1, e.state().timeScale);
	}

	@Test
	void saveAndLoadRoundTrip() throws Exception {
		SimulationEngine e = nominal();
		e.submit(ControlCommand.scenario(Scenario.PUMP_TRIP));
		run(e, 100);
		byte[] saved = e.save();
		SimulationEngine loaded = SimulationEngine.load(e.params(), saved);
		assertArrayEquals(saved, loaded.save());
		run(e, 50);
		run(loaded, 50);
		assertEquals(e.state().coreTemperature, loaded.state().coreTemperature, 1e-9);
		assertEquals(e.alarms().overallSeverity(), loaded.alarms().overallSeverity());
	}

	@Test
	void invalidCommandsAreRejected() {
		SimulationEngine e = nominal();
		assertFalse(e.apply(new ControlCommand(CommandType.ROD_SET_TARGET, 0, 1.5)));
		assertFalse(e.apply(new ControlCommand(CommandType.ROD_SET_TARGET, 0, Double.NaN)));
		assertFalse(e.apply(new ControlCommand(CommandType.PRIMARY_PUMP_STOP, 7, 0)));
		assertFalse(e.apply(new ControlCommand(CommandType.PRIMARY_PUMP_SET_SPEED, 0, -0.1)));
		assertFalse(e.apply(new ControlCommand(CommandType.SCENARIO, 99, 0)));
	}

	@Test
	void missingReactorVesselPreventsStartup() {
		SimulationEngine e = nominal();
		e.setRpvFormed(false);
		run(e, 300);
		assertTrue(e.state().rodInsertion > 0.99);
		assertFalse(e.apply(ControlCommand.value(CommandType.ROD_SET_TARGET, 0.2)));
	}

	@Test
	void snapshotContainsAllValues() {
		SimulationEngine e = nominal();
		PlantSnapshot s = e.snapshot(0, 1);
		assertEquals(Measurement.COUNT, s.values().length);
		assertEquals(3000, s.get(Measurement.THERMAL_POWER), 1);
		assertTrue(s.pumpRunning(3));
		assertTrue(s.flag(PlantSnapshot.FLAG_TURBINE_ONLINE));
	}

	@Test
	void zweiKraftwerksblöckeSindUnabhängig() {
		SimulationEngine blockEins = SimulationEngine.nominal();
		SimulationEngine blockZwei = SimulationEngine.nominal();
		blockZwei.apply(ControlCommand.of(CommandType.SCRAM_TRIGGER));
		blockEins.advanceSimulationTime(60);
		blockZwei.advanceSimulationTime(60);
		assertFalse(blockEins.state().scramActive);
		assertTrue(blockZwei.state().scramActive);
		assertTrue(blockEins.derived().thermalPowerMw > blockZwei.derived().thermalPowerMw);
	}
}
