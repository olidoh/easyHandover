package de.olidoh.easyovertaken.seiten;

import android.text.InputType;
import android.widget.LinearLayout;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import de.olidoh.easyovertaken.ProtokollActivity;
import de.olidoh.easyovertaken.R;
import de.olidoh.easyovertaken.model.Zaehler;
import de.olidoh.easyovertaken.ui.Ui;

public class ZaehlerSeite extends Seite {

    public ZaehlerSeite(ProtokollActivity a) {
        super(a);
    }

    @Override
    void inhalt(LinearLayout seite) {
        LinearLayout k = Ui.karte(seite, "Zählerstände");
        if (p.zaehler.isEmpty()) Ui.hinweis(k, "Noch keine Zähler erfasst.");
        for (int i = 0; i < p.zaehler.size(); i++) zaehler(k, i);
        k.addView(Ui.knopfRahmen(a, "Zähler hinzufügen", R.drawable.ic_add, v -> new MaterialAlertDialogBuilder(a)
                .setTitle("Zähler hinzufügen")
                .setItems(Zaehler.ARTEN, (d, w) -> {
                    p.zaehler.add(new Zaehler(Zaehler.ARTEN[w]));
                    a.geaendert();
                    a.zeichnen(true);
                })
                .setNegativeButton("Abbrechen", null)
                .show()), Ui.breit());
        weiter(seite, "weiter: Schlüssel", ProtokollActivity.TAB_SCHLUESSEL);
    }

    private void zaehler(LinearLayout parent, int i) {
        Zaehler z = p.zaehler.get(i);
        LinearLayout b = block(parent, false);
        TextInputEditText[] stand = new TextInputEditText[1];
        Ui.auswahl(b, "Zählerart", Zaehler.ARTEN, z.art, s -> {
            z.art = s;
            if (stand[0] != null) {
                String e = Zaehler.einheit(s);
                Ui.feldLayout(stand[0]).setSuffixText(e.isEmpty() ? null : e);
            }
            a.geaendert();
        });
        Ui.feld(b, "Zählernummer", z.nummer, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS, s -> { z.nummer = s; a.geaendert(); });
        stand[0] = Ui.feld(b, "Zählerstand", z.stand, InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, s -> { z.stand = s; a.geaendert(); });
        TextInputLayout til = Ui.feldLayout(stand[0]);
        String e = Zaehler.einheit(z.art);
        if (!e.isEmpty()) til.setSuffixText(e);
        if (!z.vorherStand.isEmpty()) til.setHelperText("Bei Übergabe: " + z.vorherStand + (e.isEmpty() ? "" : " " + e));
        a.fotoLeiste(b, z.fotos, "zaehler:" + i);
        MaterialButton weg = Ui.knopfText(a, "Zähler entfernen", v -> new MaterialAlertDialogBuilder(a)
                .setTitle("Zähler entfernen?")
                .setPositiveButton("Entfernen", (d, w) -> {
                    p.zaehler.remove(i);
                    a.geaendert();
                    a.zeichnen(true);
                })
                .setNegativeButton("Abbrechen", null)
                .show());
        weg.setIconResource(R.drawable.ic_delete);
        b.addView(weg);
    }
}
