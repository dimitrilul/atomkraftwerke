package dev.dcgn.atomkraftwerke.client.screens;

import dev.dcgn.atomkraftwerke.alarms.AlarmId;
import dev.dcgn.atomkraftwerke.alarms.AlarmSeverity;
import dev.dcgn.atomkraftwerke.alarms.PlantSystem;
import dev.dcgn.atomkraftwerke.simulation.PlantSnapshot;
import dev.dcgn.atomkraftwerke.simulation.TrendHistory;
import dev.dcgn.atomkraftwerke.util.GermanFormat;

import java.util.Set;

import static dev.dcgn.atomkraftwerke.client.screens.DesignTokens.*;
import static dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas.LAYER_CONTENT;
import static dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas.LAYER_OVERLAY;
import static dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas.LAYER_PANEL;

/** Wiederverwendbare Bildschirmelemente (siehe docs/project.md, Abschnitt 7.7). */
public final class Widgets {
	public static final int HEADER_H = 14;
	public static final int FOOTER_H = 11;
	public static final float SMALL = 0.75f;
	public static final float TINY = 0.6f;

	private Widgets() {
	}

	/** Zustand einer Messgröße, abgeleitet aus den aktiven Alarmen. */
	public record Status(AlarmSeverity severity, boolean unacknowledged) {
		public static final Status NORMAL = new Status(AlarmSeverity.NORMAL, false);
	}

	public static Status status(PlantSnapshot s, AlarmId... ids) {
		AlarmSeverity max = AlarmSeverity.NORMAL;
		boolean unack = false;
		for (PlantSnapshot.AlarmEntry a : s.alarms()) {
			if (!a.state().isActive()) {
				continue;
			}
			for (AlarmId id : ids) {
				if (a.id() == id) {
					if (id.severity().ordinal() > max.ordinal()) {
						max = id.severity();
					}
					unack |= !a.state().isAcknowledged();
				}
			}
		}
		return new Status(max, unack);
	}

	public static Status warnIf(boolean condition) {
		return condition ? new Status(AlarmSeverity.WARNING, false) : Status.NORMAL;
	}

	public static void header(ScreenCanvas c, String title, PlantSnapshot s) {
		boolean scram = s.flag(PlantSnapshot.FLAG_SCRAM);
		c.rect(0, 0, c.width, HEADER_H, scram ? STATUS_CRITICAL : PANEL, LAYER_PANEL);
		c.rect(0, HEADER_H - 1, c.width, 1, scram ? STATUS_CRITICAL : PANEL_BORDER, LAYER_CONTENT);
		if (s.plantId() == 0) {
			c.text(4, 3, title, TEXT_PRIMARY, 1.0f);
		} else {
			// Block 2: Titel bei Bedarf verkleinern, damit die Kennzeichnung neben die Betriebsanzeige passt.
			float right = scram ? c.textWidth("NOTABSCHALTUNG", SMALL) + 4 : c.textWidth(s.mode().germanName(), SMALL) + 8;
			String marker = blockName(s.plantId());
			float markerWidth = c.textWidth(marker, TINY);
			float scale = c.textFit(4, 3, title, TEXT_PRIMARY, 1.0f, 0.5f, c.width - right - markerWidth - 12);
			float x = 4 + Math.min(c.textWidth(title, scale), c.width - right - markerWidth - 12) + 4;
			c.text(x, 4.5f, marker, ACCENT, TINY);
		}
		if (scram) {
			c.textRight(c.width - 4, 4, "NOTABSCHALTUNG", TEXT_PRIMARY, SMALL);
		} else {
			String mode = s.mode().germanName();
			float w = c.textWidth(mode, SMALL);
			int color = switch (s.mode()) {
				case POWER_OPERATION -> STATUS_NORMAL;
				case ABNORMAL -> STATUS_WARNING;
				case SCRAM, DECAY_HEAT_REMOVAL -> STATUS_CRITICAL;
				default -> STATUS_INFO;
			};
			c.rect(c.width - 8 - w, 5, 3, 3, color, LAYER_OVERLAY);
			c.textRight(c.width - 4, 4, mode, TEXT_SECONDARY, SMALL);
		}
	}

