package de.olidoh.easyovertaken.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.AttrRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.StyleRes;
import androidx.core.widget.TextViewCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import de.olidoh.easyovertaken.R;

/** Baut die immer gleichen Bausteine im easyTDD-Stil per Code. */
public final class Ui {
    private Ui() {}

    public interface Text {
        void neu(String text);
    }

    public static int dp(Context c, float dp) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, c.getResources().getDisplayMetrics()));
    }

    public static int farbe(View v, @AttrRes int attr) {
        return MaterialColors.getColor(v, attr);
    }

    public static LinearLayout.LayoutParams breit() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public static LinearLayout.LayoutParams gewicht(float w) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
    }

    public static LinearLayout vertikal(Context c, int abstandDp) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        if (abstandDp > 0) l.setDividerDrawable(new LueckenDrawable(dp(c, abstandDp)));
        if (abstandDp > 0) l.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        return l;
    }

    public static LinearLayout horizontal(Context c, int abstandDp) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        if (abstandDp > 0) {
            l.setDividerDrawable(new LueckenDrawable(dp(c, abstandDp)));
            l.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        }
        return l;
    }

    /** Abschnittskarte mit Ueberschrift; liefert den Inhaltsbereich. */
    public static LinearLayout karte(ViewGroup parent, String titel) {
        Context c = parent.getContext();
        MaterialCardView card = new MaterialCardView(c, null, com.google.android.material.R.attr.materialCardViewFilledStyle);
        card.setCardBackgroundColor(farbe(parent, com.google.android.material.R.attr.colorSurfaceContainerLow));
        card.setRadius(dp(c, 16));
        LinearLayout.LayoutParams lp = breit();
        lp.setMargins(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 4));
        parent.addView(card, lp);
        LinearLayout inner = vertikal(c, 12);
        int p = dp(c, 16);
        inner.setPadding(p, p, p, p);
        card.addView(inner);
        if (titel != null) inner.addView(text(inner, titel, R.style.TextAppearance_EasyOvertaken_SectionTitle));
        return inner;
    }

    public static TextView text(ViewGroup parent, String s, @StyleRes int appearance) {
        TextView t = new TextView(parent.getContext());
        TextViewCompat.setTextAppearance(t, appearance);
        t.setText(s);
        return t;
    }

    public static TextView hinweis(ViewGroup parent, String s) {
        TextView t = text(parent, s, com.google.android.material.R.style.TextAppearance_Material3_BodySmall);
        t.setTextColor(farbe(parent, com.google.android.material.R.attr.colorOnSurfaceVariant));
        parent.addView(t);
        return t;
    }

    /** Ueberschrift ueber einer Gruppe von Kacheln (Startseite). */
    public static void abschnitt(ViewGroup parent, String s) {
        TextView t = text(parent, s, R.style.TextAppearance_EasyOvertaken_Overline);
        t.setAllCaps(true);
        LinearLayout.LayoutParams lp = breit();
        Context c = parent.getContext();
        lp.setMargins(dp(c, 16), dp(c, 18), dp(c, 16), dp(c, 4));
        parent.addView(t, lp);
    }

    /** Klickbare Kachel mit Symbol, Titel, Untertitel und Pfeil (wie easyTDD-Startseite). */
    public static View kachel(ViewGroup parent, @DrawableRes int icon, String titel, String untertitel, View.OnClickListener klick) {
        Context c = parent.getContext();
        MaterialCardView card = new MaterialCardView(c, null, com.google.android.material.R.attr.materialCardViewElevatedStyle);
        card.setCardBackgroundColor(farbe(parent, com.google.android.material.R.attr.colorSurfaceContainerLow));
        LinearLayout.LayoutParams lp = breit();
        lp.setMargins(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
        parent.addView(card, lp);

        LinearLayout row = horizontal(c, 16);
        row.setMinimumHeight(dp(c, 72));
        row.setPadding(dp(c, 16), dp(c, 12), dp(c, 12), dp(c, 12));
        TypedValue tv = new TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
        row.setBackgroundResource(tv.resourceId);
        row.setOnClickListener(klick);
        card.addView(row);

        ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        iv.setBackgroundResource(R.drawable.bg_icon_tile);
        int ip = dp(c, 12);
        iv.setPadding(ip, ip, ip, ip);
        iv.setImageTintList(ColorStateList.valueOf(farbe(parent, com.google.android.material.R.attr.colorOnPrimaryContainer)));
        iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(iv, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));

        LinearLayout texte = vertikal(c, 2);
        texte.addView(text(texte, titel, R.style.TextAppearance_EasyOvertaken_ActionTitle));
        if (untertitel != null && !untertitel.isEmpty())
            texte.addView(text(texte, untertitel, R.style.TextAppearance_EasyOvertaken_ActionSubtitle));
        row.addView(texte, gewicht(1));

        ImageView chev = new ImageView(c);
        chev.setImageResource(R.drawable.ic_chevron_right);
        chev.setImageTintList(ColorStateList.valueOf(farbe(parent, com.google.android.material.R.attr.colorOnSurfaceVariant)));
        chev.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(chev, new LinearLayout.LayoutParams(dp(c, 24), dp(c, 24)));
        return row;
    }

    public static TextInputEditText feld(ViewGroup parent, String label, String wert, int inputType, Text aenderung) {
        TextInputLayout til = (TextInputLayout) LayoutInflater.from(parent.getContext()).inflate(R.layout.feld_text, parent, false);
        til.setHint(label);
        TextInputEditText et = til.findViewById(R.id.eingabe);
        et.setInputType(inputType);
        if ((inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0) {
            et.setMinLines(2);
            et.setMaxLines(8);
        }
        et.setText(wert);
        beiAenderung(et, aenderung);
        parent.addView(til, breit());
        return et;
    }

    public static TextInputEditText feld(ViewGroup parent, String label, String wert, Text aenderung) {
        return feld(parent, label, wert, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, aenderung);
    }

    public static TextInputLayout feldLayout(TextInputEditText et) {
        View v = et;
        while (v != null && !(v instanceof TextInputLayout)) v = (View) v.getParent();
        return (TextInputLayout) v;
    }

    /** Auswahlliste, in die man auch frei schreiben kann. */
    public static MaterialAutoCompleteTextView auswahl(ViewGroup parent, String label, String[] werte, String wert, Text aenderung) {
        TextInputLayout til = (TextInputLayout) LayoutInflater.from(parent.getContext()).inflate(R.layout.feld_auswahl, parent, false);
        til.setHint(label);
        MaterialAutoCompleteTextView ac = til.findViewById(R.id.eingabe);
        ac.setText(wert, false);
        ac.setAdapter(new ArrayAdapter<>(parent.getContext(), android.R.layout.simple_list_item_1, werte));
        ac.setThreshold(0);
        ac.setOnClickListener(v -> ac.showDropDown());
        beiAenderung(ac, aenderung);
        parent.addView(til, breit());
        return ac;
    }

    public static void beiAenderung(TextView tv, Text aenderung) {
        if (aenderung == null) return;
        tv.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) {
                aenderung.neu(e.toString().trim());
            }
        });
    }

    public static MaterialButton knopfPrimaer(Context c, String s, @DrawableRes int icon, View.OnClickListener l) {
        MaterialButton b = new MaterialButton(c);
        b.setText(s);
        if (icon != 0) b.setIconResource(icon);
        b.setOnClickListener(l);
        b.setMinHeight(dp(c, 48));
        return b;
    }

    public static MaterialButton knopfTonal(Context c, String s, @DrawableRes int icon, View.OnClickListener l) {
        MaterialButton b = knopfPrimaer(c, s, icon, l);
        b.post(() -> {
            b.setBackgroundTintList(ColorStateList.valueOf(farbe(b, com.google.android.material.R.attr.colorPrimaryContainer)));
            int fg = farbe(b, com.google.android.material.R.attr.colorOnPrimaryContainer);
            b.setTextColor(fg);
            b.setIconTint(ColorStateList.valueOf(fg));
        });
        return b;
    }

    public static MaterialButton knopfRahmen(Context c, String s, @DrawableRes int icon, View.OnClickListener l) {
        MaterialButton b = new MaterialButton(c, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setText(s);
        if (icon != 0) b.setIconResource(icon);
        b.setOnClickListener(l);
        b.setMinHeight(dp(c, 48));
        return b;
    }

    public static MaterialButton knopfText(Context c, String s, View.OnClickListener l) {
        MaterialButton b = new MaterialButton(c, null, androidx.appcompat.R.attr.borderlessButtonStyle);
        b.setText(s);
        b.setOnClickListener(l);
        return b;
    }

    /** Zwei Knoepfe nebeneinander, gleich breit. */
    public static LinearLayout zeile(ViewGroup parent, View... views) {
        LinearLayout row = horizontal(parent.getContext(), 10);
        for (View v : views) row.addView(v, gewicht(1));
        parent.addView(row, breit());
        return row;
    }

    public static void aktivieren(View v, boolean an) {
        v.setEnabled(an);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) aktivieren(g.getChildAt(i), an);
        }
    }
}
