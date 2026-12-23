import {AbsoluteFill, Easing, interpolate, random, useCurrentFrame, useVideoConfig} from 'remotion';
import {FARBE, HANDSCHRIFT} from './gestaltung.ts';

type Angabe = {name: string; kreislauf: string; farbe: string};

const PRIMAER = {kreislauf: '1. Kreislauf: Reaktorwasser', farbe: FARBE.rot};
const SEKUNDAER = {kreislauf: '2. Kreislauf: Dampf', farbe: '#B96A0C'};
const KUEHLUNG = {kreislauf: '3. Kreislauf: Kühlwasser', farbe: FARBE.blau};

/** Beschriftung der Maschinen im Rundgang (Szene 3), je Abschnitt. */
export const BAUTEILE: Record<number, (Angabe | null)[]> = {
	3: [
		{name: 'Reaktordruckbehälter', ...PRIMAER},
		null, // läuft aus dem ersten Abschnitt weiter
		{name: 'Dampferzeuger', kreislauf: 'Wärme geht vom 1. in den 2. Kreislauf', farbe: FARBE.rot},
		{name: 'Turbine und Generator', ...SEKUNDAER},
		{name: 'Kondensator', ...KUEHLUNG},
		{name: 'Kühlturm', ...KUEHLUNG},
	],
};

/** Zettel mit Klebestreifen. */
export const Bauteil = ({name, kreislauf, farbe}: Angabe) => {
	const frame = useCurrentFrame();
	const {durationInFrames} = useVideoConfig();
	const klemmen = {extrapolateLeft: 'clamp', extrapolateRight: 'clamp', easing: Easing.out(Easing.cubic)} as const;
	const da = interpolate(frame, [0, 9], [0, 1], klemmen);
	const weg = interpolate(frame, [durationInFrames - 8, durationInFrames], [0, 1], klemmen);
	const schief = -1.2 - random(name) * 1.6;
	return (
		<AbsoluteFill>
			<div
				style={{
					position: 'absolute',
					left: 90,
					bottom: 90,
					padding: '26px 44px 22px 36px',
					background: FARBE.papier,
					boxShadow: '3px 8px 18px rgba(0, 0, 0, 0.4)',
					fontFamily: HANDSCHRIFT,
					color: FARBE.tinte,
					opacity: Math.min(da * 3, 1) * (1 - weg),
					transform: `rotate(${schief + (1 - da) * 5}deg) scale(${1 + (1 - da) * 0.12})`,
				}}
			>
				<div
					style={{
						position: 'absolute',
						left: '42%',
						top: -24,
						width: 130,
						height: 42,
						background: 'rgba(238, 222, 160, 0.82)',
						transform: 'rotate(2.5deg)',
					}}
				/>
				<div style={{fontSize: 78, lineHeight: 1.05}}>{name}</div>
				<div style={{fontSize: 46, lineHeight: 1.15, color: farbe}}>{kreislauf}</div>
			</div>
		</AbsoluteFill>
	);
};
