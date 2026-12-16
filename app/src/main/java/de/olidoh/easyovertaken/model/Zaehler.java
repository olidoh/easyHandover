package de.olidoh.easyovertaken.model;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Zaehler {
    public static final String[] ARTEN = {"Strom", "Wasser kalt", "Wasser warm", "Gas", "Wärme", "Sonstiger"};

    public String art = "";
    public String nummer = "";
    public String stand = "";
    public String vorherStand = "";
    public List<String> fotos = new ArrayList<>();

    public Zaehler() {}

    public Zaehler(String art) {
        this.art = art;
    }

    public static String einheit(String art) {
        if ("Strom".equals(art)) return "kWh";
        if (art != null && art.startsWith("Wasser")) return "m³";
        if ("Gas".equals(art)) return "m³";
        if ("Wärme".equals(art)) return "kWh";
        return "";
    }

    JSONObject toJson() {
        JSONObject o = new JSONObject();
        J.put(o, "art", art);
        J.put(o, "nummer", nummer);
        J.put(o, "stand", stand);
        J.put(o, "vorherStand", vorherStand);
        J.put(o, "fotos", J.array(fotos));
        return o;
    }

    static Zaehler fromJson(JSONObject o) {
        Zaehler z = new Zaehler();
        z.art = J.s(o, "art");
        z.nummer = J.s(o, "nummer");
        z.stand = J.s(o, "stand");
        z.vorherStand = J.s(o, "vorherStand");
        z.fotos = J.strings(o, "fotos");
        return z;
    }
}
