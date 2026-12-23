// Schnittplan: legt fest, welcher Übergang wo steht, und berechnet daraus alle Zeiten.
// Wird von Remotion und von scripts/rendern.mjs (Untertitel) benutzt.

export const FPS = 30;
export const INTRO = 105;
/** Quellenblatt am Ende: Beginn ab Schlusskarte und Länge. Acht Quellen brauchen Zeit zum Lesen. */
export const QUELLENBLATT = {ab: 140, dauer: 480};
/** Kapitelkarte: Das Blatt deckt die Aufnahme vor dem Szenenwechsel zu und wird danach weggezogen. */
export const KARTE_VOR = 48;
export const KARTE_NACH = 30;
/** Bilder nach der letzten Szene; die Schlusskarte beginnt schon KARTE_VOR Bilder früher. */
export const OUTRO = QUELLENBLATT.ab + QUELLENBLATT.dauer - KARTE_VOR;

export type Cue = {lines: string[]; at: number};
export type Beat = {text: string; start: number; voice: string; voiceDuration: number; cues: Cue[]};
export type Scene = {number: number; title: string; file: string; duration: number; beats: Beat[]};
export type Daten = {voice: string; model: string; scenes: Scene[]};

export type Uebergang =
	| {art: 'weiter'} // gleiche Kamerafahrt läuft weiter
	| {art: 'blende'; dauer: number}
	| {art: 'schwenk'; richtung: 'from-left' | 'from-right' | 'from-top' | 'from-bottom'; dauer: number};

const weiter: Uebergang = {art: 'weiter'};
const blende = (dauer = 12): Uebergang => ({art: 'blende', dauer});
const schwenk = (richtung: 'left' | 'right' | 'top' | 'bottom', dauer = 14): Uebergang => ({
	art: 'schwenk',
	richtung: `from-${richtung}`,
	dauer,
});

/**
 * Übergang vor Abschnitt 2, 3, … jeder Szene. In der Leitwarte folgt die Schwenkrichtung der echten Lage:
 * Kern und Primärkreislauf hängen links, Alarme und Stromerzeugung rechts, die Pulte stehen darunter.
 */
export const UEBERGAENGE: Record<number, Uebergang[]> = {
	1: [blende(), blende(), blende()],
	2: [weiter, schwenk('right'), blende(8), blende(), blende(8)],
	3: [weiter, blende(), blende(), blende(), blende()],
	4: [blende(), schwenk('right'), schwenk('left')],
	5: [schwenk('bottom'), schwenk('top'), blende(20)],
	6: [blende(), schwenk('right'), schwenk('left')],
	7: [schwenk('top', 8), schwenk('right'), blende()],
	8: [weiter, schwenk('left'), blende(16)],
	9: [schwenk('top'), schwenk('bottom'), schwenk('top')],
	10: [blende(), blende()],
};

export type Einstellung = {
	beat: Beat;
	uebergang: Uebergang | null;
	quelle: number;
	rate: number;
	/** Bild im fertigen Video */
	von: number;
	dauer: number;
	stimmeAb: number;
};
export type SzenenPlan = {scene: Scene; von: number; dauer: number; einstellungen: Einstellung[]};

const dauerVon = (u: Uebergang | null | undefined) => (u && u.art !== 'weiter' ? u.dauer : 0);

export function plane(daten: Daten): {szenen: SzenenPlan[]; dauer: number} {
	let t = INTRO;
	const szenen = daten.scenes.map((scene): SzenenPlan => {
		const uebergaenge = UEBERGAENGE[scene.number] ?? scene.beats.slice(1).map(() => blende());
		// Erstes Bild nach dem Schnitt der Aufnahme
		const anfang = scene.beats.map((b, i) => (i === 0 ? 0 : Math.ceil(b.start * FPS - 0.05)));
		anfang.push(Math.floor(scene.duration * FPS + 0.01));
		const von = t;
		const einstellungen = scene.beats.map((beat, i): Einstellung => {
			const uebergang = i === 0 ? null : uebergaenge[i - 1];
			const rein = dauerVon(uebergang);
			const raus = dauerVon(uebergaenge[i]);
			const letzte = i === scene.beats.length - 1;
			const vorlauf = i === 0 ? Math.round(beat.start * FPS) : Math.ceil(rein * 0.7);
			const nachlauf = letzte ? KARTE_VOR + 6 : Math.max(raus, 8) + 4;
			const quelle = anfang[i + 1] - anfang[i];
			// Aufnahme in Originaltempo; nur wenn die Stimme länger braucht, läuft sie etwas langsamer
			const dauer = Math.max(quelle, vorlauf + Math.ceil(beat.voiceDuration * FPS) + nachlauf);
			t -= rein;
			const e = {beat, uebergang, quelle: anfang[i], rate: quelle / dauer, von: t, dauer, stimmeAb: t + vorlauf};
			t += dauer;
			return e;
		});
		return {scene, von, dauer: t - von, einstellungen};
	});
	return {szenen, dauer: t + OUTRO};
}

export function untertitel(daten: Daten): string {
	const zeit = (bild: number) => {
		const ms = Math.round((bild / FPS) * 1000);
		const teil = (wert: number, stellen = 2) => String(Math.floor(wert)).padStart(stellen, '0');
		return `${teil(ms / 3_600_000)}:${teil((ms / 60_000) % 60)}:${teil((ms / 1000) % 60)},${teil(ms % 1000, 3)}`;
	};
	const einstellungen = plane(daten).szenen.flatMap((s) => s.einstellungen);
	return einstellungen
		.flatMap(({beat, stimmeAb}) =>
			beat.cues.map((cue, i) => {
				const ende = beat.cues[i + 1]?.at ?? beat.voiceDuration + 0.2;
				return `${zeit(stimmeAb + cue.at * FPS)} --> ${zeit(stimmeAb + ende * FPS)}\n${cue.lines.join('\n')}`;
			}),
		)
		.map((block, i) => `${i + 1}\n${block}\n`)
		.join('\n');
}
