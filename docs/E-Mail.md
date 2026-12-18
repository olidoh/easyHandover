# E-Mail-Versand

Startseite › **E-Mail-Versand** legt fest, wie fertige Protokolle (PDF) verschickt werden:

| Weg | Anmeldung | Gesendete Mail |
|---|---|---|
| Mail-App (Standard) | – | in der gewählten App |
| Microsoft 365 / Exchange Online | OAuth 2.0 (AppAuth, PKCE), Recht `Mail.Send` | Outlook › Gesendete Elemente |
| SMTP (andere Anbieter) | Server, Benutzer, Passwort | optional Kopie (BCC) an sich selbst |

- **Microsoft:** eigene Anmeldung nur für den Versand (unabhängig von der Synchronisierung). Kein Passwort in der
  App, nur ein Zugriffstoken. Versand über Microsoft Graph `me/sendMail` mit Anhang bis 3 MB
  (größere Anhänge bräuchten `Mail.ReadWrite`, also Zugriff aufs Postfach – bewusst nicht angefordert; dann
  bietet die App die Mail-App an). Fotos werden im PDF auf 150 dpi verkleinert, damit Protokolle meist darunter bleiben.
- **SMTP:** immer verschlüsselt (SSL/TLS Port 465 oder STARTTLS Port 587, Zertifikat und Servername werden
  geprüft). Das Passwort wird mit dem Schlüssel im Android-Keystore verschlüsselt gespeichert. Gmail und
  Outlook.com verlangen ein App-Passwort.
- Vor dem direkten Versand zeigt die App Empfänger und Absender zur Bestätigung. Schlägt der Versand fehl
  oder fehlen Empfänger, bleibt der Weg über die Mail-App.
- „Testmail an mich senden“ prüft die Einrichtung.

## Einmalig in Entra (Microsoft)

Dieselbe App-Registrierung wie für die Synchronisierung (`MS_CLIENT_ID`, siehe `Synchronisierung.md`):

1. **API-Berechtigungen → Berechtigung hinzufügen → Microsoft Graph → Delegiert:** `Mail.Send`
   (außerdem `openid`, `profile`, `offline_access`, `User.Read`).
2. **Administratorzustimmung erteilen** – nötig, wenn Benutzer Apps im Mandanten nicht selbst zustimmen dürfen.

Ohne `MS_CLIENT_ID` im Build zeigt die App „noch nicht freigeschaltet“ und sendet über die Mail-App.
