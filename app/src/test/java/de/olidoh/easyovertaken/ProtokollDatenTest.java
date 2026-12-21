package de.olidoh.easyovertaken;

import static org.junit.Assert.assertEquals;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import de.olidoh.easyovertaken.model.Protokoll;

/** Kopfdaten: Mietparteien und neue Adresse, Uebernahme aelterer Protokolle. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class ProtokollDatenTest {

    @Test
    public void altesProtokollWirdUebernommen() throws Exception {
        JSONObject alt = new JSONObject()
                .put("kunde", "Muster GmbH")
                .put("bundesland", "Nordrhein-Westfalen")
                .put("stadt", "Duisburg")
                .put("adresse", "Musterweg 1");
        Protokoll p = Protokoll.fromJson(alt);
        assertEquals("Muster GmbH", p.kunde);
        assertEquals("Musterweg 1", p.neuStrasse);
        assertEquals("Duisburg", p.neuOrt);
        assertEquals("Musterweg 1, Duisburg", p.neueAdresse());
    }

    @Test
    public void neueFelderBleibenErhalten() throws Exception {
        Protokoll p = new Protokoll();
        p.kunde = "Anna Muster";
        p.kunde2 = "Bert Muster";
        p.kunde3 = "Clara Muster";
        p.freitextUeberschrift = "Hausordnung";
        p.freitext = "Ruhezeiten 22–6 Uhr.\nTreppenhaus im Wechsel reinigen.";
        p.neuStrasse = "Hauptstr. 5";
        p.neuPlz = "6020";
        p.neuOrt = "Innsbruck";
        p.neuLand = "Österreich";
        Protokoll q = Protokoll.fromJson(p.toJson());
        assertEquals("Bert Muster", q.kunde2);
        assertEquals("Clara Muster", q.kunde3);
        assertEquals("Hausordnung", q.freitextUeberschrift);
        assertEquals("Ruhezeiten 22–6 Uhr.\nTreppenhaus im Wechsel reinigen.", q.freitext);
        assertEquals("Hauptstr. 5, 6020 Innsbruck, Österreich", q.neueAdresse());
    }
}
