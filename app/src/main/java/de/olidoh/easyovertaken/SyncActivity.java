package de.olidoh.easyovertaken;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;

import java.text.DateFormat;
import java.util.Date;

import de.olidoh.easyovertaken.sync.Abgleich;
import de.olidoh.easyovertaken.sync.Anbieter;
import de.olidoh.easyovertaken.sync.GraphSpeicher;
import de.olidoh.easyovertaken.sync.Konten;
import de.olidoh.easyovertaken.sync.OAuthKonto;
import de.olidoh.easyovertaken.sync.WebDavSpeicher;
import de.olidoh.easyovertaken.ui.Ui;
import de.olidoh.easyovertaken.util.Bilder;
import de.olidoh.easyovertaken.util.Rand;
import okhttp3.HttpUrl;

/** Synchronisierung einrichten: SharePoint, OneDrive, Dropbox, Nextcloud oder Synology. */
public class SyncActivity extends AppCompatActivity {

    private Abgleich abgleich;
    private Konten konten;
    private LinearLayout inhalt;
    /** Gerade im Formular (SharePoint, Nextcloud, Synology) */
    private Anbieter formular;
    /** Gerade in der Anmeldung (SharePoint, OneDrive, Dropbox) */
    private Anbieter anmeldung;
    private boolean beschaeftigt;
    private String meldung;

