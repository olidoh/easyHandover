package de.olidoh.easyovertaken.sync;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Locale;

import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Microsoft Graph: SharePoint-Dokumentbibliothek (Ordner easyHandover) oder der App-Ordner in OneDrive.
 * Dateien ueber 4 MB werden in Teilen hochgeladen.
 */
public final class GraphSpeicher implements Speicher {
    private static final String GRAPH = "https://graph.microsoft.com/v1.0/";
    private static final int TEIL = 320 * 1024 * 10;

    private final OAuthKonto konto;
    /** z. B. "drives/&lt;id&gt;/root:/easyHandover" oder "me/drive/special/approot" */
    private final String wurzel;
    private final String name;

    private GraphSpeicher(OAuthKonto konto, String wurzel, String name) {
        this.konto = konto;
        this.wurzel = wurzel;
        this.name = name;
    }

    public static GraphSpeicher sharePoint(OAuthKonto konto, String driveId, String ordner) {
        return new GraphSpeicher(konto, "drives/" + driveId + "/root:/" + Netz.pfad(ordner), "SharePoint");
    }

    public static GraphSpeicher oneDrive(OAuthKonto konto) {
        return new GraphSpeicher(konto, "me/drive/special/approot", "OneDrive");
    }

    private String element(String pfad) {
        // approot:/pfad: bzw. root:/easyHandover/pfad:
        if (wurzel.endsWith("approot")) return GRAPH + wurzel + ":/" + Netz.pfad(pfad) + ":";
        return GRAPH + wurzel + "/" + Netz.pfad(pfad) + ":";
    }

    private Request.Builder anfrage(String url) throws IOException {
        return new Request.Builder().url(url).header("Authorization", "Bearer " + konto.token());
    }

    @Override
    public Datei lesen(String pfad) throws IOException {
        JSONObject meta;
        try (Response r = Netz.HTTP.newCall(anfrage(element(pfad)).build()).execute()) {
            if (r.code() == 404) return null;
            if (!r.isSuccessful()) throw fehler(r);
            meta = json(Netz.text(r));
        }
        String stand = meta.optString("eTag", null);
        try (Response r = Netz.HTTP.newCall(anfrage(element(pfad) + "/content").build()).execute()) {
            if (r.code() == 404) return null;
            if (!r.isSuccessful()) throw fehler(r);
            return new Datei(Netz.bytes(r), stand);
        }
    }

    @Override
    public void schreiben(String pfad, byte[] daten, String mime) throws IOException {
        if (daten.length > 4 * 1024 * 1024) {
            inTeilen(pfad, daten);
            return;
        }
        Request req = anfrage(element(pfad) + "/content").put(RequestBody.create(daten, MediaType.parse(mime))).build();
        try (Response r = Netz.HTTP.newCall(req).execute()) {
            if (!r.isSuccessful()) throw fehler(r);
        }
    }

    @Override
    public void schreibenWenn(String pfad, byte[] daten, String stand) throws IOException {
        String url = element(pfad) + "/content" + (stand == null ? "?@microsoft.graph.conflictBehavior=fail" : "");
        Request.Builder rb = anfrage(url).put(RequestBody.create(daten, MediaType.parse("application/json")));
        if (stand != null) rb.header("If-Match", stand);
        try (Response r = Netz.HTTP.newCall(rb.build()).execute()) {
            if (r.code() == 412 || r.code() == 409) throw new KonfliktException();
            if (!r.isSuccessful()) throw fehler(r);
        }
    }

    private void inTeilen(String pfad, byte[] daten) throws IOException {
        String body = "{\"item\":{\"@microsoft.graph.conflictBehavior\":\"replace\"}}";
        String upload;
        try (Response r = Netz.HTTP.newCall(anfrage(element(pfad) + "/createUploadSession")
                .post(RequestBody.create(body, MediaType.parse("application/json"))).build()).execute()) {
            if (!r.isSuccessful()) throw fehler(r);
            upload = json(Netz.text(r)).optString("uploadUrl");
        }
        for (int start = 0; start < daten.length; start += TEIL) {
            int ende = Math.min(daten.length, start + TEIL);
            byte[] teil = java.util.Arrays.copyOfRange(daten, start, ende);
            // Die Upload-Adresse ist vorab berechtigt: ohne Authorization-Kopf senden
            Request req = new Request.Builder().url(upload)
                    .header("Content-Range", "bytes " + start + "-" + (ende - 1) + "/" + daten.length)
                    .put(RequestBody.create(teil, MediaType.parse("application/octet-stream"))).build();
            try (Response r = Netz.HTTP.newCall(req).execute()) {
                if (!r.isSuccessful()) throw fehler(r);
            }
        }
    }

