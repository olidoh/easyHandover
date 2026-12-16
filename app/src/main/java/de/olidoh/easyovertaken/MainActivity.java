package de.olidoh.easyovertaken;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import de.olidoh.easyovertaken.model.Protokoll;
import de.olidoh.easyovertaken.model.ProtokollStore;
import de.olidoh.easyovertaken.ui.Ui;
import de.olidoh.easyovertaken.util.Bilder;
import de.olidoh.easyovertaken.util.Rand;
import de.olidoh.easyovertaken.util.Sicherung;

/** Startseite: neues Protokoll, vorhandene Protokolle, Sicherung. */
public class MainActivity extends AppCompatActivity {

    private ProtokollStore store;
    private LinearLayout inhalt;

    private final ActivityResultLauncher<String[]> sicherungWaehlen =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::einspielen);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        store = new ProtokollStore(this);
        inhalt = findViewById(R.id.inhalt);
        Rand.anwenden(this, findViewById(R.id.kopf), findViewById(R.id.scroll));
    }

    @Override
    protected void onResume() {
        super.onResume();
        aufbauen();
    }

    private void aufbauen() {
        inhalt.removeAllViews();
        int p = Ui.dp(this, 16);

        LinearLayout intro = Ui.vertikal(this, 6);
        intro.setPadding(p, Ui.dp(this, 12), p, 0);
        intro.addView(Ui.text(intro, "Übergabe & Abnahme", com.google.android.material.R.style.TextAppearance_Material3_HeadlineSmall));
        Ui.hinweis(intro, "Mietflächen vor Ort protokollieren – mit Fotos, Zählerständen, Schlüsseln und Unterschriften. Bericht als PDF per E-Mail.");
        inhalt.addView(intro, Ui.breit());

        Ui.abschnitt(inhalt, "Neues Protokoll");
        Ui.kachel(inhalt, R.drawable.ic_key, "Übergabe", "Fläche an den Mieter übergeben", v -> oeffnen(neu(Protokoll.UEBERGABE)));
        Ui.kachel(inhalt, R.drawable.ic_fact_check, "Abnahme", "Rückgabe der Fläche prüfen, Mängel erfassen", v -> oeffnen(neu(Protokoll.ABNAHME)));
        Ui.kachel(inhalt, R.drawable.ic_assignment_return, "Aus Übergabe abnehmen",
                "Abnahme mit den Daten einer früheren Übergabe vorbelegen – Vorher/Nachher im Bericht", v -> ausUebergabe());

        List<Protokoll> alle = store.alle();
        Ui.abschnitt(inhalt, "Protokolle");
        if (alle.isEmpty()) {
            LinearLayout leer = Ui.vertikal(this, 0);
            leer.setPadding(p, 0, p, 0);
            Ui.hinweis(leer, "Noch keine Protokolle vorhanden.");
            inhalt.addView(leer, Ui.breit());
        }
        for (Protokoll pr : alle) {
            Ui.kachel(inhalt, pr.istUebergabe() ? R.drawable.ic_key : R.drawable.ic_fact_check, pr.titel(), untertitel(pr), v -> oeffnen(pr.id));
        }

        Ui.abschnitt(inhalt, "Daten und Sicherung");
        Ui.kachel(inhalt, R.drawable.ic_backup, "Protokolle und Fotos sichern", "ZIP-Datei erstellen und speichern oder teilen (z. B. OneDrive)", v -> sichern());
        Ui.kachel(inhalt, R.drawable.ic_restore, "Sicherung wiederherstellen", "ZIP-Datei auswählen und einspielen", v ->
                sicherungWaehlen.launch(new String[]{"application/zip", "application/octet-stream", "application/x-zip-compressed"}));
    }

    private String untertitel(Protokoll p) {
        StringBuilder sb = new StringBuilder(p.artText()).append(" · ").append(p.datum);
        if (!p.mieteinheit.isEmpty() && !p.mieteinheit.equals(p.titel())) sb.append(" · ").append(p.mieteinheit);
        sb.append(" · ").append(p.raeume.size()).append(p.raeume.size() == 1 ? " Raum" : " Räume");
        sb.append(p.istAbgeschlossen() ? " · abgeschlossen" : " · Entwurf");
        return sb.toString();
    }

    private String neu(String art) {
        Protokoll p = Protokoll.neu(art);
        store.speichern(p);
        return p.id;
    }

    private void oeffnen(String id) {
        startActivity(new Intent(this, ProtokollActivity.class).putExtra(ProtokollActivity.EXTRA_ID, id));
    }

    private void ausUebergabe() {
        List<Protokoll> uebergaben = new ArrayList<>();
        for (Protokoll p : store.alle()) if (p.istUebergabe()) uebergaben.add(p);
        if (uebergaben.isEmpty()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Keine Übergabe vorhanden")
                    .setMessage("Es gibt noch kein Übergabeprotokoll auf diesem Gerät. Spiele bei Bedarf eine Sicherung ein oder lege eine neue Abnahme an.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }
        String[] namen = new String[uebergaben.size()];
        for (int i = 0; i < namen.length; i++) {
            Protokoll p = uebergaben.get(i);
            namen[i] = p.titel() + " – " + p.datum;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Übergabe auswählen")
                .setItems(namen, (d, i) -> {
                    Protokoll a = uebergaben.get(i).alsAbnahme();
                    store.speichern(a);
                    oeffnen(a.id);
                })
                .setNegativeButton("Abbrechen", null)
                .show();
    }

    private void sichern() {
        Toast.makeText(this, "Sicherung wird erstellt …", Toast.LENGTH_SHORT).show();
        final File[] ergebnis = new File[1];
        final String[] fehler = new String[1];
        Bilder.imHintergrund(() -> {
            try {
                ergebnis[0] = Sicherung.erstellen(this);
            } catch (Exception e) {
                fehler[0] = e.getMessage();
            }
        }, () -> {
            if (ergebnis[0] == null) {
                Toast.makeText(this, "Sicherung fehlgeschlagen: " + fehler[0], Toast.LENGTH_LONG).show();
                return;
            }
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", ergebnis[0]);
            Intent send = new Intent(Intent.ACTION_SEND)
                    .setType("application/zip")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_SUBJECT, ergebnis[0].getName())
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, "Sicherung speichern oder teilen"));
        });
    }

    private void einspielen(Uri uri) {
        if (uri == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Sicherung einspielen?")
                .setMessage("Protokolle aus der Sicherung werden übernommen. Protokolle, die es auf diesem Gerät schon gibt, werden durch den Stand der Sicherung ersetzt.")
                .setPositiveButton("Einspielen", (d, w) -> {
                    final String[] meldung = new String[1];
                    Bilder.imHintergrund(() -> {
                        try {
                            int n = Sicherung.einspielen(this, uri);
                            meldung[0] = "Sicherung eingespielt (" + n + " Dateien).";
                        } catch (Exception e) {
                            meldung[0] = "Einspielen fehlgeschlagen: " + e.getMessage();
                        }
                    }, () -> {
                        Toast.makeText(this, meldung[0], Toast.LENGTH_LONG).show();
                        aufbauen();
                    });
                })
                .setNegativeButton("Abbrechen", null)
                .show();
    }
}
