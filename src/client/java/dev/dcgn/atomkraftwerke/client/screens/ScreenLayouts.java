package dev.dcgn.atomkraftwerke.client.screens;

import dev.dcgn.atomkraftwerke.alarms.AlarmId;
import dev.dcgn.atomkraftwerke.alarms.AlarmSeverity;
import dev.dcgn.atomkraftwerke.alarms.AlarmState;
import dev.dcgn.atomkraftwerke.client.ClientPlantCache;
import dev.dcgn.atomkraftwerke.client.screens.Widgets.Status;
import dev.dcgn.atomkraftwerke.monitors.ScreenType;
import dev.dcgn.atomkraftwerke.simulation.Measurement;
import dev.dcgn.atomkraftwerke.simulation.PlantSnapshot;
import dev.dcgn.atomkraftwerke.simulation.SimulationParameters;
import dev.dcgn.atomkraftwerke.simulation.TrendHistory;
import dev.dcgn.atomkraftwerke.util.GermanFormat;

import static dev.dcgn.atomkraftwerke.client.screens.DesignTokens.*;
import static dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas.LAYER_CONTENT;
import static dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas.LAYER_OVERLAY;
import static dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas.LAYER_PANEL;
import static dev.dcgn.atomkraftwerke.client.screens.Widgets.*;
import static dev.dcgn.atomkraftwerke.simulation.Measurement.*;

/** Layouts der Bildschirmtypen (siehe docs/project.md, Abschnitte 7.6 und 8.3). */
public final class ScreenLayouts {
	private static final SimulationParameters PARAMS = SimulationParameters.defaults();
	private static final double P_NOM = PARAMS.nominalThermalPowerMw;

	private ScreenLayouts() {
	}

	public static void draw(ScreenCanvas c, ScreenType type, PlantSnapshot s, boolean blink, boolean compact) {
		c.rect(0, 0, c.width, c.height, BACKGROUND, LAYER_PANEL - 1);
		if (compact) {
			compact(c, type, s, blink);
			return;
		}
		header(c, type.germanName(), s);
		switch (type) {
			case REACTOR_OVERVIEW -> overview(c, s, blink);
			case REACTOR_CORE -> core(c, s, blink);
			case PRIMARY_LOOP -> primary(c, s, blink);
			case SECONDARY_LOOP -> secondary(c, s, blink);
			case TURBINE_GENERATOR -> turbine(c, s, blink);
			case ALARMS -> alarms(c, s, blink);
			case POWER_GENERATION -> power(c, s, blink);
			default -> throw new IllegalArgumentException("Erklärtafel: " + type);
		}
		footer(c, s, type.systems());
	}

	public static void noData(ScreenCanvas c) {
		c.rect(0, 0, c.width, c.height, BACKGROUND, LAYER_PANEL - 1);
		c.textCenter(c.width / 2f, c.height / 2f - 8, "Keine Daten", TEXT_SECONDARY, 1.0f);
		c.textCenter(c.width / 2f, c.height / 2f + 4, "Verbindung wird hergestellt", TEXT_SECONDARY, TINY);
	}

	// --- Statusableitungen ---------------------------------------------------------------------

	private static Status coreTempStatus(PlantSnapshot s) {
		return status(s, AlarmId.REACTOR_TEMPERATURE_WARNING, AlarmId.REACTOR_TEMPERATURE_CRITICAL);
	}

	private static Status flowStatus(PlantSnapshot s) {
		return status(s, AlarmId.COOLANT_FLOW_WARNING);
	}

	private static Status pressureStatus(PlantSnapshot s) {
		return status(s, AlarmId.PRIMARY_PRESSURE_HIGH);
	}

	private static Status pumpStatus(PlantSnapshot s, int i) {
		return warnIf(!s.pumpRunning(i));
	}

	private static Status reactorStatus(PlantSnapshot s) {
		Status t = coreTempStatus(s);
		if (s.flag(PlantSnapshot.FLAG_SCRAM)) {
			return new Status(AlarmSeverity.SHUTDOWN, t.unacknowledged());
		}
		return t;
	}

	/**
	 * Wirkungsgrad der Umwandlung von Wärme in elektrische Energie. Bezogen auf die im Kondensator abgeführte
	 * Wärme, damit Wärmespeicherung in den Kreisläufen während Übergängen keine Werte über 33 % vortäuscht.
	 * Im stationären Betrieb ist das gleich P_el / P_th.
	 */
	private static double efficiency(PlantSnapshot s) {
		double q = s.get(HEAT_REJECTION);
		return q > 1 ? s.get(ELECTRICAL_POWER) / q : 0;
	}

