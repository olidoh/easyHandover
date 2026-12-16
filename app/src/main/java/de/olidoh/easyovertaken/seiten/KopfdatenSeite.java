package de.olidoh.easyovertaken.seiten;

import android.text.InputType;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

import de.olidoh.easyovertaken.ProtokollActivity;
import de.olidoh.easyovertaken.R;
import de.olidoh.easyovertaken.model.Protokoll;
import de.olidoh.easyovertaken.model.Teilnehmer;
import de.olidoh.easyovertaken.ui.Ui;
import de.olidoh.easyovertaken.util.Standort;

public class KopfdatenSeite extends Seite {
    static final String[] ROLLEN = {"Vermieter", "Mieter", "Vertreter Vermieter", "Vertreter Mieter", "Hausverwaltung", "Makler", "Sachverständiger", "Zeuge"};
    static final String[] BUNDESLAENDER = {"Baden-Württemberg", "Bayern", "Berlin", "Brandenburg", "Bremen", "Hamburg", "Hessen",
            "Mecklenburg-Vorpommern", "Niedersachsen", "Nordrhein-Westfalen", "Rheinland-Pfalz", "Saarland", "Sachsen",
            "Sachsen-Anhalt", "Schleswig-Holstein", "Thüringen"};

    public KopfdatenSeite(ProtokollActivity a) {
        super(a);
    }

