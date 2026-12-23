import {createContext, useContext, type ReactNode} from 'react';
import {Easing, interpolate, useCurrentFrame} from 'remotion';
import {FARBE} from './gestaltung.ts';

const Fortschritt = createContext(1);

/** Ein Filzstiftstrich, der sich beim Zeichnen aufbaut. */
export const Strich = ({d, farbe = FARBE.tinte, breite = 9}: {d: string; farbe?: string; breite?: number}) => {
	const fertig = useContext(Fortschritt);
	return (
		<path
			d={d}
			pathLength={1}
			fill="none"
			stroke={farbe}
			strokeWidth={fertig === 0 ? 0 : breite}
			strokeLinecap="round"
			strokeLinejoin="round"
			strokeDasharray="1.02 1.02"
			strokeDashoffset={1.02 * (1 - fertig)}
		/>
	);
};

/** Nicht ganz geschlossener Kreis, wie mit der Hand gezogen. */
const kreis = (x: number, y: number, r: number) =>
	`M${x + r * 0.2} ${y - r} C${x - r * 0.75} ${y - r * 1.1} ${x - r * 1.15} ${y - r * 0.3} ${x - r} ${y + r * 0.25} ` +
	`C${x - r * 0.8} ${y + r * 1.15} ${x + r * 0.55} ${y + r * 1.2} ${x + r * 0.95} ${y + r * 0.35} ` +
	`C${x + r * 1.25} ${y - r * 0.5} ${x + r * 0.55} ${y - r * 1.1} ${x - r * 0.05} ${y - r * 0.93}`;

export const Zeichnung = ({von, bis, viewBox, style, children}: {
	von: number;
	bis: number;
	viewBox: string;
	style: React.CSSProperties;
	children: ReactNode;
}) => {
	const frame = useCurrentFrame();
	const fertig = interpolate(frame, [von, bis], [0, 1], {
		extrapolateLeft: 'clamp',
		extrapolateRight: 'clamp',
		easing: Easing.inOut(Easing.quad),
	});
	// Alle paar Bilder zittert die Linie leicht, wie bei einem gezeichneten Trickfilm
	const zittern = Math.floor(frame / 7) % 3;
	const id = `hand-${von}-${viewBox.replace(/\W/g, '')}`;
	return (
		<svg viewBox={viewBox} style={{position: 'absolute', overflow: 'visible', ...style}}>
			<filter id={id} x="-10%" y="-10%" width="120%" height="120%">
				<feTurbulence type="fractalNoise" baseFrequency="0.018" numOctaves="2" seed={zittern + 3} />
				<feDisplacementMap in="SourceGraphic" scale="9" />
			</filter>
			<g filter={`url(#${id})`}>
				<Fortschritt.Provider value={fertig}>{children}</Fortschritt.Provider>
			</g>
		</svg>
	);
};

const {rot, gruen, orange, blau, bleistift} = FARBE;

