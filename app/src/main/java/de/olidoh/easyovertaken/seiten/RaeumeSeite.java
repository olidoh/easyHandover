package de.olidoh.easyovertaken.seiten;

import android.content.res.ColorStateList;
import android.text.InputType;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import de.olidoh.easyovertaken.ProtokollActivity;
import de.olidoh.easyovertaken.R;
import de.olidoh.easyovertaken.model.Bauteil;
import de.olidoh.easyovertaken.model.Raum;
import de.olidoh.easyovertaken.model.Zustand;
import de.olidoh.easyovertaken.ui.Ui;

public class RaeumeSeite extends Seite {
    static final String[] RAUMARTEN = {
            "Büro", "Halle", "Gastrofläche", "Einzelhandelsfläche", "Sanitäre Anlagen", "Garage", "Stellplatz",
            "Lager", "Technikraum", "Teeküche", "Besprechungsraum", "Flur", "Treppenhaus", "Keller", "Außenfläche",
            "Wohnzimmer", "Schlafzimmer", "Kinderzimmer", "Küche", "Bad", "Gäste-WC", "Abstellraum", "Balkon / Terrasse", "Dachboden"
    };
    static final String[] BAUTEILE = {
            "Boden", "Wände", "Decke", "Fenster", "Türen", "Heizung", "Elektro (Schalter, Steckdosen)", "Beleuchtung",
            "Sanitärobjekte", "Armaturen", "Fliesen", "Küchenzeile", "Einbauschrank", "Rollläden / Sonnenschutz",
            "Tore", "Rauchwarnmelder", "Lüftung / Klima", "Sonstiges"
    };

    public RaeumeSeite(ProtokollActivity a) {
        super(a);
    }

    @Override
    void inhalt(LinearLayout seite) {
        if (a.raumIndex >= p.raeume.size()) a.raumIndex = Math.max(0, p.raeume.size() - 1);

        // Raumauswahl
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        ChipGroup cg = new ChipGroup(a);
        cg.setSingleLine(true);
        int pd = Ui.dp(a, 12);
        cg.setPadding(pd, Ui.dp(a, 4), pd, 0);
        for (int i = 0; i < p.raeume.size(); i++) {
            Raum r = p.raeume.get(i);
            Chip c = new Chip(a, null, com.google.android.material.R.attr.chipStyle);
            c.setText(r.titel(i) + (r.anzahlMaengel() > 0 ? "  ⚠ " + r.anzahlMaengel() : ""));
            c.setCheckable(true);
            c.setChecked(i == a.raumIndex);
            final int idx = i;
            c.setOnClickListener(v -> {
                a.raumIndex = idx;
                a.zeichnen(false);
            });
            cg.addView(c);
        }
        Chip plus = new Chip(a, null, com.google.android.material.R.attr.chipStyle);
        plus.setText("Raum hinzufügen");
        plus.setChipIconResource(R.drawable.ic_add);
        plus.setChipIconVisible(true);
        plus.setOnClickListener(v -> neuerRaum());
        cg.addView(plus);
        hs.addView(cg);
        seite.addView(hs, Ui.breit());

        if (p.raeume.isEmpty()) {
            LinearLayout k = Ui.karte(seite, "Noch keine Räume");
            Ui.hinweis(k, "Lege für jeden Raum bzw. jede Fläche einen Eintrag an und bewerte die Bauteile.");
            k.addView(Ui.knopfPrimaer(a, "Raum hinzufügen", R.drawable.ic_add, v -> neuerRaum()), Ui.breit());
            weiter(seite, "weiter: Zähler", ProtokollActivity.TAB_ZAEHLER);
            return;
        }

        final int ri = a.raumIndex;
        Raum r = p.raeume.get(ri);

        // Raum
        LinearLayout k = Ui.karte(seite, "Raum " + (ri + 1));
        Ui.auswahl(k, "Raumart (auswählen oder eingeben)", RAUMARTEN, r.raumart, s -> { r.raumart = s; a.geaendert(); });
        Ui.feld(k, "Bezeichnung / Lage", r.bezeichnung, s -> { r.bezeichnung = s; a.geaendert(); });
        MaterialButton weg = Ui.knopfText(a, "Raum löschen", v -> new MaterialAlertDialogBuilder(a)
                .setTitle("Raum löschen?")
                .setMessage("Der Raum mit allen Bewertungen und Fotos wird aus dem Protokoll entfernt.")
                .setPositiveButton("Löschen", (d, w) -> {
                    p.raeume.remove(ri);
                    a.raumIndex = Math.max(0, ri - 1);
                    a.geaendert();
                    a.zeichnen(false);
                })
                .setNegativeButton("Abbrechen", null)
                .show());
        weg.setIconResource(R.drawable.ic_delete);
        k.addView(weg);

        // Zustand der Bauteile
        LinearLayout z = Ui.karte(seite, "Zustand");
        Ui.hinweis(z, "Je Bauteil: i.O. = in Ordnung, Mangel, n.v. = nicht vorhanden. Bauteil lange drücken zum Umbenennen oder Entfernen.");
        for (int j = 0; j < r.bauteile.size(); j++) bauteil(z, r, ri, j);
        LinearLayout knoepfe = Ui.zeile(z,
                Ui.knopfRahmen(a, "Bauteil", R.drawable.ic_add, v -> bauteilHinzufuegen(r)),
                Ui.knopfTonal(a, "Rest i.O.", 0, v -> {
                    for (Bauteil b : r.bauteile) if (Zustand.OFFEN.equals(b.zustand)) b.zustand = Zustand.OK;
                    a.geaendert();
                    a.zeichnen(true);
                }));
        knoepfe.getChildAt(1).setContentDescription("Alle noch nicht bewerteten Bauteile auf in Ordnung setzen");

        // Bemerkung und Fotos
        LinearLayout f = Ui.karte(seite, "Bemerkung und Fotos zum Raum");
        Ui.feld(f, "Bemerkung", r.bemerkung, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                s -> { r.bemerkung = s; a.geaendert(); });
        a.fotoLeiste(f, r.fotos, "raum:" + ri);

        LinearLayout box = Ui.vertikal(a, 0);
        box.setPadding(pd, pd, pd, 0);
        Ui.zeile(box,
                Ui.knopfRahmen(a, "nächster Raum", R.drawable.ic_add, v -> {
                    if (ri + 1 < p.raeume.size()) {
                        a.raumIndex = ri + 1;
                        a.zeichnen(false);
                    } else neuerRaum();
                }),
                Ui.knopfPrimaer(a, "weiter: Zähler", 0, v -> a.zuTab(ProtokollActivity.TAB_ZAEHLER)));
        seite.addView(box, Ui.breit());
    }

