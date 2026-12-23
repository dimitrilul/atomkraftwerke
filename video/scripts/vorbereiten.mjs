// Bereitet eine Aufnahme aus /akw video für Remotion vor: kopiert die Szenen, erzeugt die KI-Stimme und
// schreibt public/daten.json mit allen Zeiten.
//
//   node scripts/vorbereiten.mjs <Aufnahmeordner> [Stimme]
import {execFile} from 'node:child_process';
import {createHash} from 'node:crypto';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import {promisify} from 'node:util';

const run = promisify(execFile);
const MODEL = 'elevenlabs/eleven-v4-turbo';
const [source, voice = 'matilda'] = process.argv.slice(2);
if (!source || !fs.existsSync(path.join(source, 'drehbuch.md'))) {
	console.error('Aufruf: node scripts/vorbereiten.mjs <Aufnahmeordner mit drehbuch.md> [Stimme]');
	process.exit(1);
}
const publicDir = path.join(import.meta.dirname, '..', 'public');
const videoDir = path.join(publicDir, 'aufnahmen');
const voiceDir = path.join(publicDir, 'stimme');
const cacheDir = path.join(publicDir, 'roh');
for (const dir of [videoDir, voiceDir, cacheDir]) fs.mkdirSync(dir, {recursive: true});

