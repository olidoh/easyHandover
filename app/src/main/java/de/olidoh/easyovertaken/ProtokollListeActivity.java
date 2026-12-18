package de.olidoh.easyovertaken;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;
import java.util.Locale;

import de.olidoh.easyovertaken.model.Protokoll;
import de.olidoh.easyovertaken.model.ProtokollStore;
import de.olidoh.easyovertaken.model.Teilnehmer;
import de.olidoh.easyovertaken.ui.Ui;
import de.olidoh.easyovertaken.util.Rand;

/**
 * Alle Protokolle mit Suche und Filter. Mit {@link #EXTRA_AUSWAHL} dient die Seite zur Wahl einer Uebergabe,
 * aus der eine Abnahme entsteht.
 */
public class ProtokollListeActivity extends AppCompatActivity {
    public static final String EXTRA_AUSWAHL = "auswahl";

    private static final String[] FILTER = {"Alle", "Übergaben", "Abnahmen", "Entwürfe", "Abgeschlossen"};

    private ProtokollStore store;
    private LinearLayout liste;
    private String suche = "";
    private int filter = 0;
    private boolean auswahl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_protokoll);
        store = new ProtokollStore(this);
        auswahl = getIntent().getBooleanExtra(EXTRA_AUSWAHL, false);
        if (auswahl) filter = 1;
        if (savedInstanceState != null) {
            suche = savedInstanceState.getString("suche", "");
            filter = savedInstanceState.getInt("filter", filter);
        }

        MaterialToolbar tb = findViewById(R.id.toolbar);
        tb.setTitle(auswahl ? "Übergabe auswählen" : "Protokolle");
        tb.setNavigationOnClickListener(v -> finish());
        tb.setNavigationContentDescription("Zurück");
        findViewById(R.id.tabs).setVisibility(android.view.View.GONE);
        Rand.anwenden(this, findViewById(R.id.kopf), findViewById(R.id.scroll));

        LinearLayout inhalt = findViewById(R.id.inhalt);
        LinearLayout kopf = Ui.vertikal(this, 8);
        int pd = Ui.dp(this, 12);
        kopf.setPadding(pd, pd, pd, 0);
        TextInputEditText feld = Ui.feld(kopf, "Suchen: Adresse, Mieter, Mietpartei, Datum, Person …", suche,
                InputType.TYPE_CLASS_TEXT, s -> {
                    suche = s;
                    zeigen();
                });
        TextInputLayout til = Ui.feldLayout(feld);
        til.setStartIconDrawable(R.drawable.ic_search);
        til.setEndIconMode(TextInputLayout.END_ICON_CLEAR_TEXT);

        if (!auswahl) {
            HorizontalScrollView hs = new HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            ChipGroup cg = new ChipGroup(this);
            cg.setSingleLine(true);
            cg.setSingleSelection(true);
            cg.setSelectionRequired(true);
            for (int i = 0; i < FILTER.length; i++) {
                Chip c = new Chip(this, null, com.google.android.material.R.attr.chipStyle);
                c.setText(FILTER[i]);
                c.setCheckable(true);
                c.setId(android.view.View.generateViewId());
                c.setChecked(i == filter);
                final int idx = i;
                c.setOnClickListener(v -> {
                    filter = idx;
                    zeigen();
                });
                cg.addView(c);
            }
            hs.addView(cg);
            kopf.addView(hs, Ui.breit());
        }
        inhalt.addView(kopf, Ui.breit());
        liste = Ui.vertikal(this, 0);
        inhalt.addView(liste, Ui.breit());
    }

    @Override
    protected void onResume() {
        super.onResume();
        zeigen();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("suche", suche);
        out.putInt("filter", filter);
    }

    private void zeigen() {
        liste.removeAllViews();
        List<Protokoll> alle = store.alle();
        int n = 0;
        for (Protokoll p : alle) {
            if (!passtFilter(p) || !passtSuche(p)) continue;
            n++;
            Ui.kachel(liste, p.istUebergabe() ? R.drawable.ic_key : R.drawable.ic_fact_check, p.titel(), MainActivity.untertitel(p), v -> waehlen(p));
        }
        if (n == 0) {
            LinearLayout leer = Ui.vertikal(this, 0);
            int pd = Ui.dp(this, 16);
            leer.setPadding(pd, pd, pd, 0);
            Ui.hinweis(leer, alle.isEmpty() ? "Noch keine Protokolle vorhanden." : "Keine Protokolle gefunden.");
            liste.addView(leer, Ui.breit());
        } else {
            LinearLayout zahl = Ui.vertikal(this, 0);
            int pd = Ui.dp(this, 16);
            zahl.setPadding(pd, Ui.dp(this, 4), pd, 0);
            Ui.hinweis(zahl, n == 1 ? "1 Protokoll" : n + " Protokolle");
            liste.addView(zahl, 0, Ui.breit());
        }
    }

    private boolean passtFilter(Protokoll p) {
        switch (filter) {
            case 1: return p.istUebergabe();
            case 2: return !p.istUebergabe();
            case 3: return !p.istAbgeschlossen();
            case 4: return p.istAbgeschlossen();
            default: return true;
        }
    }

    private boolean passtSuche(Protokoll p) {
        if (suche.isEmpty()) return true;
        StringBuilder sb = new StringBuilder();
        sb.append(p.liegenschaft).append(' ').append(p.mieteinheit).append(' ').append(p.mieter).append(' ')
                .append(p.kunde).append(' ').append(p.kunde2).append(' ').append(p.kunde3).append(' ').append(p.neueAdresse()).append(' ')
                .append(p.datum).append(' ').append(p.artText()).append(' ');
        for (Teilnehmer t : p.teilnehmer) sb.append(t.name).append(' ').append(t.email).append(' ');
        String text = sb.toString().toLowerCase(Locale.GERMANY);
        for (String wort : suche.toLowerCase(Locale.GERMANY).split("\\s+")) {
            if (!wort.isEmpty() && !text.contains(wort)) return false;
        }
        return true;
    }

    private void waehlen(Protokoll p) {
        if (auswahl) {
            Protokoll a = p.alsAbnahme();
            store.speichern(a);
            startActivity(new Intent(this, ProtokollActivity.class).putExtra(ProtokollActivity.EXTRA_ID, a.id));
            finish();
        } else {
            startActivity(new Intent(this, ProtokollActivity.class).putExtra(ProtokollActivity.EXTRA_ID, p.id));
        }
    }
}
