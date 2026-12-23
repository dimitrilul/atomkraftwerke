import {AbsoluteFill, Easing, interpolate, useCurrentFrame} from 'remotion';
import {Bloecke} from './Bloecke.tsx';
import {FARBE, KAPITELFARBE, SCHRIFT} from './gestaltung.ts';
import type {Scene} from './schnitt.ts';

const basis = {fontFamily: SCHRIFT, color: FARBE.text, justifyContent: 'center', padding: '0 200px'} as const;

const Linie = () => {
	const breite = interpolate(useCurrentFrame(), [10, 45], [0, 240], {
		extrapolateLeft: 'clamp',
		extrapolateRight: 'clamp',
		easing: Easing.inOut(Easing.cubic),
	});
	return <div style={{width: breite, height: 8, background: FARBE.blau, margin: '44px 0 36px'}} />;
};

export const Titelkarte = () => (
	<Bloecke akzent={FARBE.blau} schliessen={false}>
		<AbsoluteFill style={basis}>
			<div style={{fontSize: 168, fontWeight: 700, lineHeight: 1}}>
				So funktioniert
				<br />
				ein Atomkraftwerk
			</div>
			<Linie />
			<div style={{fontSize: 52, fontWeight: 500, color: FARBE.textSekundaer}}>Nachgebaut in Minecraft</div>
		</AbsoluteFill>
	</Bloecke>
);

export const Kapitelkarte = ({scene}: {scene: Scene}) => {
	const akzent = KAPITELFARBE[scene.number] ?? FARBE.blau;
	return (
		<Bloecke akzent={akzent}>
			<AbsoluteFill style={{...basis, flexDirection: 'row', justifyContent: 'flex-start', alignItems: 'center', gap: 56}}>
				<div style={{fontSize: 260, fontWeight: 700, lineHeight: 1, color: akzent, fontVariantNumeric: 'tabular-nums'}}>
					{scene.number}
				</div>
				<div style={{width: 8, height: 200, background: akzent}} />
				<div style={{fontSize: 120, fontWeight: 600, lineHeight: 1.05}}>{scene.title}</div>
			</AbsoluteFill>
		</Bloecke>
	);
};

export const Schlusskarte = () => (
	<Bloecke akzent={FARBE.blau} oeffnen={false}>
		<AbsoluteFill style={basis}>
			<div style={{fontSize: 120, fontWeight: 700, lineHeight: 1.05}}>Danke fürs Zuschauen!</div>
			<Linie />
			<div style={{fontSize: 44, fontWeight: 500, lineHeight: 1.45, color: FARBE.textSekundaer}}>
				Chemie-Schulprojekt, 9. Klasse. Das Modell und seine Zahlen sind vereinfacht.
				<br />
				Die Sprecherstimme ist mit KI erzeugt (ElevenLabs).
				<br />
				Kein offizielles Minecraft-Produkt.
			</div>
		</AbsoluteFill>
	</Bloecke>
);
