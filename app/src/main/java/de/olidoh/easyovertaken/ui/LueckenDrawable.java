package de.olidoh.easyovertaken.ui;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

/** Unsichtbarer Trenner fuer feste Abstaende in LinearLayouts. */
final class LueckenDrawable extends Drawable {
    private final int groesse;

    LueckenDrawable(int groesse) {
        this.groesse = groesse;
    }

    @Override public int getIntrinsicWidth() { return groesse; }
    @Override public int getIntrinsicHeight() { return groesse; }
    @Override public void draw(@NonNull Canvas canvas) {}
    @Override public void setAlpha(int alpha) {}
    @Override public void setColorFilter(ColorFilter cf) {}
    @Override public int getOpacity() { return PixelFormat.TRANSPARENT; }
}
