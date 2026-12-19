package de.olidoh.easyovertaken.sync;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.olidoh.easyovertaken.BuildConfig;
import de.olidoh.easyovertaken.model.Protokoll;
import de.olidoh.easyovertaken.model.ProtokollStore;
import de.olidoh.easyovertaken.pdf.PdfBericht;

/**
 * Gleicht alle Protokolle mit dem verbundenen Cloud-Ordner ab.
 *
 * <pre>
 * easyHandover/
 *   index.json                     Stand aller Protokolle (geaendert, geloescht, Dateien, Bericht)
 *   protokolle/&lt;id&gt;/protokoll.json
 *   protokolle/&lt;id&gt;/foto_….jpg, unterschrift_….png
 *   Berichte/&lt;Art&gt;-&lt;Adresse&gt;-&lt;Datum&gt;.pdf   PDF jedes abgeschlossenen Protokolls
 * </pre>
 *
 * Je Protokoll gewinnt der neuere Stand (Feld "geaendert"). Fotos und Unterschriften haben eindeutige Namen
 * und werden nur einmal uebertragen. index.json wird nur geschrieben, wenn sie seit dem Lesen unveraendert ist
 * (ETag bzw. Dropbox-Revision); sonst beginnt der Abgleich von vorn.
 */
public final class Abgleich {
    private static final String INDEX = "index.json";
    private static final Object SPERRE = new Object();
    private static volatile boolean laeuft;

    private final Context ctx;
    private final Konten konten;

    public Abgleich(Context c) {
        this.ctx = c.getApplicationContext();
        this.konten = new Konten(ctx);
    }

    public Konten konten() {
        return konten;
    }

    public static boolean laeuft() {
        return laeuft;
    }

    private static final java.util.concurrent.ExecutorService EXEC = java.util.concurrent.Executors.newSingleThreadExecutor();
    private static final android.os.Handler MAIN = new android.os.Handler(android.os.Looper.getMainLooper());

    /** Abgleich im Hintergrund starten; fertig wird im UI-Thread aufgerufen (darf null sein). */
    public static void starten(Context c, java.util.function.Consumer<Ergebnis> fertig) {
        Context app = c.getApplicationContext();
        EXEC.execute(() -> {
            Ergebnis e = new Abgleich(app).ausfuehren();
            if (fertig != null) MAIN.post(() -> fertig.accept(e));
        });
    }

    // ---------------------------------------------------------------- Konten und Speicher

    public OAuthKonto oauth(Anbieter a) {
        switch (a) {
            case SHAREPOINT:
                return new OAuthKonto(ctx, "SharePoint", BuildConfig.MS_CLIENT_ID,
                        "https://login.microsoftonline.com/organizations/oauth2/v2.0/authorize",
                        "https://login.microsoftonline.com/organizations/oauth2/v2.0/token",
                        "Files.ReadWrite.All Sites.ReadWrite.All offline_access User.Read", "select_account", null);
            case ONEDRIVE:
                return new OAuthKonto(ctx, "OneDrive", BuildConfig.MS_CLIENT_ID,
                        "https://login.microsoftonline.com/common/oauth2/v2.0/authorize",
                        "https://login.microsoftonline.com/common/oauth2/v2.0/token",
                        "Files.ReadWrite.AppFolder offline_access User.Read", "select_account", null);
            case DROPBOX:
                return new OAuthKonto(ctx, "Dropbox", BuildConfig.DROPBOX_APP_KEY,
                        "https://www.dropbox.com/oauth2/authorize",
                        "https://api.dropboxapi.com/oauth2/token",
                        null, null, Collections.singletonMap("token_access_type", "offline"));
            default:
                return null;
        }
    }

