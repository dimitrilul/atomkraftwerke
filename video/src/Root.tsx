import {Composition, staticFile} from 'remotion';
import {FPS, plane, type Daten} from './schnitt.ts';
import {Video} from './Video.tsx';

export const Root = () => (
	<Composition
		id="Erklaervideo"
		component={Video}
		width={1920}
		height={1080}
		fps={FPS}
		durationInFrames={1}
		defaultProps={{daten: null as Daten | null}}
		calculateMetadata={async () => {
			const antwort = await fetch(staticFile('daten.json'));
			if (!antwort.ok) throw new Error('public/daten.json fehlt: zuerst scripts/vorbereiten.mjs ausführen');
			const daten: Daten = await antwort.json();
			return {props: {daten}, durationInFrames: plane(daten).dauer};
		}}
	/>
);
