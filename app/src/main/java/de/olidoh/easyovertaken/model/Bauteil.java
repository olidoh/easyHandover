package de.olidoh.easyovertaken.model;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Bauteil {
    public String name = "";
    public String zustand = Zustand.OFFEN;
    public String bemerkung = "";
    public List<String> fotos = new ArrayList<>();
    /** Bei einer Abnahme aus einer Uebergabe: Zustand und Bemerkung von damals. */
    public String vorherZustand = "";
    public String vorherBemerkung = "";

    public Bauteil() {}

    public Bauteil(String name) {
        this.name = name;
    }

    JSONObject toJson() {
        JSONObject o = new JSONObject();
        J.put(o, "name", name);
        J.put(o, "zustand", zustand);
        J.put(o, "bemerkung", bemerkung);
        J.put(o, "fotos", J.array(fotos));
        J.put(o, "vorherZustand", vorherZustand);
        J.put(o, "vorherBemerkung", vorherBemerkung);
        return o;
    }

    static Bauteil fromJson(JSONObject o) {
        Bauteil b = new Bauteil();
        b.name = J.s(o, "name");
        b.zustand = o.optString("zustand", Zustand.OFFEN);
        b.bemerkung = J.s(o, "bemerkung");
        b.fotos = J.strings(o, "fotos");
        b.vorherZustand = J.s(o, "vorherZustand");
        b.vorherBemerkung = J.s(o, "vorherBemerkung");
        return b;
    }
}