	// --- 1 Reaktorübersicht -----------------------------------------------------------------

	private static void overview(ScreenCanvas c, PlantSnapshot s, boolean blink) {
		float top = contentTop();
		float bottom = contentBottom(c);
		float tileH = 22;
		float tileY = bottom - tileH;
		float rx = 4;
		float rw = c.width - 8;
		float ry = top;
		float rh = tileY - 3 - top;
		c.rect(rx, ry, rw, rh, PANEL, LAYER_PANEL);
		c.border(rx, ry, rw, rh, 1, PANEL_BORDER, LAYER_CONTENT);
		c.text(rx + 3, ry + 2.5f, "Prozessschema", TEXT_SECONDARY, TINY);

		boolean flowing = s.get(PRIMARY_FLOW) > 0.06;
		boolean turbineOn = s.flag(PlantSnapshot.FLAG_TURBINE_ONLINE);
		boolean coolingOn = s.get(COOLING_FLOW) > 0.05;
		int primaryColor = flowStatus(s).severity() == AlarmSeverity.NORMAL ? (flowing ? HEAT : INACTIVE) : STATUS_WARNING;
		int secondaryColor = status(s, AlarmId.STEAM_GENERATOR_WARNING).severity() == AlarmSeverity.NORMAL ? ACCENT : STATUS_WARNING;
		int coolingColor = status(s, AlarmId.CONDENSER_COOLING_WARNING).severity() == AlarmSeverity.NORMAL
				? (coolingOn ? 0xFF6FB3D9 : INACTIVE) : STATUS_WARNING;

		float ix = rx + 5;
		float iy = ry + 11;
		float ih = rh - 21;
		float u = (rw - 10) / 120f;
		float reX = ix, reY = iy + ih * 0.15f, reW = 22 * u, reH = ih * 0.7f;
		float sgX = ix + 32 * u, sgY = iy + ih * 0.05f, sgW = 20 * u, sgH = ih * 0.8f;
		float tuX = ix + 62 * u, tuY = iy, tuW = 22 * u, tuH = ih * 0.3f;
		float geX = ix + 92 * u, geY = iy, geW = 28 * u, geH = ih * 0.3f;
		float coX = ix + 60 * u, coY = iy + ih * 0.5f, coW = 26 * u, coH = ih * 0.25f;
		float ktX = ix + 94 * u, ktY = iy + ih * 0.42f, ktW = 26 * u, ktH = ih * 0.58f;

		// Primärkreislauf: heißer Strang oben, kalter Strang mit Hauptkühlmittelpumpe unten
		float hotY = reY + reH * 0.22f;
		float coldY = sgY + sgH * 0.88f;
		c.line(reX + reW, hotY, sgX, hotY, 2, primaryColor);
		c.line(sgX, coldY, reX + reW, coldY, 2, primaryColor);
		float pumpX = (reX + reW + sgX) / 2 - 3;
		c.rect(pumpX, coldY - 3, 6, 6, flowing ? STATUS_NORMAL : STATUS_WARNING, LAYER_OVERLAY);
		c.textCenter(pumpX + 3, coldY + 4, "HKP", TEXT_SECONDARY, 0.5f);
		c.textCenter((reX + reW + sgX) / 2, hotY - 7, pct(s.get(PRIMARY_FLOW)) + " %", TEXT_SECONDARY, 0.5f);
		// Sekundärkreislauf: Frischdampf zur Turbine, Kondensat zurück zum Dampferzeuger
		float steamX = sgX + sgW / 2;
		c.line(steamX, sgY, steamX, tuY + tuH / 2, 2, secondaryColor);
		c.line(steamX, tuY + tuH / 2, tuX, tuY + tuH / 2, 2, secondaryColor);
		c.line(tuX + tuW / 2, tuY + tuH, tuX + tuW / 2, coY, 2, secondaryColor);
		c.line(coX, coY + coH / 2, sgX + sgW, coY + coH / 2, 2, secondaryColor);
		// Welle Turbine–Generator
		c.line(tuX + tuW, tuY + tuH / 2, geX, tuY + tuH / 2, 3, turbineOn ? TEXT_SECONDARY : INACTIVE);
		// Kühlkreislauf zum Kühlturm
		c.line(coX + coW, coY + coH * 0.3f, ktX + ktW * 0.2f, coY + coH * 0.3f, 2, coolingColor);
		c.line(ktX + ktW * 0.2f, coY + coH * 0.8f, coX + coW, coY + coH * 0.8f, 2, coolingColor);

		component(c, reX, reY, reW, reH, "Reaktor", reactorStatus(s), blink);
		float rodDepth = (reH - 14) * s.get(ROD_INSERTION);
		for (int i = 1; i <= 3; i++) {
			c.rect(reX + reW * i / 4f - 0.5f, reY + 1, 1, rodDepth, TEXT_SECONDARY, LAYER_OVERLAY);
		}
		component(c, sgX, sgY, sgW, sgH, "Dampf-\nerzeuger", status(s, AlarmId.STEAM_GENERATOR_WARNING), blink);
		Status turbineStatus = turbineOn ? Status.NORMAL : new Status(AlarmSeverity.INFO, false);
		component(c, tuX, tuY, tuW, tuH, "Turbine", turbineStatus, blink);
		component(c, geX, geY, geW, geH, "Generator", turbineStatus, blink);
		component(c, coX, coY, coW, coH, "Kondensator", status(s, AlarmId.CONDENSER_COOLING_WARNING), blink);
		// Kühlturm als Hyperboloid-Umriss
		int steps = Math.max(4, (int) ktH);
		for (int i = 0; i < steps; i++) {
			float f = Math.abs(i - steps * 0.6f) / steps;
			float half = ktW * (0.26f + f * 0.45f);
			c.rect(ktX + ktW / 2 - half, ktY + i, 1, 1, TEXT_SECONDARY, LAYER_CONTENT);
			c.rect(ktX + ktW / 2 + half - 1, ktY + i, 1, 1, TEXT_SECONDARY, LAYER_CONTENT);
		}
		c.textFit(ktX + ktW * 0.18f, ktY + ktH - 6, "Kühlturm", TEXT_PRIMARY, 0.5f, 0.4f, ktW * 0.64f);

		// Werte an den Komponenten
		c.textCenter(reX + reW / 2, reY + reH + 2, celsius(s.get(CORE_TEMPERATURE)) + " °C", TEXT_SECONDARY, 0.5f);
		c.textCenter(sgX + sgW / 2, sgY + sgH + 2, celsius(s.get(SECONDARY_TEMPERATURE)) + " °C", TEXT_SECONDARY, 0.5f);
		c.textCenter(geX + geW / 2, geY + geH + 2, mw(s.get(ELECTRICAL_POWER)) + " MW el", TEXT_SECONDARY, 0.5f);
		c.textCenter(ktX + ktW / 2, ktY + ktH + 2, "Abwärme " + mw(s.get(WASTE_HEAT)) + " MW", TEXT_SECONDARY, 0.5f);

		// Kennwerte
		float tw = (c.width - 8 - 9) / 4f;
		tile(c, 4, tileY, tw, tileH, "Leistung thermisch", mw(s.get(THERMAL_POWER)), "MW", reactorStatus(s), blink);
		tile(c, 4 + (tw + 3), tileY, tw, tileH, "Leistung elektrisch", mw(s.get(ELECTRICAL_POWER)), "MW", Status.NORMAL, blink);
		tile(c, 4 + 2 * (tw + 3), tileY, tw, tileH, "Wirkungsgrad", GermanFormat.number(efficiency(s) * 100, 1), "%", Status.NORMAL, blink);
		tile(c, 4 + 3 * (tw + 3), tileY, tw, tileH, "Kerntemperatur", celsius(s.get(CORE_TEMPERATURE)), "°C", coreTempStatus(s), blink);
	}

