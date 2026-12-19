package de.olidoh.easyovertaken.sync;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.Credentials;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Nextcloud oder Synology (Paket "WebDAV Server") per WebDAV, wie in re.list und AkkuExtend.
 * Basis ist die WebDAV-Adresse des eigenen Speichers, z. B. https://cloud.example.de/remote.php/dav/files/oli/
 * oder https://nas.example.de:5006/home/. Die Daten liegen darunter in Apps/easyHandover/.
 */
public final class WebDavSpeicher implements Speicher {
    private static final String PROPFIND = "<?xml version=\"1.0\" encoding=\"utf-8\"?>"
            + "<d:propfind xmlns:d=\"DAV:\"><d:prop><d:resourcetype/></d:prop></d:propfind>";

    private final HttpUrl basis;
    private final String auth;
    private final String name;
    private final Set<String> vorhandeneOrdner = new HashSet<>();

    private final String ordner; // Cloud-Ordner unter Apps/

    public WebDavSpeicher(HttpUrl basis, String benutzer, String passwort, String name, String ordner) {
        this.basis = basis;
        this.ordner = ordner;
        this.auth = Credentials.basic(benutzer, passwort, StandardCharsets.UTF_8);
        this.name = name;
    }

    private HttpUrl url(String pfad, boolean ordner) {
        HttpUrl.Builder b = basis.newBuilder().addPathSegment("Apps").addPathSegment(this.ordner);
        for (String s : pfad.split("/")) if (!s.isEmpty()) b.addPathSegment(s);
        if (ordner) b.addPathSegment("");
        return b.build();
    }

    private Response ausfuehren(Request.Builder rb) throws IOException {
        return Netz.HTTP.newCall(rb.header("Authorization", auth).build()).execute();
    }

    @Override
    public Datei lesen(String pfad) throws IOException {
        try (Response r = ausfuehren(new Request.Builder().url(url(pfad, false)).get())) {
            if (r.code() == 404) return null;
            if (!r.isSuccessful()) throw fehler(r, "beim Laden");
            String etag = r.header("ETag");
            return new Datei(Netz.bytes(r), etag == null ? null : ohneAnfuehrung(etag));
        }
    }

    @Override
    public void schreiben(String pfad, byte[] daten, String mime) throws IOException {
        ordnerAnlegen(pfad);
        try (Response r = ausfuehren(new Request.Builder().url(url(pfad, false)).put(RequestBody.create(daten, MediaType.parse(mime))))) {
            if (!r.isSuccessful()) throw fehler(r, "beim Speichern");
        }
    }

    @Override
    public void schreibenWenn(String pfad, byte[] daten, String stand) throws IOException {
        ordnerAnlegen(pfad);
        Request.Builder rb = new Request.Builder().url(url(pfad, false)).put(RequestBody.create(daten, MediaType.parse("application/json")));
        if (stand == null) rb.header("If-None-Match", "*");
        else rb.header("If-Match", "\"" + stand + "\"");
        try (Response r = ausfuehren(rb)) {
            if (r.code() == 412) throw new KonfliktException();
            if (!r.isSuccessful()) throw fehler(r, "beim Speichern");
        }
    }

    @Override
    public void pruefen() throws IOException {
        ordnerAnlegen("x");
    }

    /** Legt alle Ordner oberhalb von pfad an (Apps, easyHandover, ...). */
    private void ordnerAnlegen(String pfad) throws IOException {
        StringBuilder stufe = new StringBuilder();
        String[] teile = pfad.split("/");
        // Apps und Apps/easyHandover
        if (!vorhandeneOrdner.contains("")) {
            HttpUrl apps = basis.newBuilder().addPathSegment("Apps").addPathSegment("").build();
            if (!existiert(url("", true))) {
                mkcol(apps);
                mkcol(url("", true));
            }
            vorhandeneOrdner.add("");
        }
        for (int i = 0; i < teile.length - 1; i++) {
            if (teile[i].isEmpty()) continue;
            if (stufe.length() > 0) stufe.append('/');
            stufe.append(teile[i]);
            String s = stufe.toString();
            if (vorhandeneOrdner.contains(s)) continue;
            if (!existiert(url(s, true))) mkcol(url(s, true));
            vorhandeneOrdner.add(s);
        }
    }

