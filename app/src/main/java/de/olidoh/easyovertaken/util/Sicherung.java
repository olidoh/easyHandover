package de.olidoh.easyovertaken.util;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import de.olidoh.easyovertaken.model.ProtokollStore;

/** Alle Protokolle samt Fotos als ZIP sichern und wieder einspielen. */
public final class Sicherung {
    private Sicherung() {}

    public static File exportOrdner(Context c) {
        File d = new File(c.getCacheDir(), "exports");
        //noinspection ResultOfMethodCallIgnored
        d.mkdirs();
        return d;
    }

    public static File erstellen(Context c) throws IOException {
        ProtokollStore store = new ProtokollStore(c);
        String name = "easyOvertaken-Sicherung-" + new SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.GERMANY).format(new Date()) + ".zip";
        File zip = new File(exportOrdner(c), name);
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(zip))) {
            hinzufuegen(out, store.basis(), "protokolle/");
        }
        return zip;
    }

    private static void hinzufuegen(ZipOutputStream out, File dir, String prefix) throws IOException {
        File[] files = dir.listFiles();
        if (files == null) return;
        byte[] buf = new byte[64 * 1024];
        for (File f : files) {
            if (f.isDirectory()) {
                hinzufuegen(out, f, prefix + f.getName() + "/");
            } else if (!f.getName().endsWith(".tmp")) {
                out.putNextEntry(new ZipEntry(prefix + f.getName()));
                try (InputStream in = new FileInputStream(f)) {
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
                out.closeEntry();
            }
        }
    }

    /** Spielt eine Sicherung ein; vorhandene Protokolle mit gleicher Id werden ueberschrieben. Liefert die Anzahl Dateien. */
    public static int einspielen(Context c, Uri uri) throws IOException {
        ProtokollStore store = new ProtokollStore(c);
        String basis = store.basis().getCanonicalPath() + File.separator;
        int n = 0;
        byte[] buf = new byte[64 * 1024];
        try (InputStream raw = c.getContentResolver().openInputStream(uri);
             ZipInputStream in = new ZipInputStream(raw)) {
            ZipEntry e;
            while ((e = in.getNextEntry()) != null) {
                String name = e.getName();
                if (e.isDirectory() || !name.startsWith("protokolle/")) continue;
                File ziel = new File(store.basis(), name.substring("protokolle/".length()));
                // Schutz gegen Pfade ausserhalb des Ordners
                if (!ziel.getCanonicalPath().startsWith(basis)) continue;
                //noinspection ResultOfMethodCallIgnored
                ziel.getParentFile().mkdirs();
                try (OutputStream out = new FileOutputStream(ziel)) {
                    int r;
                    while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
                }
                n++;
            }
        }
        if (n == 0) throw new IOException("Die Datei enthält keine easyOvertaken-Sicherung.");
        return n;
    }
}
