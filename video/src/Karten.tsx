import {AbsoluteFill, Sequence} from 'remotion';
import {Blatt} from './Blatt.tsx';
import {FARBE, SCHREIBMASCHINE} from './gestaltung.ts';
import {QUELLEN} from './quellen.ts';
import {QUELLENBLATT, type Scene} from './schnitt.ts';
import {SKIZZEN, Strich, Zeichnung} from './Skizzen.tsx';

const UNTERSTRICH = 'M6 22 C150 8 330 26 520 14 C660 6 800 20 994 10';

export const Titelkarte = () => (
	<Blatt id="titel" rein={false}>
		<div style={{position: 'absolute', left: 150, top: 250, fontSize: 176, lineHeight: 1.02}}>
			So funktioniert
			<br />
			ein Atomkraftwerk
		</div>
		<Zeichnung von={6} bis={26} viewBox="0 0 1000 30" style={{left: 150, top: 622, width: 1040}}>
			<Strich d={UNTERSTRICH} farbe={FARBE.orange} breite={10} />
		</Zeichnung>
		<div style={{position: 'absolute', left: 156, top: 690, fontSize: 68, color: FARBE.bleistift}}>nachgebaut in Minecraft</div>
		<Zeichnung von={8} bis={52} viewBox="0 0 400 400" style={{left: 1270, top: 470, width: 460}}>
			{SKIZZEN[1]}
		</Zeichnung>
	</Blatt>
);

export const Kapitelkarte = ({scene}: {scene: Scene}) => (
	<Blatt id={`kapitel-${scene.number}`}>
		<div style={{position: 'absolute', left: 150, top: 0, bottom: 60, width: 1060, display: 'flex', alignItems: 'center'}}>
			<div style={{fontSize: 136, lineHeight: 1.05}}>
				<div style={{color: FARBE.rot}}>{scene.number}.</div>
				{scene.title}
			</div>
		</div>
		<Zeichnung von={8} bis={34} viewBox="0 0 400 400" style={{left: 1230, top: 290, width: 470}}>
			{SKIZZEN[scene.number]}
		</Zeichnung>
	</Blatt>
);

const Quellenblatt = () => (
	<Blatt id="quellen" gerade raus={false}>
		<div style={{position: 'absolute', left: 110, top: 48, fontSize: 104, lineHeight: 1}}>Quellen</div>
		<Zeichnung von={14} bis={28} viewBox="0 0 1000 30" style={{left: 108, top: 152, width: 330, height: 26}}>
			<Strich d={UNTERSTRICH} farbe={FARBE.rot} breite={22} />
		</Zeichnung>
		<div style={{position: 'absolute', left: 110, top: 208, right: 170}}>
			{QUELLEN.map((gruppe) => (
				<div key={gruppe.thema} style={{marginBottom: 20}}>
					<div style={{fontSize: 40, lineHeight: 1.15, color: FARBE.rot}}>{gruppe.thema}</div>
					{gruppe.quellen.map((q) => (
						<div key={q.kurz} style={{display: 'flex', justifyContent: 'space-between', alignItems: 'baseline', lineHeight: 1.22}}>
							<span style={{fontSize: 43}}>{q.titel}</span>
							<span style={{flex: 1, margin: '0 18px', borderBottom: `4px dotted ${FARBE.bleistift}`, opacity: 0.5}} />
							<span style={{fontFamily: SCHREIBMASCHINE, fontWeight: 700, fontSize: 36, color: FARBE.tinte}}>
								q.dcgn.dev/akw/{q.kurz}
							</span>
						</div>
					))}
				</div>
			))}
			<div style={{fontSize: 34, color: FARBE.bleistift}}>Alle Seiten abgerufen am 23.12.2026</div>
		</div>
	</Blatt>
);

export const Schlusskarte = ({kiStimme}: {kiStimme: boolean}) => (
	<AbsoluteFill>
		<Blatt id="schluss" raus={false}>
			<div style={{position: 'absolute', left: 150, top: 300, fontSize: 160, lineHeight: 1}}>Danke fürs Zuschauen!</div>
			<div style={{position: 'absolute', left: 156, top: 530, fontSize: 60, lineHeight: 1.35, color: FARBE.bleistift}}>
				Chemieprojekt, 9. Klasse
				<br />
				{kiStimme ? 'Probefassung, die Stimme ist noch von einer KI' : null}
				{kiStimme ? <br /> : null}
				Kein offizielles Minecraft-Produkt
			</div>
		</Blatt>
		<Sequence from={QUELLENBLATT.ab} name="Quellen">
			<Quellenblatt />
		</Sequence>
	</AbsoluteFill>
);