	// --- 2 Reaktorkern ----------------------------------------------------------------------

	private static void core(ScreenCanvas c, PlantSnapshot s, boolean blink) {
		float top = contentTop();
		float bottom = contentBottom(c);
		float h = bottom - top;
		// Kernquerschnitt mit Steuerstäben
		float kx = 4, kw = 44;
		panel(c, kx, top, kw, h, reactorStatus(s), blink);
		c.text(kx + 3, top + 2.5f, "Kern", TEXT_SECONDARY, TINY);
		float coreY = top + 18;
		float coreH = h - 30;
		c.rect(kx + 6, coreY, kw - 12, coreH, 0xFF243A2E, LAYER_CONTENT);
		for (int i = 0; i < 6; i++) {
			c.rect(kx + 8 + i * 5.5f, coreY + 1, 2, coreH - 2, 0xFF7FA58A, LAYER_CONTENT);
		}
		float insertion = s.get(ROD_INSERTION);
		for (int i = 0; i < 5; i++) {
			float rx = kx + 10.5f + i * 5.5f;
			c.rect(rx, coreY - 8, 2, 8 + coreH * insertion, TEXT_SECONDARY, LAYER_OVERLAY);
		}
		c.textCenter(kx + kw / 2, top + h - 9, pct(insertion) + " % ein", TEXT_PRIMARY, TINY);

		float gx = kx + kw + 4;
		float gw = c.width - gx - 4;
		float rows = h >= 100 ? 3 : 2;
		float tileH = Math.min(24, (h * 0.55f - 3 * (rows - 1)) / rows);
		float tw = (gw - 6) / 3f;
		String[][] cells = {
				{"Neutronenfluss", pct(s.get(NEUTRON_FLUX)), "%"},
				{"Reaktivität", GermanFormat.number(s.get(REACTIVITY) * 1000, 2), "‰"},
				{"Stab-Sollwert", pct(s.get(ROD_TARGET)), "%"},
				{"Kerntemperatur", celsius(s.get(CORE_TEMPERATURE)), "°C"},
				{"Spaltleistung", mw(s.get(FISSION_POWER)), "MW th"},
				{"Nachzerfallswärme", mw(s.get(DECAY_HEAT)), "MW th"},
		};
		Status[] st = {Status.NORMAL, Status.NORMAL, Status.NORMAL, coreTempStatus(s), Status.NORMAL,
				s.flag(PlantSnapshot.FLAG_SCRAM) ? new Status(AlarmSeverity.INFO, false) : Status.NORMAL};
		int perRow = 3;
		int shown = (int) Math.min(cells.length, rows * perRow);
		for (int i = 0; i < shown; i++) {
			int r = i / perRow;
			int col = i % perRow;
			tile(c, gx + col * (tw + 3), top + r * (tileH + 3), tw, tileH, cells[i][0], cells[i][1], cells[i][2], st[i], blink);
		}
		float trendY = top + rows * (tileH + 3);
		trend(c, gx, trendY, gw, bottom - trendY, "Leistung thermisch (orange), Nachzerfallswärme (blau)", "MW",
				new TrendHistory[]{ClientPlantCache.trend(s.plantId(), THERMAL_POWER), ClientPlantCache.trend(s.plantId(), DECAY_HEAT)},
				new int[]{HEAT, STATUS_INFO}, 0, P_NOM * 1.1);
	}

