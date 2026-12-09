# Kreuzworträtsel

Eine vollständig native Android-App in Kotlin mit Jetpack Compose (Material 3).
Alle Texte, Menüs, Dialoge und Rätselfragen sind auf Deutsch.

## Download

**[APK herunterladen (Kreuzwortraetsel.apk)](https://github.com/trstnjmn/Crossword-Puzzle/raw/main/apk/Kreuzwortraetsel.apk)**

Die Datei liegt im Ordner [`apk/`](apk/) und ist direkt ohne GitHub-Konto herunterladbar.
Zum Installieren auf dem Smartphone: APK herunterladen, öffnen und die Installation
aus unbekannten Quellen erlauben. Alternativ per ADB:

```bash
adb install apk/Kreuzwortraetsel.apk
```

Es handelt sich um die Debug-Variante (signiert mit dem Debug-Schlüssel, Mindest-SDK 26 / Android 8.0).
Eine aktuelle APK lässt sich jederzeit mit `./gradlew assembleDebug` erzeugen.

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
- Startbildschirm mit `"Neues Rätsel generieren"`, `"Gespeicherte Rätsel"`,
  Fortschritt, Hinweisanzahl, Status `"Gelöst"`/`"Offen"`, `"Weiterspielen"`,
  `"Löschen"` mit Bestätigungsdialog.
- Spielbildschirm mit quadratischem Raster: Hinweistexte stehen wie beim klassischen
  Kreuzworträtsel direkt in der Zelle vor dem Wort, mit Pfeil `▶` (waagerecht) bzw.
  `▼` (senkrecht); ein Tipp auf die Hinweiszelle springt zum Wort. Dazu schwarze
  Blockzellen, Zellnummern, Markierung des aktiven Wortes, farbig abgesetzte
  Hinweisbuchstaben, Fragenleiste mit Vor/Zurück, Reiter `"Waagerecht"`/`"Senkrecht"`,
  `"Hinweis: Buchstabe aufdecken"`, eingebaute deutsche QWERTZ-Tastatur (mit Abstand
  zur Android-Navigationsleiste) und Dialog `"Glückwunsch! Rätsel gelöst!"`.
- Ist ein Wort vollständig, aber falsch ausgefüllt, wird es kurz rot und wackelt;
  anschließend werden nur die falschen Buchstaben entfernt.

## Automatische Updates

Beim Start prüft die App im Hintergrund die Datei [`update.json`](update.json) auf
`https://raw.githubusercontent.com/trstnjmn/Crossword-Puzzle/main/update.json` und
vergleicht `versionCode` mit der installierten Version. Ist eine neuere Version
vorhanden, erscheint der Dialog **„Update verfügbar"** mit **„Herunterladen &
installieren"**. Die APK wird heruntergeladen (Fortschrittsanzeige) und anschließend
der Android-Installationsdialog geöffnet – eine stille Installation ist auf Android
nicht erlaubt. Über das Update-Symbol in der Titelleiste kann jederzeit manuell
**„Nach Updates suchen"** ausgelöst werden.

Ein neues Update veröffentlichen:

1. `versionCode`/`versionName` in `app/build.gradle.kts` erhöhen.
2. `./gradlew assembleDebug` ausführen und `app/build/outputs/apk/debug/Kreuzwortraetsel-debug.apk`
   nach `apk/Kreuzwortraetsel.apk` kopieren.
3. In `update.json` denselben `versionCode`/`versionName` eintragen, `apkUrl`
   (standardmäßig der Download-Link oben) und `changes` (deutsche Änderungsliste) prüfen.
4. Committen und auf `main` pushen – alle installierten Apps finden das Update
   beim nächsten Start automatisch.

## Bauen und testen

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Voraussetzungen: JDK 17+, Android SDK 36 (Pfad in `local.properties`) und Gradle
8.11.1 (Wrapper liegt bei). Der Unit-Test prüft alle 200 Worteinträge sowie 15
aufeinanderfolgende Rätsel auf sämtliche Layoutregeln.

Die APK liegt nach dem Bauen unter `app/build/outputs/apk/debug/app-debug.apk`; die im
Download-Link verlinkte Kopie unter `apk/Kreuzwortraetsel.apk` wird bei Bedarf von dort erneuert.
