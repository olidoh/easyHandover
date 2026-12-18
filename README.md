# easyOvertaken

Android-App für **Übergaben und Abnahmen von Mietflächen** (Wohnungen, Büros, Hallen, Gastro- und
Einzelhandelsflächen, Stellplätze …) – im Stil von easyTDD.

## Funktionen (Version 1.0)

- **Übergabe** oder **Abnahme** anlegen, oder eine **Abnahme aus einer Übergabe** erzeugen: Zustände,
  Zählerstände und Schlüssel der Übergabe stehen dann als „Bei Übergabe“ daneben und im Bericht.
- **Kopfdaten:** Datum, Liegenschaft (auch per Standort), Mieteinheit, Fläche, Mieter, Vertragsdaten
  (Kunde, Bundesland, Stadt, KAM, Property Manager, KPM, TPM, Laufzeit Mietverwaltungsvertrag), Teilnehmende.
- **Räume:** Raumart aus der Liste oder frei, je Bauteil *i.O. / Mangel / n.v.*, Mangelbeschreibung und Fotos.
- **Zähler** mit Nummer, Stand, Einheit und Foto; **Schlüssel** mit Anzahl und Fotos.
- **Abschluss:** Zusammenfassung, Vereinbarungen, Unterschriften mit Zeitpunkt, PDF-Vorschau,
  Versand per E-Mail an alle Teilnehmenden – über eine Mail-App, direkt über Microsoft 365 / Exchange (OAuth) oder per SMTP (siehe `docs/E-Mail.md`).
- **Sicherung** aller Protokolle und Fotos als ZIP und Wiederherstellung.

Alle Daten bleiben auf dem Gerät (`files/protokolle/<id>/`), keine Cloud-Anbindung.

## Bauen

- JDK 17, Android SDK 36: `./gradlew assembleInternDebug` (Test-APK) bzw. `assembleInternRelease`.
- Jeder Push baut über GitHub Actions (*Build*) eine Test-APK als Artefakt.
- Veröffentlichung über Intune / Managed Google Play: siehe [docs/Veroeffentlichung.md](docs/Veroeffentlichung.md).

## Paketnamen

| Variante | Paket |
|---|---|
| `intern` (Intune, Managed Google Play) | `de.olidoh.easyovertaken.intern` |
| `store` (später öffentlich) | `de.olidoh.easyovertaken` |

Anleitung und Datenschutz: <https://easyovertaken.oliver-dohrenbusch.de/> (Quelle in `pages/`).

Lizenz: Apache 2.0
