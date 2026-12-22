package dev.dcgn.atomkraftwerke.client.mixin;

import dev.dcgn.atomkraftwerke.client.video.VideoRecorder;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Koppelt Spielschleife und Spieluhr während einer Videoaufnahme an die Videozeit. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Inject(method = "runTick", at = @At("HEAD"))
	private void akw$beforeFrame(boolean advanceGameTime, CallbackInfo ci) {
		VideoRecorder.beforeFrame();
	}

	@ModifyArg(method = "runTick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/DeltaTracker$Timer;advanceGameTime(J)I"))
	private long akw$gameTime(long millis) {
		return VideoRecorder.clockMillis(millis);
	}

	@ModifyArg(method = "renderFrame", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/DeltaTracker$Timer;advanceRealTime(J)V"))
	private long akw$realTime(long millis) {
		return VideoRecorder.clockMillis(millis);
	}

	@Inject(method = "renderFrame", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/client/renderer/GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V"))
	private void akw$afterRender(boolean advanceGameTime, CallbackInfo ci) {
		VideoRecorder.afterRender();
	}
}