/** Skizzen zu den Kapiteln, je 400 × 400. */
export const SKIZZEN: Record<number, ReactNode> = {
	// Kühlturm und Reaktorkuppel
	1: (
		<>
			<Strich d="M215 370 C240 300 250 230 232 150 L345 148 C328 235 342 305 372 368 Z" />
			<Strich d="M20 368 L22 285 C25 190 165 185 172 286 L174 368" />
			<Strich d="M5 372 C130 366 260 376 395 370" />
			<Strich d="M80 368 L81 325 L112 324 L113 367" farbe={orange} />
			<Strich d="M262 128 C235 100 262 78 280 88 C275 50 325 40 330 72 C365 60 372 105 338 112" farbe={blau} />
		</>
	),
	// Ein Kern zerbricht in zwei
	2: (
		<>
			<Strich d={kreis(150, 130, 72)} farbe={gruen} />
			<Strich d={kreis(265, 285, 60)} farbe={orange} />
			<Strich d="M205 175 L228 200 L206 212 L236 232" farbe={rot} />
			<Strich d={kreis(330, 110, 15)} />
			<Strich d={kreis(95, 300, 15)} />
			<Strich d={kreis(370, 200, 15)} />
			<Strich d="M265 150 L305 124 M150 245 L115 282 M285 195 L345 198" farbe={bleistift} breite={6} />
		</>
	),
	// Drei Kreisläufe nebeneinander
	3: (
		<>
			<Strich d="M20 130 C15 90 120 95 122 130 L120 270 C118 305 22 305 20 268 Z" farbe={rot} />
			<Strich d="M148 130 C145 92 248 94 250 130 L250 270 C248 306 150 304 148 268 Z" farbe={orange} />
			<Strich d="M276 130 C272 92 378 94 380 130 L378 270 C376 306 278 304 276 268 Z" farbe={blau} />
			<Strich d="M52 112 L74 98 L56 84 M182 112 L204 97 L184 83 M310 112 L332 97 L314 83" breite={7} />
		</>
	),
	// Bildschirm mit Kurve
	4: (
		<>
			<Strich d="M30 70 C140 62 270 66 372 72 L368 282 C250 288 130 284 34 280 Z" />
			<Strich d="M200 285 L198 345 M130 350 C180 342 230 344 275 350" />
			<Strich d="M65 225 C110 220 120 130 165 135 C215 140 215 200 255 190 C290 180 300 120 335 115" farbe={gruen} />
		</>
	),
	// Steuerstäbe über dem Kern
	5: (
		<>
			<Strich d="M50 190 L55 365 C150 372 260 370 348 364 L352 188" />
			<Strich d="M110 40 L112 260 M200 38 L199 262 M290 42 L289 258" breite={16} farbe={bleistift} />
			<Strich d="M150 70 L151 145 M133 125 L151 148 L168 124 M245 70 L244 145 M227 125 L244 148 L262 126" farbe={rot} />
		</>
	),
	// Warndreieck
	6: (
		<>
			<Strich d="M200 55 C255 150 310 240 362 335 C250 342 140 340 38 334 C95 235 150 145 203 52" farbe={orange} breite={13} />
			<Strich d="M200 145 L198 245 M198 288 L200 291" breite={17} />
		</>
	),
	// Roter Knopf
	7: (
		<>
			<Strich d="M60 280 C150 272 255 274 342 280 L345 355 C250 362 150 360 58 354 Z" />
			<Strich d="M105 272 C100 180 145 145 200 145 C258 145 302 182 296 272" farbe={rot} breite={13} />
			<Strich d="M130 245 L170 172 M165 258 L215 168 M205 262 L252 182 M245 262 L275 212" farbe={rot} />
			<Strich d="M200 40 L200 108 M100 75 L128 122 M302 76 L272 122" breite={7} farbe={bleistift} />
		</>
	),
	// Thermometer
	8: (
		<>
			<Strich d="M165 250 L166 80 C168 38 232 38 234 80 L235 250 C290 290 262 368 200 368 C136 368 112 288 165 250" />
			<Strich d="M200 150 L200 300 M178 312 C190 296 215 298 222 314 C222 336 180 338 178 314" farbe={rot} breite={18} />
			<Strich d="M258 100 L290 100 M258 145 L282 145 M258 190 L290 190" breite={7} />
		</>
	),
	// Pumpe, die sich wieder dreht
	9: (
		<>
			<Strich d={kreis(200, 205, 105)} />
			<Strich d="M200 205 C180 165 205 125 232 132 M200 205 C245 200 278 235 262 262 M200 205 C178 242 132 235 124 205" farbe={blau} />
			<Strich d="M95 205 L15 204 M305 206 L388 205" breite={16} farbe={blau} />
			<Strich d="M120 60 C170 28 240 30 286 66 M286 66 L284 32 M286 66 L252 66" farbe={gruen} />
		</>
	),
	// Glühbirne
	10: (
		<>
			<Strich d="M160 275 C158 235 105 215 108 150 C112 60 292 58 294 150 C296 214 243 236 242 275 Z" />
			<Strich d="M165 300 L238 298 M170 325 L233 323 M185 348 L218 347" />
			<Strich d="M175 270 L165 170 L200 200 L236 168 L226 270" farbe={orange} />
			<Strich d="M200 12 L200 38 M62 50 L88 74 M340 52 L314 76 M28 150 L66 151 M336 150 L374 149" farbe={orange} />
		</>
	),
};
