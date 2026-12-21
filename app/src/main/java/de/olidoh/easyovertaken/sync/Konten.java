package de.olidoh.easyovertaken.sync;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Gewaehltes Ziel und Zugangsdaten. WebDAV-Passwoerter werden mit einem Schluessel im Android-Keystore
 * verschluesselt (wie in re.list und AkkuExtend).
 */
public final class Konten {
    private static final String ALIAS = "easyovertaken-cloud";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private final SharedPreferences prefs;

    public Konten(Context c) {
        prefs = c.getSharedPreferences("cloud", Context.MODE_PRIVATE);
    }

    public Anbieter anbieter() {
        String s = prefs.getString("anbieter", null);
        if (s == null) return null;
        try {
            return Anbieter.valueOf(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public void anbieterSetzen(Anbieter a) {
        SharedPreferences.Editor e = prefs.edit();
        if (a == null) e.remove("anbieter");
        else e.putString("anbieter", a.name());
        if (a != null && !prefs.contains("ordner")) e.putString("ordner", ORDNER);
        e.apply();
    }

    /** Name des Cloud-Ordners. Neue Verbindungen: "easyHandover"; vor der Umbenennung (1.0.6) eingerichtete behalten "easyOvertaken". */
    public static final String ORDNER = "easyHandover";
    static final String ORDNER_ALT = "easyOvertaken";

    public String ordner() {
        if (prefs.contains("ordner")) return prefs.getString("ordner", ORDNER);
        return prefs.contains("anbieter") ? ORDNER_ALT : ORDNER;
    }

    public boolean automatisch() {
        return prefs.getBoolean("automatisch", true);
    }

    public void automatischSetzen(boolean an) {
        prefs.edit().putBoolean("automatisch", an).apply();
    }

    // ---------------------------------------------------------------- WebDAV

    public String webDavAdresse() { return prefs.getString("webdav_url", null); }
    public String webDavBenutzer() { return prefs.getString("webdav_user", null); }

    public String webDavPasswort() {
        String enc = prefs.getString("webdav_password", null);
        if (enc == null) return null;
        try {
            return entschluesseln(enc);
        } catch (Exception e) {
            return null;
        }
    }

    public void webDavSpeichern(String url, String benutzer, String passwort) throws Exception {
        prefs.edit()
                .putString("webdav_url", url)
                .putString("webdav_user", benutzer)
                .putString("webdav_password", verschluesseln(passwort))
                .apply();
    }

    // ---------------------------------------------------------------- SharePoint

    public String sharePointLaufwerk() { return prefs.getString("sp_drive", null); }
    public String sharePointName() { return prefs.getString("sp_name", null); }
    public String sharePointSiteEingabe() { return prefs.getString("sp_site_input", ""); }
    public String sharePointBibliothekEingabe() { return prefs.getString("sp_lib_input", ""); }

    public void sharePointEingabe(String site, String bibliothek) {
        prefs.edit().putString("sp_site_input", site).putString("sp_lib_input", bibliothek).apply();
    }

    public void sharePointSpeichern(String driveId, String name) {
        prefs.edit().putString("sp_drive", driveId).putString("sp_name", name).apply();
    }

    // ---------------------------------------------------------------- Status

    public long letzterAbgleich() { return prefs.getLong("letzter", 0); }
    public String letzterFehler() { return prefs.getString("fehler", null); }

    public void ergebnis(long zeit, String fehler) {
        SharedPreferences.Editor e = prefs.edit();
        if (fehler == null) e.putLong("letzter", zeit).remove("fehler");
        else e.putString("fehler", fehler);
        e.apply();
    }

    /** Verbindung trennen: alles ausser der automatischen Einstellung vergessen. */
    public void trennen() {
        boolean auto = automatisch();
        String site = sharePointSiteEingabe(), lib = sharePointBibliothekEingabe();
        prefs.edit().clear().putBoolean("automatisch", auto).putString("sp_site_input", site).putString("sp_lib_input", lib).apply();
    }

    // ---------------------------------------------------------------- Verschluesselung

    private static SecretKey schluessel() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        KeyStore.Entry e = ks.getEntry(ALIAS, null);
        if (e instanceof KeyStore.SecretKeyEntry) return ((KeyStore.SecretKeyEntry) e).getSecretKey();
        KeyGenerator gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build());
        return gen.generateKey();
    }

    public static String verschluesseln(String text) throws Exception {
        Cipher c = Cipher.getInstance(TRANSFORMATION);
        c.init(Cipher.ENCRYPT_MODE, schluessel());
        byte[] iv = c.getIV();
        byte[] enc = c.doFinal(text.getBytes(StandardCharsets.UTF_8));
        byte[] all = new byte[iv.length + enc.length];
        System.arraycopy(iv, 0, all, 0, iv.length);
        System.arraycopy(enc, 0, all, iv.length, enc.length);
        return Base64.encodeToString(all, Base64.NO_WRAP);
    }

    public static String entschluesseln(String wert) throws Exception {
        byte[] d = Base64.decode(wert, Base64.NO_WRAP);
        Cipher c = Cipher.getInstance(TRANSFORMATION);
        c.init(Cipher.DECRYPT_MODE, schluessel(), new GCMParameterSpec(128, d, 0, 12));
        return new String(c.doFinal(d, 12, d.length - 12), StandardCharsets.UTF_8);
    }
}
