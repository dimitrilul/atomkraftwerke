package dev.dcgn.atomkraftwerke.client.screens;

import dev.dcgn.atomkraftwerke.monitors.ScreenType;

import static dev.dcgn.atomkraftwerke.client.screens.DesignTokens.*;
import static dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas.LAYER_BACKGROUND;
import static dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas.LAYER_CONTENT;
import static dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas.LAYER_PANEL;

/**
 * Animierte Erklärtafeln für Unterricht und Video. Schematische Darstellung: Größen, Abstände und
 * Geschwindigkeiten sind nicht maßstäblich.
 */
public final class LessonLayouts {
	/** Dauer eines Durchlaufs in Sekunden. */
	private static final double LOOP = 8;
	private static final int URANIUM = 0xFF5FA55A;
	private static final int FRAGMENT_A = 0xFFD9774A;
	private static final int FRAGMENT_B = 0xFF9A6FC0;
	private static final int NEUTRON = 0xFFE8EDF2;
	private static final int CARBON = 0xFF6B737C;
	private static final int OXYGEN = 0xFFD05050;
	private static final int FLASH = 0xFFFFD25A;

	private LessonLayouts() {
	}

	public static void draw(ScreenCanvas c, ScreenType type, long millis) {
		c.rect(0, 0, c.width, c.height, BACKGROUND, LAYER_BACKGROUND);
		c.rect(0, 0, c.width, 14, PANEL, LAYER_PANEL);
		c.rect(0, 13, c.width, 1, ACCENT, LAYER_CONTENT);
		double t = (millis / 1000.0) % LOOP;
		switch (type) {
			case LESSON_CHEMISTRY -> chemistry(c, t);
			case LESSON_FISSION -> fission(c, t);
			case LESSON_CHAIN -> chain(c, t);
			case LESSON_ENERGY -> energy(c, millis / 1000.0);
			default -> throw new IllegalArgumentException(type.name());
		}
	}

	private static void title(ScreenCanvas c, String title) {
		c.text(4, 3, title, TEXT_PRIMARY, 1.0f);
		c.textRight(c.width - 4, c.height - 25, "Schema, nicht maßstäblich", TEXT_SECONDARY, 0.5f);
	}

	private static void caption(ScreenCanvas c, String text) {
		c.rect(4, c.height - 19, c.width - 8, 15, PANEL, LAYER_PANEL);
		float scale = c.fitScale(text, c.width - 16, 0.9f, 0.5f);
		c.textCenter(c.width / 2f, c.height - 11.5f - 4 * scale, text, TEXT_PRIMARY, scale);
	}

	/** Gefüllter Kreis aus waagrechten Streifen. */
	private static void disc(ScreenCanvas c, double cx, double cy, double r, int color, float layer) {
		int n = (int) Math.ceil(r * 2);
		double h = 2 * r / n;
		for (int i = 0; i < n; i++) {
			double y = -r + (i + 0.5) * h;
			double half = Math.sqrt(Math.max(0, r * r - y * y));
			c.rect((float) (cx - half), (float) (cy + y - h / 2), (float) (2 * half), (float) h, color, layer);
		}
	}

	private static void neutron(ScreenCanvas c, double x, double y) {
		disc(c, x, y, 2.4, NEUTRON, 3.6f);
	}

	private static void flash(ScreenCanvas c, double x, double y, double age, double size) {
		if (age < 0 || age > 0.6) {
			return;
		}
		double r = size * (0.5 + age);
		int alpha = (int) (230 * (1 - age / 0.6));
		disc(c, x, y, r, alpha << 24 | FLASH & 0xFFFFFF, 1.5f);
	}

	private static double ramp(double t, double from, double to) {
		double f = Math.max(0, Math.min(1, (t - from) / (to - from)));
		return f * f * (3 - 2 * f);
	}

	private static double mix(double a, double b, double f) {
		return a + (b - a) * f;
	}

	// --- Verbrennung --------------------------------------------------------------------------

