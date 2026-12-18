package de.olidoh.easyovertaken;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import de.olidoh.easyovertaken.mail.MailVersand;
import de.olidoh.easyovertaken.mail.Nachricht;
import de.olidoh.easyovertaken.model.Protokoll;
import de.olidoh.easyovertaken.model.ProtokollStore;
import de.olidoh.easyovertaken.model.Teilnehmer;
import de.olidoh.easyovertaken.pdf.PdfBericht;
import de.olidoh.easyovertaken.seiten.AbschlussSeite;
import de.olidoh.easyovertaken.seiten.KopfdatenSeite;
import de.olidoh.easyovertaken.seiten.RaeumeSeite;
import de.olidoh.easyovertaken.seiten.SchluesselSeite;
import de.olidoh.easyovertaken.seiten.ZaehlerSeite;
import de.olidoh.easyovertaken.ui.Ui;
import de.olidoh.easyovertaken.util.Bilder;
import de.olidoh.easyovertaken.util.Rand;

/** Ein Protokoll bearbeiten: Reiter Kopfdaten, Raeume, Zaehler, Schluessel, Abschluss. */
public class ProtokollActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "id";
    public static final int TAB_KOPF = 0, TAB_RAEUME = 1, TAB_ZAEHLER = 2, TAB_SCHLUESSEL = 3, TAB_ABSCHLUSS = 4;
    private static final String[] TABS = {"Kopfdaten", "Räume", "Zähler", "Schlüssel", "Abschluss"};

    private ProtokollStore store;
    private Protokoll p;
    private LinearLayout inhalt;
    private NestedScrollView scroll;
    private MaterialToolbar toolbar;
    private TabLayout tabs;
    private int tab = TAB_KOPF;
    /** Gewaehlter Raum auf dem Reiter Raeume. */
    public int raumIndex = 0;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable speichern = this::jetztSpeichern;
    /** Nur wirklich geaenderte Protokolle speichern (sonst wuerde jedes Ansehen einen neuen Stand erzeugen). */
    private boolean geaendertFlag;

    // Foto, das gerade in der Kamera-App aufgenommen wird
    private String fotoZiel;
    private String fotoDatei;
    // Teilnehmer, der gerade unterschreibt
    private int unterschriftIndex = -1;
    private String unterschriftDatei;

    private final ActivityResultLauncher<Uri> kamera =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), this::fotoFertig);
    private Runnable nachStandortFreigabe;
    private final ActivityResultLauncher<String[]> standortFreigabe =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), r -> {
                Runnable n = nachStandortFreigabe;
                nachStandortFreigabe = null;
                if (r.containsValue(Boolean.TRUE) && n != null) n.run();
                else Toast.makeText(this, "Ohne Standortfreigabe bitte die Adresse eintippen", Toast.LENGTH_LONG).show();
            });

    /** Fuehrt aus, sobald die Standortfreigabe vorliegt (fragt bei Bedarf nach). */
    public void mitStandort(Runnable r) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            r.run();
            return;
        }
        nachStandortFreigabe = r;
        standortFreigabe.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
    }

    private final ActivityResultLauncher<Intent> unterschrift =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> unterschriftFertig(r.getResultCode() == RESULT_OK));

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_protokoll);
        store = new ProtokollStore(this);
        p = store.laden(getIntent().getStringExtra(EXTRA_ID));
        if (p == null) {
            Toast.makeText(this, "Protokoll nicht gefunden", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if (state != null) {
            tab = state.getInt("tab", TAB_KOPF);
            raumIndex = state.getInt("raum", 0);
            fotoZiel = state.getString("fotoZiel");
            fotoDatei = state.getString("fotoDatei");
            unterschriftIndex = state.getInt("unterschriftIndex", -1);
            unterschriftDatei = state.getString("unterschriftDatei");
        }
        inhalt = findViewById(R.id.inhalt);
        scroll = findViewById(R.id.scroll);
        toolbar = findViewById(R.id.toolbar);
        tabs = findViewById(R.id.tabs);
        Rand.anwenden(this, findViewById(R.id.kopf), scroll);

        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.setNavigationContentDescription("Zurück");
        toolbar.inflateMenu(R.menu.menu_protokoll);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.aktion_pdf) {
                pdf(false);
                return true;
            }
            if (item.getItemId() == R.id.aktion_loeschen) {
                loeschen();
                return true;
            }
            return false;
        });
        titelSetzen();

        for (String t : TABS) tabs.addTab(tabs.newTab().setText(t));
        TabLayout.Tab start = tabs.getTabAt(tab);
        if (start != null) start.select();
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab t) {
                jetztSpeichern();
                tab = t.getPosition();
                zeichnen(false);
            }
            @Override public void onTabUnselected(TabLayout.Tab t) {}
            @Override public void onTabReselected(TabLayout.Tab t) {}
        });
        zeichnen(false);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", tab);
        out.putInt("raum", raumIndex);
        out.putString("fotoZiel", fotoZiel);
        out.putString("fotoDatei", fotoDatei);
        out.putInt("unterschriftIndex", unterschriftIndex);
        out.putString("unterschriftDatei", unterschriftDatei);
    }

    @Override
    protected void onPause() {
        super.onPause();
        jetztSpeichern();
    }

    public Protokoll p() {
        return p;
    }

    public ProtokollStore store() {
        return store;
    }

    public void titelSetzen() {
        toolbar.setTitle(p.artText() + " · " + p.titel());
    }

    /** Nach jeder Eingabe: kurz warten, dann speichern. */
    public void geaendert() {
        geaendertFlag = true;
        handler.removeCallbacks(speichern);
        handler.postDelayed(speichern, 700);
    }

    private void jetztSpeichern() {
        handler.removeCallbacks(speichern);
        if (p != null && geaendertFlag) store.speichern(p);
        geaendertFlag = false;
    }

    /** Aenderung sofort speichern. */
    private void sofortSpeichern() {
        geaendertFlag = true;
        jetztSpeichern();
    }

    public void zuTab(int t) {
        TabLayout.Tab x = tabs.getTabAt(t);
        if (x != null) x.select();
        scroll.post(() -> scroll.scrollTo(0, 0));
    }

    /** Aktuellen Reiter neu aufbauen; mitScroll = Scrollposition behalten. */
    public void zeichnen(boolean mitScroll) {
        final int y = mitScroll ? scroll.getScrollY() : 0;
        inhalt.removeAllViews();
        LinearLayout seite = Ui.vertikal(this, 0);
        inhalt.addView(seite, Ui.breit());
        switch (tab) {
            case TAB_RAEUME: new RaeumeSeite(this).bauen(seite); break;
            case TAB_ZAEHLER: new ZaehlerSeite(this).bauen(seite); break;
            case TAB_SCHLUESSEL: new SchluesselSeite(this).bauen(seite); break;
            case TAB_ABSCHLUSS: new AbschlussSeite(this).bauen(seite); break;
            default: new KopfdatenSeite(this).bauen(seite); break;
        }
        if (p.istAbgeschlossen()) {
            Ui.aktivieren(seite, false);
            inhalt.addView(abgeschlossenHinweis(), 0, Ui.breit());
        }
        scroll.post(() -> scroll.scrollTo(0, y));
    }

    private View abgeschlossenHinweis() {
        LinearLayout k = Ui.karte(inhalt, "Abgeschlossen");
        Ui.hinweis(k, "Dieses Protokoll ist abgeschlossen und versendet. Zum Ändern wieder öffnen – danach sollten alle erneut unterschreiben.");
        Ui.zeile(k,
                Ui.knopfTonal(this, "Erneut senden", R.drawable.ic_send, v -> pdf(true)),
                Ui.knopfRahmen(this, "Wieder öffnen", 0, v -> {
                    p.status = Protokoll.ENTWURF;
                    sofortSpeichern();
                    zeichnen(true);
                }));
        View karte = (View) k.getParent();
        inhalt.removeView(karte);
        return karte;
    }

    // ---------------------------------------------------------------- Fotos

    /** Liste, zu der ein Foto gehoert. Schluessel: raum:i, bauteil:i:j, zaehler:i, schluessel, sonstiges */
    private List<String> fotoListe(String ziel) {
        try {
            String[] t = ziel.split(":");
            switch (t[0]) {
                case "raum": return p.raeume.get(Integer.parseInt(t[1])).fotos;
                case "bauteil": return p.raeume.get(Integer.parseInt(t[1])).bauteile.get(Integer.parseInt(t[2])).fotos;
                case "zaehler": return p.zaehler.get(Integer.parseInt(t[1])).fotos;
                case "schluessel": return p.schluesselFotos;
                case "sonstiges": return p.sonstigesFotos;
                default: return null;
            }
        } catch (RuntimeException e) {
            return null;
        }
    }

    public void fotoAufnehmen(String ziel) {
        String name = "foto_" + System.currentTimeMillis() + ".jpg";
        File f = store.datei(p.id, name);
        fotoZiel = ziel;
        fotoDatei = name;
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", f);
        try {
            kamera.launch(uri);
        } catch (ActivityNotFoundException e) {
            fotoZiel = null;
            Toast.makeText(this, "Keine Kamera-App gefunden", Toast.LENGTH_LONG).show();
        }
    }

    private void fotoFertig(Boolean ok) {
        if (fotoDatei == null || fotoZiel == null) return;
        File f = store.datei(p.id, fotoDatei);
        List<String> liste = fotoListe(fotoZiel);
        String name = fotoDatei;
        fotoZiel = null;
        fotoDatei = null;
        if (!Boolean.TRUE.equals(ok) || !f.isFile() || f.length() == 0 || liste == null) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
            return;
        }
        Bilder.imHintergrund(() -> Bilder.aufbereiten(f), () -> {
            liste.add(name);
            sofortSpeichern();
            zeichnen(true);
        });
    }

    /** Waagerechte Leiste mit Vorschaubildern und Kamera-Knopf. */
    public void fotoLeiste(ViewGroup parent, List<String> fotos, String ziel) {
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.horizontal(this, 8);
        hs.addView(row);
        int g = Ui.dp(this, 72);
        for (String name : new ArrayList<>(fotos)) {
            File f = store.datei(p.id, name);
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setClipToOutline(true);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(Ui.dp(this, 8));
            bg.setColor(Ui.farbe(parent, com.google.android.material.R.attr.colorSurfaceContainerHighest));
            iv.setBackground(bg);
            iv.setContentDescription("Foto ansehen, lange drücken zum Löschen");
            Bilder.vorschau(iv, f);
            iv.setOnClickListener(v -> ansehen(f, "image/jpeg"));
            iv.setOnLongClickListener(v -> {
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Foto löschen?")
                        .setPositiveButton("Löschen", (d, w) -> {
                            fotos.remove(name);
                            //noinspection ResultOfMethodCallIgnored
                            f.delete();
                            sofortSpeichern();
                            zeichnen(true);
                        })
                        .setNegativeButton("Abbrechen", null)
                        .show();
                return true;
            });
            row.addView(iv, new LinearLayout.LayoutParams(g, g));
        }
        com.google.android.material.button.MaterialButton add = Ui.knopfTonal(this, fotos.isEmpty() ? "Foto aufnehmen" : "", R.drawable.ic_photo_camera, v -> fotoAufnehmen(ziel));
        add.setContentDescription("Foto aufnehmen");
        if (!fotos.isEmpty()) {
            add.setIconPadding(0);
            add.setMinWidth(g);
            add.setMinimumWidth(g);
            row.addView(add, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, g));
        } else {
            row.addView(add, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        parent.addView(hs, Ui.breit());
    }

    public void ansehen(File f, String mime) {
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", f);
        Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Keine App zum Anzeigen gefunden", Toast.LENGTH_LONG).show();
        }
    }

    // ---------------------------------------------------------------- Unterschrift

    public void unterschreiben(int index) {
        Teilnehmer t = p.teilnehmer.get(index);
        if (t.name.isEmpty()) {
            Toast.makeText(this, "Bitte zuerst unter Kopfdaten den Namen eintragen", Toast.LENGTH_LONG).show();
            return;
        }
        unterschriftIndex = index;
        unterschriftDatei = "unterschrift_" + index + "_" + System.currentTimeMillis() + ".png";
        Intent i = new Intent(this, UnterschriftActivity.class)
                .putExtra(UnterschriftActivity.EXTRA_DATEI, store.datei(p.id, unterschriftDatei).getAbsolutePath())
                .putExtra(UnterschriftActivity.EXTRA_TITEL, t.rolle + " · " + t.name);
        unterschrift.launch(i);
    }

    private void unterschriftFertig(boolean ok) {
        if (unterschriftIndex < 0 || unterschriftIndex >= p.teilnehmer.size() || unterschriftDatei == null) return;
        if (ok) {
            Teilnehmer t = p.teilnehmer.get(unterschriftIndex);
            if (t.hatUnterschrieben()) {
                //noinspection ResultOfMethodCallIgnored
                store.datei(p.id, t.unterschrift).delete();
            }
            t.unterschrift = unterschriftDatei;
            t.unterschriftZeit = System.currentTimeMillis();
            sofortSpeichern();
        }
        unterschriftIndex = -1;
        unterschriftDatei = null;
        zeichnen(true);
    }

    // ---------------------------------------------------------------- PDF und Versand

    public void pdf(boolean senden) {
        jetztSpeichern();
        Toast.makeText(this, "PDF wird erstellt …", Toast.LENGTH_SHORT).show();
        final File[] ergebnis = new File[1];
        final String[] fehler = new String[1];
        Bilder.imHintergrund(() -> {
            try {
                ergebnis[0] = PdfBericht.erstellen(this, p, store);
            } catch (Exception e) {
                fehler[0] = e.getMessage();
            }
        }, () -> {
            if (ergebnis[0] == null) {
                Toast.makeText(this, "PDF fehlgeschlagen: " + fehler[0], Toast.LENGTH_LONG).show();
                return;
            }
            if (senden) senden(ergebnis[0]);
            else ansehen(ergebnis[0], "application/pdf");
        });
    }

    public List<String> empfaenger() {
        List<String> l = new ArrayList<>();
        for (Teilnehmer t : p.teilnehmer) if (t.email.contains("@") && !l.contains(t.email)) l.add(t.email);
        for (String s : p.weitereEmpfaenger.split("[,;\\s]+")) if (s.contains("@") && !l.contains(s)) l.add(s);
        return l;
    }

    private String betreff() {
        return "Protokoll " + p.artText() + " – " + p.titel() + " – " + p.datum;
    }

    private String mailText() {
        return "Guten Tag,\n\nanbei das " + p.artText() + "protokoll für " + p.titel()
                + (p.mieteinheit.isEmpty() ? "" : ", " + p.mieteinheit) + " vom " + p.datum + ".\n\nMit freundlichen Grüßen";
    }

    /** Direkt senden (Microsoft 365 / SMTP), wenn eingerichtet und Empfaenger bekannt; sonst ueber eine Mail-App. */
    private void senden(File pdf) {
        List<String> an = empfaenger();
        if (!MailVersand.direkt(this)) {
            ueberApp(pdf);
            return;
        }
        if (!MailVersand.passt(this, pdf)) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("PDF zu groß für den Direktversand")
                    .setMessage(String.format(java.util.Locale.GERMANY,
                            "Das Protokoll ist %.1f MB groß. Microsoft 365 nimmt beim direkten Versand höchstens 3 MB an. "
                                    + "Über eine Mail-App (z. B. Outlook) senden?", pdf.length() / 1048576.0))
                    .setPositiveButton("Mail-App öffnen", (d, w) -> ueberApp(pdf))
                    .setNegativeButton("Abbrechen", null)
                    .show();
            return;
        }
        if (an.isEmpty()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Keine Empfänger")
                    .setMessage("Bei den Teilnehmenden oder unter „Weitere Empfänger“ ist keine E-Mail-Adresse eingetragen. "
                            + "Über eine Mail-App senden und Empfänger dort eingeben?")
                    .setPositiveButton("Mail-App öffnen", (d, w) -> ueberApp(pdf))
                    .setNegativeButton("Abbrechen", null)
                    .show();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Protokoll senden?")
                .setMessage("An: " + String.join(", ", an) + "\nVon: " + MailVersand.absender(this) + "\nAnhang: " + pdf.getName())
                .setPositiveButton("Senden", (d, w) -> direktSenden(pdf, an))
                .setNeutralButton("Mail-App", (d, w) -> ueberApp(pdf))
                .setNegativeButton("Abbrechen", null)
                .show();
    }

    private void direktSenden(File pdf, List<String> an) {
        Toast.makeText(this, "Protokoll wird gesendet …", Toast.LENGTH_SHORT).show();
        Nachricht n = new Nachricht(an, betreff(), mailText(), pdf);
        final String[] fehler = new String[1];
        Bilder.imHintergrund(() -> {
            try {
                MailVersand.senden(getApplicationContext(), n);
            } catch (Exception e) {
                fehler[0] = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            }
        }, () -> {
            if (isFinishing() || isDestroyed()) {
                if (fehler[0] == null) Toast.makeText(getApplicationContext(), "Protokoll gesendet", Toast.LENGTH_SHORT).show();
                return;
            }
            if (fehler[0] == null) {
                Toast.makeText(this, "Protokoll gesendet an " + String.join(", ", an), Toast.LENGTH_LONG).show();
                return;
            }
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Senden fehlgeschlagen")
                    .setMessage(fehler[0])
                    .setPositiveButton("Über Mail-App senden", (d, w) -> ueberApp(pdf))
                    .setNeutralButton("Erneut versuchen", (d, w) -> direktSenden(pdf, an))
                    .setNegativeButton("Schließen", null)
                    .show();
        });
    }

    private void ueberApp(File pdf) {
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", pdf);
        Intent i = new Intent(Intent.ACTION_SEND)
                .setType("application/pdf")
                .putExtra(Intent.EXTRA_EMAIL, empfaenger().toArray(new String[0]))
                .putExtra(Intent.EXTRA_SUBJECT, betreff())
                .putExtra(Intent.EXTRA_TEXT, mailText())
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(i, "Protokoll senden"));
    }

    /** Abschliessen: pruefen, Status setzen, PDF erzeugen und senden. */
    public void abschliessen() {
        if (!p.alleHabenUnterschrieben()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Unterschriften fehlen")
                    .setMessage("Noch nicht alle Teilnehmenden haben unterschrieben. Trotzdem abschließen und senden?")
                    .setPositiveButton("Trotzdem senden", (d, w) -> abschliessenOhneFrage())
                    .setNegativeButton("Abbrechen", null)
                    .show();
            return;
        }
        abschliessenOhneFrage();
    }

    private void abschliessenOhneFrage() {
        p.status = Protokoll.ABGESCHLOSSEN;
        sofortSpeichern();
        zeichnen(false);
        pdf(true);
    }

    private void loeschen() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Protokoll löschen?")
                .setMessage("Das Protokoll mit allen Fotos und Unterschriften wird von diesem Gerät gelöscht.")
                .setPositiveButton("Löschen", (d, w) -> {
                    handler.removeCallbacks(speichern);
                    store.loeschen(p.id);
                    p = null;
                    finish();
                })
                .setNegativeButton("Abbrechen", null)
                .show();
    }
}