    @Override
    public void pruefen() throws IOException {
        String url = wurzel.endsWith("approot") ? GRAPH + wurzel : GRAPH + wurzel.substring(0, wurzel.indexOf("/root:")) + "/root";
        try (Response r = Netz.HTTP.newCall(anfrage(url).build()).execute()) {
            if (!r.isSuccessful()) throw fehler(r);
        }
    }

    private IOException fehler(Response r) {
        if (r.code() == 401) return new NichtAngemeldetException(name);
        String msg = null;
        try {
            msg = json(Netz.text(r)).getJSONObject("error").getString("message");
        } catch (Exception ignored) {
        }
        if (r.code() == 403) return new IOException(name + ": Kein Zugriff (403)" + (msg == null ? "" : " – " + msg));
        return new IOException(name + ": Fehler " + r.code() + (msg == null ? "" : " (" + msg + ")"));
    }

    private static JSONObject json(String s) throws IOException {
        try {
            return new JSONObject(s);
        } catch (Exception e) {
            throw new IOException("Unerwartete Antwort von Microsoft");
        }
    }

    // ---------------------------------------------------------------- SharePoint-Bibliothek finden

    /** Ergebnis der Suche: Laufwerks-Id und Anzeigename. */
    public static final class Bibliothek {
        public final String id;
        public final String name;

        Bibliothek(String id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    /**
     * Sucht zu einer Site-Adresse (https://firma.sharepoint.com/sites/Team) die Dokumentbibliothek.
     * Leerer Bibliotheksname = Standardbibliothek der Site.
     */
    public static Bibliothek bibliothekFinden(OAuthKonto konto, String siteEingabe, String bibliothek) throws IOException {
        String t = siteEingabe.trim();
        if (!t.contains("://")) t = "https://" + t;
        HttpUrl u = HttpUrl.parse(t);
        if (u == null || !u.host().contains(".")) throw new IOException("Ungültige SharePoint-Adresse.");
        StringBuilder pfad = new StringBuilder();
        java.util.List<String> segs = u.pathSegments();
        for (int i = 0; i < segs.size(); i++) {
            String s = segs.get(i);
            if (s.isEmpty()) continue;
            // nach sites/<name> bzw. teams/<name> abschneiden (Links auf Bibliotheken oder Seiten)
            if (i >= 2 && (segs.get(0).equals("sites") || segs.get(0).equals("teams"))) break;
            pfad.append('/').append(s);
        }
        String siteUrl = GRAPH + "sites/" + u.host() + (pfad.length() == 0 ? "" : ":" + pfad);
        JSONObject site;
        try (Response r = Netz.HTTP.newCall(new Request.Builder().url(siteUrl).header("Authorization", "Bearer " + konto.token()).build()).execute()) {
            if (r.code() == 404) throw new IOException("SharePoint-Site nicht gefunden. Adresse prüfen.");
            if (!r.isSuccessful()) throw new IOException("SharePoint: Fehler " + r.code() + " beim Suchen der Site.");
            site = json(Netz.text(r));
        }
        String siteId = site.optString("id");
        String siteName = site.optString("displayName", u.host());
        try (Response r = Netz.HTTP.newCall(new Request.Builder().url(GRAPH + "sites/" + siteId + "/drives")
                .header("Authorization", "Bearer " + konto.token()).build()).execute()) {
            if (!r.isSuccessful()) throw new IOException("SharePoint: Fehler " + r.code() + " beim Lesen der Bibliotheken.");
            JSONArray drives = json(Netz.text(r)).optJSONArray("value");
            if (drives == null || drives.length() == 0) throw new IOException("Die Site hat keine Dokumentbibliothek.");
            String gesucht = bibliothek == null ? "" : bibliothek.trim().toLowerCase(Locale.GERMANY);
            StringBuilder namen = new StringBuilder();
            for (int i = 0; i < drives.length(); i++) {
                JSONObject d = drives.optJSONObject(i);
                String n = d.optString("name");
                if (namen.length() > 0) namen.append(", ");
                namen.append(n);
                String web = d.optString("webUrl").toLowerCase(Locale.GERMANY);
                if (gesucht.isEmpty() ? i == 0 : (n.toLowerCase(Locale.GERMANY).equals(gesucht) || web.endsWith("/" + gesucht.replace(" ", "%20")))) {
                    return new Bibliothek(d.optString("id"), siteName + " › " + n);
                }
            }
            throw new IOException("Bibliothek „" + bibliothek + "“ nicht gefunden. Vorhanden: " + namen);
        }
    }
}
