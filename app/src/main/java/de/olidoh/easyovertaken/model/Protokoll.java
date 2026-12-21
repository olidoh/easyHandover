package de.olidoh.easyovertaken.model;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Ein Uebergabe- oder Abnahmeprotokoll mit allem, was dazugehoert. */
public class Protokoll {
    public static final String UEBERGABE = "UEBERGABE";
    public static final String ABNAHME = "ABNAHME";
    public static final String ENTWURF = "ENTWURF";
    public static final String ABGESCHLOSSEN = "ABGESCHLOSSEN";

    public String id = UUID.randomUUID().toString();
    public String art = UEBERGABE;
    public String status = ENTWURF;
    public long erstellt = System.currentTimeMillis();
    public long geaendert = erstellt;

    // Kopfdaten
    public String datum = heute();
    public String liegenschaft = "";
    public String mieteinheit = "";
    public String flaeche = "";
    public String mieter = "";

    // Vertragsdaten
    /** Name 1 der Mietpartei gem. Mietvertrag (JSON-Schluessel "kunde", frueher "Kunde"). */
    public String kunde = "";
    /** Name 2 der Mietpartei gem. Mietvertrag. */
    public String kunde2 = "";
    /** Name 3 der Mietpartei gem. Mietvertrag (optional). */
    public String kunde3 = "";
    // Neue Adresse der Mietpartei
    public String neuStrasse = "";
    public String neuPlz = "";
    public String neuOrt = "";
    /** Nur ausfuellen, wenn ausserhalb Deutschlands. */
    public String neuLand = "";
    public String keyAccount = "";
    public String propertyManager = "";
    public String kpm = "";
    public String tpm = "";
    public String mvBeginn = "";
    public String mvEnde = "";

    public List<Teilnehmer> teilnehmer = new ArrayList<>();
    public List<Raum> raeume = new ArrayList<>();
    public List<Zaehler> zaehler = new ArrayList<>();
    public List<Schluessel> schluessel = new ArrayList<>();
    public List<String> schluesselFotos = new ArrayList<>();
    /** Freier Text im Bericht nach den Schluesseln (Eingabe unter Kopfdaten, als Textbaustein speicherbar). */
    public String freitextUeberschrift = "";
    public String freitext = "";
    public String sonstiges = "";
    public List<String> sonstigesFotos = new ArrayList<>();
    /** Weitere E-Mail-Empfaenger, durch Komma oder Semikolon getrennt. */
    public String weitereEmpfaenger = "";

    /** Bei einer Abnahme aus einer Uebergabe: deren Id und Datum. */
    public String vorlageId = "";
    public String vorlageDatum = "";

