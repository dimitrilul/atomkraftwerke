package dev.dcgn.atomkraftwerke.client.screens;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.util.Arrays;

/** Zeichenfläche zum Aufbau eines {@link ScreenFrame} mit einfachen Grundformen und Text. */
public final class ScreenCanvas {
	public static final int LAYER_BACKGROUND = 0;
	public static final int LAYER_PANEL = 1;
	public static final int LAYER_CONTENT = 2;
	public static final int LAYER_OVERLAY = 3;

	private final Font font;
	public final int width;
	public final int height;
	private float[] rects = new float[5 * 128];
	private int[] rectColors = new int[128];
	private int rectCount;
	private float[] textPos = new float[3 * 64];
	private int[] textColors = new int[64];
	private FormattedCharSequence[] texts = new FormattedCharSequence[64];
	private int textCount;

	public ScreenCanvas(Font font, int width, int height) {
		this.font = font;
		this.width = width;
		this.height = height;
	}

	public void rect(float x, float y, float w, float h, int color, float layer) {
		if (w <= 0 || h <= 0) {
			return;
		}
		if (rectCount == rectColors.length) {
			rects = Arrays.copyOf(rects, rects.length * 2);
			rectColors = Arrays.copyOf(rectColors, rectColors.length * 2);
		}
		int i = rectCount * 5;
		rects[i] = x;
		rects[i + 1] = y;
		rects[i + 2] = w;
		rects[i + 3] = h;
		rects[i + 4] = layer;
		rectColors[rectCount++] = color;
	}

	public void rect(float x, float y, float w, float h, int color) {
		rect(x, y, w, h, color, LAYER_CONTENT);
	}

	public void border(float x, float y, float w, float h, float t, int color, int layer) {
		rect(x, y, w, t, color, layer);
		rect(x, y + h - t, w, t, color, layer);
		rect(x, y + t, t, h - 2 * t, color, layer);
		rect(x + w - t, y + t, t, h - 2 * t, color, layer);
	}

	/** Linie zwischen zwei Punkten, achsenparallel oder diagonal aus kleinen Quadraten angenähert. */
	public void line(float x1, float y1, float x2, float y2, float t, int color) {
		if (x1 == x2 || y1 == y2) {
			rect(Math.min(x1, x2) - t / 2, Math.min(y1, y2) - t / 2, Math.abs(x2 - x1) + t, Math.abs(y2 - y1) + t, color);
			return;
		}
		int steps = (int) Math.ceil(Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)) / Math.max(0.5f, t * 0.75f));
		for (int i = 0; i <= steps; i++) {
			float f = i / (float) steps;
			rect(x1 + (x2 - x1) * f - t / 2, y1 + (y2 - y1) * f - t / 2, t, t, color);
		}
	}

	public float textWidth(String s, float scale) {
		return font.width(s) * scale;
	}

	public void text(float x, float y, String s, int color, float scale) {
		if (s.isEmpty()) {
			return;
		}
		if (textCount == textColors.length) {
			textPos = Arrays.copyOf(textPos, textPos.length * 2);
			textColors = Arrays.copyOf(textColors, textColors.length * 2);
			texts = Arrays.copyOf(texts, texts.length * 2);
		}
		int i = textCount * 3;
		textPos[i] = x;
		textPos[i + 1] = y;
		textPos[i + 2] = scale;
		textColors[textCount] = color;
		texts[textCount++] = FormattedCharSequence.forward(s, Style.EMPTY);
	}

	public void textRight(float right, float y, String s, int color, float scale) {
		text(right - textWidth(s, scale), y, s, color, scale);
	}

	public void textCenter(float center, float y, String s, int color, float scale) {
		text(center - textWidth(s, scale) / 2, y, s, color, scale);
	}

	/** Größte Skalierung zwischen {@code min} und {@code preferred}, bei der der Text in die Breite passt. */
	public float fitScale(String s, float maxWidth, float preferred, float min) {
		float w = textWidth(s, 1f);
		if (w <= 0) {
			return preferred;
		}
		// Kleiner Sicherheitsabstand, weil die Schriftbreite in ganzen Pixeln gemessen wird.
		return Math.max(min, Math.min(preferred, maxWidth / w * 0.97f));
	}

	/** Text, der bei Bedarf verkleinert und erst unterhalb der Mindestgröße gekürzt wird. */
	public float textFit(float x, float y, String s, int color, float preferred, float min, float maxWidth) {
		float scale = fitScale(s, maxWidth, preferred, min);
		text(x, y, fit(s, maxWidth, scale), color, scale);
		return scale;
	}

	/** Kürzt einen Text mit Auslassungszeichen auf die verfügbare Breite. */
	public String fit(String s, float maxWidth, float scale) {
		if (textWidth(s, scale) <= maxWidth) {
			return s;
		}
		String e = "…";
		int end = s.length();
		while (end > 0 && textWidth(s.substring(0, end) + e, scale) > maxWidth) {
			end--;
		}
		return s.substring(0, end) + e;
	}

	public ScreenFrame build(float offsetX, float offsetY, float scale, long dataVersion, int wallW, int wallH, int screenType,
			boolean blink) {
		return new ScreenFrame(rects, rectColors, rectCount, textPos, textColors, texts, textCount, offsetX, offsetY, scale,
				dataVersion, wallW, wallH, screenType, blink);
	}
}
