# Kreuzworträtsel

Eine vollständig native Android-App in Kotlin mit Jetpack Compose (Material 3).
Alle Texte, Menüs, Dialoge und Rätselfragen sind auf Deutsch.

## Download

**[APK herunterladen (app-debug.apk)](https://github.com/trstnjmn/Crossword-Puzzle/raw/main/apk/app-debug.apk)**

Die Datei liegt im Ordner [`apk/`](apk/) und ist direkt ohne GitHub-Konto herunterladbar.
Zum Installieren auf dem Smartphone: APK herunterladen, öffnen und die Installation
aus unbekannten Quellen erlauben. Alternativ per ADB:

```bash
adb install apk/app-debug.apk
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
- Spielbildschirm mit quadratischem Raster, schwarzen Blockzellen, Zellnummern,
  Markierung des aktiven Wortes, farbig abgesetzten Hinweisbuchstaben, Fragenleiste
  mit Vor/Zurück, Reitern `"Waagerecht"`/`"Senkrecht"`, `"Hinweis: Buchstabe aufdecken"`,
  eingebauter deutscher QWERTZ-Tastatur und Dialog `"Glückwunsch! Rätsel gelöst!"`.

## Bauen und testen

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Voraussetzungen: JDK 17+, Android SDK 36 (Pfad in `local.properties`) und Gradle
8.11.1 (Wrapper liegt bei). Der Unit-Test prüft alle 200 Worteinträge sowie 15
aufeinanderfolgende Rätsel auf sämtliche Layoutregeln.

Die APK liegt nach dem Bauen unter `app/build/outputs/apk/debug/app-debug.apk`; die im
Download-Link verlinkte Kopie unter `apk/app-debug.apk` wird bei Bedarf von dort erneuert.
