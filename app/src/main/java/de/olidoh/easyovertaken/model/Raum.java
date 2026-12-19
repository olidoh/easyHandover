package de.olidoh.easyovertaken.model;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Raum {
    public String raumart = "";
    public String bezeichnung = "";
    public String bemerkung = "";
    public List<Bauteil> bauteile = new ArrayList<>();
    public List<String> fotos = new ArrayList<>();

    /** Bauteile, die jeder neue Raum zunaechst bekommt. */
    public static final String[] STANDARD_BAUTEILE = {
            "Boden", "Wände", "Decke", "Fenster", "Türen", "Heizung", "Elektro (Schalter, Steckdosen)"
    };

    public static Raum neu() {
        Raum r = new Raum();
        for (String n : STANDARD_BAUTEILE) r.bauteile.add(new Bauteil(n));
        return r;
    }

    public String titel(int nr) {
        String art = raumart.isEmpty() ? "Raum" : raumart;
        return (nr + 1) + " · " + art;
    }

    public int anzahlMaengel() {
        int n = 0;
        for (Bauteil b : bauteile) if (Zustand.MANGEL.equals(b.zustand)) n++;
        return n;
    }

    JSONObject toJson() {
        JSONObject o = new JSONObject();
        J.put(o, "raumart", raumart);
        J.put(o, "bezeichnung", bezeichnung);
        J.put(o, "bemerkung", bemerkung);
        JSONArray a = new JSONArray();
        for (Bauteil b : bauteile) a.put(b.toJson());
        J.put(o, "bauteile", a);
        J.put(o, "fotos", J.array(fotos));
        return o;
    }

    static Raum fromJson(JSONObject o) {
        Raum r = new Raum();
        r.raumart = J.s(o, "raumart");
        r.bezeichnung = J.s(o, "bezeichnung");
        r.bemerkung = J.s(o, "bemerkung");
        JSONArray a = o.optJSONArray("bauteile");
        if (a != null) for (int i = 0; i < a.length(); i++) r.bauteile.add(Bauteil.fromJson(a.optJSONObject(i)));
        r.fotos = J.strings(o, "fotos");
        return r;
    }
}
