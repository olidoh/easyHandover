package de.olidoh.easyovertaken.sync;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Response;
import okhttp3.ResponseBody;

/** Gemeinsamer HTTP-Client. */
final class Netz {
    private Netz() {}

    static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .build();

    static byte[] bytes(Response r) throws IOException {
        ResponseBody b = r.body();
        return b == null ? new byte[0] : b.bytes();
    }

    static String text(Response r) {
        try {
            ResponseBody b = r.body();
            return b == null ? "" : b.string();
        } catch (IOException e) {
            return "";
        }
    }

    /** Pfadsegmente fuer URLs kodieren ("/" bleibt Trenner). */
    static String pfad(String p) {
        StringBuilder sb = new StringBuilder();
        for (String seg : p.split("/")) {
            if (seg.isEmpty()) continue;
            if (sb.length() > 0) sb.append('/');
            try {
                sb.append(java.net.URLEncoder.encode(seg, "UTF-8").replace("+", "%20"));
            } catch (java.io.UnsupportedEncodingException e) {
                throw new IllegalStateException(e);
            }
        }
        return sb.toString();
    }
}
