package de.olidoh.easyovertaken.seiten;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.text.InputType;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import de.olidoh.easyovertaken.ProtokollActivity;
import de.olidoh.easyovertaken.R;
import de.olidoh.easyovertaken.model.Teilnehmer;
import de.olidoh.easyovertaken.ui.Ui;

public class AbschlussSeite extends Seite {

    public AbschlussSeite(ProtokollActivity a) {
        super(a);
    }

    @Override
    void inhalt(LinearLayout seite) {
        // Zusammenfassung
        LinearLayout z = Ui.karte(seite, "Zusammenfassung");
        LinearLayout kacheln = Ui.horizontal(a, 8);
        kachel(kacheln, p.raeume.size(), "Räume", false);
        kachel(kacheln, p.anzahlMaengel(), "Mängel", p.anzahlMaengel() > 0);
        kachel(kacheln, p.zaehler.size(), "Zähler", false);
        kachel(kacheln, p.anzahlSchluessel(), "Schlüssel", false);
        z.addView(kacheln, Ui.breit());

        // Sonstiges
        LinearLayout s = Ui.karte(seite, "Sonstiges / Vereinbarungen");
        Ui.feld(s, "z. B. Fristen zur Mängelbeseitigung, Absprachen", p.sonstiges,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                t -> { p.sonstiges = t; a.geaendert(); });
        a.fotoLeiste(s, p.sonstigesFotos, "sonstiges");

        // Unterschriften
        LinearLayout u = Ui.karte(seite, "Unterschriften");
        if (p.teilnehmer.isEmpty()) Ui.hinweis(u, "Bitte zuerst unter Kopfdaten die Teilnehmenden eintragen.");
        SimpleDateFormat f = new SimpleDateFormat("dd.MM.yyyy, HH:mm 'Uhr'", Locale.GERMANY);
        for (int i = 0; i < p.teilnehmer.size(); i++) {
            Teilnehmer t = p.teilnehmer.get(i);
            LinearLayout b = block(u, false);
            String wer = (t.rolle.isEmpty() ? "" : t.rolle + " · ") + (t.name.isEmpty() ? "[Name fehlt]" : t.name);
            b.addView(Ui.text(b, wer, com.google.android.material.R.style.TextAppearance_Material3_TitleSmall));
            final int idx = i;
            if (t.hatUnterschrieben()) {
                ImageView iv = new ImageView(a);
                iv.setBackgroundColor(Color.WHITE);
                iv.setAdjustViewBounds(true);
                iv.setContentDescription("Unterschrift von " + t.name);
                Bitmap bm = BitmapFactory.decodeFile(new File(a.store().ordner(p.id), t.unterschrift).getAbsolutePath());
                if (bm != null) iv.setImageBitmap(bm);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(a, 90));
                b.addView(iv, lp);
                Ui.hinweis(b, "Unterschrieben am " + f.format(new Date(t.unterschriftZeit)));
                b.addView(Ui.knopfText(a, "Neu unterschreiben", v -> a.unterschreiben(idx)));
            } else {
                b.addView(Ui.knopfTonal(a, "Unterschrift eintragen", R.drawable.ic_draw, v -> a.unterschreiben(idx)), Ui.breit());
            }
        }
        Ui.hinweis(u, "Datum und Uhrzeit werden beim Unterschreiben automatisch erfasst.");

        // Versand
        LinearLayout v = Ui.karte(seite, "Versand");
        List<String> emp = a.empfaenger();
        Ui.hinweis(v, emp.isEmpty() ? "Noch keine Empfänger: E-Mail-Adressen bei den Teilnehmenden oder unten eintragen."
                : "Empfänger: " + String.join(", ", emp));
        Ui.feld(v, "Weitere Empfänger (E-Mail, durch Komma getrennt)", p.weitereEmpfaenger,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, t -> { p.weitereEmpfaenger = t; a.geaendert(); });
        v.addView(Ui.knopfTonal(a, "PDF-Vorschau", R.drawable.ic_pdf, x -> a.pdf(false)), Ui.breit());
        v.addView(Ui.knopfPrimaer(a, "Protokoll abschließen & senden", R.drawable.ic_send, x -> a.abschliessen()), Ui.breit());
        Ui.hinweis(v, "Das PDF wird mit der Mail-App verschickt. Abgeschlossene Protokolle lassen sich nur nach erneutem Öffnen ändern.");
    }

    private void kachel(LinearLayout row, int zahl, String text, boolean warnung) {
        LinearLayout k = Ui.vertikal(a, 0);
        k.setGravity(Gravity.CENTER);
        int pd = Ui.dp(a, 8);
        k.setPadding(0, pd, 0, pd);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(Ui.dp(a, 12));
        bg.setColor(Ui.farbe(row, com.google.android.material.R.attr.colorSurfaceContainerLowest));
        k.setBackground(bg);
        TextView z = Ui.text(k, String.valueOf(zahl), com.google.android.material.R.style.TextAppearance_Material3_HeadlineSmall);
        z.setTextColor(Ui.farbe(row, warnung ? androidx.appcompat.R.attr.colorError : androidx.appcompat.R.attr.colorPrimary));
        z.setGravity(Gravity.CENTER);
        k.addView(z);
        TextView t = Ui.text(k, text, com.google.android.material.R.style.TextAppearance_Material3_LabelMedium);
        t.setGravity(Gravity.CENTER);
        k.addView(t);
        row.addView(k, Ui.gewicht(1));
    }
}
