import {AbsoluteFill, Easing, interpolate, useCurrentFrame, useVideoConfig} from 'remotion';
import {FARBE, SCHRIFT} from './gestaltung.ts';

type Angabe = {name: string; kreislauf: string; farbe: string};

const PRIMAER = {kreislauf: '1. Kreislauf: Reaktorwasser', farbe: FARBE.waerme};
const SEKUNDAER = {kreislauf: '2. Kreislauf: Dampf', farbe: FARBE.textSekundaer};
const KUEHLUNG = {kreislauf: '3. Kreislauf: Kühlwasser', farbe: FARBE.blau};

/** Beschriftung der Maschinen im Rundgang (Szene 3), je Abschnitt. */
export const BAUTEILE: Record<number, (Angabe | null)[]> = {
	3: [
		{name: 'Reaktordruckbehälter', ...PRIMAER},
		null, // läuft aus dem ersten Abschnitt weiter
		{name: 'Dampferzeuger', kreislauf: 'Wärme geht vom 1. in den 2. Kreislauf', farbe: FARBE.waerme},
		{name: 'Turbine und Generator', ...SEKUNDAER},
		{name: 'Kondensator', ...KUEHLUNG},
		{name: 'Kühlturm', ...KUEHLUNG},
	],
};

export const Bauteil = ({name, kreislauf, farbe}: Angabe) => {
	const frame = useCurrentFrame();
	const {durationInFrames} = useVideoConfig();
	const klemmen = {extrapolateLeft: 'clamp', extrapolateRight: 'clamp', easing: Easing.out(Easing.cubic)} as const;
	const da = Math.min(
		interpolate(frame, [0, 12], [0, 1], klemmen),
		interpolate(frame, [durationInFrames - 8, durationInFrames], [1, 0], klemmen),
	);
	return (
		<AbsoluteFill>
			<div
				style={{
					position: 'absolute',
					left: 80,
					bottom: 80,
					padding: '20px 36px 24px 32px',
					background: FARBE.hintergrund,
					borderLeft: `10px solid ${farbe}`,
					fontFamily: SCHRIFT,
					color: FARBE.text,
					opacity: da,
					transform: `translateX(${(da - 1) * 40}px)`,
				}}
			>
				<div style={{fontSize: 68, fontWeight: 700, lineHeight: 1.1}}>{name}</div>
				<div style={{fontSize: 38, fontWeight: 500, color: FARBE.textSekundaer}}>{kreislauf}</div>
			</div>
		</AbsoluteFill>
	);
};