	private static void chemistry(ScreenCanvas c, double t) {
		title(c, "Chemische Reaktion: Kohle verbrennt");
		double cy = c.height / 2.0 - 2;
		double cx = c.width / 2.0;
		double join = ramp(t, 1.5, 3.5);
		double carbonX = mix(cx - 55, cx, join);
		double o2 = mix(cx + 50, cx, join);
		double spread = mix(9, 19, join);
		flash(c, cx, cy, t - 3.3, 34);
		disc(c, carbonX, cy, 12, CARBON, LAYER_CONTENT);
		// Ein Sauerstoffatom läuft im Bogen um den Kohlenstoff herum auf die andere Seite.
		double oy = cy + 24 * Math.sin(Math.PI * join);
		disc(c, o2 - spread, oy, 10, OXYGEN, 2.5f);
		disc(c, o2 + spread, cy, 10, OXYGEN, 2.5f);
		c.textCenter((float) carbonX, (float) cy - 4, "C", TEXT_PRIMARY, 1);
		c.textCenter((float) (o2 - spread), (float) oy - 4, "O", TEXT_PRIMARY, 1);
		c.textCenter((float) (o2 + spread), (float) cy - 4, "O", TEXT_PRIMARY, 1);
		c.textCenter(c.width / 2f, 21, "C + O₂ → CO₂", TEXT_SECONDARY, 1);
		caption(c, t < 3.5 ? "Kohlenstoff und Sauerstoff verbinden sich"
				: "Neue Verbindung – aber die Atomkerne bleiben gleich");
	}

	// --- Kernspaltung -------------------------------------------------------------------------

	private static void fission(ScreenCanvas c, double t) {
		title(c, "Kernspaltung von Uran-235");
		double cy = c.height / 2.0 - 1;
		double cx = c.width / 2.0;
		double hit = 1.8;
		double split = 3.0;
		if (t < hit) {
			neutron(c, mix(8, cx - 14, t / hit), cy);
		}
		if (t < split) {
			double wobble = t < hit ? 0 : ramp(t, hit, split) * 7 + Math.sin((t - hit) * 18) * 1.2;
			if (wobble <= 0) {
				disc(c, cx, cy, 15, URANIUM, LAYER_CONTENT);
			} else {
				disc(c, cx - wobble, cy, 14, URANIUM, LAYER_CONTENT);
				disc(c, cx + wobble, cy, 13, URANIUM, 2.2f);
			}
			c.textCenter((float) cx, (float) cy - 4, "U-235", TEXT_PRIMARY, 0.75f);
		} else {
			double f = 1 - Math.exp(-(t - split) * 1.1);
			flash(c, cx, cy, t - split, 32);
			double ax = cx - 10 - 42 * f;
			double bx = cx + 10 + 42 * f;
			double ay = cy + 12 * f;
			double by = cy - 12 * f;
			disc(c, ax, ay, 11.5, FRAGMENT_A, LAYER_CONTENT);
			disc(c, bx, by, 9.5, FRAGMENT_B, LAYER_CONTENT);
			c.textCenter((float) ax, (float) ay - 3, "Barium", TEXT_PRIMARY, 0.5f);
			c.textCenter((float) bx, (float) by - 3, "Krypton", TEXT_PRIMARY, 0.45f);
			double d = (t - split) * 9;
			double[] angles = {-1.9, 0.5, 1.5};
			for (double a : angles) {
				double nx = cx + Math.cos(a) * (6 + d);
				double ny = cy + Math.sin(a) * (6 + d);
				if (nx > 4 && nx < c.width - 4 && ny > 18 && ny < c.height - 23) {
					neutron(c, nx, ny);
				}
			}
		}
		caption(c, t < hit ? "Ein Neutron fliegt auf den Urankern zu" : t < split ? "Der Kern nimmt es auf und wird instabil"
				: "Zwei kleinere Kerne + 2 bis 3 Neutronen + Energie");
	}

	// --- Kettenreaktion -----------------------------------------------------------------------

