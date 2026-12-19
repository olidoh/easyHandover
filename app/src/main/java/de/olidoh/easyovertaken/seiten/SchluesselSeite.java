package de.olidoh.easyovertaken.seiten;

import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;

import de.olidoh.easyovertaken.ProtokollActivity;
import de.olidoh.easyovertaken.R;
import de.olidoh.easyovertaken.model.Schluessel;
import de.olidoh.easyovertaken.ui.Ui;

public class SchluesselSeite extends Seite {
    static final String[] ARTEN = {
            "Haupteingang", "Wohnungstür", "Bürotür", "Briefkasten", "Keller", "Garage", "Hallentor", "Nebeneingang",
            "Transponder / Karte", "Fernbedienung", "Fenstergriff", "Schrank / Spind", "Sonstiger"
    };

    public SchluesselSeite(ProtokollActivity a) {
        super(a);
    }

    @Override
    void inhalt(LinearLayout seite) {
        LinearLayout k = Ui.karte(seite, "Schlüssel");
        if (p.schluessel.isEmpty()) Ui.hinweis(k, "Noch keine Schlüssel erfasst.");
        for (int i = 0; i < p.schluessel.size(); i++) schluessel(k, i);
        k.addView(Ui.knopfRahmen(a, "Schlüssel hinzufügen", R.drawable.ic_add, v -> {
            p.schluessel.add(new Schluessel());
            a.geaendert();
            a.zeichnen(true);
        }), Ui.breit());

        LinearLayout f = Ui.karte(seite, "Fotos der Schlüssel");
        a.fotoLeiste(f, p.schluesselFotos, "schluessel");

        weiter(seite, "weiter: Abschluss", ProtokollActivity.TAB_ABSCHLUSS);
    }

    private void schluessel(LinearLayout parent, int i) {
        Schluessel s = p.schluessel.get(i);
        LinearLayout b = block(parent, false);
        Ui.auswahl(b, "Bezeichnung", ARTEN, s.bezeichnung, t -> { s.bezeichnung = t; a.geaendert(); });
        Ui.feld(b, "Schlüsselnummer / Schließanlage", s.nummer, t -> { s.nummer = t; a.geaendert(); });

        LinearLayout row = Ui.horizontal(a, 4);
        TextView lab = Ui.text(row, "Anzahl", com.google.android.material.R.style.TextAppearance_Material3_BodyLarge);
        row.addView(lab, Ui.gewicht(1));
        TextView zahl = Ui.text(row, String.valueOf(s.anzahl), com.google.android.material.R.style.TextAppearance_Material3_TitleMedium);
        zahl.setGravity(Gravity.CENTER);
        zahl.setMinWidth(Ui.dp(a, 32));
        MaterialButton minus = rund("−", "Anzahl verringern");
        MaterialButton plus = rund("+", "Anzahl erhöhen");
        minus.setOnClickListener(v -> {
            if (s.anzahl > 0) s.anzahl--;
            zahl.setText(String.valueOf(s.anzahl));
            a.geaendert();
        });
        plus.setOnClickListener(v -> {
            s.anzahl++;
            zahl.setText(String.valueOf(s.anzahl));
            a.geaendert();
        });
        row.addView(minus);
        row.addView(zahl);
        row.addView(plus);
        b.addView(row, Ui.breit());
        if (s.vorherAnzahl >= 0) Ui.hinweis(b, "Bei Übergabe: " + s.vorherAnzahl + " Stück");

        MaterialButton weg = Ui.knopfText(a, "Schlüssel entfernen", v -> {
            p.schluessel.remove(i);
            a.geaendert();
            a.zeichnen(true);
        });
        weg.setIconResource(R.drawable.ic_delete);
        b.addView(weg);
    }

    private MaterialButton rund(String text, String beschreibung) {
        MaterialButton b = new MaterialButton(a, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setText(text);
        b.setTextSize(18);
        b.setContentDescription(beschreibung);
        int g = Ui.dp(a, 48);
        b.setMinWidth(g);
        b.setMinimumWidth(g);
        b.setPadding(0, 0, 0, 0);
        return b;
    }
}
