package dev.dcgn.atomkraftwerke.client.video;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** MP4 (H.264) über ein installiertes ffmpeg. Die Dateien sind deutlich kleiner als bei {@link MovWriter}. */
final class FfmpegWriter implements VideoWriter {
	private final Path file;
	private final Path log;
	private final Process process;
	private final OutputStream input;

	FfmpegWriter(Path file, int width, int height, int fps) throws IOException {
		this.file = file;
		log = file.resolveSibling(file.getFileName() + ".log");
		process = new ProcessBuilder(List.of("ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "bgra",
				"-s", width + "x" + height, "-r", Integer.toString(fps), "-i", "-", "-an",
				"-vf", "scale=out_color_matrix=bt709:out_range=tv,format=yuv420p",
				"-c:v", "libx264", "-preset", "veryfast", "-crf", "17", "-g", Integer.toString(fps),
				"-colorspace", "bt709", "-color_primaries", "bt709", "-color_trc", "bt709",
				"-movflags", "+faststart", file.toString()))
				.redirectErrorStream(true).redirectOutput(log.toFile()).start();
		input = process.getOutputStream();
	}

	/** Ob ein ffmpeg mit H.264-Unterstützung gefunden wird. */
	static boolean available() {
		try {
			Process p = new ProcessBuilder("ffmpeg", "-hide_banner", "-encoders").redirectErrorStream(true).start();
			p.getOutputStream().close();
			String output = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
			return p.waitFor(5, TimeUnit.SECONDS) && p.exitValue() == 0 && output.contains("libx264");
		} catch (IOException e) {
			return false;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return false;
		}
	}

	@Override
	public byte[] encode(int[] argb) {
		ByteBuffer buffer = ByteBuffer.allocate(argb.length * 4).order(ByteOrder.LITTLE_ENDIAN);
		buffer.asIntBuffer().put(argb);
		return buffer.array();
	}

	@Override
	public void write(byte[] frame) throws IOException {
		input.write(frame);
	}

	@Override
	public void close() throws IOException {
		input.close();
		try {
			if (process.waitFor() != 0) {
				throw new IOException("ffmpeg meldet einen Fehler, siehe " + log.getFileName());
			}
		} catch (InterruptedException e) {
			process.destroy();
			Thread.currentThread().interrupt();
			throw new IOException(e);
		}
		Files.deleteIfExists(log);
	}

	@Override
	public void abort() {
		try {
			process.destroyForcibly().waitFor(5, TimeUnit.SECONDS);
			Files.deleteIfExists(file);
		} catch (IOException ignored) {
			// bleibt als Rest liegen
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}
}