	private static void chain(ScreenCanvas c, double t) {
		title(c, "Kettenreaktion");
		double top = 19;
		double bottom = c.height - 27; // Platz für den Hinweis unten rechts
		double[] columns = {30, 78, 126, 170};
		double stepTime = 1.7;
		double first = 0.8;
		if (t < first) {
			neutron(c, mix(4, columns[0] - 8, t / first), (top + bottom) / 2);
		}
		int split = 0;
		for (int g = 0; g < columns.length; g++) {
			int n = 1 << g;
			double radius = g == 3 ? 3.6 : 7 - g;
			double hitTime = first + g * stepTime;
			for (int i = 0; i < n; i++) {
				double y = mix(top, bottom, (i + 0.5) / n);
				if (t < hitTime) {
					disc(c, columns[g], y, radius, URANIUM, LAYER_CONTENT);
					continue;
				}
				split++;
				flash(c, columns[g], y, t - hitTime, radius * 2.2);
				double off = Math.min(1, (t - hitTime) * 3) * radius * 0.9;
				disc(c, columns[g] - off * 0.3, y - off, radius * 0.7, FRAGMENT_A, LAYER_CONTENT);
				disc(c, columns[g] + off * 0.3, y + off, radius * 0.6, FRAGMENT_B, LAYER_CONTENT);
				if (g + 1 < columns.length) {
					double f = (t - hitTime) / stepTime;
					if (f < 1) {
						for (int k = 0; k < 2; k++) {
							double ty = mix(top, bottom, (2 * i + k + 0.5) / (2 * n));
							neutron(c, mix(columns[g] + 4, columns[g + 1] - 5, f), mix(y, ty, f));
						}
					}
				}
			}
		}
		caption(c, split == 0 ? "Ein Neutron startet die Reaktion"
				: split == 1 ? "1 Kern gespalten – neue Neutronen fliegen weiter" : split + " Kerne gespalten");
	}

	// --- Energieumwandlung --------------------------------------------------------------------

	private static void energy(ScreenCanvas c, double seconds) {
		title(c, "Vom Atomkern zur Steckdose");
		String[] names = {"Kernenergie", "Wärme", "Bewegung", "Strom"};
		String[] places = {"Uran", "Reaktor", "Turbine", "Generator"};
		int[] colors = {URANIUM, HEAT, TEXT_SECONDARY, STATUS_WARNING};
		float w = 36;
		float gap = (c.width - 8 - 4 * w) / 3;
		float y = 30;
		int active = (int) Math.floor((seconds - 0.8) / 1.8);
		for (int i = 0; i < 4; i++) {
			float x = 4 + i * (w + gap);
			// Die Felder erscheinen nacheinander, passend zum gesprochenen Satz.
			boolean on = i <= active;
			c.rect(x, y, w, 34, on ? colors[i] : PANEL_BORDER, LAYER_PANEL);
			c.rect(x + 1.5f, y + 1.5f, w - 3, 31, PANEL, LAYER_CONTENT);
			float scale = c.fitScale(names[i], w - 5, 0.8f, 0.45f);
			c.textCenter(x + w / 2, y + 10 - 4 * scale, names[i], on ? TEXT_PRIMARY : INACTIVE, scale);
			c.textCenter(x + w / 2, y + 21, places[i], on ? TEXT_SECONDARY : INACTIVE, 0.6f);
			if (i < 3) {
				c.rect(x + w, y + 16, gap, 2, on ? colors[i] : PANEL_BORDER, LAYER_PANEL);
				if (i < active) {
					double f = (seconds * 1.2) % 1;
					disc(c, x + w + gap * f, y + 17, 2.5, FLASH, 3);
				}
			}
		}
		// Anteil des Stroms an der Wärme
		float by = y + 42;
		c.rect(4, by, c.width - 8, 9, HEAT, LAYER_PANEL);
		c.rect(4, by, (c.width - 8) / 3f, 9, STATUS_WARNING, LAYER_CONTENT);
		c.textCenter(4 + (c.width - 8) / 6f, by + 2, "1/3 Strom", BACKGROUND, 0.7f);
		c.textCenter(4 + (c.width - 8) * 2 / 3f, by + 2, "2/3 Abwärme", TEXT_PRIMARY, 0.7f);
		caption(c, "Energie geht nicht verloren – sie wird umgewandelt");
	}
}
