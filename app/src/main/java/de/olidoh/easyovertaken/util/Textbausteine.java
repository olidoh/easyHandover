package de.olidoh.easyovertaken.util;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Gespeicherte Textbausteine fuer den freien Text im Bericht (auf dem Geraet, fuer alle Protokolle). */
public final class Textbausteine {
    public static final class Baustein {
        public final String name, ueberschrift, text;

        public Baustein(String name, String ueberschrift, String text) {
            this.name = name;
            this.ueberschrift = ueberschrift == null ? "" : ueberschrift;
            this.text = text == null ? "" : text;
        }
    }

    private final SharedPreferences prefs;

    public Textbausteine(Context c) {
        prefs = c.getApplicationContext().getSharedPreferences("textbausteine", Context.MODE_PRIVATE);
    }

    public List<Baustein> alle() {
        List<Baustein> l = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(prefs.getString("liste", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                l.add(new Baustein(o.optString("name"), o.optString("ueberschrift"), o.optString("text")));
            }
        } catch (JSONException ignored) {
        }
        return l;
    }

    /** Speichert den Baustein; ein vorhandener mit gleichem Namen wird ersetzt. */
    public void speichern(Baustein b) {
        List<Baustein> l = alle();
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).name.equalsIgnoreCase(b.name)) {
                l.set(i, b);
                schreiben(l);
                return;
            }
        }
        l.add(b);
        schreiben(l);
    }

    public void loeschen(String name) {
        List<Baustein> l = alle();
        l.removeIf(b -> b.name.equalsIgnoreCase(name));
        schreiben(l);
    }

    public boolean vorhanden(String name) {
        for (Baustein b : alle()) if (b.name.equalsIgnoreCase(name)) return true;
        return false;
    }

    private void schreiben(List<Baustein> l) {
        JSONArray a = new JSONArray();
        try {
            for (Baustein b : l) a.put(new JSONObject().put("name", b.name).put("ueberschrift", b.ueberschrift).put("text", b.text));
        } catch (JSONException ignored) {
        }
        prefs.edit().putString("liste", a.toString()).apply();
    }
}
