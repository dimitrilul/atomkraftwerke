package dev.dcgn.atomkraftwerke.client.video;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * QuickTime-Datei mit Motion-JPEG (jedes Bild ein eigenes JPEG), ohne zusätzliche Programme oder Bibliotheken.
 * Schnittprogramme können darin schnell springen, weil jedes Bild für sich steht.
 */
final class MovWriter implements VideoWriter {
	private static final float QUALITY = 0.88f;

	private final Path file;
	private final int width;
	private final int height;
	private final int fps;
	private final DataOutputStream out;
	private final long mdatStart;
	private long position;
	private final List<Integer> sizes = new ArrayList<>();

	MovWriter(Path file, int width, int height, int fps) throws IOException {
		this.file = file;
		this.width = width;
		this.height = height;
		this.fps = fps;
		this.out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(file), 1 << 20));
		byte[] ftyp = atom("ftyp", d -> {
			d.writeBytes("qt  ");
			d.writeInt(0x200);
			d.writeBytes("qt  ");
		});
		out.write(ftyp);
		mdatStart = ftyp.length;
		// mdat mit 64-Bit-Länge, die beim Schließen eingetragen wird
		out.writeInt(1);
		out.writeBytes("mdat");
		out.writeLong(0);
		position = mdatStart + 16;
	}

	@Override
	public byte[] encode(int[] argb) throws IOException {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		System.arraycopy(argb, 0, ((DataBufferInt) image.getRaster().getDataBuffer()).getData(), 0, width * height);
		ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
		ByteArrayOutputStream bytes = new ByteArrayOutputStream(width * height / 4);
		try (MemoryCacheImageOutputStream stream = new MemoryCacheImageOutputStream(bytes)) {
			ImageWriteParam param = writer.getDefaultWriteParam();
			param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
			param.setCompressionQuality(QUALITY);
			writer.setOutput(stream);
			writer.write(null, new IIOImage(image, null, null), param);
		} finally {
			writer.dispose();
		}
		return bytes.toByteArray();
	}

	@Override
	public void write(byte[] frame) throws IOException {
		out.write(frame);
		sizes.add(frame.length);
		position += frame.length;
	}

	@Override
	public void close() throws IOException {
		try (out) {
			out.write(moov());
		}
		try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "rw")) {
			raf.seek(mdatStart + 8);
			raf.writeLong(position - mdatStart);
		}
	}

	@Override
	public void abort() {
		try {
			out.close();
		} catch (IOException ignored) {
			// Datei wird ohnehin verworfen
		}
		try {
			Files.deleteIfExists(file);
		} catch (IOException ignored) {
			// bleibt als Rest liegen
		}
	}

	// --- Dateistruktur (QuickTime File Format) ------------------------------------------------

	private interface Body {
		void write(DataOutputStream d) throws IOException;
	}

	private static byte[] atom(String type, Body body) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		DataOutputStream d = new DataOutputStream(bytes);
		d.writeInt(0);
		d.writeBytes(type);
		body.write(d);
		byte[] result = bytes.toByteArray();
		for (int i = 0; i < 4; i++) {
			result[i] = (byte) (result.length >>> (24 - 8 * i));
		}
		return result;
	}

	private static void matrix(DataOutputStream d) throws IOException {
		int[] m = {0x10000, 0, 0, 0, 0x10000, 0, 0, 0, 0x40000000};
		for (int v : m) {
			d.writeInt(v);
		}
	}

	private byte[] moov() throws IOException {
		int n = sizes.size();
		return atom("moov", moov -> {
			moov.write(atom("mvhd", d -> {
				d.writeInt(0);
				d.writeInt(0);
				d.writeInt(0);
				d.writeInt(fps);
				d.writeInt(n);
				d.writeInt(0x10000);
				d.writeShort(0x100);
				d.write(new byte[10]);
				matrix(d);
				d.write(new byte[24]);
				d.writeInt(2);
			}));
			moov.write(atom("trak", trak -> {
				trak.write(atom("tkhd", d -> {
					d.writeInt(0xF);
					d.writeInt(0);
					d.writeInt(0);
					d.writeInt(1);
					d.writeInt(0);
					d.writeInt(n);
					d.write(new byte[16]);
					matrix(d);
					d.writeInt(width << 16);
					d.writeInt(height << 16);
				}));
				trak.write(atom("mdia", mdia -> {
					mdia.write(atom("mdhd", d -> {
						d.writeInt(0);
						d.writeInt(0);
						d.writeInt(0);
						d.writeInt(fps);
						d.writeInt(n);
						d.writeInt(0);
					}));
					mdia.write(handler("mhlr", "vide"));
					mdia.write(atom("minf", minf -> {
						minf.write(atom("vmhd", d -> {
							d.writeInt(1);
							d.writeShort(0x40);
							d.writeShort(0x8000);
							d.writeShort(0x8000);
							d.writeShort(0x8000);
						}));
						minf.write(handler("dhlr", "alis"));
						minf.write(atom("dinf", d -> d.write(atom("dref", r -> {
							r.writeInt(0);
							r.writeInt(1);
							r.write(atom("alis", a -> a.writeInt(1)));
						}))));
						minf.write(sampleTable(n));
					}));
				}));
			}));
		});
	}

	private static byte[] handler(String component, String subtype) throws IOException {
		return atom("hdlr", d -> {
			d.writeInt(0);
			d.writeBytes(component);
			d.writeBytes(subtype);
			d.write(new byte[12]);
			d.writeByte(0);
		});
	}

	private byte[] sampleTable(int n) throws IOException {
		return atom("stbl", stbl -> {
			stbl.write(atom("stsd", d -> {
				d.writeInt(0);
				d.writeInt(1);
				d.write(atom("jpeg", j -> {
					j.write(new byte[6]);
					j.writeShort(1);
					j.writeInt(0);
					j.writeBytes("akw ");
					j.writeInt(0);
					j.writeInt(0x300);
					j.writeShort(width);
					j.writeShort(height);
					j.writeInt(72 << 16);
					j.writeInt(72 << 16);
					j.writeInt(0);
					j.writeShort(1);
					byte[] name = "Photo - JPEG".getBytes(StandardCharsets.US_ASCII);
					j.writeByte(name.length);
					j.write(name);
					j.write(new byte[31 - name.length]);
					j.writeShort(24);
					j.writeShort(-1);
				}));
			}));
			stbl.write(atom("stts", d -> {
				d.writeInt(0);
				d.writeInt(1);
				d.writeInt(n);
				d.writeInt(1);
			}));
			stbl.write(atom("stsc", d -> {
				d.writeInt(0);
				d.writeInt(1);
				d.writeInt(1);
				d.writeInt(1);
				d.writeInt(1);
			}));
			stbl.write(atom("stsz", d -> {
				d.writeInt(0);
				d.writeInt(0);
				d.writeInt(n);
				for (int size : sizes) {
					d.writeInt(size);
				}
			}));
			stbl.write(atom("co64", d -> {
				d.writeInt(0);
				d.writeInt(n);
				long offset = mdatStart + 16;
				for (int size : sizes) {
					d.writeLong(offset);
					offset += size;
				}
			}));
		});
	}
}