    private boolean existiert(HttpUrl u) throws IOException {
        Request.Builder rb = new Request.Builder().url(u).header("Depth", "0")
                .method("PROPFIND", RequestBody.create(PROPFIND, MediaType.parse("application/xml; charset=utf-8")));
        try (Response r = ausfuehren(rb)) {
            if (r.code() == 404) return false;
            if (!r.isSuccessful()) throw fehler(r, "beim Lesen des Ordners");
            return true;
        }
    }

    private void mkcol(HttpUrl u) throws IOException {
        try (Response r = ausfuehren(new Request.Builder().url(u).method("MKCOL", null))) {
            // 405: gibt es schon
            if (!r.isSuccessful() && r.code() != 405) throw fehler(r, "beim Anlegen des Ordners " + u.encodedPath());
        }
    }

    private IOException fehler(Response r, String was) {
        switch (r.code()) {
            case 401: return new IOException("Anmeldung abgelehnt. Benutzername und (App-)Passwort prüfen.");
            case 403: return new IOException("Kein Zugriff " + was + " (403). Hat das Konto Schreibrechte?");
            case 404: return new IOException("Adresse nicht gefunden (404). WebDAV-Adresse prüfen.");
            case 507: return new IOException(name + ": Speicher voll (507).");
            default: return new IOException(name + ": Fehler " + r.code() + " " + was);
        }
    }

    private static String ohneAnfuehrung(String etag) {
        String e = etag.trim();
        if (e.startsWith("W/")) e = e.substring(2);
        if (e.startsWith("\"") && e.endsWith("\"") && e.length() >= 2) e = e.substring(1, e.length() - 1);
        return e;
    }

    // ---------------------------------------------------------------- Adresse ermitteln

    /**
     * Macht aus der Eingabe die WebDAV-Adresse. Nextcloud: Serveradresse genuegt, remote.php/dav/files/&lt;id&gt;/
     * wird ergaenzt. Synology: Adresse samt freigegebenem Ordner, z. B. nas.example.de:5006/home.
     */
    public static HttpUrl adresse(String eingabe, String nextcloudId) {
        String t = eingabe == null ? "" : eingabe.trim();
        if (t.isEmpty()) return null;
        if (!t.contains("://")) t = "https://" + t;
        HttpUrl u = HttpUrl.parse(t);
        if (u == null) return null;
        if (nextcloudId == null) return normalisiert(u);
        return nextcloudWurzel(u).newBuilder().addPathSegments("remote.php/dav/files").addPathSegment(nextcloudId).addPathSegment("").build();
    }

    /** Serveradresse von Nextcloud ohne index.php, remote.php usw. */
    public static HttpUrl nextcloudWurzel(HttpUrl u) {
        List<String> segs = u.pathSegments();
        HttpUrl.Builder b = u.newBuilder().encodedPath("/").query(null).fragment(null);
        for (String s : segs) {
            if (s.isEmpty()) continue;
            if (s.equals("index.php") || s.equals("remote.php") || s.equals("apps") || s.equals("ocs")) break;
            b.addPathSegment(s);
        }
        return b.addPathSegment("").build();
    }

    /** Benutzer-ID bei Nextcloud (steht im WebDAV-Pfad, kann vom Anmeldenamen abweichen). */
    public static String nextcloudId(HttpUrl wurzel, String benutzer, String passwort) throws IOException {
        HttpUrl u = wurzel.newBuilder().addPathSegments("ocs/v1.php/cloud/user").addQueryParameter("format", "json").build();
        Request req = new Request.Builder().url(u)
                .header("OCS-APIRequest", "true")
                .header("Authorization", Credentials.basic(benutzer, passwort, StandardCharsets.UTF_8))
                .build();
        try (Response r = Netz.HTTP.newCall(req).execute()) {
            String body = Netz.text(r);
            if (r.code() == 401) throw new IOException("Anmeldung abgelehnt. Benutzername und App-Passwort prüfen.");
            if (r.code() == 404) throw new IOException("Unter dieser Adresse wurde keine Nextcloud gefunden.");
            if (!r.isSuccessful()) throw new IOException("Nextcloud antwortet mit Fehler " + r.code() + ".");
            Matcher m = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
            if (!m.find()) throw new IOException("Unter dieser Adresse wurde keine Nextcloud gefunden.");
            return m.group(1);
        }
    }

    private static HttpUrl normalisiert(HttpUrl u) {
        HttpUrl.Builder b = u.newBuilder().encodedPath("/");
        for (String s : u.pathSegments()) if (!s.isEmpty()) b.addPathSegment(s);
        return b.addPathSegment("").build();
    }
}
