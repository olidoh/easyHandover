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
import com.google.android.material.textfield.TextInputLayout;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.function.Consumer;
import java.util.function.Supplier;

import de.olidoh.easyovertaken.ProtokollActivity;
import de.olidoh.easyovertaken.R;
import de.olidoh.easyovertaken.model.Protokoll;
import de.olidoh.easyovertaken.model.Teilnehmer;
import de.olidoh.easyovertaken.ui.Ui;
import de.olidoh.easyovertaken.util.Standort;

public class KopfdatenSeite extends Seite {
    static final String[] ROLLEN = {"Vermieter", "Mieter", "Vertreter Vermieter", "Vertreter Mieter", "Hausverwaltung", "Makler", "Sachverständiger", "Zeuge"};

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
        datumsFeld(obj, "Datum " + p.artText(), () -> p.datum, t -> p.datum = t);

        TextInputEditText lieg = Ui.feld(obj, "Adresse der Liegenschaft", p.liegenschaft, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS | InputType.TYPE_TEXT_FLAG_CAP_WORDS,
                s -> { p.liegenschaft = s; a.titelSetzen(); a.geaendert(); });
        obj.addView(Ui.knopfTonal(a, "Adresse vom Standort übernehmen", R.drawable.ic_my_location, v -> standort(lieg)), Ui.breit());
        Ui.feld(obj, "Adresse / Lage der Mieteinheit", p.mieteinheit, s -> { p.mieteinheit = s; a.geaendert(); });
        Ui.feld(obj, "Fläche [m²]", p.flaeche, InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, s -> { p.flaeche = s; a.geaendert(); });
        Ui.feld(obj, "Mieter", p.mieter, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, s -> { p.mieter = s; a.geaendert(); });

        // Vertragsdaten
        LinearLayout v = Ui.karte(seite, "Vertragsdaten");
        int name = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS;
        Ui.feld(v, "Name 1 Mietpartei gem. Mietvertrag", p.kunde, name, s -> { p.kunde = s; a.geaendert(); });
        Ui.feld(v, "Name 2 Mietpartei gem. Mietvertrag", p.kunde2, name, s -> { p.kunde2 = s; a.geaendert(); });
        Ui.feld(v, "Name 3 Mietpartei gem. Mietvertrag", p.kunde3, name, s -> { p.kunde3 = s; a.geaendert(); });
        datumsFeld(v, "Beginn Mietverwaltungsvertrag", () -> p.mvBeginn, t -> p.mvBeginn = t);
        datumsFeld(v, "Ende Mietverwaltungsvertrag", () -> p.mvEnde, t -> p.mvEnde = t);

        // Neue Adresse der Mietpartei
        LinearLayout adr = Ui.karte(seite, "Adresse neu");
        int postal = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS | InputType.TYPE_TEXT_FLAG_CAP_WORDS;
        Ui.feld(adr, "Straße Hausnr.", p.neuStrasse, postal, s -> { p.neuStrasse = s; a.geaendert(); });
        Ui.feld(adr, "PLZ", p.neuPlz, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS, s -> { p.neuPlz = s; a.geaendert(); });
        Ui.feld(adr, "Ort", p.neuOrt, postal, s -> { p.neuOrt = s; a.geaendert(); });
        Ui.feld(adr, "Land (falls außerhalb D)", p.neuLand, postal, s -> { p.neuLand = s; a.geaendert(); });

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

    /** Feld, das beim Antippen eine Datumsauswahl oeffnet; das Muelleimer-Symbol leert es. */
    private void datumsFeld(LinearLayout parent, String label, Supplier<String> lesen, Consumer<String> schreiben) {
        TextInputEditText feld = Ui.feld(parent, label, lesen.get(), null);
        feld.setFocusable(false);
        feld.setCursorVisible(false);
        feld.setOnClickListener(v -> datumWaehlen(feld, label, lesen, schreiben));
        TextInputLayout til = Ui.feldLayout(feld);
        til.setStartIconDrawable(R.drawable.ic_event);
        til.setStartIconContentDescription("Datum wählen");
        til.setStartIconOnClickListener(v -> datumWaehlen(feld, label, lesen, schreiben));
        til.setEndIconMode(TextInputLayout.END_ICON_CUSTOM);
        til.setEndIconDrawable(R.drawable.ic_delete);
        til.setEndIconContentDescription("Datum leeren");
        til.setEndIconOnClickListener(v -> {
            schreiben.accept("");
            feld.setText("");
            a.geaendert();
        });
    }

    private void datumWaehlen(TextInputEditText feld, String titel, Supplier<String> lesen, Consumer<String> schreiben) {
        SimpleDateFormat f = new SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        long sel = MaterialDatePicker.todayInUtcMilliseconds();
        try {
            Date d = f.parse(lesen.get());
            if (d != null) sel = d.getTime();
        } catch (ParseException ignored) {
        }
        MaterialDatePicker<Long> dp = MaterialDatePicker.Builder.datePicker().setTitleText(titel).setSelection(sel).build();
        dp.addOnPositiveButtonClickListener(ms -> {
            String t = f.format(new Date(ms));
            schreiben.accept(t);
            feld.setText(t);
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
                a.titelSetzen();
                a.geaendert();
                a.zeichnen(true);
            });
        });
    }
}