    public static String heute() {
        return new SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).format(new Date());
    }

    public boolean istUebergabe() {
        return !ABNAHME.equals(art);
    }

    public String artText() {
        return istUebergabe() ? "Übergabe" : "Abnahme";
    }

    public boolean istAbgeschlossen() {
        return ABGESCHLOSSEN.equals(status);
    }

    public String titel() {
        String ort = !liegenschaft.isEmpty() ? liegenschaft : (!mieteinheit.isEmpty() ? mieteinheit : "ohne Adresse");
        return ort;
    }

    /** Neue Adresse der Mietpartei in einer Zeile, z. B. "Musterweg 1, 47259 Duisburg". */
    public String neueAdresse() {
        StringBuilder sb = new StringBuilder(neuStrasse.trim());
        String ort = (neuPlz.trim() + " " + neuOrt.trim()).trim();
        if (!ort.isEmpty()) sb.append(sb.length() > 0 ? ", " : "").append(ort);
        if (!neuLand.trim().isEmpty()) sb.append(sb.length() > 0 ? ", " : "").append(neuLand.trim());
        return sb.toString();
    }

    public int anzahlMaengel() {
        int n = 0;
        for (Raum r : raeume) n += r.anzahlMaengel();
        return n;
    }

    public int anzahlSchluessel() {
        int n = 0;
        for (Schluessel s : schluessel) n += Math.max(0, s.anzahl);
        return n;
    }

    public boolean alleHabenUnterschrieben() {
        if (teilnehmer.isEmpty()) return false;
        for (Teilnehmer t : teilnehmer) if (!t.hatUnterschrieben()) return false;
        return true;
    }

    /** Alle Foto- und Unterschriftsdateien, auf die das Protokoll verweist. */
    public List<String> dateien() {
        List<String> l = new ArrayList<>();
        for (Raum r : raeume) {
            l.addAll(r.fotos);
            for (Bauteil b : r.bauteile) l.addAll(b.fotos);
        }
        for (Zaehler z : zaehler) l.addAll(z.fotos);
        l.addAll(schluesselFotos);
        l.addAll(sonstigesFotos);
        for (Teilnehmer t : teilnehmer) if (t.hatUnterschrieben()) l.add(t.unterschrift);
        return l;
    }

    /** Neue Abnahme, vorbelegt mit den Daten dieser Uebergabe (Zustaende als "vorher"). */
    public Protokoll alsAbnahme() {
        Protokoll a = fromJson(toJson());
        a.id = UUID.randomUUID().toString();
        a.art = ABNAHME;
        a.status = ENTWURF;
        a.erstellt = System.currentTimeMillis();
        a.geaendert = a.erstellt;
        a.datum = heute();
        a.vorlageId = id;
        a.vorlageDatum = datum;
        a.sonstiges = "";
        a.sonstigesFotos.clear();
        a.schluesselFotos.clear();
        for (Teilnehmer t : a.teilnehmer) {
            t.unterschrift = "";
            t.unterschriftZeit = 0;
        }
        for (Raum r : a.raeume) {
            r.fotos.clear();
            r.bemerkung = "";
            for (Bauteil b : r.bauteile) {
                b.vorherZustand = b.zustand;
                b.vorherBemerkung = b.bemerkung;
                b.zustand = Zustand.OFFEN;
                b.bemerkung = "";
                b.fotos.clear();
            }
        }
        for (Zaehler z : a.zaehler) {
            z.vorherStand = z.stand;
            z.stand = "";
            z.fotos.clear();
        }
        for (Schluessel s : a.schluessel) {
            s.vorherAnzahl = s.anzahl;
        }
        return a;
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        J.put(o, "version", 1);
        J.put(o, "id", id);
        J.put(o, "art", art);
        J.put(o, "status", status);
        J.put(o, "erstellt", erstellt);
        J.put(o, "geaendert", geaendert);
        J.put(o, "datum", datum);
        J.put(o, "liegenschaft", liegenschaft);
        J.put(o, "mieteinheit", mieteinheit);
        J.put(o, "flaeche", flaeche);
        J.put(o, "mieter", mieter);
        J.put(o, "kunde", kunde);
        J.put(o, "kunde2", kunde2);
        J.put(o, "kunde3", kunde3);
        J.put(o, "neuStrasse", neuStrasse);
        J.put(o, "neuPlz", neuPlz);
        J.put(o, "neuOrt", neuOrt);
        J.put(o, "neuLand", neuLand);
        J.put(o, "keyAccount", keyAccount);
        J.put(o, "propertyManager", propertyManager);
        J.put(o, "kpm", kpm);
        J.put(o, "tpm", tpm);
        J.put(o, "mvBeginn", mvBeginn);
        J.put(o, "mvEnde", mvEnde);
        JSONArray t = new JSONArray();
        for (Teilnehmer x : teilnehmer) t.put(x.toJson());
        J.put(o, "teilnehmer", t);
        JSONArray r = new JSONArray();
        for (Raum x : raeume) r.put(x.toJson());
        J.put(o, "raeume", r);
        JSONArray z = new JSONArray();
        for (Zaehler x : zaehler) z.put(x.toJson());
        J.put(o, "zaehler", z);
        JSONArray s = new JSONArray();
        for (Schluessel x : schluessel) s.put(x.toJson());
        J.put(o, "schluessel", s);
        J.put(o, "schluesselFotos", J.array(schluesselFotos));
        J.put(o, "freitextUeberschrift", freitextUeberschrift);
        J.put(o, "freitext", freitext);
        J.put(o, "sonstiges", sonstiges);
        J.put(o, "sonstigesFotos", J.array(sonstigesFotos));
        J.put(o, "weitereEmpfaenger", weitereEmpfaenger);
        J.put(o, "vorlageId", vorlageId);
        J.put(o, "vorlageDatum", vorlageDatum);
        return o;
    }

    public static Protokoll fromJson(JSONObject o) {
        Protokoll p = new Protokoll();
        p.id = o.optString("id", p.id);
        p.art = o.optString("art", UEBERGABE);
        p.status = o.optString("status", ENTWURF);
        p.erstellt = o.optLong("erstellt", p.erstellt);
        p.geaendert = o.optLong("geaendert", p.erstellt);
        p.datum = J.s(o, "datum");
        p.liegenschaft = J.s(o, "liegenschaft");
        p.mieteinheit = J.s(o, "mieteinheit");
        p.flaeche = J.s(o, "flaeche");
        p.mieter = J.s(o, "mieter");
        p.kunde = J.s(o, "kunde");
        p.kunde2 = J.s(o, "kunde2");
        p.kunde3 = J.s(o, "kunde3");
        p.neuStrasse = J.s(o, "neuStrasse");
        p.neuPlz = J.s(o, "neuPlz");
        p.neuOrt = J.s(o, "neuOrt");
        p.neuLand = J.s(o, "neuLand");
        // Aeltere Protokolle (bis 1.0.2): "Adresse (Kunde)" und "Stadt" uebernehmen, Bundesland entfaellt
        if (p.neuStrasse.isEmpty()) p.neuStrasse = J.s(o, "adresse");
        if (p.neuOrt.isEmpty()) p.neuOrt = J.s(o, "stadt");
        p.keyAccount = J.s(o, "keyAccount");
        p.propertyManager = J.s(o, "propertyManager");
        p.kpm = J.s(o, "kpm");
        p.tpm = J.s(o, "tpm");
        p.mvBeginn = J.s(o, "mvBeginn");
        p.mvEnde = J.s(o, "mvEnde");
        JSONArray a = o.optJSONArray("teilnehmer");
        if (a != null) for (int i = 0; i < a.length(); i++) p.teilnehmer.add(Teilnehmer.fromJson(a.optJSONObject(i)));
        a = o.optJSONArray("raeume");
        if (a != null) for (int i = 0; i < a.length(); i++) p.raeume.add(Raum.fromJson(a.optJSONObject(i)));
        a = o.optJSONArray("zaehler");
        if (a != null) for (int i = 0; i < a.length(); i++) p.zaehler.add(Zaehler.fromJson(a.optJSONObject(i)));
        a = o.optJSONArray("schluessel");
        if (a != null) for (int i = 0; i < a.length(); i++) p.schluessel.add(Schluessel.fromJson(a.optJSONObject(i)));
        p.schluesselFotos = J.strings(o, "schluesselFotos");
        p.freitextUeberschrift = J.s(o, "freitextUeberschrift");
        p.freitext = J.s(o, "freitext");
        p.sonstiges = J.s(o, "sonstiges");
        p.sonstigesFotos = J.strings(o, "sonstigesFotos");
        p.weitereEmpfaenger = J.s(o, "weitereEmpfaenger");
        p.vorlageId = J.s(o, "vorlageId");
        p.vorlageDatum = J.s(o, "vorlageDatum");
        return p;
    }

    public static Protokoll fromJsonText(String text) throws JSONException {
        return fromJson(new JSONObject(text));
    }

    /** Neues Protokoll mit Standardbelegung. */
    public static Protokoll neu(String art) {
        Protokoll p = new Protokoll();
        p.art = art;
        Teilnehmer v = new Teilnehmer();
        v.rolle = "Vermieter";
        Teilnehmer m = new Teilnehmer();
        m.rolle = "Mieter";
        p.teilnehmer.add(v);
        p.teilnehmer.add(m);
        p.raeume.add(Raum.neu());
        p.zaehler.add(new Zaehler("Strom"));
        p.zaehler.add(new Zaehler("Wasser kalt"));
        return p;
    }
}
