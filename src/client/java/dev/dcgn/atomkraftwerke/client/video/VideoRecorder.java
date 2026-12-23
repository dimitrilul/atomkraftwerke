package dev.dcgn.atomkraftwerke.client.video;

import dev.dcgn.atomkraftwerke.Atomkraftwerke;
import dev.dcgn.atomkraftwerke.client.ClientClock;
import dev.dcgn.atomkraftwerke.client.ClientPlantCache;
import dev.dcgn.atomkraftwerke.simulation.PlantSnapshot;
import dev.dcgn.atomkraftwerke.simulation.server.PlantManager;
import dev.dcgn.atomkraftwerke.video.CameraPose;
import dev.dcgn.atomkraftwerke.video.RecordingSession;
import dev.dcgn.atomkraftwerke.video.Subtitles;
import dev.dcgn.atomkraftwerke.video.VideoAction;
import dev.dcgn.atomkraftwerke.video.VideoScene;
import dev.dcgn.atomkraftwerke.video.VideoScript;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Nimmt die Szenen aus {@link VideoScript} als Videodateien auf.
 *
 * <p>Die Aufnahme läuft Bild für Bild: Erst wenn ein Bild vollständig gezeichnet und übernommen ist, rückt die
 * Videozeit um 1/{@link #FPS} Sekunde vor. Spieluhr, Animationen und Anlage hängen an dieser Videozeit, darum
 * ist das Ergebnis auch auf langsamen Rechnern flüssig; nur die Aufnahme dauert dann länger.
 *
 * <p>Alle Methoden laufen auf dem Client-Thread. Server-Aufgaben werden nie blockierend abgewartet.
 */
public final class VideoRecorder {
	/** Bildgröße, auf gerade Werte abgerundet: H.264 kann mit yuv420p keine ungeraden. */
	private static final int WIDTH = Math.max(2, Integer.getInteger("akw.video.width", 1920) & ~1);
	private static final int HEIGHT = Math.max(2, Integer.getInteger("akw.video.height", 1080) & ~1);
	private static final int FPS = Integer.getInteger("akw.video.fps", 30);
	/** So viele Bilder dürfen gleichzeitig auf das Kodieren warten. */
	private static final int MAX_PENDING = 8;
	/** Abstand der Anlagendaten in Videosekunden, wie im normalen Spiel. */
	private static final double PLANT_STEP = 0.2;
	/** Vorlauf vor der ersten Szene, damit Dampf am Kühlturm steht und alle Chunks geladen sind. */
	private static final int WARM_UP_TICKS = 300;
	private static final long WARM_UP_MILLIS = 4000;
	/** Bilder nach einem Schnitt, bevor geprüft wird, ob die Umgebung fertig gezeichnet ist. */
	private static final int SETTLE_FRAMES = 6;
	private static final long MAX_WAIT_MILLIS = 10_000;
	private static final long MAX_SERVER_WAIT_MILLIS = 300;
	private static final long MIN_FREE_BYTES = 6L << 30;

	private static @Nullable VideoRecorder active;

	private enum Phase { PREPARE, WARM_UP, SCENE_SETUP, RECORD, FINISH }

	private final Minecraft mc;
	private final IntegratedServer server;
	private final List<VideoScene> scenes;
	private final Path folder;
	private final boolean mp4;
	private final SavedSettings settings;
	private final ExecutorService encoders;
	private final AtomicInteger pendingFrames = new AtomicInteger();
	private final List<SceneFile> files = new ArrayList<>();
	private final double totalSeconds;
	private double finishedSeconds;

	private Phase phase = Phase.PREPARE;
	private final CompletableFuture<@Nullable RecordingSession> sessionStart;
	private @Nullable RecordingSession session;
	private BlockPos origin = BlockPos.ZERO;
	private @Nullable CompletableFuture<RecordingSession.SceneStart> sceneStart;
	private @Nullable CompletableFuture<PlantSnapshot> plantStep;
	private int sceneIndex;
	private int frame;
	private double plantTime;
	private int settle;
	private boolean readyToCapture;
	private int warmUpTicks;
	private final long startedAt = Util.getMillis();
	private long waitingSince = startedAt;
	private long serverWaitSince;
	private long clockBase = startedAt;
	private double clockOffset;

	private VideoRecorder(Minecraft mc, IntegratedServer server, List<VideoScene> scenes, Path folder, boolean mp4) {
		this.mc = mc;
		this.server = server;
		this.scenes = scenes;
		this.folder = folder;
		this.mp4 = mp4;
		this.totalSeconds = scenes.stream().mapToDouble(VideoScene::duration).sum();
		this.encoders = Executors.newFixedThreadPool(Math.max(1, Math.min(6, Runtime.getRuntime().availableProcessors() - 2)), r -> {
			Thread t = new Thread(r, "AKW-Videokodierer");
			t.setDaemon(true);
			t.setPriority(Thread.NORM_PRIORITY - 1);
			return t;
		});
		this.settings = new SavedSettings(mc);
		java.util.UUID id = mc.player.getUUID();
		this.sessionStart = server.submit(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			return player == null ? null : RecordingSession.begin(player);
		});
	}

	// --- Start und Abfragen -------------------------------------------------------------------

	/** @param sceneNumber Szenennummer oder 0 für alle Szenen */
	public static void start(int sceneNumber) {
		Minecraft mc = Minecraft.getInstance();
		IntegratedServer server = mc.getSingleplayerServer();
		if (active != null || mc.player == null) {
			return;
		}
		if (server == null) {
			say(Component.literal("Die Videoaufnahme geht nur im Einzelspielermodus.").withStyle(ChatFormatting.RED));
			return;
		}
		List<VideoScene> scenes = VideoScript.SCENES.stream()
				.filter(s -> sceneNumber == 0 || s.number() == sceneNumber).toList();
		String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
		Path folder = mc.gameDirectory.toPath().toAbsolutePath().normalize().resolve("atomkraftwerke-videos").resolve(time);
		try {
			Files.createDirectories(folder);
			if (sceneNumber == 0 && Files.getFileStore(folder).getUsableSpace() < MIN_FREE_BYTES) {
				say(Component.literal("Zu wenig Speicherplatz: Für alle Szenen sollten 6 GB frei sein.").withStyle(ChatFormatting.RED));
				Files.delete(folder);
				return;
			}
			active = new VideoRecorder(mc, server, scenes, folder,
					!"mov".equals(System.getProperty("akw.video.format")) && FfmpegWriter.available());
			active.writeTexts();
		} catch (IOException e) {
			Atomkraftwerke.LOGGER.error("Videoaufnahme konnte nicht starten", e);
			say(Component.literal("Videoaufnahme konnte nicht starten: " + e.getMessage()).withStyle(ChatFormatting.RED));
			if (active != null) {
				active.stop(null);
			}
		}
	}

	public static boolean isActive() {
		return active != null;
	}

	/** Zeitquelle der Spieluhr: Videozeit während der Aufnahme, sonst die übergebene Systemzeit. */
	public static long clockMillis(long systemMillis) {
		return active != null ? active.videoMillis() : systemMillis;
	}

	/** Kamera der aktuellen Aufnahme oder {@code null}. */
	public static @Nullable CameraView camera() {
		VideoRecorder r = active;
		if (r == null || r.session == null) {
			return null;
		}
		CameraPose p = r.scene().cameraAt(r.frame / (double) FPS);
		return new CameraView(r.origin.getX() + p.x(), r.origin.getY() + p.y(), r.origin.getZ() + p.z(), p.yaw(), p.pitch());
	}

	/** Kameraposition in Weltkoordinaten. */
	public record CameraView(double x, double y, double z, float yaw, float pitch) {
	}

	// --- Einstiegspunkte aus der Spielschleife --------------------------------------------------

	public static void beforeFrame() {
		VideoRecorder r = active;
		if (r != null) {
			r.guard(r::prepareFrame);
		}
	}

	public static void afterRender() {
		VideoRecorder r = active;
		if (r != null) {
			r.guard(r::captureFrame);
		}
	}

	public static void onDisconnect() {
		if (active != null) {
			active.stop(null);
		}
	}

	private void guard(Step step) {
		try {
			step.run();
		} catch (Exception e) {
			Atomkraftwerke.LOGGER.error("Videoaufnahme abgebrochen", e);
			Throwable cause = e.getCause() != null ? e.getCause() : e;
			stop(Component.literal("Videoaufnahme abgebrochen: " + cause.getMessage()).withStyle(ChatFormatting.RED));
		}
	}

	private interface Step {
		void run() throws Exception;
	}

	// --- Ablauf -------------------------------------------------------------------------------

	private VideoScene scene() {
		return scenes.get(Math.min(sceneIndex, scenes.size() - 1));
	}

	private long videoMillis() {
		return clockBase + Math.round(clockOffset);
	}

	private void prepareFrame() throws Exception {
		if (mc.screen instanceof PauseScreen) {
			mc.setScreen(null);
			stop(Component.literal("Videoaufnahme abgebrochen. Fertige Szenen bleiben erhalten.").withStyle(ChatFormatting.YELLOW));
			return;
		}
		if (mc.screen != null) {
			mc.setScreen(null);
		}
		mc.getToastManager().clear();
		settings.applyResolution(WIDTH, HEIGHT);
		for (SceneFile f : files) {
			if (f.done().isCompletedExceptionally()) {
				f.done().get();
			}
		}
		switch (phase) {
			case PREPARE -> {
				clockOffset += 50;
				if (sessionStart.isDone()) {
					session = sessionStart.get();
					if (session == null) {
						throw new IllegalStateException("keine Demonstrationsanlage gefunden (/akw demo)");
					}
					origin = session.origin();
					ClientPlantCache.clear(PlantManager.PLANT_ID);
					ClientPlantCache.accept(session.startSnapshot());
					ClientClock.useVideoTime(this::videoMillis);
					phase = Phase.WARM_UP;
				}
			}
			case WARM_UP -> {
				clockOffset += 50;
				if (++warmUpTicks >= WARM_UP_TICKS && Util.getMillis() - startedAt > WARM_UP_MILLIS) {
					beginScene();
				}
			}
			case SCENE_SETUP -> {
				clockOffset += 50;
				if (sceneStart.isDone()) {
					RecordingSession.SceneStart start = sceneStart.get();
					ClientPlantCache.clear(PlantManager.PLANT_ID);
					ClientPlantCache.accept(start.snapshot());
					ClientPlantCache.acceptHistory(start.history());
					ClientClock.restartLessons();
					phase = Phase.RECORD;
					cut();
				}
			}
			case RECORD -> {
				if (plantStep != null && plantStep.isDone()) {
					ClientPlantCache.accept(plantStep.get());
					plantStep = null;
				} else if (plantStep != null && Util.getMillis() - serverWaitSince > MAX_SERVER_WAIT_MILLIS) {
					// Im Client-Gametest arbeitet der Server nur, wenn der Client tickt: einen Tick weitergehen.
					clockOffset += 50;
					serverWaitSince = Util.getMillis();
				}
				readyToCapture = plantStep == null && pendingFrames.get() < MAX_PENDING;
			}
			case FINISH -> {
				if (files.stream().allMatch(f -> f.done().isDone())) {
					finished();
				}
			}
		}
	}

	private void beginScene() throws IOException {
		VideoScene scene = scene();
		RecordingSession s = session;
		sceneStart = server.submit(() -> s.startScene(scene));
		frame = 0;
		plantTime = 0;
		Path file = folder.resolve(scene.fileName() + (mp4 ? ".mp4" : ".mov"));
		VideoWriter writer = mp4 ? new FfmpegWriter(file, WIDTH, HEIGHT, FPS) : new MovWriter(file, WIDTH, HEIGHT, FPS);
		files.add(new SceneFile(writer, WIDTH, HEIGHT, encoders, pendingFrames));
		phase = Phase.SCENE_SETUP;
	}

	/** Neue Kameraposition: erst weiter aufnehmen, wenn die Umgebung gezeichnet ist. */
	private void cut() {
		settle = SETTLE_FRAMES;
		waitingSince = Util.getMillis();
	}

	private void captureFrame() {
		if (phase != Phase.RECORD || !readyToCapture) {
			return;
		}
		readyToCapture = false;
		if (!settings.hasResolution(WIDTH, HEIGHT)) {
			// Fenster wurde während des Zeichnens verändert: dasselbe Bild in richtiger Größe noch einmal zeichnen.
			return;
		}
		long now = Util.getMillis();
		if (settle > 0) {
			settle--;
			return;
		}
		if (!mc.levelRenderer.hasRenderedAllSections() && now - waitingSince < MAX_WAIT_MILLIS) {
			return;
		}
		waitingSince = now;
		Screenshot.takeScreenshot(mc.getMainRenderTarget(), files.getLast().nextFrame());
		advance();
	}

	private void advance() {
		VideoScene scene = scene();
		double from = frame / (double) FPS;
		frame++;
		double to = frame / (double) FPS;
		clockOffset += 1000.0 / FPS;
		if (to >= scene.duration()) {
			finishedSeconds += scene.duration();
			files.getLast().finish();
			sceneIndex++;
			if (sceneIndex < scenes.size()) {
				try {
					beginScene();
				} catch (IOException e) {
					throw new java.io.UncheckedIOException(e);
				}
			} else {
				phase = Phase.FINISH;
			}
			return;
		}
		List<VideoAction> actions = scene.actionsBetween(from, to);
		if (actions.stream().anyMatch(a -> a instanceof VideoAction.RestartLesson)) {
			ClientClock.restartLessons();
		}
		if (scene.isCut(from, to)) {
			cut();
		}
		if (!actions.isEmpty() || to - plantTime >= PLANT_STEP) {
			double seconds = to - plantTime;
			plantTime = to;
			RecordingSession s = session;
			serverWaitSince = Util.getMillis();
			plantStep = server.submit(() -> s.step(seconds, actions));
		}
		if (frame % FPS == 0) {
			mc.getWindow().setTitle(String.format(Locale.GERMANY, "Videoaufnahme: Szene %d, gesamt %.0f %% (Esc = abbrechen)",
					scene.number(), 100 * (finishedSeconds + to) / totalSeconds));
		}
	}

	private void writeTexts() throws IOException {
		for (VideoScene s : scenes) {
			Files.writeString(folder.resolve(s.fileName() + ".srt"), Subtitles.srt(List.of(s)));
		}
		if (scenes.size() > 1) {
			Files.writeString(folder.resolve("gesamt.srt"), Subtitles.srt(scenes));
		}
		Files.writeString(folder.resolve("drehbuch.md"), Subtitles.screenplay(scenes));
	}

	private void finished() {
		Component link = Component.literal(folder.toString()).withStyle(style -> style.withUnderlined(true)
				.withClickEvent(new ClickEvent.OpenFile(folder)));
		Atomkraftwerke.LOGGER.info("Videoaufnahme fertig: {}", folder);
		stop(Component.literal("Fertig! " + files.size() + (files.size() == 1 ? " Szene" : " Szenen") + " gespeichert in: ")
				.withStyle(ChatFormatting.GREEN).append(link));
	}

	private void stop(@Nullable Component message) {
		if (active != this) {
			return;
		}
		active = null;
		ClientClock.useSystemTime();
		if (!files.isEmpty()) {
			files.getLast().abort();
		}
		// Die Kodierer enden erst, wenn alle Dateien geschrieben oder verworfen sind.
		CompletableFuture.allOf(files.stream().map(SceneFile::done).toArray(CompletableFuture[]::new))
				.whenComplete((v, e) -> encoders.shutdown());
		settings.restore();
		// Auch wenn die Vorbereitung auf dem Server noch läuft, wird sie danach zurückgenommen.
		sessionStart.thenAcceptAsync(s -> {
			if (s != null) {
				s.finish();
			}
		}, server);
		if (message != null) {
			say(message);
		}
	}

	private static void say(Component message) {
		Minecraft.getInstance().gui.getChat().addClientSystemMessage(message);
	}
}