    /** Speicher des verbundenen Ziels oder null. */
    public Speicher speicher() {
        Anbieter a = konten.anbieter();
        if (a == null) return null;
        switch (a) {
            case SHAREPOINT:
                String d = konten.sharePointLaufwerk();
                return d == null ? null : GraphSpeicher.sharePoint(oauth(a), d, konten.ordner());
            case ONEDRIVE:
                return GraphSpeicher.oneDrive(oauth(a));
            case DROPBOX:
                return new DropboxSpeicher(oauth(a));
            default:
                String url = konten.webDavAdresse();
                String pw = konten.webDavPasswort();
                okhttp3.HttpUrl u = url == null ? null : okhttp3.HttpUrl.parse(url);
                if (u == null || pw == null) return null;
                return new WebDavSpeicher(u, konten.webDavBenutzer(), pw, a.name, konten.ordner());
        }
    }

    public void trennen() {
        Anbieter a = konten.anbieter();
        if (a != null && oauth(a) != null) oauth(a).abmelden();
        konten.trennen();
    }

    // ---------------------------------------------------------------- Abgleich

    /** Ergebnis eines Laufs. */
    public static final class Ergebnis {
        public int hoch, runter, geloescht;
        public String fehler;

        public String text() {
            if (fehler != null) return fehler;
            if (hoch + runter + geloescht == 0) return "Alles aktuell";
            StringBuilder sb = new StringBuilder();
            if (hoch > 0) sb.append(hoch).append(" hochgeladen");
            if (runter > 0) sb.append(sb.length() > 0 ? ", " : "").append(runter).append(" heruntergeladen");
            if (geloescht > 0) sb.append(sb.length() > 0 ? ", " : "").append(geloescht).append(" gelöscht");
            return sb.toString();
        }
    }

    /** Fuehrt den Abgleich aus. Nicht im UI-Thread aufrufen. */
    public Ergebnis ausfuehren() {
        return ausfuehren(speicher());
    }

    /** Abgleich mit einem bestimmten Speicher (auch fuer Tests). */
    public Ergebnis ausfuehren(Speicher s) {
        Ergebnis e = new Ergebnis();
        if (s == null) {
            e.fehler = "Keine Synchronisierung eingerichtet";
            return e;
        }
        synchronized (SPERRE) {
            laeuft = true;
            try {
                for (int versuch = 0; ; versuch++) {
                    try {
                        lauf(s, e);
                        break;
                    } catch (Speicher.KonfliktException k) {
                        if (versuch >= 3) throw k;
                    }
                }
                konten.ergebnis(System.currentTimeMillis(), null);
            } catch (Exception ex) {
                e.fehler = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                konten.ergebnis(0, e.fehler);
            } finally {
                laeuft = false;
            }
        }
        return e;
    }

    private void lauf(Speicher s, Ergebnis erg) throws Exception {
        ProtokollStore store = new ProtokollStore(ctx);
        Speicher.Datei idx = s.lesen(INDEX);
        JSONObject index = idx == null ? new JSONObject() : new JSONObject(new String(idx.daten, StandardCharsets.UTF_8));
        JSONObject eintraege = index.optJSONObject("protokolle");
        if (eintraege == null) eintraege = new JSONObject();

        Map<String, Protokoll> lokal = new HashMap<>();
        for (Protokoll p : store.alle()) lokal.put(p.id, p);
        Map<String, Long> geloescht = store.geloeschte();

        Set<String> ids = new LinkedHashSet<>(lokal.keySet());
        ids.addAll(geloescht.keySet());
        java.util.Iterator<String> it = eintraege.keys();
        while (it.hasNext()) ids.add(it.next());

        boolean indexGeaendert = false;
        for (String id : ids) {
            Protokoll l = lokal.get(id);
            JSONObject r = eintraege.optJSONObject(id);
            long rGeaendert = r == null ? 0 : r.optLong("geaendert");
            long rGeloescht = r == null ? 0 : r.optLong("geloescht");
            if (l != null) {
                if (rGeloescht > l.geaendert) {
                    store.loeschenOhneVermerk(id);
                    erg.geloescht++;
                } else if (r == null || rGeloescht > 0 || l.geaendert > rGeaendert) {
                    eintraege.put(id, hochladen(s, store, l, r));
                    indexGeaendert = true;
                    erg.hoch++;
                } else if (rGeaendert > l.geaendert) {
                    herunterladen(s, store, id);
                    erg.runter++;
                }
            } else if (geloescht.containsKey(id)) {
                long wann = geloescht.get(id);
                if (r != null && rGeloescht == 0) {
                    if (rGeaendert <= wann) {
                        r.put("geloescht", wann);
                        indexGeaendert = true;
                        erg.geloescht++;
                    } else {
                        // auf einem anderen Geraet nach dem Loeschen geaendert: wieder holen
                        herunterladen(s, store, id);
                        erg.runter++;
                    }
                }
            } else if (r != null && rGeloescht == 0) {
                herunterladen(s, store, id);
                erg.runter++;
            }
        }

        if (indexGeaendert || idx == null) {
            index.put("version", 1);
            index.put("protokolle", eintraege);
            s.schreibenWenn(INDEX, index.toString(1).getBytes(StandardCharsets.UTF_8), idx == null ? null : idx.stand);
        }
    }

