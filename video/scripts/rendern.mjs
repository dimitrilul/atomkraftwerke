// Rendert das Video und legt die passenden Untertitel als .srt daneben und als zuschaltbare Spur in die Datei.
//
//   node scripts/rendern.mjs [Ausgabename]
import {execFileSync} from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import {untertitel} from '../src/schnitt.ts';

const root = path.join(import.meta.dirname, '..');
const name = process.argv[2] ?? 'probevideo';
const out = path.join(root, 'out');
fs.mkdirSync(out, {recursive: true});
const daten = JSON.parse(fs.readFileSync(path.join(root, 'public', 'daten.json'), 'utf8'));
const srt = path.join(out, `${name}.srt`);
const roh = path.join(out, `${name}.roh.mp4`);
fs.writeFileSync(srt, untertitel(daten));
const cli = path.join(root, 'node_modules', '@remotion', 'cli', 'remotion-cli.js');
execFileSync(process.execPath, [cli, 'render', 'Erklaervideo', roh, '--log=info'], {cwd: root, stdio: 'inherit'});
execFileSync('ffmpeg', ['-v', 'error', '-y', '-i', roh, '-i', srt, '-map', '0', '-map', '1', '-c', 'copy',
	'-c:s', 'mov_text', '-metadata:s:s:0', 'language=deu', '-metadata:s:a:0', 'language=deu', '-movflags', '+faststart',
	path.join(out, `${name}.mp4`)], {stdio: 'inherit'});
fs.rmSync(roh);
