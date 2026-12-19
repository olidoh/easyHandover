package de.olidoh.easyovertaken.seiten;

import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.LinearLayout;

import de.olidoh.easyovertaken.ProtokollActivity;
import de.olidoh.easyovertaken.model.Protokoll;
import de.olidoh.easyovertaken.ui.Ui;

/** Gemeinsame Grundlage der Reiter. */
abstract class Seite {
    final ProtokollActivity a;
    final Protokoll p;

    Seite(ProtokollActivity a) {
        this.a = a;
        this.p = a.p();
    }

    abstract void inhalt(LinearLayout seite);

    public void bauen(LinearLayout seite) {
        inhalt(seite);
    }

    /** Weisser, abgerundeter Block innerhalb einer Karte. */
    LinearLayout block(LinearLayout parent, boolean hervorheben) {
        LinearLayout b = Ui.vertikal(a, 10);
        int pd = Ui.dp(a, 12);
        b.setPadding(pd, pd, pd, pd);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(Ui.dp(a, 12));
        bg.setColor(Ui.farbe(parent, com.google.android.material.R.attr.colorSurfaceContainerLowest));
        if (hervorheben) bg.setStroke(Ui.dp(a, 1.5f), Ui.farbe(parent, androidx.appcompat.R.attr.colorError));
        b.setBackground(bg);
        parent.addView(b, Ui.breit());
        return b;
    }

    /** "weiter"-Knopf am Seitenende. */
    void weiter(LinearLayout seite, String text, int tab) {
        LinearLayout box = Ui.vertikal(a, 0);
        int pd = Ui.dp(a, 12);
        box.setPadding(pd, pd, pd, 0);
        box.addView(Ui.knopfPrimaer(a, text, 0, v -> a.zuTab(tab)), Ui.breit());
        seite.addView(box, Ui.breit());
    }

    static void sichtbar(View v, boolean an) {
        v.setVisibility(an ? View.VISIBLE : View.GONE);
    }
}