	// --- 3 Primärkreislauf ------------------------------------------------------------------

	private static void primary(ScreenCanvas c, PlantSnapshot s, boolean blink) {
		float top = contentTop();
		float bottom = contentBottom(c);
		float h = bottom - top;
		float w = c.width - 8;
		float pw = (w - 9) / 4f;
		float ph = Math.min(28, h * 0.3f);
		for (int i = 0; i < Measurement.SNAPSHOT_PUMPS; i++) {
			float x = 4 + i * (pw + 3);
			boolean running = s.pumpRunning(i);
			float speed = s.get(Measurement.pump(i));
			panel(c, x, top, pw, ph, pumpStatus(s, i), blink);
			c.text(x + 3, top + 2.5f, "HKP " + (i + 1), TEXT_SECONDARY, TINY);
			c.textRight(x + pw - 3, top + 2.5f, running ? "läuft" : "AUS", running ? STATUS_NORMAL : STATUS_WARNING, TINY);
			c.textRight(x + pw - 3, top + ph - 16, pct(speed) + " %", TEXT_PRIMARY, SMALL);
			bar(c, x + 3, top + ph - 6, pw - 6, 3, speed, running ? ACCENT : STATUS_WARNING);
		}
		float y2 = top + ph + 3;
		float tw = (w - 9) / 4f;
		float th = Math.min(24, (bottom - y2) * 0.42f);
		tile(c, 4, y2, tw, th, "Durchfluss", pct(s.get(PRIMARY_FLOW)), "%", flowStatus(s), blink);
		tile(c, 4 + tw + 3, y2, tw, th, "Druck", GermanFormat.number(s.get(PRIMARY_PRESSURE), 1), "bar", pressureStatus(s), blink);
		tile(c, 4 + 2 * (tw + 3), y2, tw, th, "Kerneintritt", celsius(s.get(CORE_INLET_TEMPERATURE)), "°C", Status.NORMAL, blink);
		tile(c, 4 + 3 * (tw + 3), y2, tw, th, "Kernaustritt", celsius(s.get(CORE_OUTLET_TEMPERATURE)), "°C", coreTempStatus(s), blink);

		float y3 = y2 + th + 3;
		float bh = bottom - y3;
		panel(c, 4, y3, w, bh, Status.NORMAL, blink);
		float lx = 8;
		float labelW = 46;
		float bw = w - labelW - 44;
		float line1 = y3 + 4;
		c.text(lx, line1, "Durchfluss", TEXT_SECONDARY, TINY);
		bar(c, lx + labelW, line1 + 0.5f, bw, 4, s.get(PRIMARY_FLOW) / 1.1, flowStatus(s).severity() == AlarmSeverity.NORMAL ? ACCENT : STATUS_WARNING,
				0.9 / 1.1);
		float line2 = line1 + Math.max(9, bh / 3f);
		c.text(lx, line2, "Druck", TEXT_SECONDARY, TINY);
		double pFrac = (s.get(PRIMARY_PRESSURE) - 100) / 80.0;
		bar(c, lx + labelW, line2 + 0.5f, bw, 4, pFrac, pressureStatus(s).severity() == AlarmSeverity.NORMAL ? ACCENT : STATUS_WARNING,
				(155 - 100) / 80.0, (165 - 100) / 80.0);
		float line3 = line2 + Math.max(9, bh / 3f);
		if (line3 + 6 < y3 + bh) {
			c.text(lx, line3, "Temperatur", TEXT_SECONDARY, TINY);
			bar(c, lx + labelW, line3 + 0.5f, bw, 4, (s.get(PRIMARY_TEMPERATURE) - 200) / 150.0, HEAT, (310 - 200) / 150.0);
			c.textRight(4 + w - 4, line3, celsius(s.get(PRIMARY_TEMPERATURE)) + " °C", TEXT_PRIMARY, TINY);
		}
		c.textRight(4 + w - 4, line1, pct(s.get(PRIMARY_FLOW)) + " %", TEXT_PRIMARY, TINY);
		c.textRight(4 + w - 4, line2, GermanFormat.number(s.get(PRIMARY_PRESSURE), 1) + " bar", TEXT_PRIMARY, TINY);
	}

