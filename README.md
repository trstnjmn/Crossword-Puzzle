<img src="logo.png" width="112" alt="Kreuzworträtsel-Logo" />

# Kreuzworträtsel

Eine vollständig native Android-App in Kotlin mit Jetpack Compose (Material 3).
Alle Texte, Menüs, Dialoge und Rätselfragen sind auf Deutsch.

Das Logo zeigt ein kleines Kreuzwort: **KREUZ** als L-Form mit einer orange
markierten Kreuzungszelle, weißen Buchstabenzellen und dunklen Blockzellen.

## Download

**[APK herunterladen (Kreuzwortraetsel-1.3-release.apk)](https://github.com/trstnjmn/Crossword-Puzzle/raw/main/apk/Kreuzwortraetsel-1.3-release.apk)**

Die Datei liegt im Ordner [`apk/`](apk/) und ist direkt ohne GitHub-Konto herunterladbar.
Zum Installieren auf dem Smartphone: APK herunterladen, öffnen und die Installation
aus unbekannten Quellen erlauben. Alternativ per ADB:

```bash
adb install apk/Kreuzwortraetsel-1.3-release.apk
```

Es handelt sich um die Release-Variante (zum Sideloading mit dem Debug-Schlüssel
signiert, Mindest-SDK 26 / Android 8.0). Der Dateiname enthält die Version, damit
man sie auf dem Gerät sofort erkennt. Eine aktuelle APK entsteht mit
`./gradlew assembleRelease`.

## Funktionen

- Dynamisch erzeugte Kreuzworträtsel (10x10 oder 12x12) aus `words.json` mit
  200 deutschen Wörtern (Länge 3–9, normalisierte Umlaute/ß: `AE`, `OE`, `UE`, `SS`).
  Der Generator läuft auf `Dispatchers.Default` mit Zeit- und Wiederholungsgrenzen und
  beachtet echte Kreuzungen, Freizellen vor/nach jedem Wort sowie das Verbot
  paralleler Nachbarwörter ohne Kreuzung.
- Fortlaufende Nummerierung von oben nach unten, links nach rechts für
  `Waagerecht` und `Senkrecht`.
- Atomare JSON-Speicherung unter `filesDir/puzzles/` (Temporärdatei + `renameTo`),
  inklusive Eingaben, aufgedeckter Hinweise, `hintsUsed` und `isCompleted`.
- Startbildschirm mit Logo, `"Neues Rätsel generieren"`, `"Gespeicherte Rätsel"`,
  Fortschritt, Hinweisanzahl, Status `"Gelöst"`/`"Offen"`, `"Weiterspielen"`,
  `"Löschen"` mit Bestätigungsdialog.
- Spielbildschirm ohne Kopfzeile (Zurück über die Android-Navigation): Hinweistexte
  stehen wie beim klassischen Kreuzworträtsel direkt in der Zelle vor dem Wort, mit
  Pfeil `▶` (waagerecht) bzw. `▼` (senkrecht); ein Tipp auf die Hinweiszelle springt
  zum Wort. Kompakte Fragenleiste mit Vor/Zurück und Richtungswechsel, Reiter
  `"Waagerecht"`/`"Senkrecht"`, `"Hinweis: Buchstabe aufdecken"` und Dialog
  `"Glückwunsch! Rätsel gelöst!"`.
- Klare Farbcodierung, damit Wortgrenzen sofort erkennbar sind: helle Zellen =
  beschreibbar, blaugrau = Hinweistext, dunkelblau = nicht beschreibbar, grün =
  aktives Wort, blau = ausgewählte Zelle, orange = aufgedeckter Hinweisbuchstabe,
  rot = falsches Wort. Eine Legende gibt es in den Einstellungen.
- Wortbestätigung mit der **Enter-Taste** (Hardware-Tastatur, Android-Tastatur über
  die Done/Absenden-Taste oder die ✓-Taste der eingebauten Tastatur). Ist das Wort
  richtig, verschwindet es aus der Übersicht unterhalb des Rasters; bei einem
  falschen Wort erscheint die rote Wackel-Anzeige.
- Tastatur wählbar in den Einstellungen: eingebaute deutsche QWERTZ-Tastatur
  (mit Abstand zur Android-Navigationsleiste) oder die normale Android-Tastatur.
- Ist ein Wort vollständig, aber falsch ausgefüllt, wird es kurz rot und wackelt;
  anschließend werden nur die falschen Buchstaben entfernt. Nach einem aufgedeckten
  Hinweis rückt die Auswahl automatisch zur nächsten freien Zelle weiter.
- Einstellungsseite (`"Einstellungen"` über das Zahnrad): manuelle Updateprüfung,
  automatische Prüfung beim Start, Tastaturwahl, bestätigte Wörter ausblenden,
  falsche Wörter sofort markieren, Rastergröße (Zufall/10x10/12x12) und Farblegende.
  Alle Einstellungen werden dauerhaft gespeichert.
- Automatische In-App-Updates über `update.json`.

## Automatische Updates

Beim Start prüft die App im Hintergrund die Datei [`update.json`](update.json) auf
`https://raw.githubusercontent.com/trstnjmn/Crossword-Puzzle/main/update.json` und
vergleicht `versionCode` mit der installierten Version. Ist eine neuere Version
vorhanden, erscheint der Dialog **„Update verfügbar"** mit **„Herunterladen &
installieren"**. Die APK wird heruntergeladen (Fortschrittsanzeige) und anschließend
der Android-Installationsdialog geöffnet – eine stille Installation ist auf Android
nicht erlaubt. Über das Update-Symbol in der Titelleiste oder die Schaltfläche
**„Jetzt nach Updates suchen"** in den Einstellungen kann jederzeit manuell geprüft werden.

Ein neues Update veröffentlichen:

1. `appVersion`, `versionCode` in `app/build.gradle.kts` erhöhen.
2. `./gradlew assembleRelease` ausführen und
   `app/build/outputs/apk/release/Kreuzwortraetsel-<Version>-release.apk`
   nach `apk/` kopieren; die alte APK dort entfernen.
3. In `update.json` denselben `versionCode`/`versionName` eintragen, `apkUrl`
   (der Download-Link oben, mit neuer Version) und `changes` (deutsche Änderungsliste) anpassen.
4. Den Download-Link und den `adb install`-Befehl in dieser README aktualisieren,
   dann committen und auf `main` pushen – alle installierten Apps finden das Update
   beim nächsten Start automatisch.

## Bauen und testen

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

Voraussetzungen: JDK 17+, Android SDK 36 (Pfad in `local.properties`) und Gradle
8.11.1 (Wrapper liegt bei). Die Unit-Tests prüfen alle 200 Worteinträge, 15
aufeinanderfolgende Rätsel auf sämtliche Layoutregeln und `update.json`.

Die APK liegt nach dem Bauen unter `app/build/outputs/apk/release/`; die im
Download-Link verlinkte Kopie unter `apk/` wird bei Bedarf von dort erneuert.
