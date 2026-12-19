package de.olidoh.easyovertaken.model;

/** Zustand eines Bauteils. */
public final class Zustand {
    private Zustand() {}

    public static final String OFFEN = "OFFEN";
    public static final String OK = "OK";
    public static final String MANGEL = "MANGEL";
    public static final String NV = "NV";

    public static String text(String z) {
        if (OK.equals(z)) return "in Ordnung";
        if (MANGEL.equals(z)) return "Mangel";
        if (NV.equals(z)) return "nicht vorhanden";
        return "nicht geprüft";
    }

    public static String kurz(String z) {
        if (OK.equals(z)) return "i.O.";
        if (MANGEL.equals(z)) return "Mangel";
        if (NV.equals(z)) return "n.v.";
        return "–";
    }
}
