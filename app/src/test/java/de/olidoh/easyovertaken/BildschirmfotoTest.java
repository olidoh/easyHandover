package de.olidoh.easyovertaken;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;

import com.google.android.material.tabs.TabLayout;

import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

import de.olidoh.easyovertaken.model.Bauteil;
import de.olidoh.easyovertaken.model.Protokoll;
import de.olidoh.easyovertaken.model.ProtokollStore;
import de.olidoh.easyovertaken.model.Raum;
import de.olidoh.easyovertaken.model.Schluessel;
import de.olidoh.easyovertaken.model.Teilnehmer;
import de.olidoh.easyovertaken.model.Zaehler;
import de.olidoh.easyovertaken.model.Zustand;

/**
 * Erzeugt Bildschirmfotos der echten Oberflaeche mit Beispieldaten (fuer Anleitung und Store-Eintrag).
 * Laeuft nur mit -Pbildschirmfotos; Ausgabe in bildschirmfotos/ im Projektordner.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
public class BildschirmfotoTest {

    private File ziel;

    @Before
    public void vorbereiten() {
        Assume.assumeTrue("nur mit -Pbildschirmfotos", "ja".equals(System.getProperty("bildschirmfotos")));
        ziel = new File(System.getProperty("bildschirmfotos.ziel", "bildschirmfotos"));
        ziel.mkdirs();
    }

    private void foto(Activity a, String name) throws Exception {
        ShadowLooper.idleMainLooper();
        // Vorschaubilder werden im Hintergrund geladen
        Thread.sleep(1500);
        ShadowLooper.idleMainLooper();
        View v = a.getWindow().getDecorView();
        int w = 1233, h = 2673; // 411 x 891 dp bei xxhdpi (3x)
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(Color.WHITE);
        v.draw(c);
        try (FileOutputStream o = new FileOutputStream(new File(ziel, name + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
        }
    }

    private static void unterschrift(File f, boolean schwung) throws Exception {
        Bitmap b = Bitmap.createBitmap(900, 300, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(7);
        p.setColor(Color.rgb(20, 30, 80));
        Path pa = new Path();
        pa.moveTo(60, 200);
        if (schwung) {
            pa.cubicTo(160, 40, 220, 260, 320, 140);
            pa.cubicTo(400, 60, 460, 240, 560, 150);
            pa.cubicTo(640, 90, 720, 200, 840, 120);
        } else {
            pa.cubicTo(120, 80, 200, 80, 260, 200);
            pa.lineTo(380, 90);
            pa.cubicTo(460, 260, 560, 60, 660, 180);
            pa.lineTo(820, 140);
        }
        c.drawPath(pa, p);
        f.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(f)) {
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
        }
    }

    /** Musterfoto (mit tools/musterfotos_erzeugen.py gezeichnet, keine echten Fotos) ins Protokoll legen. */
    private static String musterfoto(ProtokollStore store, Protokoll p, String name) throws Exception {
        File f = store.datei(p.id, name);
        f.getParentFile().mkdirs();
        try (java.io.InputStream in = BildschirmfotoTest.class.getResourceAsStream("/musterfotos/" + name);
             FileOutputStream o = new FileOutputStream(f)) {
            byte[] b = new byte[8192];
            int r;
            while ((r = in.read(b)) > 0) o.write(b, 0, r);
        }
        return name;
    }

    private static Protokoll beispiel(ProtokollStore store) throws Exception {
        Protokoll p = Protokoll.neu(Protokoll.UEBERGABE);
        p.liegenschaft = "Musterweg 12, 47051 Duisburg";
        p.mieteinheit = "1. OG links, 3 Zimmer";
        p.flaeche = "78,5";
        p.mieter = "Max Mustermann";
        p.kunde = "Max Mustermann";
        p.kunde2 = "Erika Mustermann";
        p.mvBeginn = "01.01.2027";
        Teilnehmer v = p.teilnehmer.get(0);
        v.name = "Anna Beispiel";
        v.email = "anna.beispiel@example.de";
        Teilnehmer m = p.teilnehmer.get(1);
        m.name = "Max Mustermann";
        m.email = "max.mustermann@example.de";

        Raum wz = p.raeume.get(0);
        wz.raumart = "Wohnzimmer";
        for (Bauteil b : wz.bauteile) b.zustand = Zustand.OK;
        wz.bauteile.get(1).zustand = Zustand.MANGEL;
        wz.bauteile.get(1).bemerkung = "Dübellöcher neben dem Fenster";
        wz.bauteile.get(1).fotos.add(musterfoto(store, p, "wand_duebel.jpg"));
        Raum k = Raum.neu();
        k.raumart = "Küche";
        for (Bauteil b : k.bauteile) b.zustand = Zustand.OK;
        p.raeume.add(k);
        Raum bad = Raum.neu();
        bad.raumart = "Bad";
        for (Bauteil b : bad.bauteile) b.zustand = Zustand.OK;
        bad.bauteile.get(1).zustand = Zustand.MANGEL;
        bad.bauteile.get(1).bemerkung = "Fliese am Waschbecken gesprungen";
        bad.bauteile.get(1).fotos.add(musterfoto(store, p, "fliese_riss.jpg"));
        p.raeume.add(bad);

        p.zaehler.get(0).nummer = "1ESY1160123456";
        p.zaehler.get(0).stand = "12.345,6";
        p.zaehler.get(0).fotos.add(musterfoto(store, p, "stromzaehler.jpg"));
        p.zaehler.get(1).nummer = "W-778812";
        p.zaehler.get(1).stand = "312,48";
        Zaehler wae = new Zaehler("Wärme");
        wae.nummer = "HKV-0042";
        wae.stand = "1.024";
        p.zaehler.add(wae);

        Schluessel s1 = new Schluessel();
        s1.bezeichnung = "Haustür / Wohnung";
        s1.nummer = "Z-12";
        s1.anzahl = 3;
        Schluessel s2 = new Schluessel();
        s2.bezeichnung = "Briefkasten";
        s2.anzahl = 2;
        p.schluessel.add(s1);
        p.schluessel.add(s2);
        p.schluesselFotos.add(musterfoto(store, p, "schluessel.jpg"));
        store.speichern(p);
        return p;
    }

    @Test
    public void bildschirmfotos() throws Exception {
        Context ctx = ApplicationProvider.getApplicationContext();
        ProtokollStore store = new ProtokollStore(ctx);
        Protokoll p = beispiel(store);
        Protokoll fertig = Protokoll.neu(Protokoll.ABNAHME);
        fertig.liegenschaft = "Hallenweg 7, 47057 Duisburg";
        fertig.mieteinheit = "Lagerhalle 2";
        fertig.datum = "12.12.2026";
        fertig.status = Protokoll.ABGESCHLOSSEN;
        store.speichern(fertig);

        foto(Robolectric.buildActivity(MainActivity.class).setup().get(), "01_start");

        Intent i = new Intent(ctx, ProtokollActivity.class).putExtra(ProtokollActivity.EXTRA_ID, p.id);
        ProtokollActivity a = Robolectric.buildActivity(ProtokollActivity.class, i).setup().get();
        TabLayout tabs = a.findViewById(R.id.tabs);
        String[] namen = {"02_kopfdaten", "03_raeume", "04_zaehler", "05_schluessel"};
        for (int t = 0; t < 4; t++) {
            tabs.getTabAt(t).select();
            if (t == 3) {
                // Schluessel: etwas nach unten, damit die Schluesselfotos zu sehen sind
                ShadowLooper.idleMainLooper();
                View sc = a.findViewById(R.id.scroll);
                foto(a, "tmp");
                sc.scrollTo(0, (int) (230 * a.getResources().getDisplayMetrics().density));
                new File(ziel, "tmp.png").delete();
            }
            foto(a, namen[t]);
        }

        // Abschluss mit Unterschriften
        for (int t = 0; t < 2; t++) {
            Teilnehmer tn = p.teilnehmer.get(t);
            tn.unterschrift = "unterschrift_" + t + ".png";
            tn.unterschriftZeit = System.currentTimeMillis();
            unterschrift(store.datei(p.id, tn.unterschrift), t == 0);
        }
        store.speichern(p);
        ProtokollActivity ab = Robolectric.buildActivity(ProtokollActivity.class, i).setup().get();
        ((TabLayout) ab.findViewById(R.id.tabs)).getTabAt(4).select();
        foto(ab, "06_abschluss");

        foto(Robolectric.buildActivity(ProtokollListeActivity.class).setup().get(), "07_liste");
        foto(Robolectric.buildActivity(MailActivity.class).setup().get(), "08_mail");
        foto(Robolectric.buildActivity(SyncActivity.class).setup().get(), "09_sync");
    }
}
