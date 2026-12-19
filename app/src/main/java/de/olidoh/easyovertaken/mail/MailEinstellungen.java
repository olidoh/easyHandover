package de.olidoh.easyovertaken.mail;

import android.content.Context;
import android.content.SharedPreferences;

import de.olidoh.easyovertaken.BuildConfig;
import de.olidoh.easyovertaken.sync.Konten;
import de.olidoh.easyovertaken.sync.OAuthKonto;

/**
 * Wie Protokolle per E-Mail verschickt werden: ueber eine Mail-App auf dem Geraet (Standard),
 * direkt ueber Microsoft 365 / Exchange Online (OAuth, Microsoft Graph) oder direkt per SMTP.
 * Das SMTP-Passwort wird mit dem Schluessel im Android-Keystore verschluesselt gespeichert.
 */
public final class MailEinstellungen {
    public enum Weg { APP, MICROSOFT, SMTP }

    /** Verschluesselung beim SMTP-Versand. Unverschluesselt wird nicht angeboten. */
    public static final String SSL = "SSL/TLS (meist Port 465)";
    public static final String STARTTLS = "STARTTLS (meist Port 587)";

    private final Context ctx;
    private final SharedPreferences prefs;

    public MailEinstellungen(Context c) {
        ctx = c.getApplicationContext();
        prefs = ctx.getSharedPreferences("mail", Context.MODE_PRIVATE);
    }

    public Weg weg() {
        try {
            return Weg.valueOf(prefs.getString("weg", Weg.APP.name()));
        } catch (IllegalArgumentException e) {
            return Weg.APP;
        }
    }

    public void wegSetzen(Weg w) {
        prefs.edit().putString("weg", w.name()).apply();
    }

    /** Kurzer Text fuer die Startseite. */
    public String beschreibung() {
        switch (weg()) {
            case MICROSOFT:
                return "Direkt über Microsoft 365" + (msKonto().isEmpty() ? "" : " – " + msKonto());
            case SMTP:
                return "Direkt per SMTP – " + smtpAbsender();
            default:
                return "Über eine Mail-App · Exchange oder SMTP einrichten";
        }
    }

    // ---------------------------------------------------------------- Microsoft 365

    /** Eigene Anmeldung nur fuer den Mailversand (Recht Mail.Send), unabhaengig von der Synchronisierung. */
    public OAuthKonto microsoft() {
        return new OAuthKonto(ctx, "Exchange", BuildConfig.MS_CLIENT_ID,
                "https://login.microsoftonline.com/common/oauth2/v2.0/authorize",
                "https://login.microsoftonline.com/common/oauth2/v2.0/token",
                "openid profile offline_access User.Read Mail.Send", "select_account", null);
    }

    public String msKonto() { return prefs.getString("ms_konto", ""); }

    public void msKontoSetzen(String adresse) {
        prefs.edit().putString("ms_konto", adresse == null ? "" : adresse).apply();
    }

    // ---------------------------------------------------------------- SMTP

    public String smtpServer() { return prefs.getString("smtp_server", ""); }
    public int smtpPort() { return prefs.getInt("smtp_port", 587); }
    public String smtpSicherheit() { return prefs.getString("smtp_sicherheit", STARTTLS); }
    public String smtpBenutzer() { return prefs.getString("smtp_benutzer", ""); }
    /** Absenderadresse; leer = Benutzername. */
    public String smtpAbsender() {
        String a = prefs.getString("smtp_absender", "");
        return a.isEmpty() ? smtpBenutzer() : a;
    }
    public String smtpAbsenderEingabe() { return prefs.getString("smtp_absender", ""); }
    public String smtpName() { return prefs.getString("smtp_name", ""); }
    public boolean smtpKopie() { return prefs.getBoolean("smtp_kopie", true); }
    public boolean smtpEingerichtet() { return !smtpServer().isEmpty() && !smtpBenutzer().isEmpty() && smtpPasswort() != null; }

    public String smtpPasswort() {
        String enc = prefs.getString("smtp_passwort", null);
        if (enc == null) return null;
        try {
            return Konten.entschluesseln(enc);
        } catch (Exception e) {
            return null;
        }
    }

    /** Speichert die SMTP-Daten. Ist passwort leer, bleibt das gespeicherte Passwort erhalten. */
    public void smtpSpeichern(String server, int port, String sicherheit, String benutzer, String passwort,
                              String absender, String name, boolean kopie) throws Exception {
        SharedPreferences.Editor e = prefs.edit()
                .putString("smtp_server", server)
                .putInt("smtp_port", port)
                .putString("smtp_sicherheit", sicherheit)
                .putString("smtp_benutzer", benutzer)
                .putString("smtp_absender", absender)
                .putString("smtp_name", name)
                .putBoolean("smtp_kopie", kopie);
        if (passwort != null && !passwort.isEmpty()) e.putString("smtp_passwort", Konten.verschluesseln(passwort));
        e.apply();
    }

    public void smtpVergessen() {
        prefs.edit().remove("smtp_passwort").apply();
    }
}
