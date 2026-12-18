package de.olidoh.easyovertaken.mail;

import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

import de.olidoh.easyovertaken.sync.OAuthKonto;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Versand ueber Microsoft 365 / Exchange Online mit Microsoft Graph (OAuth, Recht Mail.Send).
 * Die Mail liegt danach in Outlook unter „Gesendete Elemente“.
 * Ein Aufruf (sendMail) mit Anhang bis 3 MB; nur Recht Mail.Send, kein Zugriff aufs Postfach.
 */
public final class GraphMail {
    private static final String GRAPH = "https://graph.microsoft.com/v1.0/";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    /** Grenze fuer Anhaenge im sendMail-Aufruf (Anfrage max. 4 MB, Base64 macht ein Drittel mehr). */
    public static final long DIREKT_MAX = 3L * 1024 * 1024;

    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .build();

    private final OAuthKonto konto;

    /** Anhang zu gross fuer den direkten Versand ueber Microsoft 365. */
    public static final class ZuGross extends IOException {
        public ZuGross(long bytes) {
            super(String.format(java.util.Locale.GERMANY,
                    "Das PDF ist mit %.1f MB zu groß für den direkten Versand über Microsoft 365 (höchstens 3 MB). "
                            + "Bitte über eine Mail-App senden.", bytes / 1048576.0));
        }
    }

    public GraphMail(OAuthKonto konto) {
        this.konto = konto;
    }

    /** Adresse des angemeldeten Postfachs (fuer die Anzeige). Nicht im UI-Thread aufrufen. */
    public String postfach() throws IOException {
        JSONObject o = json(get("me?$select=mail,userPrincipalName,displayName"));
        String mail = o.optString("mail", "");
        if (mail.isEmpty() || "null".equals(mail)) mail = o.optString("userPrincipalName", "");
        return mail;
    }

    /** Nachricht senden. Nicht im UI-Thread aufrufen. */
    public void senden(Nachricht n) throws IOException {
        try {
            if (n.anhang == null || n.anhang.length() <= DIREKT_MAX) {
                JSONObject msg = nachricht(n);
                if (n.anhang != null) {
                    JSONArray att = new JSONArray();
                    att.put(new JSONObject()
                            .put("@odata.type", "#microsoft.graph.fileAttachment")
                            .put("name", n.anhang.getName())
                            .put("contentType", n.anhangTyp)
                            .put("contentBytes", Base64.encodeToString(lesen(n.anhang), Base64.NO_WRAP)));
                    msg.put("attachments", att);
                }
                JSONObject body = new JSONObject().put("message", msg).put("saveToSentItems", true);
                post("me/sendMail", body.toString());
                return;
            }
            // Groessere Anhaenge gehen bei Microsoft nur ueber einen Entwurf im Postfach – dafuer waere das Recht
            // Mail.ReadWrite noetig (Postfach lesen/aendern). Das fordert die App bewusst nicht an.
            throw new ZuGross(n.anhang.length());
        } catch (JSONException e) {
            throw new IOException("Unerwartete Antwort von Microsoft: " + e.getMessage());
        }
    }

    /** JSON fuer eine Nachricht ohne Anhang (Graph-Format). */
    static JSONObject nachricht(Nachricht n) throws JSONException {
        JSONArray an = new JSONArray();
        for (String a : n.an) an.put(new JSONObject().put("emailAddress", new JSONObject().put("address", a)));
        return new JSONObject()
                .put("subject", n.betreff)
                .put("body", new JSONObject().put("contentType", "Text").put("content", n.text))
                .put("toRecipients", an);
    }

    private String get(String pfad) throws IOException {
        Request req = new Request.Builder().url(GRAPH + pfad).header("Authorization", "Bearer " + konto.token()).get().build();
        try (Response r = HTTP.newCall(req).execute()) {
            if (!r.isSuccessful()) throw fehler(r);
            return r.body() == null ? "" : r.body().string();
        }
    }

    private String post(String pfad, String json) throws IOException {
        Request req = new Request.Builder().url(GRAPH + pfad).header("Authorization", "Bearer " + konto.token())
                .post(RequestBody.create(json, JSON)).build();
        try (Response r = HTTP.newCall(req).execute()) {
            if (!r.isSuccessful()) throw fehler(r);
            return r.body() == null ? "" : r.body().string();
        }
    }

    private static JSONObject json(String s) throws IOException {
        try {
            return new JSONObject(s);
        } catch (JSONException e) {
            throw new IOException("Unerwartete Antwort von Microsoft");
        }
    }

    private static IOException fehler(Response r) {
        String text = "";
        try {
            String b = r.body() == null ? "" : r.body().string();
            JSONObject e = new JSONObject(b).optJSONObject("error");
            if (e != null) text = e.optString("message", "");
        } catch (Exception ignored) {
        }
        if (r.code() == 401 || r.code() == 403) {
            return new IOException("Keine Berechtigung zum Senden (" + r.code() + ")"
                    + (text.isEmpty() ? "" : ": " + text) + ". Bitte neu anmelden oder Mail.Send in Entra freigeben.");
        }
        return new IOException("Microsoft meldet Fehler " + r.code() + (text.isEmpty() ? "" : ": " + text));
    }

    private static byte[] lesen(java.io.File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream((int) f.length());
            byte[] b = new byte[64 * 1024];
            int r;
            while ((r = in.read(b)) > 0) out.write(b, 0, r);
            return out.toByteArray();
        }
    }
}
