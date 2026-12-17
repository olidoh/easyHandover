package de.olidoh.easyovertaken.sync;

/** Wohin die Protokolle synchronisiert werden. Es ist immer hoechstens ein Ziel verbunden. */
public enum Anbieter {
    SHAREPOINT("SharePoint", "Dokumentbibliothek › easyOvertaken"),
    ONEDRIVE("OneDrive", "OneDrive › Apps › easyOvertaken"),
    DROPBOX("Dropbox", "Dropbox › Apps › easyOvertaken"),
    NEXTCLOUD("Nextcloud", "Nextcloud › Apps › easyOvertaken"),
    SYNOLOGY("Synology NAS", "freigegebener Ordner › Apps › easyOvertaken");

    public final String name;
    public final String ordner;

    Anbieter(String name, String ordner) {
        this.name = name;
        this.ordner = ordner;
    }

    public boolean webDav() {
        return this == NEXTCLOUD || this == SYNOLOGY;
    }
}