    private JSONObject hochladen(Speicher s, ProtokollStore store, Protokoll p, JSONObject alt) throws Exception {
        Set<String> schonDa = new HashSet<>();
        if (alt != null && alt.optLong("geloescht") == 0) {
            JSONArray a = alt.optJSONArray("dateien");
            if (a != null) for (int i = 0; i < a.length(); i++) schonDa.add(a.optString(i));
        }
        JSONArray dateien = new JSONArray();
        for (String name : p.dateien()) {
            File f = store.datei(p.id, name);
            if (!f.isFile()) continue;
            if (!schonDa.contains(name)) {
                s.schreiben("protokolle/" + p.id + "/" + name, ProtokollStore.bytes(f), name.endsWith(".png") ? "image/png" : "image/jpeg");
            }
            dateien.put(name);
        }
        s.schreiben("protokolle/" + p.id + "/protokoll.json", p.toJson().toString().getBytes(StandardCharsets.UTF_8), "application/json");

        JSONObject e = new JSONObject();
        e.put("geaendert", p.geaendert);
        e.put("art", p.art);
        e.put("status", p.status);
        e.put("titel", p.titel());
        e.put("datum", p.datum);
        e.put("dateien", dateien);
        long bericht = alt == null ? 0 : alt.optLong("bericht");
        if (p.istAbgeschlossen()) {
            if (bericht < p.geaendert) {
                File pdf = PdfBericht.erstellen(ctx, p, store);
                s.schreiben("Berichte/" + pdf.getName(), ProtokollStore.bytes(pdf), "application/pdf");
                bericht = p.geaendert;
            }
            e.put("bericht", bericht);
        }
        return e;
    }

    private void herunterladen(Speicher s, ProtokollStore store, String id) throws Exception {
        Speicher.Datei d = s.lesen("protokolle/" + id + "/protokoll.json");
        if (d == null) return;
        Protokoll p = Protokoll.fromJsonText(new String(d.daten, StandardCharsets.UTF_8));
        if (!id.equals(p.id)) return;
        List<String> namen = p.dateien();
        for (String name : namen) {
            File f = store.datei(id, name);
            if (f.isFile() && f.length() > 0) continue;
            if (name.contains("/") || name.contains("\\") || name.startsWith(".")) continue;
            Speicher.Datei bild = s.lesen("protokolle/" + id + "/" + name);
            if (bild == null) continue;
            File tmp = new File(f.getParentFile(), name + ".tmp");
            try (OutputStream out = new FileOutputStream(tmp)) {
                out.write(bild.daten);
            }
            if (!tmp.renameTo(f)) throw new IOException("Datei konnte nicht gespeichert werden: " + name);
        }
        store.speichernWieGeladen(p);
    }
}
