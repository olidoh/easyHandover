package de.olidoh.easyovertaken.pdf;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import de.olidoh.easyovertaken.model.Bauteil;
import de.olidoh.easyovertaken.model.Protokoll;
import de.olidoh.easyovertaken.model.ProtokollStore;
import de.olidoh.easyovertaken.model.Raum;
import de.olidoh.easyovertaken.model.Schluessel;
import de.olidoh.easyovertaken.model.Teilnehmer;
import de.olidoh.easyovertaken.model.Zaehler;
import de.olidoh.easyovertaken.model.Zustand;
import de.olidoh.easyovertaken.util.Bilder;
import de.olidoh.easyovertaken.util.Sicherung;

/** Erzeugt den PDF-Bericht eines Protokolls (A4 hoch). */
public final class PdfBericht {
    private static final int B = 595, H = 842, RAND = 40;
    private static final float INNEN = B - 2 * RAND;
    private static final int ROT = Color.rgb(0x96, 0x00, 0x19);
    private static final int ROT_HELL = Color.rgb(0xFF, 0xF0, 0xEF);
    private static final int GRAU = Color.rgb(0x53, 0x43, 0x42);
    private static final int LINIE = Color.rgb(0xD8, 0xC2, 0xBF);

    private final Protokoll p;
    private final ProtokollStore store;
    private final PdfDocument doc = new PdfDocument();
    private PdfDocument.Page seite;
    private Canvas c;
    private float y;
    private int seitenNr;

    private final TextPaint text = paint(9.5f, false, Color.BLACK);
    private final TextPaint fett = paint(9.5f, true, Color.BLACK);
    private final TextPaint klein = paint(8f, false, GRAU);
    private final TextPaint kopfZeile = paint(9f, true, Color.WHITE);
    private final TextPaint h1 = paint(17f, true, ROT);
    private final TextPaint h2 = paint(12.5f, true, ROT);
    private final TextPaint h3 = paint(10.5f, true, Color.BLACK);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strich = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** PdfDocument liest die Bildpunkte erst beim Abschliessen der Seite: Bilder bis dahin behalten. */
    private final List<Bitmap> seitenBilder = new ArrayList<>();

    private PdfBericht(Protokoll p, ProtokollStore store) {
        this.p = p;
        this.store = store;
        strich.setStyle(Paint.Style.STROKE);
        strich.setStrokeWidth(0.6f);
        strich.setColor(LINIE);
    }

    private static TextPaint paint(float size, boolean bold, int color) {
        TextPaint t = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        t.setTextSize(size);
        t.setColor(color);
        t.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        return t;
    }

    public static File erstellen(Context ctx, Protokoll p, ProtokollStore store) throws IOException {
        PdfBericht b = new PdfBericht(p, store);
        b.schreiben();
        String name = (p.artText() + "-" + p.titel() + "-" + p.datum).replaceAll("[^\\p{L}\\p{N}_.-]+", "-").replaceAll("-+", "-");
        if (name.length() > 80) name = name.substring(0, 80);
        File f = new File(Sicherung.exportOrdner(ctx), name.replace("Ü", "Ue").replace("ü", "ue") + ".pdf");
        try (FileOutputStream out = new FileOutputStream(f)) {
            b.doc.writeTo(out);
        } finally {
            b.doc.close();
        }
        return f;
    }

    // ------------------------------------------------------------------ Aufbau

