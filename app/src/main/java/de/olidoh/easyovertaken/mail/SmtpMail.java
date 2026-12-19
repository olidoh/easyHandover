package de.olidoh.easyovertaken.mail;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Properties;

import javax.activation.DataHandler;
import javax.activation.FileDataSource;
import javax.mail.AuthenticationFailedException;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.internet.MimeUtility;

/**
 * Versand per SMTP mit Benutzername und Passwort. Die Verbindung ist immer verschluesselt
 * (SSL/TLS oder STARTTLS, Zertifikat und Servername werden geprueft).
 */
public final class SmtpMail {
    private final String server;
    private final int port;
    private final boolean ssl;
    private final String benutzer;
    private final String passwort;
    private final String absender;
    private final String name;
    private final boolean kopie;

    public SmtpMail(String server, int port, String sicherheit, String benutzer, String passwort,
                    String absender, String name, boolean kopie) {
        this.server = server;
        this.port = port;
        this.ssl = MailEinstellungen.SSL.equals(sicherheit);
        this.benutzer = benutzer;
        this.passwort = passwort;
        this.absender = absender == null || absender.isEmpty() ? benutzer : absender;
        this.name = name == null ? "" : name;
        this.kopie = kopie;
    }

    public static SmtpMail aus(MailEinstellungen e) {
        return new SmtpMail(e.smtpServer(), e.smtpPort(), e.smtpSicherheit(), e.smtpBenutzer(), e.smtpPasswort(),
                e.smtpAbsender(), e.smtpName(), e.smtpKopie());
    }

    public String absender() {
        return absender;
    }

    Session sitzung() {
        Properties p = new Properties();
        String pre = ssl ? "mail.smtps." : "mail.smtp.";
        p.put("mail.transport.protocol", ssl ? "smtps" : "smtp");
        p.put(pre + "host", server);
        p.put(pre + "port", String.valueOf(port));
        p.put(pre + "auth", "true");
        p.put(pre + "connectiontimeout", "20000");
        p.put(pre + "timeout", "60000");
        p.put(pre + "writetimeout", "120000");
        p.put(pre + "ssl.checkserveridentity", "true");
        if (ssl) {
            p.put("mail.smtps.ssl.enable", "true");
        } else {
            p.put("mail.smtp.starttls.enable", "true");
            p.put("mail.smtp.starttls.required", "true");
        }
        return Session.getInstance(p);
    }

    /** Nachricht bauen (ohne zu senden), z. B. fuer Tests. */
    MimeMessage bauen(Session s, Nachricht n) throws MessagingException, IOException {
        MimeMessage m = new MimeMessage(s);
        m.setFrom(name.isEmpty() ? new InternetAddress(absender) : new InternetAddress(absender, name, "UTF-8"));
        for (String a : n.an) m.addRecipient(Message.RecipientType.TO, new InternetAddress(a.trim()));
        if (kopie && !n.an.contains(absender)) m.addRecipient(Message.RecipientType.BCC, new InternetAddress(absender));
        m.setSubject(n.betreff, StandardCharsets.UTF_8.name());
        m.setSentDate(new Date());
        if (n.anhang == null) {
            m.setText(n.text, StandardCharsets.UTF_8.name());
        } else {
            MimeBodyPart text = new MimeBodyPart();
            text.setText(n.text, StandardCharsets.UTF_8.name());
            MimeBodyPart datei = new MimeBodyPart();
            FileDataSource quelle = new FileDataSource(n.anhang) {
                @Override
                public String getContentType() {
                    return n.anhangTyp;
                }
            };
            datei.setDataHandler(new DataHandler(quelle));
            datei.setFileName(MimeUtility.encodeText(n.anhang.getName(), "UTF-8", null));
            datei.setDisposition(MimeBodyPart.ATTACHMENT);
            MimeMultipart mp = new MimeMultipart();
            mp.addBodyPart(text);
            mp.addBodyPart(datei);
            m.setContent(mp);
        }
        m.saveChanges();
        return m;
    }

    /** Nachricht senden. Nicht im UI-Thread aufrufen. */
    public void senden(Nachricht n) throws IOException {
        Session s = sitzung();
        try {
            MimeMessage m = bauen(s, n);
            try (Transport t = s.getTransport(ssl ? "smtps" : "smtp")) {
                t.connect(server, port, benutzer, passwort);
                t.sendMessage(m, m.getAllRecipients());
            }
        } catch (AuthenticationFailedException e) {
            throw new IOException("Anmeldung am Mailserver fehlgeschlagen – Benutzername oder Passwort prüfen "
                    + "(bei Gmail/Outlook.com ein App-Passwort verwenden).");
        } catch (MessagingException e) {
            Throwable c = e;
            while (c.getCause() != null && c.getCause() != c) c = c.getCause();
            String t = c.getMessage() != null ? c.getMessage() : e.getMessage();
            throw new IOException("Versand per SMTP fehlgeschlagen: " + t);
        }
    }
}