    private void bauteil(LinearLayout parent, Raum r, int ri, int j) {
        Bauteil b = r.bauteile.get(j);
        boolean mangel = Zustand.MANGEL.equals(b.zustand);
        LinearLayout blk = block(parent, mangel);

        LinearLayout kopf = Ui.horizontal(a, 8);
        TextView name = Ui.text(kopf, b.name, com.google.android.material.R.style.TextAppearance_Material3_BodyLarge);
        name.setOnLongClickListener(v -> {
            bauteilBearbeiten(r, j);
            return true;
        });
        blk.setOnLongClickListener(v -> {
            bauteilBearbeiten(r, j);
            return true;
        });
        kopf.addView(name, Ui.gewicht(1));

        MaterialButtonToggleGroup g = new MaterialButtonToggleGroup(a);
        g.setSingleSelection(true);
        MaterialButton ok = statusKnopf("i.O.", "in Ordnung");
        MaterialButton mg = statusKnopf("Mangel", "Mangel");
        MaterialButton nv = statusKnopf("n.v.", "nicht vorhanden");
        g.addView(ok);
        g.addView(mg);
        g.addView(nv);
        if (Zustand.OK.equals(b.zustand)) g.check(ok.getId());
        if (mangel) g.check(mg.getId());
        if (Zustand.NV.equals(b.zustand)) g.check(nv.getId());
        int gruen = a.getColor(R.color.status_ok);
        if (Zustand.OK.equals(b.zustand)) {
            ok.setBackgroundTintList(ColorStateList.valueOf(a.getColor(R.color.status_ok_container)));
            ok.setTextColor(gruen);
            ok.setStrokeColor(ColorStateList.valueOf(gruen));
        }
        if (mangel) {
            mg.setBackgroundTintList(ColorStateList.valueOf(Ui.farbe(parent, com.google.android.material.R.attr.colorErrorContainer)));
            mg.setTextColor(Ui.farbe(parent, com.google.android.material.R.attr.colorOnErrorContainer));
        }
        g.addOnButtonCheckedListener((group, id, checked) -> {
            int sel = group.getCheckedButtonId();
            String neu = sel == ok.getId() ? Zustand.OK : sel == mg.getId() ? Zustand.MANGEL : sel == nv.getId() ? Zustand.NV : Zustand.OFFEN;
            if (neu.equals(b.zustand)) return;
            b.zustand = neu;
            a.geaendert();
            group.post(() -> a.zeichnen(true));
        });
        kopf.addView(g);
        blk.addView(kopf, Ui.breit());

        if (!b.vorherZustand.isEmpty()) {
            String vorher = "Bei Übergabe" + (p.vorlageDatum.isEmpty() ? "" : " am " + p.vorlageDatum) + ": " + Zustand.text(b.vorherZustand)
                    + (b.vorherBemerkung.isEmpty() ? "" : " – " + b.vorherBemerkung);
            Ui.hinweis(blk, vorher);
        }

        if (mangel || !b.bemerkung.isEmpty() || !b.fotos.isEmpty()) {
            TextInputEditText et = Ui.feld(blk, mangel ? "Mangel beschreiben" : "Bemerkung", b.bemerkung,
                    InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                    s -> { b.bemerkung = s; a.geaendert(); });
            et.setMinLines(1);
            a.fotoLeiste(blk, b.fotos, "bauteil:" + ri + ":" + j);
        }
    }