    private void schreiben() {
        neueSeite();
        y = zeichneText(p.istUebergabe() ? "Protokoll zur Übergabe der Mietsache" : "Protokoll zur Abnahme der Mietsache", h1, RAND, y, INNEN) + 4;
        String stand = p.istAbgeschlossen() ? "abgeschlossen" : "Entwurf";
        y = zeichneText(p.titel() + (p.mieteinheit.isEmpty() ? "" : " – " + p.mieteinheit) + " · " + p.datum + " · " + stand, klein, RAND, y, INNEN) + 10;

        ueberschrift("1  Objektdaten");
        List<String[]> kd = new ArrayList<>();
        zeile(kd, "Datum " + p.artText(), p.datum);
        zeile(kd, "Adresse der Liegenschaft", p.liegenschaft);
        zeile(kd, "Adresse / Lage der Mieteinheit", p.mieteinheit);
        zeile(kd, "Fläche", p.flaeche.isEmpty() ? "" : p.flaeche + " m²");
        zeile(kd, "Mieter", p.mieter);
        zeile(kd, "Name 1 Mietpartei gem. Mietvertrag", p.kunde);
        zeile(kd, "Name 2 Mietpartei gem. Mietvertrag", p.kunde2);
        zeile(kd, "Name 3 Mietpartei gem. Mietvertrag", p.kunde3);
        zeile(kd, "Adresse neu", p.neueAdresse());
        zeile(kd, "Beginn Mietverwaltungsvertrag", p.mvBeginn);
        zeile(kd, "Ende Mietverwaltungsvertrag", p.mvEnde);
        if (!p.vorlageDatum.isEmpty()) zeile(kd, "Grundlage", "Übergabeprotokoll vom " + p.vorlageDatum);
        tabelle(null, new float[]{0.36f, 0.64f}, kd, true);

        ueberschrift("2  Teilnehmende");
        List<String[]> tn = new ArrayList<>();
        for (Teilnehmer t : p.teilnehmer) tn.add(new String[]{t.rolle, t.name, t.email});
        if (tn.isEmpty()) tn.add(new String[]{"–", "", ""});
        tabelle(new String[]{"Rolle", "Name", "E-Mail"}, new float[]{0.28f, 0.36f, 0.36f}, tn, false);

        ueberschrift("3  Räume und Zustand");
        if (p.raeume.isEmpty()) y = zeichneText("Keine Räume erfasst.", text, RAND, y, INNEN) + 8;
        boolean vorher = !p.vorlageId.isEmpty();
        for (int i = 0; i < p.raeume.size(); i++) {
            Raum r = p.raeume.get(i);
            platz(60);
            String t = "3." + (i + 1) + "  " + (r.raumart.isEmpty() ? "Raum" : r.raumart) + (r.bezeichnung.isEmpty() ? "" : " – " + r.bezeichnung);
            y = zeichneText(t, h3, RAND, y, INNEN) + 4;
            List<String[]> bt = new ArrayList<>();
            for (Bauteil b : r.bauteile) {
                if (vorher) {
                    String v = b.vorherZustand.isEmpty() ? "" : Zustand.text(b.vorherZustand) + (b.vorherBemerkung.isEmpty() ? "" : ": " + b.vorherBemerkung);
                    bt.add(new String[]{b.name, Zustand.text(b.zustand), b.bemerkung, v});
                } else {
                    bt.add(new String[]{b.name, Zustand.text(b.zustand), b.bemerkung});
                }
            }
            if (vorher) tabelle(new String[]{"Bauteil", "Zustand", "Bemerkung / Mangel", "Bei Übergabe"}, new float[]{0.22f, 0.15f, 0.35f, 0.28f}, bt, false);
            else tabelle(new String[]{"Bauteil", "Zustand", "Bemerkung / Mangel"}, new float[]{0.28f, 0.17f, 0.55f}, bt, false);
            if (!r.bemerkung.isEmpty()) {
                platz(30);
                y = zeichneText("Bemerkung: " + r.bemerkung, text, RAND, y, INNEN) + 6;
            }
            List<Foto> fotos = new ArrayList<>();
            for (String f : r.fotos) fotos.add(new Foto(f, "Raum " + (i + 1) + (r.raumart.isEmpty() ? "" : " – " + r.raumart)));
            for (Bauteil b : r.bauteile) for (String f : b.fotos) fotos.add(new Foto(f, "Raum " + (i + 1) + " – " + b.name));
            fotoRaster(fotos);
            y += 6;
        }

        ueberschrift("4  Zählerstände");
        List<String[]> zl = new ArrayList<>();
        List<Foto> zf = new ArrayList<>();
        for (Zaehler z : p.zaehler) {
            String e = Zaehler.einheit(z.art);
            String st = z.stand.isEmpty() ? "" : z.stand + (e.isEmpty() ? "" : " " + e);
            String vs = z.vorherStand.isEmpty() ? "" : z.vorherStand + (e.isEmpty() ? "" : " " + e);
            if (vorher) zl.add(new String[]{z.art, z.nummer, st, vs});
            else zl.add(new String[]{z.art, z.nummer, st});
            for (String f : z.fotos) zf.add(new Foto(f, z.art + (z.nummer.isEmpty() ? "" : " " + z.nummer)));
        }
        if (zl.isEmpty()) y = zeichneText("Keine Zähler erfasst.", text, RAND, y, INNEN) + 8;
        else if (vorher) tabelle(new String[]{"Zähler", "Zählernummer", "Stand", "Bei Übergabe"}, new float[]{0.22f, 0.32f, 0.23f, 0.23f}, zl, false);
        else tabelle(new String[]{"Zähler", "Zählernummer", "Stand"}, new float[]{0.3f, 0.4f, 0.3f}, zl, false);
        fotoRaster(zf);

        ueberschrift("5  Schlüssel");
        List<String[]> sl = new ArrayList<>();
        for (Schluessel s : p.schluessel) {
            if (vorher) sl.add(new String[]{s.bezeichnung, s.nummer, String.valueOf(s.anzahl), s.vorherAnzahl < 0 ? "" : String.valueOf(s.vorherAnzahl)});
            else sl.add(new String[]{s.bezeichnung, s.nummer, String.valueOf(s.anzahl)});
        }
        if (sl.isEmpty()) y = zeichneText("Keine Schlüssel erfasst.", text, RAND, y, INNEN) + 8;
        else if (vorher) tabelle(new String[]{"Schlüssel", "Nummer / Schließanlage", "Anzahl", "Bei Übergabe"}, new float[]{0.3f, 0.36f, 0.14f, 0.2f}, sl, false);
        else tabelle(new String[]{"Schlüssel", "Nummer / Schließanlage", "Anzahl"}, new float[]{0.35f, 0.45f, 0.2f}, sl, false);
        List<Foto> sf = new ArrayList<>();
        for (String f : p.schluesselFotos) sf.add(new Foto(f, "Schlüssel"));
        fotoRaster(sf);

        int nr = 6;
        if (!p.freitext.trim().isEmpty()) {
            String t = p.freitextUeberschrift.trim().isEmpty() ? "Hinweise" : p.freitextUeberschrift.trim();
            ueberschrift(nr++ + "  " + t);
            // absatzweise, damit lange Texte sauber auf die naechste Seite umbrechen
            for (String absatz : p.freitext.trim().split("\n")) {
                String a = absatz.isEmpty() ? " " : absatz;
                platz(Math.min(layout(a, text, INNEN).getHeight(), H - 2 * RAND - 20));
                y = zeichneText(a, text, RAND, y, INNEN);
            }
            y += 8;
        }

        if (!p.sonstiges.isEmpty() || !p.sonstigesFotos.isEmpty()) {
            ueberschrift(nr + "  Sonstiges / Vereinbarungen");
            if (!p.sonstiges.isEmpty()) {
                platz(30);
                y = zeichneText(p.sonstiges, text, RAND, y, INNEN) + 8;
            }
            List<Foto> of = new ArrayList<>();
            for (String f : p.sonstigesFotos) of.add(new Foto(f, "Sonstiges"));
            fotoRaster(of);
        }

        unterschriften();
        seiteBeenden();
    }

