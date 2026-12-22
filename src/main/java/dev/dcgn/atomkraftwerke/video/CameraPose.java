package dev.dcgn.atomkraftwerke.video;

/** Kameraposition (Augenhöhe) und Blickziel in Blöcken relativ zum Ursprung der Demonstrationsanlage. */
public record CameraPose(double x, double y, double z, double targetX, double targetY, double targetZ) {
	public CameraPose lerp(CameraPose to, double f) {
		return new CameraPose(mix(x, to.x, f), mix(y, to.y, f), mix(z, to.z, f),
				mix(targetX, to.targetX, f), mix(targetY, to.targetY, f), mix(targetZ, to.targetZ, f));
	}

	private static double mix(double a, double b, double f) {
		return a + (b - a) * f;
	}

	public float yaw() {
		return (float) Math.toDegrees(Math.atan2(-(targetX - x), targetZ - z));
	}

	public float pitch() {
		return (float) -Math.toDegrees(Math.atan2(targetY - y, Math.hypot(targetX - x, targetZ - z)));
	}
}
