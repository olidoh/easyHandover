package de.olidoh.easyovertaken.mail;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Arrays;

import javax.mail.Message;
import javax.mail.Session;
import javax.mail.internet.MimeMessage;

/** Aufbau der E-Mails fuer SMTP und Microsoft Graph (ohne Netz). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class MailTest {

    @Test
    public void smtpNachrichtMitAnhangUndKopie() throws Exception {
        File pdf = File.createTempFile("Übergabe-Musterweg", ".pdf");
        try (FileOutputStream o = new FileOutputStream(pdf)) {
            o.write("%PDF-1.4 test".getBytes("UTF-8"));
        }
        SmtpMail s = new SmtpMail("smtp.example.de", 587, MailEinstellungen.STARTTLS, "ich@example.de", "geheim",
                "", "Firma GmbH", true);
        Session sitzung = s.sitzung();
        assertEquals("true", sitzung.getProperty("mail.smtp.starttls.required"));
        MimeMessage m = s.bauen(sitzung, new Nachricht(Arrays.asList("a@example.de", "b@example.de"), "Protokoll – Übergabe", "Hallo", pdf));
        assertEquals(2, m.getRecipients(Message.RecipientType.TO).length);
        assertEquals("ich@example.de", m.getRecipients(Message.RecipientType.BCC)[0].toString());
        assertEquals("Protokoll – Übergabe", m.getSubject());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        m.writeTo(out);
        String roh = out.toString("UTF-8");
        assertTrue(roh.contains("application/pdf"));
        assertTrue(roh.contains("Content-Disposition: attachment"));
        pdf.delete();
    }

    @Test
    public void graphNachricht() throws Exception {
        JSONObject o = GraphMail.nachricht(new Nachricht(Arrays.asList("a@example.de"), "Betreff", "Text", null));
        assertEquals("a@example.de", o.getJSONArray("toRecipients").getJSONObject(0).getJSONObject("emailAddress").getString("address"));
        assertEquals("Text", o.getJSONObject("body").getString("content"));
    }
}