	/** Fußzeile mit höchstem Alarm der abonnierten Systeme, Simulationszeit und Zeitraffer. */
	public static void footer(ScreenCanvas c, PlantSnapshot s, Set<PlantSystem> systems) {
		float y = c.height - FOOTER_H;
		c.rect(0, y, c.width, FOOTER_H, PANEL, LAYER_PANEL);
		c.rect(0, y, c.width, 1, PANEL_BORDER, LAYER_CONTENT);
		PlantSnapshot.AlarmEntry top = null;
		for (PlantSnapshot.AlarmEntry a : s.alarms()) {
			if (a.state().isActive() && systems.contains(a.id().system())
					&& (top == null || a.id().severity().ordinal() > top.id().severity().ordinal())) {
				top = a;
			}
		}
		String time = "t " + GermanFormat.duration(s.simulationTime()) + "  ·  Zeitraffer " + GermanFormat.number(s.timeScale(), 0) + "×";
		float timeW = c.textWidth(time, TINY);
		c.textRight(c.width - 3, y + 3.5f, time, TEXT_SECONDARY, TINY);
		if (top == null) {
			c.rect(3, y + 4, 3, 3, STATUS_NORMAL, LAYER_OVERLAY);
			c.text(9, y + 3.5f, "Keine aktiven Meldungen", TEXT_SECONDARY, TINY);
		} else {
			int color = severityColor(top.id().severity());
			c.rect(3, y + 4, 3, 3, color, LAYER_OVERLAY);
			String msg = top.id().severity().germanName() + ": " + top.id().title();
			c.textFit(9, y + 3.5f, msg, color, TINY, 0.45f, c.width - timeW - 18);
		}
	}

	public static float contentTop() {
		return HEADER_H + 3;
	}

	public static float contentBottom(ScreenCanvas c) {
		return c.height - FOOTER_H - 3;
	}

	public static void panel(ScreenCanvas c, float x, float y, float w, float h, Status status, boolean blink) {
		c.rect(x, y, w, h, PANEL, LAYER_PANEL);
		int border = PANEL_BORDER;
		if (status.severity() == AlarmSeverity.WARNING) {
			border = STATUS_WARNING;
		} else if (status.severity().ordinal() >= AlarmSeverity.CRITICAL.ordinal()) {
			border = status.unacknowledged() && blink ? PANEL_BORDER : STATUS_CRITICAL;
		}
		c.border(x, y, w, h, 1, border, LAYER_CONTENT);
	}

	/** Messwertkachel: Bezeichnung, Wert mit Einheit, Statusanzeige. Texte werden bei Bedarf verkleinert. */
	public static void tile(ScreenCanvas c, float x, float y, float w, float h, String label, String value, String unit,
			Status status, boolean blink) {
		panel(c, x, y, w, h, status, blink);
		int dot = severityColor(status.severity());
		c.rect(x + w - 6, y + 3, 3, 3, dot, LAYER_OVERLAY);
		c.textFit(x + 3, y + 2.5f, label, TEXT_SECONDARY, TINY, 0.45f, w - 11);
		boolean alarm = status.severity().ordinal() >= AlarmSeverity.WARNING.ordinal();
		float unitW = unit.isEmpty() ? 0 : c.textWidth(unit, TINY) + 1.5f;
		float symbolW = alarm ? 7 : 0;
		float preferred = h >= 20 ? 1.0f : SMALL;
		float valueScale = c.fitScale(value, w - 6 - unitW - symbolW, preferred, 0.5f);
		float vy = y + h - 3 - 8 * valueScale;
		c.textRight(x + w - 3 - unitW, vy, value, alarm ? severityColor(status.severity()) : TEXT_PRIMARY, valueScale);
		if (!unit.isEmpty()) {
			c.textRight(x + w - 3, y + h - 3 - 8 * TINY, unit, TEXT_SECONDARY, TINY);
		}
		if (alarm) {
			// Zustand nie nur über Farbe: zusätzliches Textsymbol
			c.text(x + 3, y + h - 3 - 8 * SMALL, status.severity() == AlarmSeverity.WARNING ? "!" : "!!", severityColor(status.severity()), SMALL);
		}
	}

