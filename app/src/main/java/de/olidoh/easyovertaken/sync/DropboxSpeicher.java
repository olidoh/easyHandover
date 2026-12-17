package de.olidoh.easyovertaken.sync;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Dropbox mit Zugriffsart "App folder": Die Daten liegen in Dropbox › Apps › easyOvertaken, die App sieht nichts anderes.
 * Als Stand dient die Dropbox-Revision (rev).
 */
public final class DropboxSpeicher implements Speicher {
    private final OAuthKonto konto;

    public DropboxSpeicher(OAuthKonto konto) {
        this.konto = konto;
    }

    /** JSON fuer den Header Dropbox-API-Arg: Nicht-ASCII-Zeichen muessen als \\uXXXX stehen. */
    private static String arg(String json) {
        StringBuilder sb = new StringBuilder();
        for (char c : json.toCharArray()) {
            if (c < 0x7f) sb.append(c);
            else sb.append(String.format("\\u%04x", (int) c));
        }
        return sb.toString();
    }

    private static String pfadJson(String pfad) {
        return JSONObject.quote("/" + pfad).replace("\\/", "/");
    }

    @Override
    public Datei lesen(String pfad) throws IOException {
        Request req = new Request.Builder().url("https://content.dropboxapi.com/2/files/download")
                .header("Authorization", "Bearer " + konto.token())
                .header("Dropbox-API-Arg", arg("{\"path\":" + pfadJson(pfad) + "}"))
                .post(RequestBody.create(new byte[0], null))
                .build();
        try (Response r = Netz.HTTP.newCall(req).execute()) {
            if (r.isSuccessful()) {
                String rev = null;
                String h = r.header("Dropbox-API-Result");
                if (h != null) {
                    try {
                        rev = new JSONObject(h).optString("rev", null);
                    } catch (Exception ignored) {
                    }
                }
                return new Datei(Netz.bytes(r), rev);
            }
            String body = Netz.text(r);
            if (r.code() == 409 && body.contains("not_found")) return null;
            throw fehler(r.code());
        }
    }

    @Override
    public void schreiben(String pfad, byte[] daten, String mime) throws IOException {
        hochladen(pfad, daten, "\"overwrite\"");
    }

    @Override
    public void schreibenWenn(String pfad, byte[] daten, String stand) throws IOException {
        String mode = stand == null ? "\"add\"" : "{\".tag\":\"update\",\"update\":" + JSONObject.quote(stand) + "}";
        hochladen(pfad, daten, mode);
    }

    private void hochladen(String pfad, byte[] daten, String mode) throws IOException {
        String a = "{\"path\":" + pfadJson(pfad) + ",\"mode\":" + mode + ",\"autorename\":false,\"mute\":true}";
        Request req = new Request.Builder().url("https://content.dropboxapi.com/2/files/upload")
                .header("Authorization", "Bearer " + konto.token())
                .header("Dropbox-API-Arg", arg(a))
                .post(RequestBody.create(daten, MediaType.parse("application/octet-stream")))
                .build();
        try (Response r = Netz.HTTP.newCall(req).execute()) {
            if (r.isSuccessful()) return;
            String body = Netz.text(r);
            if (r.code() == 409 && body.contains("conflict")) throw new KonfliktException();
            throw fehler(r.code());
        }
    }

    @Override
    public void pruefen() throws IOException {
        konto.token();
    }

    private static IOException fehler(int code) {
        if (code == 401) return new NichtAngemeldetException("Dropbox");
        if (code == 507) return new IOException("Dropbox: Speicher voll");
        return new IOException("Dropbox: Fehler " + code);
    }
}