	// --- 4 Sekundärkreislauf -----------------------------------------------------------------

	private static void secondary(ScreenCanvas c, PlantSnapshot s, boolean blink) {
		float top = contentTop();
		float bottom = contentBottom(c);
		float w = c.width - 8;
		float tw = (w - 6) / 3f;
		float th = Math.min(26, (bottom - top - 3) / 2f);
		boolean cooling = s.flag(PlantSnapshot.FLAG_COOLING_PUMP_RUNNING);
		Status cond = status(s, AlarmId.CONDENSER_COOLING_WARNING);
		tile(c, 4, top, tw, th, "Dampferzeuger", mw(s.get(STEAM_GENERATOR_POWER)), "MW th", status(s, AlarmId.STEAM_GENERATOR_WARNING), blink);
		tile(c, 4 + tw + 3, top, tw, th, "Frischdampf", celsius(s.get(SECONDARY_TEMPERATURE)), "°C", Status.NORMAL, blink);
		tile(c, 4 + 2 * (tw + 3), top, tw, th, "Wärmeabfuhr Kondensator", mw(s.get(HEAT_REJECTION)), "MW th", cond, blink);
		float y2 = top + th + 3;
		tile(c, 4, y2, tw, th, "Kühlwasserdurchfluss", pct(s.get(COOLING_FLOW)), "%", cond, blink);
		tile(c, 4 + tw + 3, y2, tw, th, "Kühlwasserpumpe", cooling ? "läuft" : "AUS", "", warnIf(!cooling), blink);
		tile(c, 4 + 2 * (tw + 3), y2, tw, th, "Kühlwassertemperatur", celsius(PARAMS.coolingWaterTemperatureC), "°C", Status.NORMAL, blink);
		float y3 = y2 + th + 3;
		if (bottom - y3 > 14) {
			trend(c, 4, y3, w, bottom - y3, "Thermische und elektrische Leistung", "MW",
					new TrendHistory[]{ClientPlantCache.trend(s.plantId(), THERMAL_POWER), ClientPlantCache.trend(s.plantId(), ELECTRICAL_POWER)},
					new int[]{HEAT, ACCENT}, 0, P_NOM * 1.1);
		}
	}

