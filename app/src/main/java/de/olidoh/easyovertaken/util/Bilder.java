package de.olidoh.easyovertaken.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Fotos verkleinern, drehen und als Vorschaubild laden. */
public final class Bilder {
    private Bilder() {}

    private static final ExecutorService POOL = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(16 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    public static void imHintergrund(Runnable arbeit, Runnable danachImUi) {
        POOL.execute(() -> {
            try {
                arbeit.run();
            } finally {
                if (danachImUi != null) MAIN.post(danachImUi);
            }
        });
    }

    /** Kamerafoto auf max. 1920 px verkleinern, EXIF-Drehung anwenden, als JPEG 85 % speichern. */
    public static void aufbereiten(File f) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            if (o.outWidth <= 0) return;
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= 1920) sample *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            if (b == null) return;
            int grad = drehung(f);
            float max = Math.max(b.getWidth(), b.getHeight());
            float scale = max > 1920 ? 1920f / max : 1f;
            if (grad != 0 || scale != 1f) {
                Matrix m = new Matrix();
                m.postScale(scale, scale);
                m.postRotate(grad);
                Bitmap r = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
                if (r != b) b.recycle();
                b = r;
            }
            try (FileOutputStream out = new FileOutputStream(f)) {
                b.compress(Bitmap.CompressFormat.JPEG, 85, out);
            }
            b.recycle();
            CACHE.remove(f.getAbsolutePath());
        } catch (IOException | RuntimeException ignored) {
            // Foto bleibt dann im Original erhalten
        }
    }

    private static int drehung(File f) {
        try {
            int o = new ExifInterface(f.getAbsolutePath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            if (o == ExifInterface.ORIENTATION_ROTATE_90) return 90;
            if (o == ExifInterface.ORIENTATION_ROTATE_180) return 180;
            if (o == ExifInterface.ORIENTATION_ROTATE_270) return 270;
        } catch (IOException ignored) {
        }
        return 0;
    }

    /** Bild mit hoechstens maxPx Kantenlaenge laden (fuer PDF und Vorschau). */
    public static Bitmap laden(File f, int maxPx) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        if (o.outWidth <= 0) return null;
        int sample = 1;
        while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= maxPx) sample *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
    }

    public static void vorschau(ImageView iv, File f) {
        String key = f.getAbsolutePath() + "#" + f.lastModified();
        Bitmap c = CACHE.get(key);
        iv.setTag(key);
        if (c != null) {
            iv.setImageBitmap(c);
            return;
        }
        iv.setImageDrawable(null);
        POOL.execute(() -> {
            Bitmap b = laden(f, 256);
            if (b == null) return;
            CACHE.put(key, b);
            MAIN.post(() -> {
                if (key.equals(iv.getTag())) iv.setImageBitmap(b);
            });
        });
    }
}
