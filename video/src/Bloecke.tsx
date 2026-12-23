import type {ReactNode} from 'react';
import {AbsoluteFill, Easing, interpolate, random, useCurrentFrame, useVideoConfig} from 'remotion';
import {FARBE} from './gestaltung.ts';

const KANTE = 120;
const SPALTEN = 16;
const ZEILEN = 9;
const LAUF = 20;
const TOENE = ['#1B1F23', '#1E2327', '#21262B', '#1D2125'];

type Props = {
	akzent: string;
	/** false: Bild ist von Anfang an bzw. bis zum Ende verdeckt */
	schliessen?: boolean;
	oeffnen?: boolean;
	children: ReactNode;
};

/** Wand aus Blöcken, die sich von links nach rechts aufbaut und wieder abbaut. */
export const Bloecke = ({akzent, schliessen = true, oeffnen = true, children}: Props) => {
	const frame = useCurrentFrame();
	const {durationInFrames} = useVideoConfig();
	const ab = durationInFrames - LAUF;
	const klemmen = {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'} as const;
	const text = interpolate(frame, schliessen ? [LAUF - 8, LAUF + 2] : [0, 1], [schliessen ? 0 : 1, 1], {
		...klemmen,
		easing: Easing.out(Easing.cubic),
	}) * (oeffnen ? interpolate(frame, [ab - 4, ab + 3], [1, 0], klemmen) : 1);

	return (
		<AbsoluteFill>
			{Array.from({length: SPALTEN * ZEILEN}, (_, i) => {
				const x = i % SPALTEN;
				const y = Math.floor(i / SPALTEN);
				const zufall = random(`block-${i}`);
				const start = (x / SPALTEN) * 9 + zufall * 5;
				const rein = schliessen ? interpolate(frame, [start, start + 5], [0, 1], klemmen) : 1;
				const raus = oeffnen ? interpolate(frame, [ab + start, ab + start + 5], [1, 0], klemmen) : 1;
				const groesse = Math.min(rein, raus);
				if (groesse === 0) return null;
				// Während der Bewegung leuchten einzelne Blöcke in der Kapitelfarbe, aber nicht hinter dem Text
				const hinterText = y >= 3 && y <= 5 && x >= 1 && x <= 13;
				const bewegt = (schliessen && frame < start + 10) || (oeffnen && frame > ab - 2);
				const farbig = zufall > 0.86 && !hinterText && bewegt;
				return (
					<div
						key={i}
						style={{
							position: 'absolute',
							left: x * KANTE,
							top: y * KANTE,
							width: KANTE + 1,
							height: KANTE + 1,
							background: farbig ? akzent : TOENE[Math.floor(random(`ton-${i}`) * TOENE.length)],
							boxShadow: `inset 0 0 0 1px ${FARBE.hintergrund}`,
							transform: `scale(${groesse})`,
						}}
					/>
				);
			})}
			<AbsoluteFill style={{opacity: text, transform: `translateY(${(1 - text) * 16}px)`}}>{children}</AbsoluteFill>
		</AbsoluteFill>
	);
};