	// --- 5 Turbine und Generator ------------------------------------------------------------

	private static void turbine(ScreenCanvas c, PlantSnapshot s, boolean blink) {
		float top = contentTop();
		float bottom = contentBottom(c);
		float w = c.width - 8;
		float tw = (w - 6) / 3f;
		float th = Math.min(26, (bottom - top - 3) / 2f);
		boolean on = s.flag(PlantSnapshot.FLAG_TURBINE_ONLINE);
		Status ts = on ? Status.NORMAL : new Status(AlarmSeverity.INFO, false);
		tile(c, 4, top, tw, th, "Turbine", on ? "in Betrieb" : "abgeschaltet", "", ts, blink);
		tile(c, 4 + tw + 3, top, tw, th, "Mechanische Leistung", mw(s.get(MECHANICAL_POWER)), "MW", ts, blink);
		tile(c, 4 + 2 * (tw + 3), top, tw, th, "Elektrische Leistung", mw(s.get(ELECTRICAL_POWER)), "MW el", ts, blink);
		float y2 = top + th + 3;
		tile(c, 4, y2, tw, th, "Wirkungsgrad gesamt", GermanFormat.number(efficiency(s) * 100, 1), "%", Status.NORMAL, blink);
		tile(c, 4 + tw + 3, y2, tw, th, "Generatorwirkungsgrad", GermanFormat.number(PARAMS.generatorEfficiency * 100, 0), "%", Status.NORMAL, blink);
		tile(c, 4 + 2 * (tw + 3), y2, tw, th, "Abwärme", mw(s.get(WASTE_HEAT)), "MW th", Status.NORMAL, blink);
		float y3 = y2 + th + 3;
		if (bottom - y3 > 14) {
			trend(c, 4, y3, w, bottom - y3, "Elektrische Leistung (MW el)", "MW",
					new TrendHistory[]{ClientPlantCache.trend(s.plantId(), ELECTRICAL_POWER)}, new int[]{ACCENT}, 0, 1200);
		}
	}

	// --- 6 Alarme ---------------------------------------------------------------------------

	private static void alarms(ScreenCanvas c, PlantSnapshot s, boolean blink) {
		float top = contentTop();
		float bottom = contentBottom(c);
		float w = c.width - 8;
		int[] counts = new int[AlarmSeverity.values().length];
		for (PlantSnapshot.AlarmEntry a : s.alarms()) {
			if (a.state().isActive()) {
				counts[a.id().severity().ordinal()]++;
			}
		}
		// Zusammenfassung
		float sx = 4;
		AlarmSeverity[] order = {AlarmSeverity.SHUTDOWN, AlarmSeverity.CRITICAL, AlarmSeverity.WARNING, AlarmSeverity.INFO};
		float cw = (w - 9) / 4f;
		for (AlarmSeverity sev : order) {
			int n = counts[sev.ordinal()];
			int color = n > 0 ? severityColor(sev) : INACTIVE;
			c.rect(sx, top, cw, 11, PANEL, LAYER_PANEL);
			c.rect(sx, top, 2, 11, color, LAYER_CONTENT);
			String count = Integer.toString(n);
			float countW = c.textWidth(count, SMALL);
			c.textFit(sx + 5, top + 3, sev.germanName(), TEXT_SECONDARY, TINY, 0.45f, cw - 10 - countW);
			c.textRight(sx + cw - 3, top + 2, count, n > 0 ? color : TEXT_SECONDARY, SMALL);
			sx += cw + 3;
		}
		float y = top + 14;
		// Spaltenköpfe
		c.text(10, y, "Zeit", TEXT_SECONDARY, TINY);
		c.text(36, y, "Stufe", TEXT_SECONDARY, TINY);
		c.text(66, y, "Meldung", TEXT_SECONDARY, TINY);
		c.textRight(4 + w - 3, y, "Zustand", TEXT_SECONDARY, TINY);
		y += 7;
		c.rect(4, y, w, 0.5f, PANEL_BORDER, LAYER_CONTENT);
		y += 2;
		if (s.alarms().isEmpty()) {
			c.rect(4, y + 2, 3, 3, STATUS_NORMAL, LAYER_OVERLAY);
			c.text(10, y + 1.5f, "Keine aktiven Alarme – Normalbetrieb", TEXT_PRIMARY, SMALL);
			return;
		}
		float rowH = 11;
		for (PlantSnapshot.AlarmEntry a : s.alarms()) {
			if (y + rowH > bottom) {
				break;
			}
			AlarmSeverity sev = a.id().severity();
			int color = severityColor(sev);
			boolean active = a.state().isActive();
			boolean flash = sev.ordinal() >= AlarmSeverity.CRITICAL.ordinal() && a.state() == AlarmState.ACTIVE_UNACKNOWLEDGED && blink;
			c.rect(4, y, w, rowH - 1, flash ? 0xFF4A2326 : PANEL, LAYER_PANEL);
			c.rect(4, y, 3, rowH - 1, active ? color : INACTIVE, LAYER_CONTENT);
			c.text(10, y + 3, GermanFormat.duration(a.raisedAt()), TEXT_SECONDARY, TINY);
			c.textFit(36, y + 3, sev.germanName(), active ? color : TEXT_SECONDARY, TINY, 0.45f, 28);
			c.textFit(66, y + 2.5f, a.id().title(), active ? TEXT_PRIMARY : TEXT_SECONDARY, SMALL, 0.5f, w - 62 - 30);
			String state = switch (a.state()) {
				case ACTIVE_UNACKNOWLEDGED -> "neu";
				case ACTIVE_ACKNOWLEDGED -> "quittiert";
				case CLEARED_UNACKNOWLEDGED -> "behoben";
				case CLEARED -> "erledigt";
			};
			c.textRight(4 + w - 3, y + 3, state, a.state().isAcknowledged() ? TEXT_SECONDARY : TEXT_PRIMARY, TINY);
			y += rowH;
		}
	}

