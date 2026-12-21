package de.olidoh.easyovertaken.sync;

import java.io.IOException;

/**
 * Ein Cloud-Ordner "easyOvertaken". Pfade sind relativ dazu und nutzen "/" (z. B. "protokolle/&lt;id&gt;/foto_1.jpg").
 */
public interface Speicher {

    /** Inhalt einer Datei und ihr Stand (ETag bzw. Revision). */
    final class Datei {
        public final byte[] daten;
        public final String stand;

        public Datei(byte[] daten, String stand) {
            this.daten = daten;
            this.stand = stand;
        }
    }

    /** Die Datei wurde seit dem Lesen von einem anderen Geraet geaendert. */
    class KonfliktException extends IOException {
        public KonfliktException() {
            super("Die Datei wurde gerade auf einem anderen Gerät geändert");
        }
    }

    /** Nicht (mehr) angemeldet. */
    class NichtAngemeldetException extends IOException {
        public NichtAngemeldetException(String wo) {
            super("Nicht bei " + wo + " angemeldet. Bitte neu verbinden.");
        }
    }

    /** Datei lesen; null, wenn es sie nicht gibt. */
    Datei lesen(String pfad) throws IOException;

    /** Datei schreiben (ueberschreibt), fehlende Ordner werden angelegt. */
    void schreiben(String pfad, byte[] daten, String mime) throws IOException;

    /**
     * Datei nur schreiben, wenn sie noch den Stand {@code stand} hat (null = darf noch nicht existieren),
     * sonst {@link KonfliktException}.
     */
    void schreibenWenn(String pfad, byte[] daten, String stand) throws IOException;

    /** Zugang pruefen und den Ordner anlegen. */
    void pruefen() throws IOException;
}
