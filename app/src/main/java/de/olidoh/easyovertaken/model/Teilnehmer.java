package de.olidoh.easyovertaken.model;

import org.json.JSONObject;

public class Teilnehmer {
    public String name = "";
    public String rolle = "";
    public String email = "";
    /** Dateiname der Unterschrift (PNG) im Protokollordner, leer = noch nicht unterschrieben. */
    public String unterschrift = "";
    public long unterschriftZeit;

    JSONObject toJson() {
        JSONObject o = new JSONObject();
        J.put(o, "name", name);
        J.put(o, "rolle", rolle);
        J.put(o, "email", email);
        J.put(o, "unterschrift", unterschrift);
        J.put(o, "unterschriftZeit", unterschriftZeit);
        return o;
    }

    static Teilnehmer fromJson(JSONObject o) {
        Teilnehmer t = new Teilnehmer();
        t.name = J.s(o, "name");
        t.rolle = J.s(o, "rolle");
        t.email = J.s(o, "email");
        t.unterschrift = J.s(o, "unterschrift");
        t.unterschriftZeit = o.optLong("unterschriftZeit");
        return t;
    }

    public boolean hatUnterschrieben() {
        return unterschrift != null && !unterschrift.isEmpty();
    }
}
