package de.olidoh.easyovertaken.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class TextbausteineTest {
    @Test
    public void speichernErsetzenLoeschen() {
        Textbausteine tb = new Textbausteine(ApplicationProvider.getApplicationContext());
        tb.speichern(new Textbausteine.Baustein("Kaution", "Kaution", "Rückzahlung nach Abrechnung."));
        tb.speichern(new Textbausteine.Baustein("Hausordnung", "", "Ruhezeiten beachten."));
        tb.speichern(new Textbausteine.Baustein("kaution", "Kaution", "Neu."));
        assertEquals(2, tb.alle().size());
        assertEquals("Neu.", tb.alle().get(0).text);
        assertTrue(tb.vorhanden("HAUSORDNUNG"));
        tb.loeschen("Hausordnung");
        assertFalse(tb.vorhanden("Hausordnung"));
        assertEquals(1, tb.alle().size());
    }
}
