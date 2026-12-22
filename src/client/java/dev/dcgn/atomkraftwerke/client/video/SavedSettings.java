package dev.dcgn.atomkraftwerke.client.video;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.server.level.ParticleStatus;

import java.util.ArrayList;
import java.util.List;

/** Stellt die Spieleinstellungen für die Aufnahme ein und danach wieder zurück. */
final class SavedSettings {
	private final Minecraft mc;
	private final List<Runnable> restore = new ArrayList<>();
	private final boolean hideGui;
	private final boolean pauseOnLostFocus;
	private final int width;
	private final int height;

	SavedSettings(Minecraft mc) {
		this.mc = mc;
		this.hideGui = mc.options.hideGui;
		this.pauseOnLostFocus = mc.options.pauseOnLostFocus;
		this.width = mc.getWindow().getWidth();
		this.height = mc.getWindow().getHeight();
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
		Window window = mc.getWindow();
		if (window.getWidth() != w || window.getHeight() != h || mc.getMainRenderTarget().width != w
				|| mc.getMainRenderTarget().height != h) {
			resize(w, h);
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
		resize(width, height);
		mc.updateTitle();
	}
}
