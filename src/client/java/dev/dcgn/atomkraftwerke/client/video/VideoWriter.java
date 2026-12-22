package dev.dcgn.atomkraftwerke.client.video;

import java.io.IOException;

/** Schreibt fertig kodierte oder rohe Einzelbilder in eine Videodatei. Wird nur von einem Thread benutzt. */
interface VideoWriter extends AutoCloseable {
	/** Wandelt ein Bild (ARGB) in die Form um, die {@link #write} erwartet; läuft parallel auf mehreren Threads. */
	byte[] encode(int[] argb) throws IOException;

	void write(byte[] frame) throws IOException;

	/** Schließt die Datei ab. */
	@Override
	void close() throws IOException;

	/** Bricht ab und löscht die unvollständige Datei. */
	void abort();
}
