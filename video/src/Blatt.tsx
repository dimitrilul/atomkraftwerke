import type {ReactNode} from 'react';
import {AbsoluteFill, Easing, interpolate, random, useCurrentFrame, useVideoConfig} from 'remotion';
import {FARBE, HANDSCHRIFT} from './gestaltung.ts';

const LAUF = 15;
const KARO = 54;
const UEBERSTAND = 90;

type Props = {id: string; gerade?: boolean; rein?: boolean; raus?: boolean; children: ReactNode};

/** Kariertes Heftblatt, das von unten ins Bild geschoben und zur Seite weggezogen wird. */
export const Blatt = ({id, gerade = false, rein = true, raus = true, children}: Props) => {
	const frame = useCurrentFrame();
	const {durationInFrames} = useVideoConfig();
	const klemmen = {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'} as const;
	const da = rein ? interpolate(frame, [0, LAUF], [0, 1], {...klemmen, easing: Easing.out(Easing.cubic)}) : 1;
	const weg = raus
		? interpolate(frame, [durationInFrames - LAUF, durationInFrames], [0, 1], {...klemmen, easing: Easing.in(Easing.quad)})
		: 0;
	// Jedes Blatt liegt etwas anders
	const schief = gerade ? 0 : (random(`${id}-winkel`) - 0.5) * 2.4;
	const x = -weg * 2300;
	const y = (1 - da) * 1350 + weg * 120;
	return (
		<AbsoluteFill style={{overflow: 'hidden'}}>
			<div
				style={{
					position: 'absolute',
					inset: -UEBERSTAND,
					transform: `translate(${x}px, ${y}px) rotate(${schief + (1 - da) * 5 - weg * 7}deg)`,
					backgroundColor: FARBE.papier,
					backgroundImage: `linear-gradient(${FARBE.karo} 2px, transparent 2px), linear-gradient(90deg, ${FARBE.karo} 2px, transparent 2px)`,
					backgroundSize: `${KARO}px ${KARO}px`,
					backgroundPosition: `${random(`${id}-x`) * KARO}px ${random(`${id}-y`) * KARO}px`,
					boxShadow: '0 0 50px rgba(0, 0, 0, 0.45)',
				}}
			>
				<div style={{position: 'absolute', top: 0, bottom: 0, right: UEBERSTAND + 130, width: 3, background: FARBE.rand}} />
				<div style={{position: 'absolute', inset: UEBERSTAND, fontFamily: HANDSCHRIFT, color: FARBE.tinte}}>{children}</div>
			</div>
		</AbsoluteFill>
	);
};