/** Szenen, Titel und Sprechertext aus dem exportierten Drehbuch. */
function readScreenplay() {
	const scenes = [];
	for (const line of fs.readFileSync(path.join(source, 'drehbuch.md'), 'utf8').split(/\r?\n/)) {
		let m;
		if ((m = line.match(/^## Szene (\d+): (.+) \(\d+:\d+\)$/))) scenes.push({number: +m[1], title: m[2], beats: []});
		else if ((m = line.match(/^Datei: `(.+)`$/))) scenes.at(-1).file = m[1];
		else if ((m = line.match(/^\| \d+:\d+ \| (.+) \|$/))) scenes.at(-1).beats.push({text: m[1]});
	}
	return scenes;
}

function readSrt(file) {
	const seconds = (t) => t.split(/[:,]/).reduce((sum, v, i) => sum + v * [3600, 60, 1, 0.001][i], 0);
	return fs.readFileSync(file, 'utf8').trim().split(/\r?\n\r?\n/).map((block) => {
		const [, time, ...text] = block.split(/\r?\n/);
		return {start: seconds(time.split(' --> ')[0]), lines: text};
	});
}

/** Genaue Anfänge der Abschnitte: Die Untertitel eines Abschnitts ergeben zusammen seinen Sprechertext. */
function alignBeats(scene) {
	const cues = readSrt(path.join(source, `${scene.file}.srt`));
	for (const beat of scene.beats) {
		beat.start = cues[0]?.start;
		beat.cues = [];
		let text = '';
		while (text !== beat.text) {
			const cue = cues.shift();
			if (!cue) throw new Error(`Untertitel und Drehbuch passen nicht zusammen: ${scene.file}: ${beat.text}`);
			beat.cues.push({lines: cue.lines});
			text = `${text} ${cue.lines.join(' ')}`.trim();
		}
	}
}

async function speak(text, file) {
	if (fs.existsSync(file)) return;
	const key = fs.readFileSync(path.join(os.homedir(), '.config', 'openrouter', 'api-key'), 'utf8').trim();
	for (let attempt = 1; ; attempt++) {
		const response = await fetch('https://openrouter.ai/api/v1/audio/speech', {
			method: 'POST',
			headers: {Authorization: `Bearer ${key}`, 'Content-Type': 'application/json'},
			body: JSON.stringify({model: MODEL, voice, response_format: 'mp3', input: text}),
		});
		if (response.ok) {
			fs.writeFileSync(file, Buffer.from(await response.arrayBuffer()));
			return;
		}
		const error = `${response.status} ${(await response.text()).slice(0, 300)}`;
		if (attempt === 4 || (response.status < 500 && response.status !== 429)) throw new Error(`Sprachausgabe: ${error}`);
		await new Promise((r) => setTimeout(r, attempt * 3000));
	}
}

const duration = async (file) =>
	+(await run('ffprobe', ['-v', 'error', '-show_entries', 'format=duration', '-of', 'csv=p=0', file])).stdout;

/** Stille an den Rändern entfernen und auf einheitliche Lautheit bringen. */
async function finishVoice(raw, out) {
	const trim = 'silenceremove=start_periods=1:start_threshold=-45dB:start_silence=0.03';
	const both = `${trim},areverse,${trim.replace('0.03', '0.12')},areverse`;
	const measured = (await run('ffmpeg', ['-hide_banner', '-i', raw, '-af', `${both},ebur128`, '-f', 'null', '-'])).stderr;
	const loudness = +measured.match(/Summary:[\s\S]*?I:\s+(-?[\d.]+) LUFS/)[1];
	const gain = -16 - loudness;
	await run('ffmpeg', ['-v', 'error', '-y', '-i', raw, '-af',
		`${both},volume=${gain}dB,alimiter=limit=0.84:level=false,aresample=48000`, '-c:a', 'pcm_s16le', out]);
	const log = (await run('ffmpeg', ['-hide_banner', '-i', out, '-af', 'silencedetect=noise=-38dB:d=0.12', '-f', 'null', '-'])).stderr;
	const starts = [...log.matchAll(/silence_start: ([\d.]+)/g)].map((m) => +m[1]);
	const ends = [...log.matchAll(/silence_end: ([\d.]+)/g)].map((m) => +m[1]);
	return ends.map((end, i) => ({start: starts[i], end}));
}

/** Untertitelwechsel nach Zeichenzahl schätzen und auf die nächste Sprechpause legen. */
function timeCues(beat, silences) {
	const lengths = beat.cues.map((c) => c.lines.join(' ').length);
	const total = lengths.reduce((a, b) => a + b, 0);
	let done = 0;
	beat.cues.forEach((cue, i) => {
		let t = (beat.voiceDuration * done) / total;
		if (i > 0) {
			const near = silences.map((s) => ({t: s.end, d: Math.abs(s.end - t) - (s.end - s.start)})).sort((a, b) => a.d - b.d)[0];
			if (near && Math.abs(near.t - t) < 1) t = near.t;
		}
		cue.at = t;
		done += lengths[i];
	});
}

const scenes = readScreenplay();
for (const scene of scenes) {
	alignBeats(scene);
	const video = path.join(source, `${scene.file}.mp4`);
	const target = path.join(videoDir, `${scene.file}.mp4`);
	if (!fs.existsSync(target) || fs.statSync(target).size !== fs.statSync(video).size) fs.copyFileSync(video, target);
	scene.duration = await duration(video);
	// Anfragen nacheinander: parallele Anfragen reservieren mehr Guthaben
	for (const [i, beat] of scene.beats.entries()) {
		const id = createHash('sha256').update(JSON.stringify([MODEL, voice, beat.text])).digest('hex').slice(0, 16);
		await speak(beat.text, path.join(cacheDir, `${id}.mp3`));
		const name = `${String(scene.number).padStart(2, '0')}_${i + 1}.wav`;
		const silences = await finishVoice(path.join(cacheDir, `${id}.mp3`), path.join(voiceDir, name));
		beat.voice = `stimme/${name}`;
		beat.voiceDuration = await duration(path.join(voiceDir, name));
		timeCues(beat, silences);
		const slot = (scene.beats[i + 1]?.start ?? scene.duration - 1.5) - beat.start;
		console.log(`${name}  Bild ${slot.toFixed(2)} s  Stimme ${beat.voiceDuration.toFixed(2)} s`);
	}
}
fs.writeFileSync(path.join(publicDir, 'daten.json'), JSON.stringify({voice, model: MODEL, scenes}, null, '\t'));
