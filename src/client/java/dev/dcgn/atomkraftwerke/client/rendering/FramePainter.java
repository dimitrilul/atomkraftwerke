package dev.dcgn.atomkraftwerke.client.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dcgn.atomkraftwerke.client.screens.ScreenFrame;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Zeichnet einen {@link ScreenFrame} in die aktuelle Ebene (x nach rechts, y nach unten, z zum Betrachter). */
final class FramePainter {
	private static final int FULL_BRIGHT = 0xF000F0;
	private static final float LAYER_DEPTH = 0.15f;

	private FramePainter() {
	}

	/** Einfarbige Grundfläche. */
	static void background(PoseStack poseStack, SubmitNodeCollector collector, float x, float y, float w, float h, int color) {
		collector.submitCustomGeometry(poseStack, RenderTypes.textBackground(),
				(pose, buffer) -> quad(pose, buffer, x, y, w, h, 0, color));
	}

	/** @param simplified nur die ersten Flächen und kein Text (Detailstufe für große Entfernung) */
	static void paint(PoseStack poseStack, SubmitNodeCollector collector, ScreenFrame frame, boolean simplified) {
		poseStack.pushPose();
		poseStack.translate(frame.offsetX, frame.offsetY, 0);
		poseStack.scale(frame.scale, frame.scale, 1f);
		collector.submitCustomGeometry(poseStack, RenderTypes.textBackground(), (pose, buffer) -> {
			float[] r = frame.rects;
			int count = simplified ? Math.min(frame.rectCount, 8) : frame.rectCount;
			for (int i = 0; i < count; i++) {
				int o = i * 5;
				quad(pose, buffer, r[o], r[o + 1], r[o + 2], r[o + 3], LAYER_DEPTH * (1 + r[o + 4]), frame.rectColors[i]);
			}
		});
		if (!simplified) {
			float textZ = LAYER_DEPTH * 6;
			for (int i = 0; i < frame.textCount; i++) {
				int o = i * 3;
				float s = frame.textPos[o + 2];
				poseStack.pushPose();
				poseStack.translate(frame.textPos[o], frame.textPos[o + 1], textZ);
				poseStack.scale(s, s, 1f);
				collector.submitText(poseStack, 0, 0, frame.texts[i], false, Font.DisplayMode.POLYGON_OFFSET, FULL_BRIGHT,
						frame.textColors[i], 0, 0);
				poseStack.popPose();
			}
		}
		poseStack.popPose();
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float w, float h, float z, int color) {
		buffer.addVertex(pose, x, y, z).setColor(color).setLight(FULL_BRIGHT);
		buffer.addVertex(pose, x, y + h, z).setColor(color).setLight(FULL_BRIGHT);
		buffer.addVertex(pose, x + w, y + h, z).setColor(color).setLight(FULL_BRIGHT);
		buffer.addVertex(pose, x + w, y, z).setColor(color).setLight(FULL_BRIGHT);
	}
}