    private static void zeile(List<String[]> l, String k, String v) {
        if (v != null && !v.isEmpty()) l.add(new String[]{k, v});
    }

    // ------------------------------------------------------------------ Seiten

    private void neueSeite() {
        if (seite != null) seiteBeenden();
        seitenNr++;
        seite = doc.startPage(new PdfDocument.PageInfo.Builder(B, H, seitenNr).create());
        c = seite.getCanvas();
        // Kopfzeile
        fill.setColor(ROT);
        c.drawRect(0, 0, B, 6, fill);
        c.drawText("easyHandover · " + p.artText() + "sprotokoll · " + p.titel(), RAND, 24, klein);
        y = RAND + 6;
    }

    private void seiteBeenden() {
        String fuss = "Seite " + seitenNr + " · erstellt " + new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY).format(new Date());
        c.drawText(fuss, B - RAND - klein.measureText(fuss), H - 20, klein);
        doc.finishPage(seite);
        seite = null;
        for (Bitmap b : seitenBilder) b.recycle();
        seitenBilder.clear();
    }

    private void platz(float h) {
        if (y + h > H - RAND) neueSeite();
    }

    private void ueberschrift(String t) {
        platz(70);
        y += 8;
        y = zeichneText(t, h2, RAND, y, INNEN) + 2;
        c.drawLine(RAND, y, B - RAND, y, strich);
        y += 6;
    }

    private static StaticLayout layout(String s, TextPaint tp, float w) {
        return StaticLayout.Builder.obtain(s == null ? "" : s, 0, s == null ? 0 : s.length(), tp, Math.max(1, (int) w))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0, 1.05f).setIncludePad(false).build();
    }

    /** Zeichnet Text mit Umbruch und liefert die neue y-Position. */
    private float zeichneText(String s, TextPaint tp, float x, float top, float w) {
        StaticLayout l = layout(s, tp, w);
        c.save();
        c.translate(x, top);
        l.draw(c);
        c.restore();
        return top + l.getHeight();
    }

    // ------------------------------------------------------------------ Tabellen

    private void tabelle(String[] kopf, float[] anteile, List<String[]> zeilen, boolean ersteSpalteFett) {
        final float pad = 4;
        if (kopf != null) {
            platz(40);
            kopfZeichnen(kopf, anteile, pad);
        }
        boolean hell = false;
        for (String[] z : zeilen) {
            float h = 0;
            for (int i = 0; i < z.length; i++) {
                TextPaint tp = (ersteSpalteFett && i == 0) ? fett : text;
                h = Math.max(h, layout(z[i], tp, INNEN * anteile[i] - 2 * pad).getHeight());
            }
            h += 2 * pad;
            if (y + h > H - RAND) {
                neueSeite();
                if (kopf != null) kopfZeichnen(kopf, anteile, pad);
            }
            if (hell) {
                fill.setColor(ROT_HELL);
                c.drawRect(RAND, y, B - RAND, y + h, fill);
            }
            hell = !hell;
            float x = RAND;
            for (int i = 0; i < z.length; i++) {
                TextPaint tp = (ersteSpalteFett && i == 0) ? fett : text;
                if (kopf != null && i == 1 && Zustand.text(Zustand.MANGEL).equals(z[1])) tp = paint(9.5f, true, ROT);
                zeichneText(z[i], tp, x + pad, y + pad, INNEN * anteile[i] - 2 * pad);
                x += INNEN * anteile[i];
            }
            c.drawLine(RAND, y + h, B - RAND, y + h, strich);
            y += h;
        }
        y += 8;
    }

    private void kopfZeichnen(String[] kopf, float[] anteile, float pad) {
        float h = 0;
        for (int i = 0; i < kopf.length; i++) h = Math.max(h, layout(kopf[i], kopfZeile, INNEN * anteile[i] - 2 * pad).getHeight());
        h += 2 * pad;
        fill.setColor(ROT);
        c.drawRect(RAND, y, B - RAND, y + h, fill);
        float x = RAND;
        for (int i = 0; i < kopf.length; i++) {
            zeichneText(kopf[i], kopfZeile, x + pad, y + pad, INNEN * anteile[i] - 2 * pad);
            x += INNEN * anteile[i];
        }
        y += h;
    }

    // ------------------------------------------------------------------ Fotos

    private static final class Foto {
        final String datei;
        final String text;

        Foto(String datei, String text) {
            this.datei = datei;
            this.text = text;
        }
    }

    /** Fotos im PDF mit 150 dpi: scharf genug zum Ansehen und Drucken, PDF bleibt fuer den Mailversand klein. */
    static final float FOTO_DPI = 150;
    static final float UNTERSCHRIFT_DPI = 200;

    /**
     * Bild auf die Pixelzahl verkleinern, die es auf der Seite (w x h Punkte) bei der gewuenschten Aufloesung braucht.
     * Das PDF speichert Bilder verlustfrei – ohne Verkleinerung wuerde jedes Foto mehrere MB gross.
     * Das Original wird freigegeben, wenn eine Kopie entsteht.
     */
    static Bitmap passend(Bitmap b, float wPt, float hPt, float dpi) {
        int zw = Math.max(1, Math.round(wPt * dpi / 72f));
        int zh = Math.max(1, Math.round(hPt * dpi / 72f));
        if (zw >= b.getWidth() || zh >= b.getHeight()) return b;
        Bitmap k = Bitmap.createScaledBitmap(b, zw, zh, true);
        if (k != b) b.recycle();
        return k;
    }

    private void fotoRaster(List<Foto> fotos) {
        if (fotos.isEmpty()) return;
        final int spalten = 3;
        final float abstand = 10;
        final float zw = (INNEN - (spalten - 1) * abstand) / spalten;
        final float maxH = 120;
        int nr = 0;
        while (nr < fotos.size()) {
            List<Bitmap> bilder = new ArrayList<>();
            float zeileH = 0;
            for (int i = 0; i < spalten && nr + i < fotos.size(); i++) {
                Bitmap b = Bilder.laden(store.datei(p.id, fotos.get(nr + i).datei), 512);
                bilder.add(b);
                if (b != null) zeileH = Math.max(zeileH, Math.min(maxH, zw * b.getHeight() / (float) b.getWidth()));
            }
            float textH = 22;
            platz(zeileH + textH + 4);
            for (int i = 0; i < bilder.size(); i++) {
                float x = RAND + i * (zw + abstand);
                Bitmap b = bilder.get(i);
                if (b != null) {
                    float sc = Math.min(zw / b.getWidth(), maxH / b.getHeight());
                    float w = b.getWidth() * sc, h = b.getHeight() * sc;
                    Bitmap klein = passend(b, w, h, FOTO_DPI);
                    c.drawBitmap(klein, null, new RectF(x, y, x + w, y + h), null);
                    seitenBilder.add(klein);
                }
                zeichneText(fotos.get(nr + i).text, klein, x, y + zeileH + 2, zw);
            }
            y += zeileH + textH + 6;
            nr += spalten;
        }
    }

    // ------------------------------------------------------------------ Unterschriften

    private void unterschriften() {
        ueberschrift("Unterschriften");
        y = zeichneText("Die Beteiligten bestätigen mit ihrer Unterschrift den oben festgehaltenen Zustand der Mietsache.", text, RAND, y, INNEN) + 10;
        SimpleDateFormat f = new SimpleDateFormat("dd.MM.yyyy, HH:mm 'Uhr'", Locale.GERMANY);
        final float spaltenB = (INNEN - 20) / 2;
        final float blockH = 110;
        for (int i = 0; i < p.teilnehmer.size(); i++) {
            Teilnehmer t = p.teilnehmer.get(i);
            int sp = i % 2;
            if (sp == 0) platz(blockH);
            float x = RAND + sp * (spaltenB + 20);
            float bildUnten = y + 60;
            if (t.hatUnterschrieben()) {
                Bitmap b = Bilder.laden(store.datei(p.id, t.unterschrift), 900);
                if (b != null) {
                    float sc = Math.min(spaltenB / b.getWidth(), 56f / b.getHeight());
                    float w = b.getWidth() * sc, h = b.getHeight() * sc;
                    Bitmap klein = passend(b, w, h, UNTERSCHRIFT_DPI);
                    c.drawBitmap(klein, null, new RectF(x, bildUnten - h, x + w, bildUnten), null);
                    seitenBilder.add(klein);
                }
            }
            Paint linie = new Paint(Paint.ANTI_ALIAS_FLAG);
            linie.setColor(Color.BLACK);
            linie.setStrokeWidth(0.8f);
            c.drawLine(x, bildUnten + 2, x + spaltenB, bildUnten + 2, linie);
            String wer = (t.rolle.isEmpty() ? "" : t.rolle + ": ") + t.name;
            float yy = zeichneText(wer, fett, x, bildUnten + 5, spaltenB);
            zeichneText(t.hatUnterschrieben() ? "unterschrieben am " + f.format(new Date(t.unterschriftZeit)) : "nicht unterschrieben", klein, x, yy + 1, spaltenB);
            if (sp == 1 || i == p.teilnehmer.size() - 1) y += blockH;
        }
    }
}