    private final ActivityResultLauncher<Intent> anmelden =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> anmeldungFertig(r.getData()));

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_protokoll);
        abgleich = new Abgleich(this);
        konten = abgleich.konten();
        if (state != null) {
            String a = state.getString("anmeldung");
            if (a != null) anmeldung = Anbieter.valueOf(a);
            String f = state.getString("formular");
            if (f != null) formular = Anbieter.valueOf(f);
        }
        MaterialToolbar tb = findViewById(R.id.toolbar);
        tb.setTitle("Synchronisierung");
        tb.setNavigationOnClickListener(v -> finish());
        tb.setNavigationContentDescription("Zurück");
        findViewById(R.id.tabs).setVisibility(android.view.View.GONE);
        inhalt = findViewById(R.id.inhalt);
        Rand.anwenden(this, findViewById(R.id.kopf), findViewById(R.id.scroll));
        zeichnen();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (anmeldung != null) out.putString("anmeldung", anmeldung.name());
        if (formular != null) out.putString("formular", formular.name());
    }

    private void zeichnen() {
        inhalt.removeAllViews();
        Anbieter verbunden = konten.anbieter();
        if (verbunden == null) nichtVerbunden();
        else verbunden(verbunden);
        if (meldung != null) {
            LinearLayout k = Ui.karte(inhalt, null);
            Ui.hinweis(k, meldung);
        }
    }

    private void nichtVerbunden() {
        LinearLayout k = Ui.karte(inhalt, "Protokolle synchronisieren");
        Ui.hinweis(k, "Alle Protokolle mit Fotos und Unterschriften auf mehreren Geräten gleich halten und zentral ablegen. "
                + "Abgeschlossene Protokolle landen zusätzlich als PDF im Ordner „Berichte“.");
        if (formular != null) {
            formular(k, formular);
            return;
        }
        StringBuilder fehlt = new StringBuilder();
        for (Anbieter a : Anbieter.values()) {
            OAuthKonto o = abgleich.oauth(a);
            boolean ok = o == null || o.verfuegbar();
            MaterialButton b = Ui.knopfRahmen(this, a.name, R.drawable.ic_cloud_sync, v -> waehlen(a));
            b.setEnabled(ok && !beschaeftigt);
            k.addView(b, Ui.breit());
            if (!ok && fehlt.indexOf(a.name) < 0) fehlt.append(fehlt.length() > 0 ? ", " : "").append(a.name);
        }
        if (fehlt.length() > 0) {
            Ui.hinweis(k, fehlt + ": in dieser Version noch nicht freigeschaltet (App-Registrierung fehlt, siehe docs/Synchronisierung.md).");
        }
    }

    private void waehlen(Anbieter a) {
        meldung = null;
        if (a == Anbieter.SHAREPOINT || a.webDav()) {
            formular = a;
            zeichnen();
            return;
        }
        anmeldungStarten(a);
    }

    private void anmeldungStarten(Anbieter a) {
        try {
            Intent i = abgleich.oauth(a).anmeldenIntent();
            anmeldung = a;
            anmelden.launch(i);
        } catch (Exception e) {
            meldung = "Anmeldung konnte nicht starten: " + e.getMessage();
            zeichnen();
        }
    }

    private void formular(LinearLayout k, Anbieter a) {
        k.addView(Ui.text(k, a.name, com.google.android.material.R.style.TextAppearance_Material3_TitleMedium));
        if (a == Anbieter.SHAREPOINT) {
            Ui.hinweis(k, "Adresse der SharePoint-Site und Name der Dokumentbibliothek. Die Daten liegen dort im Ordner „easyHandover“. "
                    + "Wer sie sehen darf, regeln die Berechtigungen in SharePoint.");
            TextInputEditText site = Ui.feld(k, "Site, z. B. firma.sharepoint.com/sites/Team", konten.sharePointSiteEingabe(),
                    InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI, null);
            TextInputEditText lib = Ui.feld(k, "Bibliothek (leer = Dokumente)", konten.sharePointBibliothekEingabe(), null);
            Ui.zeile(k,
                    Ui.knopfText(this, "Abbrechen", v -> { formular = null; meldung = null; zeichnen(); }),
                    Ui.knopfPrimaer(this, "Anmelden", 0, v -> {
                        String s = text(site);
                        if (s.isEmpty()) {
                            Toast.makeText(this, "Bitte die Site-Adresse eintragen", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        konten.sharePointEingabe(s, text(lib));
                        anmeldungStarten(Anbieter.SHAREPOINT);
                    }));
            return;
        }
        boolean nc = a == Anbieter.NEXTCLOUD;
        Ui.hinweis(k, nc ? "Serveradresse, Benutzername und ein App-Passwort (Nextcloud › Einstellungen › Sicherheit). Ordner: Apps/easyHandover."
                : "Paket „WebDAV Server“ mit HTTPS (Port 5006). Adresse samt freigegebenem Ordner, z. B. nas.example.de:5006/home. "
                + "Das Zertifikat muss gültig sein. Ordner: Apps/easyHandover.");
        TextInputEditText url = Ui.feld(k, nc ? "Serveradresse, z. B. cloud.example.de" : "Adresse, z. B. nas.example.de:5006/home", "",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI, null);
        TextInputEditText user = Ui.feld(k, "Benutzername", "", InputType.TYPE_CLASS_TEXT, null);
        TextInputEditText pw = Ui.feld(k, nc ? "App-Passwort" : "Passwort", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, null);
        Ui.feldLayout(pw).setEndIconMode(com.google.android.material.textfield.TextInputLayout.END_ICON_PASSWORD_TOGGLE);
        MaterialButton verbinden = Ui.knopfPrimaer(this, beschaeftigt ? "Verbinde …" : "Verbinden", 0, v -> webDavVerbinden(a, text(url), text(user), text(pw)));
        verbinden.setEnabled(!beschaeftigt);
        Ui.zeile(k, Ui.knopfText(this, "Abbrechen", v -> { formular = null; meldung = null; zeichnen(); }), verbinden);
    }

    private static String text(TextInputEditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }

    private void webDavVerbinden(Anbieter a, String eingabe, String user, String pw) {
        if (eingabe.isEmpty() || user.isEmpty() || pw.isEmpty()) {
            Toast.makeText(this, "Bitte alle Felder ausfüllen", Toast.LENGTH_SHORT).show();
            return;
        }
        beschaeftigt = true;
        meldung = null;
        zeichnen();
        final String[] fehler = new String[1];
        Bilder.imHintergrund(() -> {
            try {
                HttpUrl basis;
                if (a == Anbieter.NEXTCLOUD) {
                    HttpUrl roh = WebDavSpeicher.adresse(eingabe, null);
                    if (roh == null) throw new IllegalArgumentException("Ungültige Adresse.");
                    HttpUrl wurzel = WebDavSpeicher.nextcloudWurzel(roh);
                    basis = WebDavSpeicher.adresse(wurzel.toString(), WebDavSpeicher.nextcloudId(wurzel, user, pw));
                } else {
                    basis = WebDavSpeicher.adresse(eingabe, null);
                }
                if (basis == null) throw new IllegalArgumentException("Ungültige Adresse.");
                new WebDavSpeicher(basis, user, pw, a.name, konten.ordner()).pruefen();
                konten.webDavSpeichern(basis.toString(), user, pw);
                konten.anbieterSetzen(a);
            } catch (Exception e) {
                fehler[0] = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            }
        }, () -> {
            beschaeftigt = false;
            if (fehler[0] != null) {
                meldung = "Verbindung fehlgeschlagen: " + fehler[0];
                zeichnen();
            } else {
                formular = null;
                jetzt();
            }
        });
    }

    private void anmeldungFertig(Intent data) {
        Anbieter a = anmeldung;
        anmeldung = null;
        if (a == null) return;
        OAuthKonto o = abgleich.oauth(a);
        beschaeftigt = true;
        zeichnen();
        o.ergebnis(data, fehler -> {
            if (fehler != null) {
                beschaeftigt = false;
                meldung = "Anmeldung fehlgeschlagen: " + fehler;
                zeichnen();
                return;
            }
            final String[] f2 = new String[1];
            Bilder.imHintergrund(() -> {
                try {
                    if (a == Anbieter.SHAREPOINT) {
                        GraphSpeicher.Bibliothek b = GraphSpeicher.bibliothekFinden(o, konten.sharePointSiteEingabe(), konten.sharePointBibliothekEingabe());
                        konten.sharePointSpeichern(b.id, b.name);
                        GraphSpeicher.sharePoint(o, b.id, konten.ordner()).pruefen();
                    } else if (a == Anbieter.ONEDRIVE) {
                        GraphSpeicher.oneDrive(o).pruefen();
                    }
                    konten.anbieterSetzen(a);
                } catch (Exception e) {
                    f2[0] = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                    o.abmelden();
                }
            }, () -> {
                beschaeftigt = false;
                if (f2[0] != null) {
                    meldung = "Verbindung fehlgeschlagen: " + f2[0];
                    zeichnen();
                } else {
                    formular = null;
                    jetzt();
                }
            });
        });
    }

    private void verbunden(Anbieter a) {
        LinearLayout k = Ui.karte(inhalt, "Verbunden mit " + a.name);
        String ort = a == Anbieter.SHAREPOINT && konten.sharePointName() != null ? konten.sharePointName() + " › " + konten.ordner() : a.ordner;
        Ui.hinweis(k, "Ordner: " + ort);
        TextView status = Ui.hinweis(k, statusText());
        if (konten.letzterFehler() != null && !Abgleich.laeuft() && !beschaeftigt) {
            status.setTextColor(Ui.farbe(k, androidx.appcompat.R.attr.colorError));
        }
        MaterialButton jetzt = Ui.knopfPrimaer(this, beschaeftigt ? "Synchronisiere …" : "Jetzt synchronisieren", R.drawable.ic_cloud_sync, v -> jetzt());
        jetzt.setEnabled(!beschaeftigt);
        k.addView(jetzt, Ui.breit());

        MaterialSwitch auto = new MaterialSwitch(this);
        auto.setText("Automatisch beim Öffnen der App");
        auto.setChecked(konten.automatisch());
        auto.setMinHeight(Ui.dp(this, 48));
        auto.setOnCheckedChangeListener((b, an) -> konten.automatischSetzen(an));
        k.addView(auto, Ui.breit());

        MaterialButton trennen = Ui.knopfText(this, "Verbindung trennen", v -> {
            abgleich.trennen();
            meldung = "Verbindung getrennt. Die Protokolle auf dem Gerät und in der Cloud bleiben erhalten.";
            zeichnen();
        });
        trennen.setEnabled(!beschaeftigt);
        k.addView(trennen);
    }

    private String statusText() {
        if (beschaeftigt || Abgleich.laeuft()) return "Synchronisiere …";
        if (konten.letzterFehler() != null) return "Letzter Versuch fehlgeschlagen: " + konten.letzterFehler();
        long t = konten.letzterAbgleich();
        if (t == 0) return "Noch nicht synchronisiert";
        return "Zuletzt synchronisiert: " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(t));
    }

    private void jetzt() {
        beschaeftigt = true;
        meldung = null;
        zeichnen();
        Abgleich.starten(this, e -> {
            beschaeftigt = false;
            meldung = e.fehler == null ? "Synchronisiert: " + e.text() : null;
            if (!isFinishing()) zeichnen();
        });
    }
}
