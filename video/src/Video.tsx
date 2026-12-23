import {linearTiming, TransitionSeries} from '@remotion/transitions';
import {fade} from '@remotion/transitions/fade';
import {slide} from '@remotion/transitions/slide';
import {Fragment} from 'react';
import {AbsoluteFill, Easing, Html5Audio, interpolate, OffthreadVideo, Sequence, staticFile, useCurrentFrame, useVideoConfig} from 'remotion';
import {Bauteil, BAUTEILE} from './Bauteil.tsx';
import {Kapitelkarte, Schlusskarte, Titelkarte} from './Karten.tsx';
import {INTRO, KARTE_NACH, KARTE_VOR, OUTRO, plane, type Daten, type SzenenPlan} from './schnitt.ts';

const Szene = ({plan}: {plan: SzenenPlan}) => (
	<TransitionSeries>
		{plan.einstellungen.map((e, i) => (
			<Fragment key={i}>
				{e.uebergang && e.uebergang.art !== 'weiter' ? (
					e.uebergang.art === 'blende' ? (
						<TransitionSeries.Transition
							presentation={fade()}
							timing={linearTiming({durationInFrames: e.uebergang.dauer})}
						/>
					) : (
						<TransitionSeries.Transition
							presentation={slide({direction: e.uebergang.richtung})}
							timing={linearTiming({durationInFrames: e.uebergang.dauer, easing: Easing.inOut(Easing.cubic)})}
						/>
					)
				) : null}
				<TransitionSeries.Sequence durationInFrames={e.dauer}>
					<OffthreadVideo
						muted
						src={staticFile(`aufnahmen/${plan.scene.file}.mp4`)}
						trimBefore={e.quelle}
						playbackRate={e.rate}
						style={{width: '100%', height: '100%'}}
					/>
				</TransitionSeries.Sequence>
			</Fragment>
		))}
	</TransitionSeries>
);

const Ausblende = () => {
	const frame = useCurrentFrame();
	const {durationInFrames} = useVideoConfig();
	const opacity = interpolate(frame, [durationInFrames - 20, durationInFrames - 2], [0, 1], {
		extrapolateLeft: 'clamp',
		extrapolateRight: 'clamp',
	});
	return <AbsoluteFill style={{background: 'black', opacity}} />;
};

export const Video = ({daten}: {daten: Daten | null}) => {
	if (!daten) return null;
	const {szenen, dauer} = plane(daten);
	const ende = dauer - OUTRO;
	return (
		<AbsoluteFill style={{background: 'black'}}>
			{szenen.map((plan) => (
				<Sequence key={plan.scene.number} name={plan.scene.title} from={plan.von} durationInFrames={plan.dauer} premountFor={30}>
					<Szene plan={plan} />
				</Sequence>
			))}
			{szenen.flatMap((plan) =>
				plan.einstellungen.map((e, i) => {
					const angabe = BAUTEILE[plan.scene.number]?.[i];
					if (!angabe) return null;
					// Beschriftung bleibt stehen, solange dieselbe Kamerafahrt weiterläuft
					let letzte = i;
					while (plan.einstellungen[letzte + 1]?.uebergang?.art === 'weiter') letzte++;
					const schluss = plan.einstellungen[letzte];
					const bis = schluss.von + schluss.dauer - (letzte === plan.einstellungen.length - 1 ? KARTE_VOR : 14);
					return (
						<Sequence key={`${plan.scene.number}-${i}`} name={angabe.name} from={e.stimmeAb} durationInFrames={bis - e.stimmeAb}>
							<Bauteil {...angabe} />
						</Sequence>
					);
				}),
			)}
			{szenen.flatMap((plan) =>
				plan.einstellungen.map((e) => (
					<Sequence key={e.beat.voice} name={e.beat.text} from={e.stimmeAb} durationInFrames={Math.ceil(e.beat.voiceDuration * 30) + 2}>
						<Html5Audio src={staticFile(e.beat.voice)} />
					</Sequence>
				)),
			)}
			<Sequence name="Titel" durationInFrames={INTRO + KARTE_NACH}>
				<Titelkarte />
			</Sequence>
			{szenen.slice(1).map((plan) => (
				<Sequence
					key={plan.scene.number}
					name={`Kapitel ${plan.scene.number}`}
					from={plan.von - KARTE_VOR}
					durationInFrames={KARTE_VOR + KARTE_NACH}
				>
					<Kapitelkarte scene={plan.scene} />
				</Sequence>
			))}
			<Sequence name="Schluss" from={ende - KARTE_VOR} durationInFrames={OUTRO + KARTE_VOR}>
				<Schlusskarte kiStimme={Boolean(daten.model)} />
				<Ausblende />
			</Sequence>
		</AbsoluteFill>
	);
};
