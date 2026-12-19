package de.olidoh.easyovertaken.util;

import android.app.Activity;
import android.content.res.Configuration;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/** Rand-zu-Rand-Anzeige: Kopf unter die Statusleiste, Inhalt ueber Navigationsleiste und Tastatur. */
public final class Rand {
    private Rand() {}

    public static void anwenden(Activity a, View kopf, View inhalt) {
        WindowCompat.setDecorFitsSystemWindows(a.getWindow(), false);
        WindowInsetsControllerCompat c = WindowCompat.getInsetsController(a.getWindow(), a.getWindow().getDecorView());
        c.setAppearanceLightStatusBars(false);
        boolean nacht = (a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        c.setAppearanceLightNavigationBars(!nacht);
        int kopfOben = kopf.getPaddingTop();
        int inhaltUnten = inhalt.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(a.findViewById(android.R.id.content), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            kopf.setPadding(bars.left, kopfOben + bars.top, bars.right, kopf.getPaddingBottom());
            inhalt.setPadding(bars.left, inhalt.getPaddingTop(), bars.right, inhaltUnten + Math.max(bars.bottom, ime.bottom));
            return WindowInsetsCompat.CONSUMED;
        });
    }
}