	/** Waagrechter Balken mit Normalbereich-Markierungen. */
	public static void bar(ScreenCanvas c, float x, float y, float w, float h, double fraction, int color, double... markers) {
		c.rect(x, y, w, h, TRACK, LAYER_PANEL);
		float f = (float) Math.max(0, Math.min(1, fraction));
		c.rect(x, y, w * f, h, color, LAYER_CONTENT);
		for (double m : markers) {
			c.rect(x + (float) (w * Math.max(0, Math.min(1, m))) - 0.5f, y - 1, 1, h + 2, TEXT_SECONDARY, LAYER_OVERLAY);
		}
	}

	/** Trendkurve über die letzten Minuten Simulationszeit. */
	public static void trend(ScreenCanvas c, float x, float y, float w, float h, String title, String unit,
			TrendHistory[] series, int[] colors, double min, double max) {
		panel(c, x, y, w, h, Status.NORMAL, false);
		String maxLabel = GermanFormat.number(max, 0) + " " + unit;
		c.textFit(x + 3, y + 2.5f, title, TEXT_SECONDARY, TINY, 0.45f, w - 10 - c.textWidth(maxLabel, TINY));
		float gx = x + 3;
		float gy = y + 10;
		float gw = w - 6;
		float gh = h - 13;
		if (gh < 4) {
			return;
		}
		for (int i = 0; i <= 2; i++) {
			c.rect(gx, gy + gh * i / 2f, gw, 0.5f, PANEL_BORDER, LAYER_CONTENT);
		}
		c.textRight(x + w - 3, y + 2.5f, maxLabel, TEXT_SECONDARY, TINY);
		double range = Math.max(1e-6, max - min);
		for (int sIdx = 0; sIdx < series.length; sIdx++) {
			TrendHistory t = series[sIdx];
			if (t == null || t.size() < 2) {
				continue;
			}
			int n = t.size();
			int cap = t.capacity();
			float prevY = Float.NaN;
			int columns = (int) gw;
			for (int col = 0; col < columns; col++) {
				// Die Kurve füllt die Breite von rechts (neuester Wert) nach links.
				int idx = n - cap + (int) ((col / (float) (columns - 1)) * (cap - 1));
				if (idx < 0) {
					prevY = Float.NaN;
					continue;
				}
				double v = t.get(Math.min(n - 1, idx));
				float py = gy + gh - (float) ((Math.max(min, Math.min(max, v)) - min) / range) * gh;
				if (Float.isNaN(prevY)) {
					c.rect(gx + col, py - 0.5f, 1, 1, colors[sIdx], LAYER_OVERLAY);
				} else {
					float top = Math.min(prevY, py);
					c.rect(gx + col, top - 0.5f, 1, Math.abs(py - prevY) + 1, colors[sIdx], LAYER_OVERLAY);
				}
				prevY = py;
			}
		}
	}

	/** Beschriftete Komponente im Prozessschema; Zeilen werden mit \\n getrennt. */
	public static void component(ScreenCanvas c, float x, float y, float w, float h, String name, Status status, boolean blink) {
		panel(c, x, y, w, h, status, blink);
		String[] lines = name.split("\n");
		float scale = TINY;
		for (String line : lines) {
			scale = Math.min(scale, c.fitScale(line, w - 3, TINY, 0.45f));
		}
		float lineH = 9 * scale;
		float ty = y + h / 2 - lines.length * lineH / 2 + 0.5f;
		for (String line : lines) {
			c.textCenter(x + w / 2, ty, c.fit(line, w - 2, scale), TEXT_PRIMARY, scale);
			ty += lineH;
		}
	}

	public static String blockName(int plantId) {
		return "Block " + (plantId + 1);
	}

	public static String mw(double v) {
		return GermanFormat.number(v, Math.abs(v) < 100 ? 1 : 0);
	}

	public static String pct(double fraction) {
		return GermanFormat.number(fraction * 100, 1);
	}

	public static String celsius(double v) {
		return GermanFormat.number(v, 1);
	}
}
