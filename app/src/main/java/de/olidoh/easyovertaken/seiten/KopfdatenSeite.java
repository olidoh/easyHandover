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
import java.util.List;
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
import de.olidoh.easyovertaken.util.Textbausteine;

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

        // Freier Text im Bericht (nach Schluesseln, vor Unterschriften)
        LinearLayout ft = Ui.karte(seite, "Text im Bericht");
        Ui.hinweis(ft, "Erscheint im PDF nach den Schlüsseln und vor den Unterschriften, z. B. Hausordnung, Hinweise zur Kaution "
                + "oder Vereinbarungen. Häufig genutzte Texte als Textbaustein speichern und in anderen Protokollen einfügen.");
        TextInputEditText ftTitel = Ui.feld(ft, "Überschrift (leer = „Hinweise“)", p.freitextUeberschrift,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, s -> { p.freitextUeberschrift = s; a.geaendert(); });
        TextInputEditText ftText = Ui.feld(ft, "Text", p.freitext,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                s -> { p.freitext = s; a.geaendert(); });
        ftText.setMinLines(4);
        LinearLayout ftKnoepfe = Ui.horizontal(a, 8);
        ftKnoepfe.addView(Ui.knopfTonal(a, "Baustein einfügen", R.drawable.ic_add, k -> bausteinWaehlen(ftTitel, ftText)),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        ftKnoepfe.addView(Ui.knopfRahmen(a, "Als Baustein speichern", 0, k -> bausteinSpeichern()),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        ft.addView(ftKnoepfe, Ui.breit());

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

    // ------------------------------------------------------------------ Textbausteine

    private void bausteinWaehlen(TextInputEditText titel, TextInputEditText text) {
        Textbausteine tb = new Textbausteine(a);
        List<Textbausteine.Baustein> l = tb.alle();
        if (l.isEmpty()) {
            Toast.makeText(a, "Noch keine Textbausteine gespeichert", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] namen = new String[l.size()];
        for (int i = 0; i < l.size(); i++) namen[i] = l.get(i).name;
        new MaterialAlertDialogBuilder(a)
                .setTitle("Textbaustein einfügen")
                .setItems(namen, (d, w) -> {
                    Textbausteine.Baustein b = l.get(w);
                    Runnable setzen = () -> {
                        titel.setText(b.ueberschrift);
                        text.setText(b.text);
                        p.freitextUeberschrift = b.ueberschrift;
                        p.freitext = b.text;
                        a.geaendert();
                    };
                    if (p.freitext.trim().isEmpty()) setzen.run();
                    else new MaterialAlertDialogBuilder(a)
                            .setTitle("Vorhandenen Text ersetzen?")
                            .setMessage("Der Text im Bericht wird durch „" + b.name + "“ ersetzt.")
                            .setPositiveButton("Ersetzen", (d2, w2) -> setzen.run())
                            .setNegativeButton("Abbrechen", null)
                            .show();
                })
                .setNeutralButton("Bausteine löschen …", (d, w) -> bausteineLoeschen())
                .setNegativeButton("Abbrechen", null)
                .show();
    }

    private void bausteinSpeichern() {
        if (p.freitext.trim().isEmpty()) {
            Toast.makeText(a, "Bitte zuerst einen Text eingeben", Toast.LENGTH_SHORT).show();
            return;
        }
        Textbausteine tb = new Textbausteine(a);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(a, 20);
        box.setPadding(pad, Ui.dp(a, 8), pad, 0);
        String vorschlag = !p.freitextUeberschrift.trim().isEmpty() ? p.freitextUeberschrift.trim()
                : p.freitext.trim().split("\n")[0];
        if (vorschlag.length() > 40) vorschlag = vorschlag.substring(0, 40).trim() + " …";
        TextInputEditText name = Ui.feld(box, "Name des Bausteins", vorschlag, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, null);
        new MaterialAlertDialogBuilder(a)
                .setTitle("Als Textbaustein speichern")
                .setView(box)
                .setPositiveButton("Speichern", (d, w) -> {
                    String n = name.getText() == null ? "" : name.getText().toString().trim();
                    if (n.isEmpty()) {
                        Toast.makeText(a, "Bitte einen Namen angeben", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Runnable sp = () -> {
                        tb.speichern(new Textbausteine.Baustein(n, p.freitextUeberschrift.trim(), p.freitext));
                        Toast.makeText(a, "Textbaustein „" + n + "“ gespeichert", Toast.LENGTH_SHORT).show();
                    };
                    if (!tb.vorhanden(n)) sp.run();
                    else new MaterialAlertDialogBuilder(a)
                            .setTitle("Baustein ersetzen?")
                            .setMessage("Es gibt schon einen Textbaustein „" + n + "“.")
                            .setPositiveButton("Ersetzen", (d2, w2) -> sp.run())
                            .setNegativeButton("Abbrechen", null)
                            .show();
                })
                .setNegativeButton("Abbrechen", null)
                .show();
    }

    private void bausteineLoeschen() {
        Textbausteine tb = new Textbausteine(a);
        List<Textbausteine.Baustein> l = tb.alle();
        String[] namen = new String[l.size()];
        boolean[] wahl = new boolean[l.size()];
        for (int i = 0; i < l.size(); i++) namen[i] = l.get(i).name;
        new MaterialAlertDialogBuilder(a)
                .setTitle("Textbausteine löschen")
                .setMultiChoiceItems(namen, wahl, (d, w, an) -> wahl[w] = an)
                .setPositiveButton("Löschen", (d, w) -> {
                    int n = 0;
                    for (int i = 0; i < wahl.length; i++) if (wahl[i]) { tb.loeschen(namen[i]); n++; }
                    if (n > 0) Toast.makeText(a, n + " Textbaustein(e) gelöscht", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Abbrechen", null)
                .show();
    }
}
