package de.olidoh.easyovertaken;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.radiobutton.MaterialRadioButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Collections;

import de.olidoh.easyovertaken.mail.GraphMail;
import de.olidoh.easyovertaken.mail.MailEinstellungen;
import de.olidoh.easyovertaken.mail.MailEinstellungen.Weg;
import de.olidoh.easyovertaken.mail.Nachricht;
import de.olidoh.easyovertaken.mail.SmtpMail;
import de.olidoh.easyovertaken.sync.OAuthKonto;
import de.olidoh.easyovertaken.ui.Ui;
import de.olidoh.easyovertaken.util.Bilder;
import de.olidoh.easyovertaken.util.Rand;

/** E-Mail-Versand einrichten: Mail-App, Microsoft 365 / Exchange (OAuth) oder SMTP. */
public class MailActivity extends AppCompatActivity {

    private MailEinstellungen e;
    private LinearLayout inhalt;
    private boolean beschaeftigt;
    private String meldung;
    private boolean meldungFehler;

    private final ActivityResultLauncher<Intent> anmelden =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> anmeldungFertig(r.getData()));

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_protokoll);
        e = new MailEinstellungen(this);
        MaterialToolbar tb = findViewById(R.id.toolbar);
        tb.setTitle("E-Mail-Versand");
        tb.setNavigationOnClickListener(v -> finish());
        tb.setNavigationContentDescription("Zurück");
        findViewById(R.id.tabs).setVisibility(android.view.View.GONE);
        inhalt = findViewById(R.id.inhalt);
        Rand.anwenden(this, findViewById(R.id.kopf), findViewById(R.id.scroll));
        zeichnen();
    }

    private void zeichnen() {
        inhalt.removeAllViews();
        LinearLayout k = Ui.karte(inhalt, "Protokolle versenden über");
        RadioGroup g = new RadioGroup(this);
        RadioButton app = radio(g, "Mail-App auf dem Gerät (Auswahl beim Senden)");
        RadioButton ms = radio(g, "Microsoft 365 / Exchange (direkt)");
        RadioButton smtp = radio(g, "Anderer Anbieter per SMTP (direkt)");
        Weg w = e.weg();
        g.check((w == Weg.MICROSOFT ? ms : w == Weg.SMTP ? smtp : app).getId());
        g.setOnCheckedChangeListener((grp, id) -> {
            e.wegSetzen(id == ms.getId() ? Weg.MICROSOFT : id == smtp.getId() ? Weg.SMTP : Weg.APP);
            meldung = null;
            zeichnen();
        });
        k.addView(g, Ui.breit());

        if (w == Weg.MICROSOFT) microsoft();
        else if (w == Weg.SMTP) smtp();
        else {
            LinearLayout h = Ui.karte(inhalt, null);
            Ui.hinweis(h, "Beim Senden öffnet sich die Auswahl der Mail-Apps (z. B. Outlook). Die E-Mail wird dort abgeschickt.");
        }
        if (meldung != null) {
            LinearLayout m = Ui.karte(inhalt, null);
            TextView t = Ui.hinweis(m, meldung);
            if (meldungFehler) t.setTextColor(Ui.farbe(m, androidx.appcompat.R.attr.colorError));
        }
    }

    private RadioButton radio(RadioGroup g, String text) {
        MaterialRadioButton r = new MaterialRadioButton(this);
        r.setId(android.view.View.generateViewId());
        r.setText(text);
        r.setMinHeight(Ui.dp(this, 48));
        g.addView(r);
        return r;
    }

    // ---------------------------------------------------------------- Microsoft 365

    private void microsoft() {
        OAuthKonto o = e.microsoft();
        LinearLayout k = Ui.karte(inhalt, "Microsoft 365 / Exchange Online");
        if (!o.verfuegbar()) {
            Ui.hinweis(k, "In dieser Version noch nicht freigeschaltet (App-Registrierung fehlt, siehe docs/E-Mail.md). "
                    + "Bis dahin wird über die Mail-App gesendet.");
            return;
        }
        if (!o.angemeldet()) {
            Ui.hinweis(k, "Sichere Anmeldung mit dem Microsoft-Konto (OAuth). Das Passwort bleibt bei Microsoft, die App erhält nur "
                    + "das Recht, in Ihrem Namen E-Mails zu senden. Gesendete Protokolle finden Sie in Outlook unter „Gesendete Elemente“.");
            MaterialButton b = Ui.knopfPrimaer(this, beschaeftigt ? "Anmelden …" : "Mit Microsoft anmelden", R.drawable.ic_send, v -> {
                try {
                    meldung = null;
                    anmelden.launch(o.anmeldenIntent());
                } catch (Exception ex) {
                    fehler("Anmeldung konnte nicht starten: " + ex.getMessage());
                }
            });
            b.setEnabled(!beschaeftigt);
            k.addView(b, Ui.breit());
            Ui.hinweis(k, "Meldet Microsoft „Administratorgenehmigung erforderlich“, muss die IT Ihres Unternehmens der App einmal zustimmen. "
                    + "Den Link dafür können Sie hier weitergeben.");
            k.addView(Ui.knopfText(this, "Zustimmungslink für die IT teilen", v -> zustimmungTeilen()));
            return;
        }
        Ui.hinweis(k, "Angemeldet" + (e.msKonto().isEmpty() ? "" : " als " + e.msKonto()) + ". Protokolle werden direkt gesendet "
                + "und liegen in Outlook unter „Gesendete Elemente“.");
        MaterialButton test = Ui.knopfTonal(this, beschaeftigt ? "Sende …" : "Testmail an mich senden", R.drawable.ic_send,
                v -> testen(e.msKonto()));
        test.setEnabled(!beschaeftigt && !e.msKonto().isEmpty());
        k.addView(test, Ui.breit());
        MaterialButton ab = Ui.knopfText(this, "Abmelden", v -> {
            o.abmelden();
            e.msKontoSetzen("");
            meldung = "Abgemeldet. Bis zur neuen Anmeldung wird über die Mail-App gesendet.";
            meldungFehler = false;
            zeichnen();
        });
        ab.setEnabled(!beschaeftigt);
        k.addView(ab);
    }

    /** Link, mit dem ein Administrator eines beliebigen Mandanten der App einmal fuer alle Benutzer zustimmt. */
    static String zustimmungslink() {
        return "https://login.microsoftonline.com/organizations/adminconsent?client_id=" + BuildConfig.MS_CLIENT_ID;
    }

    private void zustimmungTeilen() {
        Intent i = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, "Zustimmung für die App easyOvertaken (Microsoft 365)")
                .putExtra(Intent.EXTRA_TEXT, "Hallo,\n\nbitte erteilen Sie der App easyOvertaken einmal die Administratorzustimmung für unseren "
                        + "Microsoft-365-Mandanten (Anmeldung als globaler Administrator oder Administrator für Cloudanwendungen):\n\n"
                        + zustimmungslink() + "\n\nDie App benötigt nur delegierte Rechte (im Namen des angemeldeten Benutzers): "
                        + "E-Mails senden (Mail.Send) und optional Dateien in SharePoint/OneDrive für die Synchronisierung.\n"
                        + "Weitere Informationen: https://easyovertaken.oliver-dohrenbusch.de/#it\n\nVielen Dank");
        startActivity(Intent.createChooser(i, "Zustimmungslink teilen"));
    }

    private void anmeldungFertig(Intent data) {
        OAuthKonto o = e.microsoft();
        beschaeftigt = true;
        zeichnen();
        o.ergebnis(data, f -> {
            if (f != null) {
                beschaeftigt = false;
                fehler("Anmeldung fehlgeschlagen: " + f);
                return;
            }
            final String[] adr = new String[1];
            final String[] f2 = new String[1];
            Bilder.imHintergrund(() -> {
                try {
                    adr[0] = new GraphMail(o).postfach();
                } catch (Exception ex) {
                    f2[0] = text(ex);
                }
            }, () -> {
                beschaeftigt = false;
                if (f2[0] != null) {
                    o.abmelden();
                    fehler("Anmeldung fehlgeschlagen: " + f2[0]);
                    return;
                }
                e.msKontoSetzen(adr[0]);
                meldung = "Angemeldet. Zum Prüfen „Testmail an mich senden“ antippen.";
                meldungFehler = false;
                zeichnen();
            });
        });
    }

    // ---------------------------------------------------------------- SMTP

    private void smtp() {
        LinearLayout k = Ui.karte(inhalt, "SMTP-Server");
        Ui.hinweis(k, "Zugangsdaten Ihres Mailanbieters (z. B. All-Inkl, IONOS, GMX, Strato). Die Verbindung ist immer verschlüsselt, "
                + "das Passwort wird auf dem Gerät verschlüsselt gespeichert. Gmail und Outlook.com: App-Passwort verwenden.");
        int text = InputType.TYPE_CLASS_TEXT;
        TextInputEditText server = Ui.feld(k, "Server, z. B. smtp.example.de", e.smtpServer(), text | InputType.TYPE_TEXT_VARIATION_URI, null);
        TextInputEditText port = Ui.feld(k, "Port", String.valueOf(e.smtpPort()), InputType.TYPE_CLASS_NUMBER, null);
        final String[] sicherheit = {e.smtpSicherheit()};
        Ui.auswahl(k, "Verschlüsselung", new String[]{MailEinstellungen.STARTTLS, MailEinstellungen.SSL}, sicherheit[0], s -> {
            sicherheit[0] = s;
            String p = port.getText() == null ? "" : port.getText().toString();
            if (p.isEmpty() || p.equals("465") || p.equals("587")) port.setText(MailEinstellungen.SSL.equals(s) ? "465" : "587");
        });
        TextInputEditText benutzer = Ui.feld(k, "Benutzername (meist die E-Mail-Adresse)", e.smtpBenutzer(),
                text | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, null);
        boolean hatPw = e.smtpPasswort() != null;
        TextInputEditText pw = Ui.feld(k, hatPw ? "Passwort (gespeichert – leer lassen = unverändert)" : "Passwort", "",
                text | InputType.TYPE_TEXT_VARIATION_PASSWORD, null);
        Ui.feldLayout(pw).setEndIconMode(TextInputLayout.END_ICON_PASSWORD_TOGGLE);
        TextInputEditText absender = Ui.feld(k, "Absenderadresse (leer = Benutzername)", e.smtpAbsenderEingabe(),
                text | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, null);
        TextInputEditText name = Ui.feld(k, "Absendername, z. B. Firma GmbH", e.smtpName(), text | InputType.TYPE_TEXT_FLAG_CAP_WORDS, null);
        MaterialSwitch kopie = new MaterialSwitch(this);
        kopie.setText("Kopie jeder gesendeten E-Mail an mich (BCC)");
        kopie.setChecked(e.smtpKopie());
        kopie.setMinHeight(Ui.dp(this, 48));
        k.addView(kopie, Ui.breit());

        MaterialButton speichern = Ui.knopfPrimaer(this, beschaeftigt ? "Sende Testmail …" : "Speichern und Testmail senden", R.drawable.ic_send, v -> {
            String s = t(server), b = t(benutzer), p = t(pw), a = t(absender);
            int po;
            try {
                po = Integer.parseInt(t(port));
            } catch (NumberFormatException ex) {
                po = 0;
            }
            if (s.isEmpty() || b.isEmpty() || po <= 0 || po > 65535 || (p.isEmpty() && !hatPw)) {
                Toast.makeText(this, "Bitte Server, Port, Benutzername und Passwort angeben", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!a.isEmpty() && !a.contains("@")) {
                Toast.makeText(this, "Absenderadresse prüfen", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                e.smtpSpeichern(s, po, sicherheit[0], b, p, a, t(name), kopie.isChecked());
            } catch (Exception ex) {
                fehler("Speichern fehlgeschlagen: " + text(ex));
                return;
            }
            testen(e.smtpAbsender());
        });
        speichern.setEnabled(!beschaeftigt);
        k.addView(speichern, Ui.breit());
        if (hatPw) {
            k.addView(Ui.knopfText(this, "Gespeichertes Passwort löschen", v -> {
                e.smtpVergessen();
                meldung = "Passwort gelöscht. Bis zur neuen Eingabe wird über die Mail-App gesendet.";
                meldungFehler = false;
                zeichnen();
            }));
        }
    }

    // ---------------------------------------------------------------- Test

    private void testen(String an) {
        if (an == null || !an.contains("@")) {
            fehler("Keine Absenderadresse für die Testmail bekannt.");
            return;
        }
        beschaeftigt = true;
        meldung = null;
        zeichnen();
        Weg w = e.weg();
        final String[] f = new String[1];
        Nachricht n = new Nachricht(Collections.singletonList(an), "easyOvertaken – Testmail",
                "Diese Testmail bestätigt, dass easyOvertaken Protokolle direkt " +
                        (w == Weg.MICROSOFT ? "über Microsoft 365" : "per SMTP") + " versenden kann.", null);
        Bilder.imHintergrund(() -> {
            try {
                if (w == Weg.MICROSOFT) new GraphMail(e.microsoft()).senden(n);
                else SmtpMail.aus(e).senden(n);
            } catch (Exception ex) {
                f[0] = text(ex);
            }
        }, () -> {
            beschaeftigt = false;
            if (f[0] != null) {
                fehler("Testmail fehlgeschlagen: " + f[0]);
            } else {
                meldung = "Testmail an " + an + " gesendet. Protokolle werden ab jetzt direkt versendet.";
                meldungFehler = false;
                zeichnen();
            }
        });
    }

    private void fehler(String text) {
        meldung = text;
        meldungFehler = true;
        if (!isFinishing()) zeichnen();
    }

    private static String t(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private static String text(Exception ex) {
        return ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
    }
}
