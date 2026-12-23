import {loadFont} from '@remotion/google-fonts/BarlowCondensed';

export const {fontFamily: SCHRIFT} = loadFont('normal', {weights: ['500', '600', '700'], subsets: ['latin', 'latin-ext']});

/** Farben des Designsystems der Mod (DesignTokens.java). */
export const FARBE = {
	hintergrund: '#1B1F23',
	panel: '#2A2F35',
	rand: '#3A4047',
	text: '#FFFFFF',
	textSekundaer: '#B8BEC6',
	blau: '#4A90C2',
	gruen: '#4CAF50',
	orange: '#F0A030',
	rot: '#E04040',
	waerme: '#D9774A',
};

/** Kapitelfarbe folgt dem Anlagenzustand: Störung orange, Notabschaltung rot, Kühlung läuft wieder grün. */
export const KAPITELFARBE: Record<number, string> = {6: FARBE.orange, 7: FARBE.rot, 8: FARBE.rot, 9: FARBE.gruen};
