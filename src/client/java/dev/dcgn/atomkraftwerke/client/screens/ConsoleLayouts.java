package dev.dcgn.atomkraftwerke.client.screens;

import dev.dcgn.atomkraftwerke.controls.ConsoleAction;
import dev.dcgn.atomkraftwerke.controls.ConsoleType;
import dev.dcgn.atomkraftwerke.simulation.Measurement;
import dev.dcgn.atomkraftwerke.simulation.PlantSnapshot;
import org.jspecify.annotations.Nullable;

import static dev.dcgn.atomkraftwerke.client.screens.DesignTokens.*;
import static dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas.LAYER_BACKGROUND;
import static dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas.LAYER_CONTENT;
import static dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas.LAYER_OVERLAY;
import static dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas.LAYER_PANEL;
import static dev.dcgn.atomkraftwerke.client.screens.Widgets.SMALL;
import static dev.dcgn.atomkraftwerke.client.screens.Widgets.bar;
import static dev.dcgn.atomkraftwerke.client.screens.Widgets.mw;
import static dev.dcgn.atomkraftwerke.client.screens.Widgets.pct;

/** Oberflächen der Bedienpulte. Lage der Tasten: {@link ConsoleType#buttons()}. */
public final class ConsoleLayouts {
	private static final int KEY = 0xFF454C55;
	private static final int KEY_EDGE = 0xFF6A727C;
	private static final int RED_DARK = 0xFF7A2020;

	private ConsoleLayouts() {
	}

	/** @param pressed gerade gedrückte Taste oder -1 */
	public static void draw(ScreenCanvas c, ConsoleType type, @Nullable PlantSnapshot s, boolean coverOpen, int pressed, boolean blink) {
		c.rect(0, 0, c.width, c.height, BACKGROUND, LAYER_BACKGROUND);
		c.border(0, 0, c.width, c.height, 1, PANEL_BORDER, LAYER_PANEL);
		c.textFit(5, 5, type.germanName(), TEXT_PRIMARY, SMALL, 0.4f, c.width - 10);
		if (s == null) {
			return;
		}
		switch (type) {
			case STATION -> {
				line(c, 24, "Wärme", mw(s.get(Measurement.THERMAL_POWER)) + " MW");
				line(c, 40, "Strom", mw(s.get(Measurement.ELECTRICAL_POWER)) + " MW");
				line(c, 56, "Kern", mw(s.get(Measurement.CORE_TEMPERATURE)) + " °C");
				line(c, 72, "Status", s.overallSeverity().germanName());
			}
			case RODS -> {
				line(c, 20, "Eingefahren", pct(s.get(Measurement.ROD_INSERTION)) + " %");
				bar(c, 5, 32, 86, 7, s.get(Measurement.ROD_INSERTION), ACCENT, s.get(Measurement.ROD_TARGET));
				line(c, 44, "Leistung", mw(s.get(Measurement.THERMAL_POWER)) + " MW");
			}
			case COOLING -> {
				boolean on = s.flag(PlantSnapshot.FLAG_COOLING_PUMP_RUNNING);
				lamp(c, 5, 25, on ? STATUS_NORMAL : STATUS_WARNING);
				c.text(17, 26, on ? "Pumpe läuft" : "Pumpe steht", TEXT_PRIMARY, SMALL);
				bar(c, 5, 40, 86, 7, s.get(Measurement.COOLING_FLOW), ACCENT);
			}
			case PUMPS -> {
				for (int i = 0; i < 4; i++) {
					lamp(c, 5, 22 + 19 * i, s.pumpRunning(i) ? STATUS_NORMAL : STATUS_WARNING);
					c.text(17, 22.5f + 19 * i, "P" + (i + 1), TEXT_PRIMARY, SMALL);
				}
			}
			case ALARMS -> {
				int open = 0;
				for (PlantSnapshot.AlarmEntry a : s.alarms()) {
					open += a.state().isAcknowledged() ? 0 : 1;
				}
				lamp(c, 5, 25, open == 0 ? STATUS_NORMAL : blink ? STATUS_CRITICAL : INACTIVE);
				c.textFit(17, 26, open == 0 ? "Alles quittiert" : open + " unquittiert", TEXT_PRIMARY, SMALL, 0.4f, 74);
				c.text(5, 44, "Quittieren:", TEXT_SECONDARY, SMALL);
			}
			case SCRAM -> {
			}
		}
		for (int i = 0; i < type.buttons().size(); i++) {
			button(c, type.buttons().get(i), i == pressed, coverOpen);
		}
	}

	private static void line(ScreenCanvas c, float y, String label, String value) {
		float w = c.textWidth(label, 0.6f);
		c.text(5, y + 1, label, TEXT_SECONDARY, 0.6f);
		float scale = c.fitScale(value, c.width - 14 - w, SMALL, 0.4f);
		c.textRight(c.width - 5, y, value, TEXT_PRIMARY, scale);
	}

	private static void lamp(ScreenCanvas c, float x, float y, int color) {
		c.rect(x, y, 8, 8, KEY_EDGE, LAYER_PANEL);
		c.rect(x + 1, y + 1, 6, 6, color, LAYER_CONTENT);
	}

	private static void button(ScreenCanvas c, ConsoleType.Button b, boolean pressed, boolean coverOpen) {
		boolean scram = b.action() == ConsoleAction.SCRAM_BUTTON;
		if (scram && !coverOpen) {
			// Geschlossene Schutzkappe: gelb-schwarzer Rahmen über der Taste
			for (int i = 0; i < 10; i++) {
				int color = i % 2 == 0 ? STATUS_WARNING : BACKGROUND;
				c.rect(b.x() + i * b.w() / 10f, b.y(), b.w() / 10f, 5, color, LAYER_CONTENT);
				c.rect(b.x() + i * b.w() / 10f, b.y() + b.h() - 5, b.w() / 10f, 5, color, LAYER_CONTENT);
			}
			c.rect(b.x(), b.y() + 5, b.w(), b.h() - 10, RED_DARK, LAYER_CONTENT);
			c.textCenter(b.x() + b.w() / 2f, b.y() + 13, b.label(), TEXT_SECONDARY, 1.0f);
			c.textCenter(b.x() + b.w() / 2f, b.y() + 26, "Kappe öffnen", TEXT_SECONDARY, 0.6f);
			return;
		}
		int face = pressed ? TEXT_PRIMARY : scram ? STATUS_CRITICAL : KEY;
		c.rect(b.x(), b.y(), b.w(), b.h(), pressed ? STATUS_WARNING : KEY_EDGE, LAYER_PANEL);
		c.rect(b.x() + 1.5f, b.y() + 1.5f, b.w() - 3, b.h() - 3, face, LAYER_CONTENT);
		float scale = c.fitScale(b.label(), b.w() - 6, scram ? 1.2f : SMALL, 0.4f);
		c.textCenter(b.x() + b.w() / 2f, b.y() + b.h() / 2f - 4 * scale, b.label(), pressed ? BACKGROUND : TEXT_PRIMARY, scale);
		if (scram) {
			c.border(b.x() - 2, b.y() - 2, b.w() + 4, b.h() + 4, 2, STATUS_WARNING, LAYER_OVERLAY);
		}
	}
}
