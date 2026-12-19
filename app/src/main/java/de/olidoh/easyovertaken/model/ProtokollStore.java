package de.olidoh.easyovertaken.model;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Speichert jedes Protokoll als eigenen Ordner unter files/protokolle/&lt;id&gt;/:
 * protokoll.json plus Fotos und Unterschriften als Dateien daneben.
 */
public final class ProtokollStore {
    private static final String DATEI = "protokoll.json";
    private final File basis;

    public ProtokollStore(Context ctx) {
        basis = new File(ctx.getFilesDir(), "protokolle");
        //noinspection ResultOfMethodCallIgnored
        basis.mkdirs();
    }

    public File basis() {
        return basis;
    }

    public File ordner(String id) {
        File f = new File(basis, id);
        //noinspection ResultOfMethodCallIgnored
        f.mkdirs();
        return f;
    }

    public File datei(String id, String name) {
        return new File(ordner(id), name);
    }

    public List<Protokoll> alle() {
        List<Protokoll> l = new ArrayList<>();
        File[] dirs = basis.listFiles();
        if (dirs != null) {
            for (File d : dirs) {
                File j = new File(d, DATEI);
                if (!j.isFile()) continue;
                try {
                    l.add(Protokoll.fromJsonText(lesen(j)));
                } catch (Exception ignored) {
                    // defekte Datei ueberspringen
                }
            }
        }
        l.sort((a, b) -> Long.compare(b.geaendert, a.geaendert));
        return l;
    }

    public Protokoll laden(String id) {
        try {
            return Protokoll.fromJsonText(lesen(new File(new File(basis, id), DATEI)));
        } catch (Exception e) {
            return null;
        }
    }

    public synchronized void speichern(Protokoll p) {
        p.geaendert = System.currentTimeMillis();
        schreiben(p);
    }

    /** Speichert mit dem Aenderungszeitpunkt aus dem Protokoll (fuer die Synchronisierung). */
    public synchronized void speichernWieGeladen(Protokoll p) {
        schreiben(p);
        geloeschtEntfernen(p.id);
    }

    private void schreiben(Protokoll p) {
        File dir = ordner(p.id);
        File tmp = new File(dir, DATEI + ".tmp");
        File ziel = new File(dir, DATEI);
        try (OutputStream out = new FileOutputStream(tmp)) {
            out.write(p.toJson().toString().getBytes(StandardCharsets.UTF_8));
            out.flush();
        } catch (IOException e) {
            throw new IllegalStateException("Protokoll konnte nicht gespeichert werden", e);
        }
        if (!tmp.renameTo(ziel)) {
            //noinspection ResultOfMethodCallIgnored
            ziel.delete();
            //noinspection ResultOfMethodCallIgnored
            tmp.renameTo(ziel);
        }
    }

    /** Loescht das Protokoll und merkt sich das fuer die Synchronisierung (damit es nicht zurueckkommt). */
    public synchronized void loeschen(String id) {
        loeschenRekursiv(new File(basis, id));
        java.util.Map<String, Long> g = geloeschte();
        g.put(id, System.currentTimeMillis());
        geloeschteSchreiben(g);
    }

    /** Loescht ohne Vermerk (das Protokoll wurde auf einem anderen Geraet geloescht). */
    public synchronized void loeschenOhneVermerk(String id) {
        loeschenRekursiv(new File(basis, id));
    }

    private File geloeschtDatei() {
        return new File(basis.getParentFile(), "geloescht.json");
    }

    /** Geloeschte Protokolle: Id -> Zeitpunkt. */
    public synchronized java.util.Map<String, Long> geloeschte() {
        java.util.Map<String, Long> m = new java.util.HashMap<>();
        File f = geloeschtDatei();
        if (!f.isFile()) return m;
        try {
            org.json.JSONObject o = new org.json.JSONObject(lesen(f));
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) {
                String k = it.next();
                m.put(k, o.optLong(k));
            }
        } catch (Exception ignored) {
        }
        return m;
    }

    private void geloeschtEntfernen(String id) {
        java.util.Map<String, Long> g = geloeschte();
        if (g.remove(id) != null) geloeschteSchreiben(g);
    }

    private void geloeschteSchreiben(java.util.Map<String, Long> g) {
        org.json.JSONObject o = new org.json.JSONObject();
        for (java.util.Map.Entry<String, Long> e : g.entrySet()) J.put(o, e.getKey(), e.getValue());
        try (OutputStream out = new FileOutputStream(geloeschtDatei())) {
            out.write(o.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
        }
    }

    public static byte[] bytes(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[(int) f.length()];
            int off = 0;
            while (off < buf.length) {
                int n = in.read(buf, off, buf.length - off);
                if (n < 0) break;
                off += n;
            }
            return buf;
        }
    }

    public static void loeschenRekursiv(File f) {
        if (f == null || !f.exists()) return;
        File[] k = f.listFiles();
        if (k != null) for (File c : k) loeschenRekursiv(c);
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }

    static String lesen(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[(int) f.length()];
            int off = 0;
            while (off < buf.length) {
                int n = in.read(buf, off, buf.length - off);
                if (n < 0) break;
                off += n;
            }
            return new String(buf, 0, off, StandardCharsets.UTF_8);
        }
    }
}
