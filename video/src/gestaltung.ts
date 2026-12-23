import {loadFont as ladeHandschrift} from '@remotion/google-fonts/PatrickHand';
import {loadFont as ladeSchreibmaschine} from '@remotion/google-fonts/CourierPrime';

export const {fontFamily: HANDSCHRIFT} = ladeHandschrift('normal', {weights: ['400'], subsets: ['latin', 'latin-ext']});
/** Für Kurzlinks: l, I und 1 müssen sich unterscheiden. */
export const {fontFamily: SCHREIBMASCHINE} = ladeSchreibmaschine('normal', {weights: ['700'], subsets: ['latin']});

/** Heftpapier und Stifte. */
export const FARBE = {
	papier: '#FBFCFA',
	karo: '#BFD6E6',
	rand: '#E58A8A',
	tinte: '#22356F',
	rot: '#D23B30',
	gruen: '#2F8F4E',
	orange: '#E88A1A',
	blau: '#2C7FC4',
	bleistift: '#5D6470',
};
