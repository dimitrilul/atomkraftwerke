package dev.dcgn.atomkraftwerke.demo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Nebengebäude beider Kraftwerksblöcke: Schaltanlage mit Freileitung, Notstromdiesel und Zwischenlager. */
final class PowerBuildings extends BuildArea {
	private PowerBuildings(ServerLevel level, BlockPos origin) {
		super(level, origin, 0);
	}

	static void build(ServerLevel level, BlockPos origin) {
		PowerBuildings b = new PowerBuildings(level, origin);
		b.switchyard();
		b.dieselBuilding();
		b.caskStorage();
	}

	/** Umspannung und Freileitung zwischen den Maschinenhäusern. */
	private void switchyard() {
	}

	/** Notstromdiesel: versorgen die Kühlpumpen, wenn das Netz ausfällt. */
	private void dieselBuilding() {
	}

	/** Zwischenlager für abgebrannte Brennelemente in Behältern. */
	private void caskStorage() {
	}
}
