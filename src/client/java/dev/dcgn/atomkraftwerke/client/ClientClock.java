package dev.dcgn.atomkraftwerke.client;

import java.util.function.LongSupplier;

/** Uhr für Animationen. Während einer Videoaufnahme liefert sie die Videozeit statt der Systemzeit. */
public final class ClientClock {
	private static final LongSupplier SYSTEM = () -> System.nanoTime() / 1_000_000L;
	private static LongSupplier source = SYSTEM;
	private static long lessonStart;

	private ClientClock() {
	}

	public static long millis() {
		return source.getAsLong();
	}

	public static void useVideoTime(LongSupplier videoMillis) {
		source = videoMillis;
		restartLessons();
	}

	public static void useSystemTime() {
		source = SYSTEM;
		restartLessons();
	}

	/** Lässt die Erklärtafeln von vorn beginnen. */
	public static void restartLessons() {
		lessonStart = millis();
	}

	public static long lessonMillis() {
		return Math.max(0, millis() - lessonStart);
	}
}
