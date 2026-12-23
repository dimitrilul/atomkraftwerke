package dev.dcgn.atomkraftwerke.client.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.dcgn.atomkraftwerke.blockentity.ControlDeskBlockEntity;
import dev.dcgn.atomkraftwerke.blocks.ControlDeskBlock;
import dev.dcgn.atomkraftwerke.client.ClientClock;
import dev.dcgn.atomkraftwerke.client.ClientPlantCache;
import dev.dcgn.atomkraftwerke.client.screens.ConsoleLayouts;
import dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas;
import dev.dcgn.atomkraftwerke.client.screens.ScreenFrame;
import dev.dcgn.atomkraftwerke.controls.ConsoleType;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Zeichnet Anzeigen und Tasten auf die Oberseite eines Bedienpults. */
public class ControlDeskRenderer implements BlockEntityRenderer<ControlDeskBlockEntity, ControlDeskRenderer.State> {
	/** So lange leuchtet eine gedrückte Taste. */
	private static final long PRESS_MILLIS = 700;
	private static final double DETAIL_DISTANCE = 24;

	/** Render-Zustand eines Pults. */
	public static class State extends BlockEntityRenderState {
		Direction facing = Direction.NORTH;
		@Nullable ScreenFrame frame;
		boolean simplified;
	}

	/** Zwischengespeicherter Inhalt und Zeitpunkt des letzten Tastendrucks. */
	private static final class Cache {
		int pressCount;
		long pressedAt = Long.MIN_VALUE / 2;
		int key;
		int plantId;
		@Nullable ScreenFrame frame;
	}

	private final Font font;

	public ControlDeskRenderer(BlockEntityRendererProvider.Context context) {
		this.font = context.font();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(ControlDeskBlockEntity be, State state, float partialTicks, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, camera, breakProgress);
		state.facing = be.getBlockState().getValue(ControlDeskBlock.FACING);
		state.simplified = Vec3.atCenterOf(be.getBlockPos()).distanceTo(camera) > DETAIL_DISTANCE;
		state.frame = frameFor(be);
	}

	private ScreenFrame frameFor(ControlDeskBlockEntity be) {
		long now = ClientClock.millis();
		Cache cache;
		if (be.clientRenderCache instanceof Cache existing) {
			cache = existing;
		} else {
			cache = new Cache();
			cache.pressCount = be.pressCount();
			be.clientRenderCache = cache;
		}
		if (cache.pressCount != be.pressCount()) {
			cache.pressCount = be.pressCount();
			cache.pressedAt = now;
		}
		// Ein Zeitsprung rückwärts (Wechsel zwischen Video- und Systemzeit) löscht die Beleuchtung.
		boolean lit = now >= cache.pressedAt && now - cache.pressedAt < PRESS_MILLIS;
		int pressed = lit ? be.pressedButton() : -1;
		boolean blink = (now / 500) % 2 == 0;
		int key = ((be.consoleType().ordinal() * 32 + pressed + 1) * 2 + (be.coverOpen() ? 1 : 0)) * 2 + (blink ? 1 : 0);
		long version = ClientPlantCache.version(be.plantId());
		if (cache.frame == null || cache.key != key || cache.plantId != be.plantId()
				|| cache.frame.dataVersion != version) {
			ScreenCanvas canvas = new ScreenCanvas(font, ConsoleType.SURFACE, ConsoleType.SURFACE);
			ConsoleLayouts.draw(canvas, be.consoleType(), ClientPlantCache.current(be.plantId()), be.coverOpen(), pressed, blink);
			cache.frame = canvas.build(0, 0, 1, version, 1, 1, 0, false);
			cache.key = key;
			cache.plantId = be.plantId();
		}
		return cache.frame;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.frame == null) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(0.5f, 1.003f, 0.5f);
		poseStack.mulPose(Axis.YP.rotationDegrees(-state.facing.toYRot()));
		poseStack.translate(-0.5f, 0f, -0.5f);
		// Zeichenebene auf die Oberseite legen: x nach rechts, y zum Bediener, z nach oben
		poseStack.mulPose(Axis.XP.rotationDegrees(-90));
		float scale = 1f / ConsoleType.SURFACE;
		poseStack.scale(scale, -scale, scale);
		FramePainter.paint(poseStack, collector, state.frame, state.simplified);
		poseStack.popPose();
	}
}
