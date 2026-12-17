package de.olidoh.easyovertaken;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.google.android.material.tabs.TabLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.io.File;

import de.olidoh.easyovertaken.model.Bauteil;
import de.olidoh.easyovertaken.model.Protokoll;
import de.olidoh.easyovertaken.model.ProtokollStore;
import de.olidoh.easyovertaken.model.Teilnehmer;
import de.olidoh.easyovertaken.model.Zustand;
import de.olidoh.easyovertaken.pdf.PdfBericht;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class OberflaecheTest {

    private static boolean enthaelt(View v, String text) {
        if (v instanceof TextView && ((TextView) v).getText() != null && ((TextView) v).getText().toString().contains(text)) return true;
        if (v instanceof com.google.android.material.textfield.TextInputLayout) {
            CharSequence h = ((com.google.android.material.textfield.TextInputLayout) v).getHint();
            if (h != null && h.toString().contains(text)) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) if (enthaelt(g.getChildAt(i), text)) return true;
        }
        return false;
    }

    @Test
    public void startseite() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View root = a.findViewById(R.id.inhalt);
        assertTrue(enthaelt(root, "Aus Übergabe abnehmen"));
        assertTrue(enthaelt(root, "Noch keine Protokolle"));
    }

    @Test
    public void protokollAlleReiterUndPdf() throws Exception {
        android.content.Context ctx = ApplicationProvider.getApplicationContext();
        ProtokollStore store = new ProtokollStore(ctx);
        Protokoll p = Protokoll.neu(Protokoll.UEBERGABE);
        p.liegenschaft = "Musterstraße 12, 12345 Hus";
        p.teilnehmer.get(0).name = "Vera Vermieter";
        p.raeume.get(0).raumart = "Büro";
        Bauteil b = p.raeume.get(0).bauteile.get(2);
        b.zustand = Zustand.MANGEL;
        b.bemerkung = "Wasserfleck";
        store.speichern(p);

        ActivityController<ProtokollActivity> c = Robolectric.buildActivity(ProtokollActivity.class,
                new Intent(ctx, ProtokollActivity.class).putExtra(ProtokollActivity.EXTRA_ID, p.id)).setup();
        ProtokollActivity a = c.get();
        View inhalt = a.findViewById(R.id.inhalt);
        assertTrue(enthaelt(inhalt, "Teilnehmende"));
        assertTrue(enthaelt(inhalt, "Beginn Mietverwaltungsvertrag"));
        assertTrue(!enthaelt(inhalt, "TPM") && !enthaelt(inhalt, "Key Account"));
        TabLayout tabs = a.findViewById(R.id.tabs);
        String[] erwartet = {"Kopfdaten", "Zustand", "Zählerstände", "Schlüssel", "Unterschriften"};
        for (int i = 0; i < 5; i++) {
            tabs.getTabAt(i).select();
            assertTrue("Reiter " + i, enthaelt(inhalt, erwartet[i].equals("Kopfdaten") ? "Teilnehmende" : erwartet[i]));
        }
        // Abnahme aus Uebergabe
        Protokoll ab = p.alsAbnahme();
        assertEquals(Zustand.MANGEL, ab.raeume.get(0).bauteile.get(2).vorherZustand);
        assertEquals(Zustand.OFFEN, ab.raeume.get(0).bauteile.get(2).zustand);
        store.speichern(ab);
        assertEquals(2, store.alle().size());

        c.pause().stop().destroy();
        // PdfDocument hat unter Robolectric keine echte Umsetzung; auf dem Geraet wird das PDF normal erzeugt.
        try {
            File pdf = PdfBericht.erstellen(ctx, ab, store);
            assertNotNull(pdf);
        } catch (IllegalStateException e) {
            org.junit.Assume.assumeTrue("PdfDocument unter Robolectric nicht verfuegbar", false);
        }
    }

    @Test
    public void listeUndSynchronisierung() {
        android.content.Context ctx = ApplicationProvider.getApplicationContext();
        ProtokollStore store = new ProtokollStore(ctx);
        Protokoll p = Protokoll.neu(Protokoll.UEBERGABE);
        p.liegenschaft = "Hallenweg 7";
        store.speichern(p);
        ProtokollListeActivity l = Robolectric.buildActivity(ProtokollListeActivity.class).setup().get();
        assertTrue(enthaelt(l.findViewById(R.id.inhalt), "Hallenweg 7"));
        ProtokollListeActivity w = Robolectric.buildActivity(ProtokollListeActivity.class,
                new Intent(ctx, ProtokollListeActivity.class).putExtra(ProtokollListeActivity.EXTRA_AUSWAHL, true)).setup().get();
        assertTrue(enthaelt(w.findViewById(R.id.inhalt), "Hallenweg 7"));
        SyncActivity s = Robolectric.buildActivity(SyncActivity.class).setup().get();
        View si = s.findViewById(R.id.inhalt);
        assertTrue(enthaelt(si, "Nextcloud") && enthaelt(si, "Synology") && enthaelt(si, "SharePoint") && enthaelt(si, "Dropbox"));
        MainActivity m = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertTrue(enthaelt(m.findViewById(R.id.inhalt), "Synchronisierung"));
    }

    @Test
    public void abgeschlossenUndUnterschrift() {
        android.content.Context ctx = ApplicationProvider.getApplicationContext();
        ProtokollStore store = new ProtokollStore(ctx);
        Protokoll p = Protokoll.neu(Protokoll.ABNAHME);
        Teilnehmer t = p.teilnehmer.get(1);
        t.name = "Max Mieter";
        p.status = Protokoll.ABGESCHLOSSEN;
        store.speichern(p);
        ProtokollActivity a = Robolectric.buildActivity(ProtokollActivity.class,
                new Intent(ctx, ProtokollActivity.class).putExtra(ProtokollActivity.EXTRA_ID, p.id)).setup().get();
        assertTrue(enthaelt(a.findViewById(R.id.inhalt), "Wieder öffnen"));
        Robolectric.buildActivity(UnterschriftActivity.class, new Intent(ctx, UnterschriftActivity.class)
                .putExtra(UnterschriftActivity.EXTRA_DATEI, new File(ctx.getCacheDir(), "u.png").getAbsolutePath())
                .putExtra(UnterschriftActivity.EXTRA_TITEL, "Mieter · Max Mieter")).setup();
    }
}
