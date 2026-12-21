package de.olidoh.easyovertaken.sync;

/** Wohin die Protokolle synchronisiert werden. Es ist immer hoechstens ein Ziel verbunden. */
public enum Anbieter {
    SHAREPOINT("SharePoint", "Dokumentbibliothek › easyHandover"),
    ONEDRIVE("OneDrive", "OneDrive › Apps › easyHandover"),
    DROPBOX("Dropbox", "Dropbox › Apps › easyHandover"),
    NEXTCLOUD("Nextcloud", "Nextcloud › Apps › easyHandover"),
    SYNOLOGY("Synology NAS", "freigegebener Ordner › Apps › easyHandover");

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
