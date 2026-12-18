package de.olidoh.easyovertaken.mail;

import android.content.Context;

import java.io.IOException;

/** Sendet eine Nachricht auf dem eingestellten direkten Weg (Microsoft 365 oder SMTP). */
public final class MailVersand {
    private MailVersand() {}

    /** Wird direkt gesendet (statt ueber eine Mail-App)? */
    public static boolean direkt(Context c) {
        MailEinstellungen e = new MailEinstellungen(c);
        switch (e.weg()) {
            case MICROSOFT:
                return e.microsoft().angemeldet();
            case SMTP:
                return e.smtpEingerichtet();
            default:
                return false;
        }
    }

    /** Kurzbeschreibung des Absenders, z. B. "Microsoft 365 (name@firma.de)". */
    public static String absender(Context c) {
        MailEinstellungen e = new MailEinstellungen(c);
        if (e.weg() == MailEinstellungen.Weg.MICROSOFT) return "Microsoft 365" + (e.msKonto().isEmpty() ? "" : " (" + e.msKonto() + ")");
        if (e.weg() == MailEinstellungen.Weg.SMTP) return e.smtpAbsender();
        return "";
    }

    /** Passt der Anhang auf den eingestellten direkten Weg? (Microsoft 365: hoechstens 3 MB) */
    public static boolean passt(Context c, java.io.File anhang) {
        return new MailEinstellungen(c).weg() != MailEinstellungen.Weg.MICROSOFT || anhang == null
                || anhang.length() <= GraphMail.DIREKT_MAX;
    }

    /** Senden. Nicht im UI-Thread aufrufen. */
    public static void senden(Context c, Nachricht n) throws IOException {
        if (n.an.isEmpty()) throw new IOException("Keine Empfänger angegeben.");
        MailEinstellungen e = new MailEinstellungen(c);
        switch (e.weg()) {
            case MICROSOFT:
                new GraphMail(e.microsoft()).senden(n);
                return;
            case SMTP:
                if (!e.smtpEingerichtet()) throw new IOException("SMTP ist nicht vollständig eingerichtet.");
                SmtpMail.aus(e).senden(n);
                return;
            default:
                throw new IOException("Kein direkter Versand eingerichtet.");
        }
    }
}
