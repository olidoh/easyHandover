# Erstellt den Release-Signaturschluessel fuer easyOvertaken und die Datei keystore.properties.
# Im eigenen Terminal ausfuehren; die Passwoerter tippen Sie selbst ein (sie werden nicht angezeigt).
#
# WICHTIG: Schluesseldatei UND Passwort sicher aufbewahren (z. B. Passwortmanager + Kopie auf einem
# zweiten Datentraeger). Ohne diesen Schluessel kann die App in Intune / Google Play nicht mehr
# aktualisiert werden.

$ErrorActionPreference = 'Stop'
$keytool  = 'C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot\bin\keytool.exe'
$projekt  = Split-Path -Parent $PSScriptRoot
# Alle Schluessel liegen zentral in HiDrive\Sync\Schluessel (Projekt liegt in HiDrive\Sync\Android\easyOvertaken)
$ordner   = Join-Path (Split-Path -Parent (Split-Path -Parent $projekt)) 'Schluessel\easyOvertaken'
$schluessel = Join-Path $ordner 'easyovertaken-release.jks'
$eigenschaften = Join-Path $projekt 'keystore.properties'

if (-not (Test-Path $keytool)) { throw "keytool nicht gefunden: $keytool" }
if (Test-Path $schluessel) { throw "Es gibt bereits einen Schluessel: $schluessel  (nicht ueberschreiben!)" }
New-Item -ItemType Directory -Force $ordner | Out-Null

function Klartext([Security.SecureString]$s) {
    [Runtime.InteropServices.Marshal]::PtrToStringBSTR([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s))
}
$p1 = Klartext (Read-Host 'Neues Passwort fuer den Schluessel (mind. 8 Zeichen)' -AsSecureString)
$p2 = Klartext (Read-Host 'Passwort wiederholen' -AsSecureString)
if ($p1 -ne $p2) { throw 'Die Passwoerter stimmen nicht ueberein.' }
if ($p1.Length -lt 8) { throw 'Das Passwort ist zu kurz.' }
if ($p1 -match '[^\x21-\x7E]' -or $p1.Contains('"')) { throw 'Bitte keine Umlaute, Leerzeichen oder Anfuehrungszeichen im Passwort verwenden.' }
$p1Datei = $p1.Replace('\', '\\')

& $keytool -genkeypair -keystore $schluessel -storetype PKCS12 -alias easyovertaken -keyalg RSA -keysize 4096 `
    -validity 10000 -storepass $p1 -keypass $p1 -dname 'CN=easyOvertaken, O=easyOvertaken, C=DE'
if ($LASTEXITCODE -ne 0) { throw 'keytool ist fehlgeschlagen.' }

# Relativ zum Projektordner, damit keystore.properties auf jedem Rechner (anderer Benutzername) passt
$pfad = '../../Schluessel/easyOvertaken/easyovertaken-release.jks'
@"
# Release-Signatur fuer easyOvertaken - NICHT ins Git (steht in .gitignore)
storeFile=$pfad
storePassword=$p1Datei
keyAlias=easyovertaken
keyPassword=$p1Datei
"@ | Set-Content -Path $eigenschaften -Encoding ASCII

# SHA-256 des Zertifikats: kommt einmalig als EXPECTED_CERT_SHA256 in .github/workflows/release-intern.yml
$zert = New-Object Security.Cryptography.X509Certificates.X509Certificate2($schluessel, $p1)
$sha = ([BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash($zert.RawData))).Replace('-', '').ToLower()
$p1 = $null; $p2 = $null; $p1Datei = $null

Write-Host ''
Write-Host "Schluessel erstellt:     $schluessel"
Write-Host "keystore.properties:     $eigenschaften"
Write-Host "Zertifikat SHA-256:      $sha"
Write-Host ''
Write-Host 'Bitte jetzt Schluesseldatei und Passwort sicher sichern.'
