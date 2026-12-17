package de.olidoh.easyovertaken;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import de.olidoh.easyovertaken.model.Protokoll;
import de.olidoh.easyovertaken.model.ProtokollStore;
import de.olidoh.easyovertaken.sync.Abgleich;
import de.olidoh.easyovertaken.sync.Speicher;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class AbgleichTest {

    /** Cloud-Ordner im Speicher, mit Staenden wie ein echter Dienst. */
    static final class Cloud implements Speicher {
        final Map<String, byte[]> dateien = new HashMap<>();
        final Map<String, Integer> staende = new HashMap<>();

        @Override public Datei lesen(String pfad) {
            byte[] d = dateien.get(pfad);
            return d == null ? null : new Datei(d, String.valueOf(staende.get(pfad)));
        }
        @Override public void schreiben(String pfad, byte[] daten, String mime) {
            dateien.put(pfad, daten);
            staende.merge(pfad, 1, Integer::sum);
        }
        @Override public void schreibenWenn(String pfad, byte[] daten, String stand) throws KonfliktException {
            String jetzt = dateien.containsKey(pfad) ? String.valueOf(staende.get(pfad)) : null;
            if (stand == null ? jetzt != null : !stand.equals(jetzt)) throw new KonfliktException();
            schreiben(pfad, daten, null);
        }
        @Override public void pruefen() {}
    }

    @Test
    public void hochHerunterUndLoeschen() throws Exception {
        Context ctx = ApplicationProvider.getApplicationContext();
        ProtokollStore store = new ProtokollStore(ctx);
        Cloud cloud = new Cloud();

        Protokoll p = Protokoll.neu(Protokoll.UEBERGABE);
        p.liegenschaft = "Musterstraße 12";
        p.raeume.get(0).fotos.add("foto_1.jpg");
        store.speichern(p);
        try (FileOutputStream out = new FileOutputStream(store.datei(p.id, "foto_1.jpg"))) {
            out.write(new byte[]{1, 2, 3});
        }

        Abgleich.Ergebnis e = new Abgleich(ctx).ausfuehren(cloud);
        assertNull(e.fehler, e.fehler);
        assertEquals(1, e.hoch);
        assertNotNull(cloud.dateien.get("protokolle/" + p.id + "/protokoll.json"));
        assertNotNull(cloud.dateien.get("protokolle/" + p.id + "/foto_1.jpg"));
        assertNotNull(cloud.dateien.get("index.json"));

        // zweiter Lauf: nichts zu tun
        e = new Abgleich(ctx).ausfuehren(cloud);
        assertEquals("Alles aktuell", e.text());

        // anderes Geraet: lokal fehlt das Protokoll -> wird geholt, samt Foto, mit gleichem Stand
        long stand = p.geaendert;
        store.loeschenOhneVermerk(p.id);
        e = new Abgleich(ctx).ausfuehren(cloud);
        assertEquals(1, e.runter);
        Protokoll geholt = store.laden(p.id);
        assertNotNull(geholt);
        assertEquals(stand, geholt.geaendert);
        assertTrue(store.datei(p.id, "foto_1.jpg").isFile());

        // loeschen -> Loeschvermerk in der Cloud
        store.loeschen(p.id);
        e = new Abgleich(ctx).ausfuehren(cloud);
        assertEquals(1, e.geloescht);
        JSONObject idx = new JSONObject(new String(cloud.dateien.get("index.json"), StandardCharsets.UTF_8));
        assertTrue(idx.getJSONObject("protokolle").getJSONObject(p.id).optLong("geloescht") > 0);
        assertFalse(new File(store.basis(), p.id + "/protokoll.json").isFile());

        // Loeschvermerk aus der Cloud entfernt ein noch vorhandenes, aelteres Protokoll
        Protokoll q = Protokoll.neu(Protokoll.ABNAHME);
        q.id = p.id;
        q.geaendert = 1;
        store.speichernWieGeladen(q);
        e = new Abgleich(ctx).ausfuehren(cloud);
        assertNull(store.laden(p.id));
    }
}
