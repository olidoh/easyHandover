package de.olidoh.easyovertaken.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Flaeche zum Unterschreiben mit dem Finger oder Stift. */
public class SignaturView extends View {
    private final Path pfad = new Path();
    private final Paint stift = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linie = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float lx, ly;
    private boolean leer = true;

    public SignaturView(Context c) {
        super(c);
        stift.setColor(Color.rgb(20, 20, 40));
        stift.setStyle(Paint.Style.STROKE);
        stift.setStrokeWidth(Ui.dp(c, 3));
        stift.setStrokeCap(Paint.Cap.ROUND);
        stift.setStrokeJoin(Paint.Join.ROUND);
        linie.setColor(Color.rgb(200, 190, 190));
        linie.setStrokeWidth(Ui.dp(c, 1));
        setBackgroundColor(Color.WHITE);
    }

    public boolean istLeer() {
        return leer;
    }

    public void leeren() {
        pfad.reset();
        leer = true;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float y = getHeight() * 0.75f;
        canvas.drawLine(getWidth() * 0.06f, y, getWidth() * 0.94f, y, linie);
        canvas.drawPath(pfad, stift);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                pfad.moveTo(x, y);
                pfad.lineTo(x + 0.1f, y);
                lx = x;
                ly = y;
                leer = false;
                break;
            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < e.getHistorySize(); i++) {
                    float hx = e.getHistoricalX(i), hy = e.getHistoricalY(i);
                    pfad.quadTo(lx, ly, (hx + lx) / 2, (hy + ly) / 2);
                    lx = hx;
                    ly = hy;
                }
                pfad.quadTo(lx, ly, (x + lx) / 2, (y + ly) / 2);
                lx = x;
                ly = y;
                break;
            default:
                return true;
        }
        invalidate();
        return true;
    }

    /** Unterschrift auf weissem Grund, auf die gezeichnete Flaeche zugeschnitten. */
    public Bitmap alsBild() {
        RectF r = new RectF();
        pfad.computeBounds(r, true);
        float rand = stift.getStrokeWidth() * 3;
        r.inset(-rand, -rand);
        int w = Math.max(1, Math.round(r.width())), h = Math.max(1, Math.round(r.height()));
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(Color.WHITE);
        c.translate(-r.left, -r.top);
        c.drawPath(pfad, stift);
        return b;
    }
}
