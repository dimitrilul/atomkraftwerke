package dev.dcgn.atomkraftwerke.monitors;

import dev.dcgn.atomkraftwerke.alarms.PlantSystem;

import java.util.EnumSet;
import java.util.Set;

/** Bildschirmtypen (siehe docs/project.md, Abschnitt 7.6) mit den abonnierten Anlagensystemen. */
public enum ScreenType {
	REACTOR_OVERVIEW("Reaktorübersicht", EnumSet.allOf(PlantSystem.class)),
	REACTOR_CORE("Reaktorkern", EnumSet.of(PlantSystem.REACTOR, PlantSystem.SAFETY)),
	PRIMARY_LOOP("Primärkreislauf", EnumSet.of(PlantSystem.PRIMARY_LOOP, PlantSystem.REACTOR)),
	SECONDARY_LOOP("Sekundärkreislauf", EnumSet.of(PlantSystem.SECONDARY_LOOP, PlantSystem.COOLING)),
	TURBINE_GENERATOR("Turbine und Generator", EnumSet.of(PlantSystem.TURBINE_GENERATOR)),
	ALARMS("Alarme und Warnungen", EnumSet.allOf(PlantSystem.class)),
	POWER_GENERATION("Stromerzeugung", EnumSet.of(PlantSystem.TURBINE_GENERATOR, PlantSystem.REACTOR)),
	/** Animierte Erklärtafeln für Unterricht und Video (unabhängig von den Anlagendaten). */
	LESSON_CHEMISTRY("Verbrennung"),
	LESSON_FISSION("Kernspaltung"),
	LESSON_CHAIN("Kettenreaktion"),
	LESSON_ENERGY("Energieumwandlung");

	private final String germanName;
	private final Set<PlantSystem> systems;

	ScreenType(String germanName) {
		this(germanName, EnumSet.noneOf(PlantSystem.class));
	}

	ScreenType(String germanName, Set<PlantSystem> systems) {
		this.germanName = germanName;
		this.systems = systems;
	}

	public String germanName() {
		return germanName;
	}

	/** Erklärtafel mit Animation statt Messwerten. */
	public boolean isLesson() {
		return ordinal() >= LESSON_CHEMISTRY.ordinal();
	}

	public Set<PlantSystem> systems() {
		return systems;
	}

	public ScreenType next() {
		ScreenType[] all = values();
		return all[(ordinal() + 1) % all.length];
	}

	public static ScreenType byOrdinal(int ordinal) {
		ScreenType[] all = values();
		return ordinal >= 0 && ordinal < all.length ? all[ordinal] : REACTOR_OVERVIEW;
	}
}
