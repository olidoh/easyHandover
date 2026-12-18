# Synchronisierung einrichten

easyOvertaken gleicht alle Protokolle (mit Fotos und Unterschriften) mit **einem** Cloud-Ziel ab – wie
re.list, AkkuExtend und PicTresor: OAuth (AppAuth, PKCE) für Microsoft und Dropbox, WebDAV für Nextcloud
und Synology. Abgeschlossene Protokolle werden zusätzlich als PDF im Ordner `Berichte` abgelegt.

## Aufbau im Cloud-Ordner

```
easyOvertaken/
  index.json                         Stand aller Protokolle (inkl. Löschvermerke)
  protokolle/<id>/protokoll.json
  protokolle/<id>/foto_….jpg, unterschrift_….png
  Berichte/<Art>-<Adresse>-<Datum>.pdf
```

Je Protokoll gewinnt der neuere Stand. `index.json` wird nur geschrieben, wenn sie seit dem Lesen unverändert
ist (ETag bzw. Dropbox-Revision); sonst beginnt der Abgleich von vorn. Gelöschte Protokolle bekommen einen
Löschvermerk und verschwinden damit auch auf den anderen Geräten.

| Ziel | Ort | Anmeldung |
|---|---|---|
| SharePoint | Dokumentbibliothek der gewählten Site › `easyOvertaken` | Microsoft-Arbeitskonto |
| OneDrive | OneDrive › Apps › easyOvertaken (nur App-Ordner) | Microsoft-Konto |
| Dropbox | Dropbox › Apps › easyOvertaken (nur App-Ordner) | Dropbox-Konto |
| Nextcloud | Apps/easyOvertaken (WebDAV) | Benutzer + App-Passwort |
| Synology | freigegebener Ordner › Apps/easyOvertaken (WebDAV Server, HTTPS 5006) | Benutzer + Passwort |

WebDAV-Passwörter werden mit einem Schlüssel im Android-Keystore verschlüsselt gespeichert.

## Einmalig: App-IDs (sonst „noch nicht freigeschaltet“)

Die IDs sind nicht geheim. **Microsoft ist erledigt:** Registrierung „easyOvertaken“ im Mandanten oliver-dohrenbusch.de,
Anwendungs-ID `516f1bf0-7959-4bc3-8fe2-4a7102beb7b7`, steht fest in `gradle.properties`. Sie kommen als **GitHub-Variablen** (Repo › Settings › Secrets and variables ›
Actions › *Variables*) in den Build: `MS_CLIENT_ID` und `DROPBOX_APP_KEY`. Lokal genügt ein Eintrag in
`~/.gradle/gradle.properties` oder `-PMS_CLIENT_ID=…`.

### Microsoft (SharePoint und OneDrive)

1. <https://entra.microsoft.com> → App-Registrierungen → **Neue Registrierung**, Name `easyOvertaken`.
2. Kontotypen: *Konten in einem beliebigen Organisationsverzeichnis und persönliche Microsoft-Konten*
   (nur SharePoint: *Nur dieses Verzeichnis* genügt, dann OneDrive privat nicht möglich).
3. **Authentifizierung → Plattform hinzufügen → Mobil- und Desktopanwendungen**,
   benutzerdefinierte Umleitungs-URI: `de.olidoh.easyovertaken://auth`
4. **API-Berechtigungen → Microsoft Graph → Delegiert:** `User.Read`, `Files.ReadWrite.AppFolder` (OneDrive),
   `Files.ReadWrite.All` und `Sites.ReadWrite.All` (SharePoint), `Mail.Send` (E-Mail-Versand, siehe `E-Mail.md`)
   → **Administratorzustimmung erteilen**.
5. Die **Anwendungs-ID (Client)** als Variable `MS_CLIENT_ID` eintragen.

Wer was in SharePoint sehen darf, regeln wie bei easyTDD die Berechtigungen der Site bzw. Bibliothek.

### Dropbox

1. <https://www.dropbox.com/developers/apps> → **Create app** → *Scoped access* → **App folder**, Name `easyOvertaken`.
2. Reiter *Permissions*: `files.content.read`, `files.content.write` → *Submit*.
3. Reiter *Settings*: Redirect URI `de.olidoh.easyovertaken://auth` hinzufügen, *Allow public clients (PKCE)*: an.
4. Den **App key** als Variable `DROPBOX_APP_KEY` eintragen.

Nextcloud und Synology brauchen keine Registrierung.
