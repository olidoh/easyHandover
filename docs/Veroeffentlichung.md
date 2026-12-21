# easyHandover intern veröffentlichen

> **Name:** Die App hieß bis Version 1.0.5 *easyOvertaken*. Absichtlich **unverändert** geblieben (technisch nötig):
> Paketname `de.olidoh.easyovertaken.intern` (bei Google Play nicht änderbar), Java-Paket, Umleitungs-URI
> `de.olidoh.easyovertaken://auth`, Schlüsselordner `HiDrive\Sync\Schluessel\easyOvertaken` mit `easyovertaken-release.jks`,
> Keystore-Alias. Cloud-Verbindungen, die vor 1.0.6 eingerichtet wurden, nutzen weiter den Ordner `easyOvertaken`.

Gleicher Ablauf wie bei easyTDD: nur über den Workflow `.github/workflows/release-intern.yml`
(bauen → Signatur prüfen → Managed Google Play → GitHub-Release mit APK).

## Einmalige Einrichtung

1. **Signaturschlüssel erstellen** (lokal, im Projektordner `HiDrive\Sync\Android\easyHandover`):
   `powershell -ExecutionPolicy Bypass -File tools\release-schluessel-erstellen.ps1`
   Legt `HiDrive\Sync\Schluessel\easyOvertaken\easyovertaken-release.jks` und `keystore.properties` an und
   zeigt den **Zertifikat-SHA-256**. Schlüssel und Passwort sicher aufbewahren.
2. Den SHA-256 in `release-intern.yml` bei `EXPECTED_CERT_SHA256` eintragen (danach nie mehr ändern).
3. **GitHub-Secrets** anlegen (Repo › Settings › Secrets and variables › Actions):

   | Secret | Inhalt |
   |---|---|
   | `KEYSTORE_BASE64` | `easyovertaken-release.jks` als Base64 |
   | `KEYSTORE_PASSWORD` | Passwort aus keystore.properties |
   | `KEY_ALIAS` | `easyovertaken` |
   | `KEY_PASSWORD` | Passwort aus keystore.properties |
   | `PLAY_SERVICE_ACCOUNT_JSON` | JSON des eigenen Google-Dienstkontos für easyHandover |

4. **Erste Version von Hand** in Managed Google Play anlegen (private App, Paket
   `de.olidoh.easyovertaken.intern`) – die Google-API kann eine App nicht neu anlegen, nur aktualisieren.
   Eine im Intune-Fenster angelegte App erscheint erst nach einer Weile in der Play Console; danach dem
   Dienstkonto unter *Nutzer und Berechtigungen › App hinzufügen* die Rechte für die App geben.
   Die signierte APK dafür liefert der Workflow mit `upload=false` als Artefakt.
5. Dienstkonto in der Play Console mit Release-Rechten für die App einladen.

**Play App Signing nicht einschalten** – sonst passen Play-Version und Direkt-APK nicht mehr zusammen.

## Neue Version

1. `python tools/version_erhoehen.py` (1.0.0 → 1.0.1)
2. Commit „Version 1.0.1 (2)“, Push auf `main`
3. Workflow starten: GitHub › Actions › *Release intern* › **Run workflow**
   (oder per API: `.../actions/workflows/release-intern.yml/dispatches` mit `inputs[upload]=true`, `inputs[track]=production`)


## Store-Eintrag

Titel, Texte (de-DE, en-US), Symbol, Vorstellungsgrafik und Screenshots liegen in `play/` (Aufbau wie bei easyTDD,
Grenzen siehe `tools/play_store_eintrag.py`). Ändern, pushen, dann:

```
gh api -X POST repos/olidoh/easyHandover/actions/workflows/store-eintrag.yml/dispatches -f ref=main -f 'inputs[hochladen]=true'
```

Ohne `hochladen=true` wird nur geprüft. Intune übernimmt Name und Symbol beim nächsten „Synchron.“ im Managed-Google-Play-Fenster.
Screenshots entstehen mit dem Workflow `bildschirmfotos.yml` (auf höchstens 2:1 zugeschnitten).
