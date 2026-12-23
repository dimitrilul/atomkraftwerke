package dev.dcgn.atomkraftwerke.client.video;

import com.mojang.blaze3d.platform.NativeImage;

import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Videodatei einer Szene. Bilder werden parallel kodiert, aber in der Reihenfolge der Aufnahme geschrieben.
 * Der Aufrufer begrenzt über den Zähler {@code pending}, wie viele Bilder gleichzeitig im Speicher liegen.
 */
final class SceneFile {
	private static final CompletableFuture<byte[]> END = CompletableFuture.completedFuture(new byte[0]);

	private final VideoWriter writer;
	private final int width;
	private final int height;
	private final ExecutorService encoders;
	private final BlockingQueue<CompletableFuture<byte[]>> queue = new LinkedBlockingQueue<>();
	private final AtomicInteger pending;
	private final CompletableFuture<Void> done = new CompletableFuture<>();
	private volatile boolean aborted;
	/** Nur auf dem Client-Thread verwendet. */
	private boolean finished;

	SceneFile(VideoWriter writer, int width, int height, ExecutorService encoders, AtomicInteger pending) {
		this.writer = writer;
		this.width = width;
		this.height = height;
		this.encoders = encoders;
		this.pending = pending;
		Thread thread = new Thread(this::run, "AKW-Videodatei");
		thread.setDaemon(true);
		thread.start();
	}

	/** Reserviert den Platz für das nächste Bild; das Ergebnis nimmt das Bild später entgegen. */
	Consumer<NativeImage> nextFrame() {
		CompletableFuture<byte[]> slot = new CompletableFuture<>();
		pending.incrementAndGet();
		queue.add(slot);
		return image -> {
			try {
				encoders.execute(() -> encode(image, slot));
			} catch (RejectedExecutionException e) {
				// Aufnahme wurde nach einem Schreibfehler beendet, das Bild kam erst danach von der Grafikkarte.
				image.close();
				slot.completeExceptionally(e);
			}
		};
	}

	private void encode(NativeImage image, CompletableFuture<byte[]> slot) {
		try (image) {
			// Ein Bild in anderer Größe würde in der Videodatei alle folgenden Bilder verschieben.
			if (image.getWidth() != width || image.getHeight() != height) {
				throw new IOException("Bild in falscher Größe: " + image.getWidth() + " x " + image.getHeight()
						+ " statt " + width + " x " + height);
			}
			slot.complete(aborted ? new byte[0] : writer.encode(image.getPixels()));
		} catch (Throwable e) {
			slot.completeExceptionally(e);
		}
	}

	private void run() {
		try {
			for (CompletableFuture<byte[]> slot = queue.take(); slot != END; slot = queue.take()) {
				byte[] frame = slot.get();
				if (!aborted) {
					writer.write(frame);
				}
				pending.decrementAndGet();
			}
			if (aborted) {
				writer.abort();
				done.completeExceptionally(new IOException("abgebrochen"));
			} else {
				writer.close();
				done.complete(null);
			}
		} catch (Throwable e) {
			aborted = true;
			writer.abort();
			done.completeExceptionally(e);
		}
	}

	/** Keine weiteren Bilder; {@link #done()} meldet, wann die Datei fertig ist. */
	void finish() {
		finished = true;
		queue.add(END);
	}

	/** Verwirft die Datei, außer sie ist schon vollständig aufgenommen. */
	void abort() {
		if (finished) {
			return;
		}
		aborted = true;
		queue.add(END);
	}

	CompletableFuture<Void> done() {
		return done;
	}
}
