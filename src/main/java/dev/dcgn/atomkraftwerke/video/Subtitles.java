package dev.dcgn.atomkraftwerke.video;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Erzeugt Untertitel (SRT) und das lesbare Drehbuch aus {@link VideoScript}. */
public final class Subtitles {
	private static final int LINE = 42;
	private static final int MAX_CUE = 2 * LINE;

	private Subtitles() {
	}

	/** Untertitel der Szenen in dieser Reihenfolge, als wären die Videos lückenlos aneinandergehängt. */
	public static String srt(List<VideoScene> scenes) {
		StringBuilder out = new StringBuilder();
		int n = 1;
		double offset = 0;
		for (VideoScene scene : scenes) {
			for (int i = 0; i < scene.beats().size(); i++) {
				VideoScene.Beat beat = scene.beats().get(i);
				List<String> cues = split(beat.text());
				int chars = cues.stream().mapToInt(String::length).sum();
				double t = offset + scene.beatStart(i);
				double length = beat.duration() - 0.2;
				for (String cue : cues) {
					double end = t + length * cue.length() / chars;
					out.append(n++).append("\r\n").append(time(t)).append(" --> ").append(time(end)).append("\r\n")
							.append(wrap(cue)).append("\r\n\r\n");
					t = end;
				}
			}
			offset += scene.duration();
		}
		return out.toString();
	}

	/** Teilt an Satzgrenzen, lange Sätze zusätzlich an Wortgrenzen. */
	static List<String> split(String text) {
		List<String> cues = new ArrayList<>();
		for (String sentence : text.split("(?<=[.!?]) ")) {
			String last = cues.isEmpty() ? null : cues.getLast();
			if (last != null && last.length() + 1 + sentence.length() <= MAX_CUE) {
				cues.set(cues.size() - 1, last + " " + sentence);
				continue;
			}
			int parts = Math.ceilDiv(sentence.length(), MAX_CUE - 8);
			String rest = sentence;
			for (; parts > 1; parts--) {
				int cut = rest.lastIndexOf(' ', rest.length() / parts + 6);
				cues.add(rest.substring(0, cut));
				rest = rest.substring(cut + 1);
			}
			cues.add(rest);
		}
		return cues;
	}

	private static String wrap(String cue) {
		if (cue.length() <= LINE) {
			return cue;
		}
		// Möglichst gleich lange Zeilen
		int best = -1;
		for (int i = cue.indexOf(' '); i >= 0; i = cue.indexOf(' ', i + 1)) {
			if (best < 0 || Math.abs(i - cue.length() / 2) < Math.abs(best - cue.length() / 2)) {
				best = i;
			}
		}
		return best < 0 ? cue : cue.substring(0, best) + "\r\n" + cue.substring(best + 1);
	}

	static String time(double seconds) {
		long ms = Math.round(seconds * 1000);
		return String.format(Locale.ROOT, "%02d:%02d:%02d,%03d", ms / 3_600_000, ms / 60_000 % 60, ms / 1000 % 60, ms % 1000);
	}

	/** Drehbuch mit Sprechertext als Markdown. */
	public static String screenplay(List<VideoScene> scenes) {
		StringBuilder out = new StringBuilder("# Drehbuch: So funktioniert ein Atomkraftwerk\n\n");
		double total = scenes.stream().mapToDouble(VideoScene::duration).sum();
		out.append("Gesamtlänge: ").append(minutes(total)).append(" Minuten. Die Zeiten zählen ab Anfang der jeweiligen Szene. ")
				.append("Jede Szene hat vorn ").append(number(VideoScene.LEAD_IN)).append(" s und hinten ")
				.append(number(VideoScene.LEAD_OUT)).append(" s Reserve für den Schnitt.\n");
		for (VideoScene s : scenes) {
			out.append("\n## Szene ").append(s.number()).append(": ").append(s.title()).append(" (")
					.append(minutes(s.duration())).append(")\n\nDatei: `").append(s.fileName()).append("`\n\n")
					.append("| Ab | Sprechertext |\n|---|---|\n");
			for (int i = 0; i < s.beats().size(); i++) {
				out.append("| ").append(minutes(s.beatStart(i))).append(" | ").append(s.beats().get(i).text()).append(" |\n");
			}
		}
		return out.toString();
	}

	private static String minutes(double seconds) {
		long s = Math.round(seconds);
		return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
	}

	private static String number(double v) {
		return String.format(Locale.GERMANY, "%.1f", v);
	}
}