	// --- 7 Stromerzeugung -------------------------------------------------------------------

	private static void power(ScreenCanvas c, PlantSnapshot s, boolean blink) {
		float top = contentTop();
		float bottom = contentBottom(c);
		float w = c.width - 8;
		double th = Math.max(0, s.get(THERMAL_POWER));
		double el = Math.max(0, s.get(ELECTRICAL_POWER));
		double waste = Math.max(0, th - el);
		float h = bottom - top;
		float flowH = Math.min(62, h * 0.58f);
		panel(c, 4, top, w, flowH, Status.NORMAL, blink);
		c.textFit(7, top + 2.5f, "Energieumwandlung: Kernenergie → Wärme → Bewegung → elektrische Energie", TEXT_SECONDARY, TINY, 0.45f, w - 8);
		float bx = 8;
		float bw = w - 8;
		float barY = top + 12;
		float scale = (float) (bw / Math.max(P_NOM, th));
		// Thermische Leistung
		c.rect(bx, barY, (float) th * scale, 8, HEAT, LAYER_CONTENT);
		c.text(bx + 2, barY + 0.5f, "Wärme " + mw(th) + " MW thermisch", TEXT_PRIMARY, SMALL);
		// Aufteilung
		float splitY = barY + 14;
		float elW = (float) el * scale;
		float wasteW = (float) waste * scale;
		c.rect(bx, splitY, elW, 8, ACCENT, LAYER_CONTENT);
		c.rect(bx + elW + (elW > 0 ? 2 : 0), splitY, wasteW, 8, INACTIVE, LAYER_CONTENT);
		c.line(bx + elW / 2, barY + 8, bx + elW / 2, splitY, 1, ACCENT);
		c.line(bx + elW + 2 + wasteW / 2, barY + 8, bx + elW + 2 + wasteW / 2, splitY, 1, INACTIVE);
		float labelY = splitY + 11;
		c.text(bx, labelY, "Elektrische Energie", ACCENT, TINY);
		c.text(bx, labelY + 7, mw(el) + " MW el", TEXT_PRIMARY, SMALL);
		c.textRight(bx + bw, labelY, "Abwärme (Kondensator, Kühlturm)", TEXT_SECONDARY, TINY);
		c.textRight(bx + bw, labelY + 7, mw(waste) + " MW", TEXT_PRIMARY, SMALL);
		String eta = "Wirkungsgrad " + GermanFormat.number(efficiency(s) * 100, 1) + " %";
		c.textCenter(4 + w / 2, labelY + 7, eta, TEXT_PRIMARY, SMALL);

		float ty = top + flowH + 3;
		if (bottom - ty > 14) {
			trend(c, 4, ty, w, bottom - ty, "Leistung thermisch (orange) und elektrisch (blau)", "MW",
					new TrendHistory[]{ClientPlantCache.trend(s.plantId(), THERMAL_POWER), ClientPlantCache.trend(s.plantId(), ELECTRICAL_POWER)},
					new int[]{HEAT, ACCENT}, 0, P_NOM * 1.1);
		}
	}

