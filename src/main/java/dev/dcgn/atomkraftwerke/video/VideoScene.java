package dev.dcgn.atomkraftwerke.video;

import java.util.ArrayList;
import java.util.List;

/**
 * Eine Szene: Vorbereitung und eine Folge von Abschnitten. Die Länge jedes Abschnitts richtet sich nach dem
 * Sprechertext, damit Bild und Ton zusammenpassen.
 */
public final class VideoScene {
	/** Ruhiges Bild vor dem ersten und nach dem letzten Satz, als Reserve für den Schnitt. */
	public static final double LEAD_IN = 1.0;
	public static final double LEAD_OUT = 1.5;
	/** Ruhiges Sprechtempo in Zeichen pro Sekunde, dazu eine Atempause. */
	private static final double CHARS_PER_SECOND = 15;
	private static final double PAUSE = 0.8;

	/** Handlung an einer Stelle des Abschnitts (0 = Anfang, 1 = Ende). */
	public record Cue(double at, VideoAction action) {
	}

	/** Abschnitt mit Sprechertext und Kamerafahrt. */
	public record Beat(String text, CameraPose from, CameraPose to, double duration, List<Cue> cues) {
	}

	private final int number;
	private final String id;
	private final String title;
	private final List<VideoAction> setup = new ArrayList<>();
	private final List<Beat> beats = new ArrayList<>();

	VideoScene(int number, String id, String title, VideoAction... setup) {
		this.number = number;
		this.id = id;
		this.title = title;
		this.setup.addAll(List.of(setup));
	}

	/** Fügt einen Abschnitt hinzu. {@code extra}: zusätzliche Sekunden, wenn das Bild mehr Zeit braucht. */
	VideoScene beat(String text, CameraPose from, CameraPose to, double extra, Cue... cues) {
		beats.add(new Beat(text, from, to, text.length() / CHARS_PER_SECOND + PAUSE + extra, List.of(cues)));
		return this;
	}

	static Cue at(double fraction, VideoAction action) {
		return new Cue(fraction, action);
	}

	public int number() {
		return number;
	}

	public String title() {
		return title;
	}

	/** Dateiname ohne Endung, z. B. {@code 07_notabschaltung}. */
	public String fileName() {
		return String.format("%02d_%s", number, id);
	}

	public List<VideoAction> setup() {
		return setup;
	}

	public List<Beat> beats() {
		return beats;
	}

	/** Beginn eines Abschnitts in Sekunden ab Szenenanfang. */
	public double beatStart(int index) {
		double t = LEAD_IN;
		for (int i = 0; i < index; i++) {
			t += beats.get(i).duration();
		}
		return t;
	}

	public double duration() {
		return beatStart(beats.size()) + LEAD_OUT;
	}

	/** Abschnitt zum Zeitpunkt t; Vor- und Nachlauf gehören zum ersten und letzten Abschnitt. */
	public int beatAt(double t) {
		int i = 0;
		while (i + 1 < beats.size() && t >= beatStart(i + 1)) {
			i++;
		}
		return i;
	}

	/** Kamera zum Zeitpunkt t; Fahrten beginnen und enden weich. */
	public CameraPose cameraAt(double t) {
		int i = beatAt(t);
		Beat b = beats.get(i);
		double f = Math.max(0, Math.min(1, (t - beatStart(i)) / b.duration()));
		return b.from().lerp(b.to(), f * f * (3 - 2 * f));
	}

	/** Alle Handlungen im Zeitraum (from, to]. */
	public List<VideoAction> actionsBetween(double from, double to) {
		List<VideoAction> list = new ArrayList<>();
		for (int i = 0; i < beats.size(); i++) {
			for (Cue c : beats.get(i).cues()) {
				double t = beatStart(i) + c.at() * beats.get(i).duration();
				if (t > from && t <= to) {
					list.add(c.action());
				}
			}
		}
		return list;
	}

	/** Ob zwischen den Zeitpunkten ein harter Schnitt liegt (neue Kameraposition). */
	public boolean isCut(double from, double to) {
		int a = beatAt(from);
		int b = beatAt(to);
		return a != b && !beats.get(b).from().equals(beats.get(a).to());
	}
}