    private MaterialButton statusKnopf(String text, String beschreibung) {
        MaterialButton b = new MaterialButton(a, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setId(View.generateViewId());
        b.setText(text);
        b.setContentDescription(beschreibung);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(Ui.dp(a, 10), 0, Ui.dp(a, 10), 0);
        b.setTextSize(13);
        b.setInsetTop(0);
        b.setInsetBottom(0);
        b.setMinHeight(Ui.dp(a, 44));
        return b;
    }

    private void neuerRaum() {
        p.raeume.add(Raum.neu());
        a.raumIndex = p.raeume.size() - 1;
        a.geaendert();
        a.zeichnen(false);
    }

    private void bauteilHinzufuegen(Raum r) {
        new MaterialAlertDialogBuilder(a)
                .setTitle("Bauteil hinzufügen")
                .setItems(BAUTEILE, (d, i) -> {
                    if ("Sonstiges".equals(BAUTEILE[i])) {
                        textDialog("Bauteil benennen", "", name -> {
                            r.bauteile.add(new Bauteil(name));
                            a.geaendert();
                            a.zeichnen(true);
                        });
                        return;
                    }
                    r.bauteile.add(new Bauteil(BAUTEILE[i]));
                    a.geaendert();
                    a.zeichnen(true);
                })
                .setNegativeButton("Abbrechen", null)
                .show();
    }

    private void bauteilBearbeiten(Raum r, int j) {
        Bauteil b = r.bauteile.get(j);
        new MaterialAlertDialogBuilder(a)
                .setTitle(b.name)
                .setItems(new String[]{"Umbenennen", "Entfernen"}, (d, i) -> {
                    if (i == 0) {
                        textDialog("Bauteil umbenennen", b.name, name -> {
                            b.name = name;
                            a.geaendert();
                            a.zeichnen(true);
                        });
                    } else {
                        r.bauteile.remove(j);
                        a.geaendert();
                        a.zeichnen(true);
                    }
                })
                .show();
    }

    interface Fertig {
        void text(String s);
    }

    void textDialog(String titel, String vorgabe, Fertig fertig) {
        LinearLayout box = Ui.vertikal(a, 0);
        int pd = Ui.dp(a, 20);
        box.setPadding(pd, Ui.dp(a, 8), pd, 0);
        TextInputEditText et = Ui.feld(box, "Name", vorgabe, null);
        new MaterialAlertDialogBuilder(a)
                .setTitle(titel)
                .setView(box)
                .setPositiveButton("OK", (d, w) -> {
                    String s = et.getText() == null ? "" : et.getText().toString().trim();
                    if (!s.isEmpty()) fertig.text(s);
                })
                .setNegativeButton("Abbrechen", null)
                .show();
    }
}
