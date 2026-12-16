package de.olidoh.easyovertaken.util;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.CancellationSignal;

import androidx.core.content.ContextCompat;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Aktuellen Standort ermitteln und in eine Adresse umwandeln. Berechtigung muss vorher erteilt sein. */
public final class Standort {
    private Standort() {}

    public static final class Ergebnis {
        public String strasse = "";
        public String ort = "";
        public String bundesland = "";
        public String fehler;

        public String adresse() {
            if (strasse.isEmpty()) return ort;
            return ort.isEmpty() ? strasse : strasse + ", " + ort;
        }
    }

    @SuppressLint("MissingPermission")
    public static void ermitteln(Context c, Consumer<Ergebnis> fertig) {
        LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            fehler(fertig, "Standortdienst nicht verfügbar");
            return;
        }
        String provider = lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ? LocationManager.GPS_PROVIDER
                : (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER : null);
        if (provider == null) {
            fehler(fertig, "Standort ist am Gerät ausgeschaltet");
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            lm.getCurrentLocation(provider, new CancellationSignal(), ContextCompat.getMainExecutor(c), loc -> {
                if (loc == null) loc = letzter(lm);
                aufloesen(c, loc, fertig);
            });
        } else {
            aufloesen(c, letzter(lm), fertig);
        }
    }

    @SuppressLint("MissingPermission")
    private static Location letzter(LocationManager lm) {
        Location best = null;
        for (String pr : lm.getProviders(true)) {
            Location l = lm.getLastKnownLocation(pr);
            if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
        }
        return best;
    }

    private static void fehler(Consumer<Ergebnis> fertig, String text) {
        Ergebnis e = new Ergebnis();
        e.fehler = text;
        fertig.accept(e);
    }

    @SuppressWarnings("deprecation")
    private static void aufloesen(Context c, Location loc, Consumer<Ergebnis> fertig) {
        if (loc == null) {
            fehler(fertig, "Standort konnte nicht ermittelt werden");
            return;
        }
        Ergebnis e = new Ergebnis();
        Bilder.imHintergrund(() -> {
            try {
                if (!Geocoder.isPresent()) {
                    e.fehler = "Adresssuche auf diesem Gerät nicht verfügbar";
                    return;
                }
                List<Address> l = new Geocoder(c, Locale.GERMANY).getFromLocation(loc.getLatitude(), loc.getLongitude(), 1);
                if (l == null || l.isEmpty()) {
                    e.fehler = "Keine Adresse zum Standort gefunden";
                    return;
                }
                Address a = l.get(0);
                String str = a.getThoroughfare() == null ? "" : a.getThoroughfare();
                if (a.getSubThoroughfare() != null) str += " " + a.getSubThoroughfare();
                e.strasse = str.trim();
                String plz = a.getPostalCode() == null ? "" : a.getPostalCode();
                String ort = a.getLocality() == null ? "" : a.getLocality();
                e.ort = (plz + " " + ort).trim();
                e.bundesland = a.getAdminArea() == null ? "" : a.getAdminArea();
            } catch (Exception ex) {
                e.fehler = "Adresssuche fehlgeschlagen (keine Internetverbindung?)";
            }
        }, () -> fertig.accept(e));
    }
}