    @Override
    void inhalt(LinearLayout seite) {
        // Art des Protokolls
        LinearLayout art = Ui.karte(seite, "Art des Protokolls");
        MaterialButtonToggleGroup g = new MaterialButtonToggleGroup(a);
        g.setSingleSelection(true);
        g.setSelectionRequired(true);
        MaterialButton ue = new MaterialButton(a, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        ue.setId(View.generateViewId());
        ue.setText("Übergabe");
        MaterialButton ab = new MaterialButton(a, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        ab.setId(View.generateViewId());
        ab.setText("Abnahme");
        g.addView(ue, Ui.gewicht(1));
        g.addView(ab, Ui.gewicht(1));
        g.check(p.istUebergabe() ? ue.getId() : ab.getId());
        g.addOnButtonCheckedListener((group, id, checked) -> {
            if (!checked) return;
            p.art = id == ue.getId() ? Protokoll.UEBERGABE : Protokoll.ABNAHME;
            a.titelSetzen();
            a.geaendert();
        });
        art.addView(g, Ui.breit());
        if (!p.vorlageDatum.isEmpty()) Ui.hinweis(art, "Vorbelegt aus der Übergabe vom " + p.vorlageDatum + ".");

        // Objekt
        LinearLayout obj = Ui.karte(seite, "Objekt");
        TextInputEditText datum = Ui.feld(obj, "Datum " + p.artText(), p.datum, null);
        datum.setFocusable(false);
        datum.setOnClickListener(v -> datumWaehlen(datum));
        Ui.feldLayout(datum).setEndIconMode(com.google.android.material.textfield.TextInputLayout.END_ICON_CUSTOM);
        Ui.feldLayout(datum).setEndIconDrawable(R.drawable.ic_event);
        Ui.feldLayout(datum).setEndIconContentDescription("Datum wählen");
        Ui.feldLayout(datum).setEndIconOnClickListener(v -> datumWaehlen(datum));

        TextInputEditText lieg = Ui.feld(obj, "Adresse der Liegenschaft", p.liegenschaft, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS | InputType.TYPE_TEXT_FLAG_CAP_WORDS,
                s -> { p.liegenschaft = s; a.titelSetzen(); a.geaendert(); });
        obj.addView(Ui.knopfTonal(a, "Adresse vom Standort übernehmen", R.drawable.ic_my_location, v -> standort(lieg)), Ui.breit());
        Ui.feld(obj, "Adresse / Lage der Mieteinheit", p.mieteinheit, s -> { p.mieteinheit = s; a.geaendert(); });
        Ui.feld(obj, "Fläche [m²]", p.flaeche, InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, s -> { p.flaeche = s; a.geaendert(); });
        Ui.feld(obj, "Mieter", p.mieter, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, s -> { p.mieter = s; a.geaendert(); });

        // Vertragsdaten
        LinearLayout v = Ui.karte(seite, "Vertragsdaten");
        Ui.feld(v, "Kunde", p.kunde, s -> { p.kunde = s; a.geaendert(); });
        Ui.auswahl(v, "Bundesland", BUNDESLAENDER, p.bundesland, s -> { p.bundesland = s; a.geaendert(); });
        Ui.feld(v, "Stadt", p.stadt, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, s -> { p.stadt = s; a.geaendert(); });
        Ui.feld(v, "Adresse (Kunde)", p.adresse, s -> { p.adresse = s; a.geaendert(); });
        Ui.feld(v, "Key Account Management", p.keyAccount, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, s -> { p.keyAccount = s; a.geaendert(); });
        Ui.feld(v, "Property Manager", p.propertyManager, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, s -> { p.propertyManager = s; a.geaendert(); });
        Ui.feld(v, "KPM", p.kpm, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, s -> { p.kpm = s; a.geaendert(); });
        Ui.feld(v, "TPM", p.tpm, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, s -> { p.tpm = s; a.geaendert(); });
        LinearLayout mv = Ui.horizontal(a, 10);
        LinearLayout mv1 = Ui.vertikal(a, 0), mv2 = Ui.vertikal(a, 0);
        mv.addView(mv1, Ui.gewicht(1));
        mv.addView(mv2, Ui.gewicht(1));
        Ui.feld(mv1, "Beginn MV-Vertrag", p.mvBeginn, InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_DATE, s -> { p.mvBeginn = s; a.geaendert(); });
        Ui.feld(mv2, "Ende MV-Vertrag", p.mvEnde, InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_DATE, s -> { p.mvEnde = s; a.geaendert(); });
        v.addView(mv, Ui.breit());

        // Teilnehmende
        LinearLayout t = Ui.karte(seite, "Teilnehmende");
        for (int i = 0; i < p.teilnehmer.size(); i++) {
            Teilnehmer tn = p.teilnehmer.get(i);
            LinearLayout b = block(t, false);
            Ui.auswahl(b, "Rolle", ROLLEN, tn.rolle, s -> { tn.rolle = s; a.geaendert(); });
            Ui.feld(b, "Vor- und Nachname", tn.name, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME | InputType.TYPE_TEXT_FLAG_CAP_WORDS,
                    s -> { tn.name = s; a.geaendert(); });
            Ui.feld(b, "E-Mail (für den Versand)", tn.email, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                    s -> { tn.email = s; a.geaendert(); });
            final int idx = i;
            MaterialButton weg = Ui.knopfText(a, "Person entfernen", x -> new MaterialAlertDialogBuilder(a)
                    .setTitle("Person entfernen?")
                    .setMessage(tn.hatUnterschrieben() ? "Die Unterschrift dieser Person wird ebenfalls entfernt." : null)
                    .setPositiveButton("Entfernen", (d, w) -> {
                        p.teilnehmer.remove(idx);
                        a.geaendert();
                        a.zeichnen(true);
                    })
                    .setNegativeButton("Abbrechen", null)
                    .show());
            weg.setIconResource(R.drawable.ic_delete);
            b.addView(weg);
        }
        t.addView(Ui.knopfRahmen(a, "Person hinzufügen", R.drawable.ic_person_add, x -> {
            Teilnehmer neu = new Teilnehmer();
            neu.rolle = p.teilnehmer.isEmpty() ? "Vermieter" : "";
            p.teilnehmer.add(neu);
            a.geaendert();
            a.zeichnen(true);
        }), Ui.breit());

        weiter(seite, "weiter: Räume", ProtokollActivity.TAB_RAEUME);
    }

    private void datumWaehlen(TextInputEditText feld) {
        SimpleDateFormat f = new SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        long sel = MaterialDatePicker.todayInUtcMilliseconds();
        try {
            Date d = f.parse(p.datum);
            if (d != null) sel = d.getTime();
        } catch (ParseException ignored) {
        }
        MaterialDatePicker<Long> dp = MaterialDatePicker.Builder.datePicker().setTitleText("Datum").setSelection(sel).build();
        dp.addOnPositiveButtonClickListener(ms -> {
            p.datum = f.format(new Date(ms));
            feld.setText(p.datum);
            a.geaendert();
        });
        dp.show(a.getSupportFragmentManager(), "datum");
    }

    private void standort(TextInputEditText lieg) {
        a.mitStandort(() -> {
            Toast.makeText(a, "Standort wird ermittelt …", Toast.LENGTH_SHORT).show();
            Standort.ermitteln(a, e -> {
                if (e.fehler != null) {
                    Toast.makeText(a, e.fehler, Toast.LENGTH_LONG).show();
                    return;
                }
                p.liegenschaft = e.adresse();
                if (p.stadt.isEmpty() && !e.ort.isEmpty()) p.stadt = e.ort.replaceFirst("^\\d+\\s*", "");
                if (p.bundesland.isEmpty()) p.bundesland = e.bundesland;
                a.titelSetzen();
                a.geaendert();
                a.zeichnen(true);
            });
        });
    }
}
