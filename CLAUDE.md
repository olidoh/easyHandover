# Hinweise für Claude

- App heißt **easyHandover** (bis 1.0.5 easyOvertaken). Paketname, Java-Paket `de.olidoh.easyovertaken`, Umleitungs-URI und Schlüsselordner `Schluessel\easyOvertaken` behalten den alten Namen – nicht „aufräumen“.

- App: Java, XML/Material 3, Design wie easyTDD (Farben in `res/values/colors.xml`, `#960019`). Oberflächen werden
  größtenteils per Code gebaut (`ui/Ui.java`, Reiter in `seiten/`).
- Daten: ein Ordner je Protokoll unter `files/protokolle/<id>/` mit `protokoll.json`, Fotos und Unterschriften.
- Veröffentlichen nur über `docs/Veroeffentlichung.md` (Workflow `release-intern.yml`, Tags legt der Workflow an).
- Niemals ändern: `applicationId`/`applicationIdSuffix`, `signingConfigs`, `EXPECTED_CERT_SHA256` (sobald gesetzt), `PACKAGE_NAME` im Workflow.
- Niemals lesen, ausgeben oder committen: `keystore.properties`, `*.jks`, Dienstkonto-JSON.
- Schlägt die Signaturprüfung fehl: abbrechen und melden, nichts „reparieren“.