	// --- Kompaktansicht für einzelne Monitore ----------------------------------------------

	private static void compact(ScreenCanvas c, ScreenType type, PlantSnapshot s, boolean blink) {
		boolean scram = s.flag(PlantSnapshot.FLAG_SCRAM);
		c.rect(0, 0, c.width, 11, scram ? STATUS_CRITICAL : PANEL, LAYER_PANEL);
		String title = scram ? "NOTABSCHALTUNG" : type.germanName();
		float titleWidth = c.width - 6;
		if (s.plantId() > 0) {
			// Kennzeichnung rechts, links vom Statusquadrat der Alarmansicht
			float right = c.width - (type == ScreenType.ALARMS ? 8 : 2);
			String marker = blockName(s.plantId());
			c.textRight(right, 3, marker, TEXT_PRIMARY, TINY);
			titleWidth = right - c.textWidth(marker, TINY) - 5;
		}
		c.text(3, 2.5f, c.fit(title, titleWidth, SMALL), TEXT_PRIMARY, SMALL);
		String[][] values = switch (type) {
			case LESSON_CHEMISTRY, LESSON_FISSION, LESSON_CHAIN, LESSON_ENERGY -> new String[0][];
			case REACTOR_OVERVIEW, POWER_GENERATION -> new String[][]{
					{"thermisch", mw(s.get(THERMAL_POWER)) + " MW"}, {"elektrisch", mw(s.get(ELECTRICAL_POWER)) + " MW"},
					{"Zustand", s.mode().germanName()}};
			case REACTOR_CORE -> new String[][]{
					{"Fluss", pct(s.get(NEUTRON_FLUX)) + " %"}, {"Stäbe", pct(s.get(ROD_INSERTION)) + " %"},
					{"Kern", celsius(s.get(CORE_TEMPERATURE)) + " °C"}};
			case PRIMARY_LOOP -> new String[][]{
					{"Durchfluss", pct(s.get(PRIMARY_FLOW)) + " %"}, {"Druck", GermanFormat.number(s.get(PRIMARY_PRESSURE), 1) + " bar"},
					{"Temperatur", celsius(s.get(PRIMARY_TEMPERATURE)) + " °C"}};
			case SECONDARY_LOOP -> new String[][]{
					{"Dampf", celsius(s.get(SECONDARY_TEMPERATURE)) + " °C"}, {"Kühlwasser", pct(s.get(COOLING_FLOW)) + " %"},
					{"Abfuhr", mw(s.get(HEAT_REJECTION)) + " MW"}};
			case TURBINE_GENERATOR -> new String[][]{
					{"Turbine", s.flag(PlantSnapshot.FLAG_TURBINE_ONLINE) ? "in Betrieb" : "aus"},
					{"elektrisch", mw(s.get(ELECTRICAL_POWER)) + " MW"}, {"Abwärme", mw(s.get(WASTE_HEAT)) + " MW"}};
			case ALARMS -> {
				PlantSnapshot.AlarmEntry topAlarm = s.alarms().isEmpty() ? null : s.alarms().getFirst();
				yield new String[][]{{"Gesamt", s.overallSeverity().germanName()},
						{"Anzahl", Integer.toString(s.alarms().size())},
						{"", topAlarm == null ? "–" : topAlarm.id().title()}};
			}
		};
		float y = 15;
		float rowH = (c.height - 17) / 3f;
		for (String[] v : values) {
			c.text(3, y, v[0], TEXT_SECONDARY, TINY);
			c.textRight(c.width - 3, y + 6, c.fit(v[1], c.width - 6, SMALL), TEXT_PRIMARY, SMALL);
			y += rowH;
		}
		if (type == ScreenType.ALARMS) {
			int color = severityColor(s.overallSeverity());
			c.rect(c.width - 6, 3, 3, 3, color, LAYER_OVERLAY);
		}
	}
}
