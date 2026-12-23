package dev.dcgn.atomkraftwerke.client.rendering;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.RandomSource;

/** Große, weiße Dampfschwade: steigt auf, treibt leicht nach Osten, wird größer und verblasst. */
public final class SteamParticle extends SingleQuadParticle {
	private static final int FULL_BRIGHT = 0xF000F0;
	private static final float MAX_ALPHA = 0.55f;
	private final float startSize;

	public SteamParticle(ClientLevel level, double x, double y, double z, double ySpeed, SpriteSet sprites, RandomSource random) {
		super(level, x, y, z, sprites.get(random));
		this.startSize = 1.3f + random.nextFloat() * 0.8f;
		this.quadSize = startSize;
		this.lifetime = 180 + random.nextInt(80);
		this.hasPhysics = false;
		this.xd = 0;
		this.yd = ySpeed;
		this.zd = 0;
		this.roll = random.nextFloat() * (float) (2 * Math.PI);
		this.oRoll = roll;
		setAlpha(0);
	}

	@Override
	public void tick() {
		xo = x;
		yo = y;
		zo = z;
		if (age++ >= lifetime) {
			remove();
			return;
		}
		float f = age / (float) lifetime;
		xd = 0.05 * f;
		x += xd;
		y += yd;
		z += zd;
		quadSize = startSize * (1 + 1.6f * f);
		setAlpha(MAX_ALPHA * Math.min(1, age / 15f) * (1 - f * f));
	}

	@Override
	protected int getLightCoords(float partialTicks) {
		return FULL_BRIGHT;
	}

	@Override
	protected Layer getLayer() {
		return Layer.TRANSLUCENT;
	}
}
