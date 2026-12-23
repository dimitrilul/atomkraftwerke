package dev.dcgn.atomkraftwerke.client.video;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.server.level.ParticleStatus;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Stellt die Spieleinstellungen für die Aufnahme ein und danach wieder zurück. */
final class SavedSettings {
	private final Minecraft mc;
	private final List<Runnable> restore = new ArrayList<>();
	private final boolean hideGui;
	private final boolean pauseOnLostFocus;
	/** Zuletzt gesehene echte Fenstergröße in Bildpunkten und in Bildschirmkoordinaten. */
	private int width;
	private int height;
	private int screenWidth;
	private int screenHeight;

	SavedSettings(Minecraft mc) {
		this.mc = mc;
		this.hideGui = mc.options.hideGui;
		this.pauseOnLostFocus = mc.options.pauseOnLostFocus;
		rememberWindowSize();
		mc.options.hideGui = true;
		mc.options.pauseOnLostFocus = false;
		set(mc.options.fov(), 70);
		set(mc.options.fovEffectScale(), 0.0);
		set(mc.options.gamma(), 1.0);
		set(mc.options.particles(), ParticleStatus.ALL);
		set(mc.options.bobView(), false);
		set(mc.options.enableVsync(), false);
		set(mc.options.framerateLimit(), 260);
		set(mc.options.inactivityFpsLimit(), InactivityFpsLimit.MINIMIZED);
		if (mc.options.renderDistance().get() < 10) {
			set(mc.options.renderDistance(), 10);
		}
	}

	private <T> void set(OptionInstance<T> option, T value) {
		T old = option.get();
		option.set(value);
		restore.add(() -> option.set(old));
	}

	/** Zeichnet unabhängig von der Fenstergröße in fester Auflösung. */
	void applyResolution(int w, int h) {
		if (!hasResolution(w, h)) {
			Window window = mc.getWindow();
			if (window.getWidth() != w || window.getHeight() != h) {
				// Das Fenster wurde seit dem letzten Bild verändert; diese Größe gilt nach der Aufnahme.
				rememberWindowSize();
			}
			resize(w, h);
		}
	}

	/** Ob gerade in dieser Auflösung gezeichnet wird; ein Fensterwechsel kann sie mitten im Bild ändern. */
	boolean hasResolution(int w, int h) {
		Window window = mc.getWindow();
		return window.getWidth() == w && window.getHeight() == h && mc.getMainRenderTarget().width == w
				&& mc.getMainRenderTarget().height == h;
	}

	private void rememberWindowSize() {
		Window window = mc.getWindow();
		width = window.getWidth();
		height = window.getHeight();
		screenWidth = window.getScreenWidth();
		screenHeight = window.getScreenHeight();
	}

	/** Minecraft meldet keine Änderung, wenn das Fenster zufällig genau die Videogröße bekommt. */
	private void refreshWindowSize() {
		Window window = mc.getWindow();
		if (window.getScreenWidth() == screenWidth && window.getScreenHeight() == screenHeight) {
			return;
		}
		int[] w = new int[1];
		int[] h = new int[1];
		GLFW.glfwGetFramebufferSize(window.handle(), w, h);
		if (w[0] > 0 && h[0] > 0) {
			width = w[0];
			height = h[0];
		}
	}

	private void resize(int w, int h) {
		mc.getWindow().setWidth(w);
		mc.getWindow().setHeight(h);
		mc.gameRenderer.resize(w, h);
		mc.resizeGui();
	}

	void restore() {
		mc.options.hideGui = hideGui;
		mc.options.pauseOnLostFocus = pauseOnLostFocus;
		restore.forEach(Runnable::run);
		refreshWindowSize();
		resize(width, height);
		mc.updateTitle();
	}
}
