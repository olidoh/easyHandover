package de.olidoh.easyovertaken;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.FileOutputStream;
import java.io.IOException;

import de.olidoh.easyovertaken.ui.SignaturView;
import de.olidoh.easyovertaken.ui.Ui;
import de.olidoh.easyovertaken.util.Rand;

/** Vollbild zum Unterschreiben (quer). */
public class UnterschriftActivity extends AppCompatActivity {
    public static final String EXTRA_DATEI = "datei";
    public static final String EXTRA_TITEL = "titel";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = Ui.vertikal(this, 8);
        int pd = Ui.dp(this, 12);
        root.setPadding(pd, pd, pd, pd);

        TextView t = Ui.text(root, "Unterschrift: " + getIntent().getStringExtra(EXTRA_TITEL),
                com.google.android.material.R.style.TextAppearance_Material3_TitleMedium);
        root.addView(t);

        SignaturView sv = new SignaturView(this);
        sv.setContentDescription("Unterschriftsfeld");
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout knoepfe = Ui.horizontal(this, 10);
        knoepfe.addView(Ui.knopfText(this, "Abbrechen", v -> finish()), Ui.gewicht(1));
        knoepfe.addView(Ui.knopfRahmen(this, "Löschen", R.drawable.ic_delete, v -> sv.leeren()), Ui.gewicht(1));
        knoepfe.addView(Ui.knopfPrimaer(this, "Übernehmen", 0, v -> {
            if (sv.istLeer()) {
                Toast.makeText(this, "Bitte im weißen Feld unterschreiben", Toast.LENGTH_SHORT).show();
                return;
            }
            Bitmap b = sv.alsBild();
            try (FileOutputStream out = new FileOutputStream(getIntent().getStringExtra(EXTRA_DATEI))) {
                b.compress(Bitmap.CompressFormat.PNG, 100, out);
                setResult(RESULT_OK);
                finish();
            } catch (IOException e) {
                Toast.makeText(this, "Unterschrift konnte nicht gespeichert werden", Toast.LENGTH_LONG).show();
            }
        }), Ui.gewicht(1));
        root.addView(knoepfe, Ui.breit());
        setContentView(root);
        Rand.anwenden(this, root, root);
        // heller Hintergrund: dunkle Symbole in der Statusleiste
        boolean nacht = (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        androidx.core.view.WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(!nacht);
    }
}
