package dev.dcgn.atomkraftwerke.client.mixin;

import dev.dcgn.atomkraftwerke.client.video.VideoRecorder;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Führt die Kamera während einer Videoaufnahme nach dem Drehbuch statt nach dem Spieler. */
@Mixin(Camera.class)
abstract class CameraMixin {
	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	protected abstract void setPosition(double x, double y, double z);

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void akw$videoCamera(float partialTicks, CallbackInfo ci) {
		VideoRecorder.CameraView view = VideoRecorder.camera();
		if (view != null) {
			setRotation(view.yaw(), view.pitch());
			setPosition(view.x(), view.y(), view.z());
		}
	}
}
