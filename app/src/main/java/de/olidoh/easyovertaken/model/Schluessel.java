package de.olidoh.easyovertaken.model;

import org.json.JSONObject;

public class Schluessel {
    public String bezeichnung = "";
    public String nummer = "";
    public int anzahl = 1;
    /** Anzahl bei der Uebergabe (nur bei Abnahme aus Uebergabe), -1 = unbekannt. */
    public int vorherAnzahl = -1;

    JSONObject toJson() {
        JSONObject o = new JSONObject();
        J.put(o, "bezeichnung", bezeichnung);
        J.put(o, "nummer", nummer);
        J.put(o, "anzahl", anzahl);
        J.put(o, "vorherAnzahl", vorherAnzahl);
        return o;
    }

    static Schluessel fromJson(JSONObject o) {
        Schluessel s = new Schluessel();
        s.bezeichnung = J.s(o, "bezeichnung");
        s.nummer = J.s(o, "nummer");
        s.anzahl = o.optInt("anzahl", 1);
        s.vorherAnzahl = o.optInt("vorherAnzahl", -1);
        return s;
    }
}
