# Hinweise für Claude

- App: Java, XML/Material 3, Design wie easyTDD (Farben in `res/values/colors.xml`, `#960019`). Oberflächen werden
  größtenteils per Code gebaut (`ui/Ui.java`, Reiter in `seiten/`).
- Daten: ein Ordner je Protokoll unter `files/protokolle/<id>/` mit `protokoll.json`, Fotos und Unterschriften.
- Veröffentlichen nur über `docs/Veroeffentlichung.md` (Workflow `release-intern.yml`, Tags legt der Workflow an).
- Paketname `de.olidoh.easyovertaken` (seit 18.12.2026; `.intern` ist durch eine Intune-App belegt).
- Niemals ändern: `applicationId`/`applicationIdSuffix`, `signingConfigs`, `EXPECTED_CERT_SHA256` (sobald gesetzt), `PACKAGE_NAME` im Workflow.
- Niemals lesen, ausgeben oder committen: `keystore.properties`, `*.jks`, Dienstkonto-JSON.
- Schlägt die Signaturprüfung fehl: abbrechen und melden, nichts „reparieren“.
