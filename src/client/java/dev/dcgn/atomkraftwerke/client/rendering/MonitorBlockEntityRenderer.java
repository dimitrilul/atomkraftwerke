package dev.dcgn.atomkraftwerke.client.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.dcgn.atomkraftwerke.alarms.AlarmSeverity;
import dev.dcgn.atomkraftwerke.alarms.AlarmState;
import dev.dcgn.atomkraftwerke.blockentity.MonitorBlockEntity;
import dev.dcgn.atomkraftwerke.blocks.MonitorBlock;
import dev.dcgn.atomkraftwerke.client.ClientClock;
import dev.dcgn.atomkraftwerke.client.ClientPlantCache;
import dev.dcgn.atomkraftwerke.client.screens.DesignTokens;
import dev.dcgn.atomkraftwerke.client.screens.LessonLayouts;
import dev.dcgn.atomkraftwerke.client.screens.ScreenCanvas;
import dev.dcgn.atomkraftwerke.client.screens.ScreenFrame;
import dev.dcgn.atomkraftwerke.client.screens.ScreenLayouts;
import dev.dcgn.atomkraftwerke.monitors.MonitorWall;
import dev.dcgn.atomkraftwerke.monitors.ScreenType;
import dev.dcgn.atomkraftwerke.simulation.PlantSnapshot;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Zeichnet den Bildschirminhalt direkt auf die Vorderseite der Monitorwand (Technik A aus
 * docs/project.md, Abschnitt 7.4). Der Inhalt wird nur bei neuen Daten neu aufgebaut.
 */
public class MonitorBlockEntityRenderer implements BlockEntityRenderer<MonitorBlockEntity, MonitorRenderState> {
	/** Virtuelle Pixel pro Block (Entscheidung E8). */
	public static final int PIXELS_PER_BLOCK = 64;
	/** Ab dieser Entfernung werden nur Hintergrund und Statusfarbe gezeichnet (Detailstufe). */
	private static final double DETAIL_DISTANCE = 48;

	private final Font font;

	public MonitorBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
		this.font = context.font();
	}

	@Override
	public MonitorRenderState createRenderState() {
		return new MonitorRenderState();
	}

	@Override
	public void extractRenderState(MonitorBlockEntity be, MonitorRenderState state, float partialTicks, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, camera, breakProgress);
		Level level = be.getLevel();
		state.facing = be.getBlockState().getValue(MonitorBlock.FACING);
		state.frame = null;
		if (level == null) {
			state.master = false;
			return;
		}
		MonitorWall wall = MonitorWall.compute(level, be.getBlockPos(), state.facing, be.screenType(), be.plantId());
		state.master = wall.master();
		state.wallWidth = wall.width();
		state.wallHeight = wall.height();
		if (!wall.master()) {
			return;
		}
		state.simplified = Vec3.atCenterOf(be.getBlockPos()).distanceTo(camera) > DETAIL_DISTANCE;
		state.frame = frameFor(be, wall);
	}

	private ScreenFrame frameFor(MonitorBlockEntity be, MonitorWall wall) {
		PlantSnapshot s = ClientPlantCache.current(be.plantId());
		ScreenType type = be.screenType();
		boolean blink = s != null && hasUnacknowledgedCritical(s) && (ClientClock.millis() / 500) % 2 == 0;
		// Erklärtafeln sind animiert und werden bis zu 30-mal pro Sekunde neu aufgebaut.
		long version = type.isLesson() ? ClientClock.lessonMillis() / 33 : s == null ? -1 : ClientPlantCache.version(be.plantId());
		if (be.clientRenderCache instanceof ScreenFrame cached
				&& cached.matches(version, wall.width(), wall.height(), type.ordinal(), blink)) {
			return cached;
		}
		int pxW = wall.width() * PIXELS_PER_BLOCK;
		int pxH = wall.height() * PIXELS_PER_BLOCK;
		boolean compact = wall.width() < 2 && !type.isLesson();
		int canvasW = compact ? 96 : 192;
		int canvasH = Math.round(Math.max(canvasW * 0.5f, Math.min(canvasW, canvasW * wall.height() / (float) wall.width())));
		float scale = Math.min(pxW / (float) canvasW, pxH / (float) canvasH);
		float offX = (pxW - canvasW * scale) / 2f;
		float offY = (pxH - canvasH * scale) / 2f;
		ScreenCanvas canvas = new ScreenCanvas(font, canvasW, canvasH);
		if (type.isLesson()) {
			LessonLayouts.draw(canvas, type, ClientClock.lessonMillis());
		} else if (s == null) {
			ScreenLayouts.noData(canvas);
		} else {
			ScreenLayouts.draw(canvas, type, s, blink, compact);
		}
		ScreenFrame frame = canvas.build(offX, offY, scale, version, wall.width(), wall.height(), type.ordinal(), blink);
		be.clientRenderCache = frame;
		return frame;
	}

	private static boolean hasUnacknowledgedCritical(PlantSnapshot s) {
		for (PlantSnapshot.AlarmEntry a : s.alarms()) {
			if (a.state() == AlarmState.ACTIVE_UNACKNOWLEDGED && a.id().severity().ordinal() >= AlarmSeverity.CRITICAL.ordinal()) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void submit(MonitorRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		ScreenFrame frame = state.frame;
		if (!state.master || frame == null) {
			return;
		}
		float pxW = state.wallWidth * PIXELS_PER_BLOCK;
		float pxH = state.wallHeight * PIXELS_PER_BLOCK;
		poseStack.pushPose();
		// Lokales System: Vorderseite bei z = 1, x nach rechts, y nach oben (wie ein nach Süden schauender Monitor)
		poseStack.translate(0.5f, 0.5f, 0.5f);
		poseStack.mulPose(Axis.YP.rotationDegrees(-state.facing.toYRot()));
		poseStack.translate(-0.5f, -0.5f, -0.5f);
		// Ursprung oben links auf der Wandfläche, leicht vor der Fläche gegen Z-Fighting
		poseStack.translate(0f, state.wallHeight, 1.0f + 0.003f);
		poseStack.scale(1f / PIXELS_PER_BLOCK, -1f / PIXELS_PER_BLOCK, 1f / PIXELS_PER_BLOCK);

		// Rand der Wand (außerhalb der Zeichenfläche) in Hintergrundfarbe; 1 px Abstand zum Gehäuse
		FramePainter.background(poseStack, collector, 1, 1, pxW - 2, pxH - 2, DesignTokens.BACKGROUND);
		FramePainter.paint(poseStack, collector, frame, state.simplified);
		poseStack.popPose();
	}

	@Override
	public boolean shouldRenderOffScreen() {
		// Monitorwände sind größer als der Master-Block; ohne dies verschwände die Wand, sobald der Master aus dem Bild ist.
		return true;
	}

	@Override
	public int getViewDistance() {
		return 96;
	}
}
