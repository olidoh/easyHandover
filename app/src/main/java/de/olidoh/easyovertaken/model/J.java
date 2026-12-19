package de.olidoh.easyovertaken.model;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Kleine Helfer fuer das Lesen und Schreiben von JSON. */
final class J {
    private J() {}

    static String s(JSONObject o, String key) {
        return o.optString(key, "");
    }

    static List<String> strings(JSONObject o, String key) {
        List<String> l = new ArrayList<>();
        JSONArray a = o.optJSONArray(key);
        if (a != null) for (int i = 0; i < a.length(); i++) l.add(a.optString(i));
        return l;
    }

    static JSONArray array(List<String> l) {
        JSONArray a = new JSONArray();
        for (String s : l) a.put(s);
        return a;
    }

    static void put(JSONObject o, String key, Object value) {
        try {
            o.put(key, value);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }
}
