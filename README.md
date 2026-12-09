<img src="logo.png" width="112" alt="Kreuzworträtsel-Logo" />

# Kreuzworträtsel

Eine vollständig native Android-App in Kotlin mit Jetpack Compose (Material 3).
Alle Texte, Menüs, Dialoge und Rätselfragen sind auf Deutsch.

Das Logo zeigt ein kleines Kreuzwort: **KREUZ** als L-Form mit einer orange
markierten Kreuzungszelle, weißen Buchstabenzellen und dunklen Blockzellen.

## Download

**[APK herunterladen (Kreuzwortraetsel-1.12-release.apk)](https://github.com/trstnjmn/Crossword-Puzzle/raw/main/apk/Kreuzwortraetsel-1.12-release.apk)**

Die Datei liegt im Ordner [`apk/`](apk/) und ist direkt ohne GitHub-Konto herunterladbar.
Zum Installieren auf dem Smartphone: APK herunterladen, öffnen und die Installation
aus unbekannten Quellen erlauben. Alternativ per ADB:

```bash
adb install apk/Kreuzwortraetsel-1.12-release.apk
```

Es handelt sich um die Release-Variante (zum Sideloading mit dem Debug-Schlüssel
signiert, Mindest-SDK 26 / Android 8.0). Der Dateiname enthält die Version, damit
man sie auf dem Gerät sofort erkennt. Eine aktuelle APK entsteht mit
`./gradlew assembleRelease`.

## Funktionen

- Dynamisch erzeugte Kreuzworträtsel von 10x10 bis **32x32** aus `words.json` mit
  2000 deutschen Wörtern (Länge 3–9, normalisierte Umlaute/ß: `AE`, `OE`, `UE`, `SS`).
  Für jedes Rätsel wird eine zufällige Teilmenge von 600 Wörtern verwendet.
  Der Generator läuft auf `Dispatchers.Default` mit Zeit- und Wiederholungsgrenzen und
  beachtet echte Kreuzungen, Freizellen vor/nach jedem Wort sowie das Verbot
  paralleler Nachbarwörter ohne Kreuzung.
- Fortlaufende Nummerierung von oben nach unten, links nach rechts für
  `Waagerecht` und `Senkrecht`.
- Atomare JSON-Speicherung unter `filesDir/puzzles/` (Temporärdatei + `renameTo`),
  inklusive Eingaben, aufgedeckter Hinweise, `hintsUsed` und `isCompleted`.
- **Drei Spielmodi**: klassisches Kreuzworträtsel, **Zahlenkreuzworträtsel
  (Codeword)** und **Buchstabensalat**. Der Button `"Neues Rätsel generieren"`
  öffnet den Dialog `"Neues Rätsel"` mit Modus- und Rastergrößenwahl
  (Zufällig bis 32x32, Zahlenrätsel bis 16x16, Buchstabensalat passend zum Bildschirm).
  Die Wahl gilt für dieses eine Rätsel; gespeicherte Rätsel zeigen ihren Modus an.
- **Zahlenkreuzworträtsel**: Jede Zahl steht für genau einen Buchstaben. Drei
  Zahlen sind als Starthilfe orange vorgegeben. Ein Tipp auf eine Zelle oder die
  Zahlenleiste wählt die Zahl, ein Buchstabe (Tastatur oder A–Z-Leiste) füllt alle
  ihre Zellen; `"Hinweis: Zahl auflösen"` deckt eine weitere Zuordnung auf.
- **Buchstabensalat**: Wörter aus dem Wortpool liegen waagerecht, senkrecht oder
  diagonal im Raster. **Die angebotenen Größen (8x8 bis 20x20) hängen von der
  Bildschirmgröße ab**: Der Dialog nennt eine automatische Empfehlung und bietet
  alle Größen an, bei denen mindestens 32 dp pro Kachel bleiben – auf Tablets
  entsprechend größere Raster, immer ohne Zoomen oder Verschieben. Die
  Rasterseite wird zusätzlich auf den verfügbaren Platz (auch die Höhe im
  Querformat) begrenzt. Mit dem Finger werden die Buchstaben vom ersten
  bis zum letzten in einer geraden Linie verbunden (auch rückwärts); gefundene
  Wörter werden farbig markiert und in der Liste abgehakt. Die Fragen dienen als
  Suchhilfe, `"Hinweis: Wort verraten"` zeigt ein gesuchtes Wort dauerhaft an.
- **Erfolgssystem**: Punkte für bestätigte bzw. gefundene Wörter (+10), gelöste
  Rätsel (+50) und Rätsel ohne Hinweise (+25). Acht deutsche Erfolge (z. B.
  `"Einsteiger"`, `"Wortjäger"`, `"Ohne Hilfe"`, `"Großes Raster"`,
  `"Rätselfuchs"`, `"Wortmeister"`, `"Codeknacker"`, `"Salatmeister"`)
  werden dauerhaft freigeschaltet; beim Freischalten erscheint der Dialog
  `"Erfolg freigeschaltet!"`. Übersicht mit Punkten und Fortschritt auf dem Startbildschirm.
- Startbildschirm mit Logo, `"Neues Rätsel generieren"`, `"Gespeicherte Rätsel"`,
  Fortschritt, Hinweisanzahl, Status `"Gelöst"`/`"Offen"`, `"Weiterspielen"`,
  `"Löschen"` mit Bestätigungsdialog.
- Spielbildschirm des klassischen Modus ohne Titelleiste (Zurück über die
  Android-Navigation): Hinweistexte stehen direkt in der Zelle vor dem Wort, mit
  Pfeil `▶` (waagerecht) bzw. `▼` (senkrecht); ein Tipp auf die Hinweiszelle springt
  zum Wort. Die kompakte Fragenleiste mit Vor/Zurück und Richtungswechsel bleibt beim
  Scrollen oben stehen (wie ein Header). Dazu wahlweise die Reiter
  `"Waagerecht"`/`"Senkrecht"`, `"Hinweis: Buchstabe aufdecken"` und Dialog
  `"Glückwunsch! Rätsel gelöst!"`. Alle Schriftgrößen im Raster (Hinweistext, Pfeile,
  Ziffern, Buchstaben) werden aus der tatsächlichen Kachelgröße berechnet.
- **Zoomen und Wischen** im klassischen Raster: mit zwei Fingern zoomen, mit einem Finger
  verschieben. Ist vergrößert, läuft das Bild beim Tippen/Eingeben so mit, dass der
  aktuelle Buchstabe in der Mitte steht. Wird ein Wort bestätigt, zoomt die Ansicht
  so weit heraus, dass das ganze Wort sichtbar ist; mit `"Übersicht"` in der festen
  Leiste geht es
  zurück zur Gesamtansicht. Große Raster starten automatisch in einer lesbaren
  Vergrößerung (mindestens 22 dp pro Kachel), damit Buchstaben nicht verschwinden;
  sie werden außerdem mit vielen Wörtern gefüllt, damit sie nicht überwiegend aus
  Blockzellen bestehen.
- Klare Farbcodierung, damit Wortgrenzen sofort erkennbar sind: helle Zellen =
  beschreibbar, gelb = Hinweistext, blau = nicht beschreibbar, grün =
  aktives Wort, blau = ausgewählte Zelle, orange = aufgedeckter Hinweisbuchstabe,
  rot = falsches Wort. Eine Legende gibt es in den Einstellungen.
- Wortbestätigung mit der **Enter-Taste** (Hardware-Tastatur, Android-Tastatur über
  die Done/Absenden-Taste oder die ✓-Taste der eingebauten Tastatur) **oder automatisch
  beim letzten richtigen Buchstaben**. Ist das Wort richtig, gibt es eine grüne
  Bestätigungsanimation mit ✓, es verschwindet aus der Übersicht unterhalb des Rasters
  und die Ansicht zoomt auf das ganze Wort heraus; bei einem falschen Wort erscheint
  die rote Wackel-Anzeige.
- Standardmäßig die **Android-Tastatur**; in den Einstellungen umschaltbar auf die
  eingebaute deutsche QWERTZ-Tastatur (mit Abstand zur Android-Navigationsleiste).
  Bei jedem Tipp auf eine Zelle oder einen Hinweis wird die Android-Tastatur erneut
  angefordert, falls sie geschlossen war.
- Ist ein Wort vollständig, aber falsch ausgefüllt, wird es kurz rot und wackelt;
  anschließend werden nur die falschen Buchstaben entfernt. Nach einem aufgedeckten
  Hinweis rückt die Auswahl automatisch zur nächsten freien Zelle weiter.
- Einstellungsseite (`"Einstellungen"` über das Zahnrad): **einziger Ort für die
  Updateprüfung**, automatische Prüfung beim Start, Tastaturwahl, **Darstellung
  (System/Hell/Dunkel)**, Frageliste unter dem
  Rätsel ein-/ausblenden, bestätigte Wörter ausblenden, falsche Wörter sofort
  markieren und Farblegende. Modus und Rastergröße werden nicht hier, sondern
  beim Erstellen eines neuen Rätsels gewählt.
  Alle Einstellungen werden dauerhaft gespeichert.
- Automatische In-App-Updates über `update.json`.

## Automatische Updates

Beim Start prüft die App im Hintergrund die Datei [`update.json`](update.json) auf
`https://raw.githubusercontent.com/trstnjmn/Crossword-Puzzle/main/update.json` und
vergleicht `versionCode` mit der installierten Version. Ist eine neuere Version
vorhanden, erscheint der Dialog **„Update verfügbar"** mit **„Herunterladen &
installieren"**. Die APK wird heruntergeladen (Fortschrittsanzeige) und anschließend
der Android-Installationsdialog geöffnet – eine stille Installation ist auf Android
nicht erlaubt. Über die Schaltfläche **„Jetzt nach Updates suchen"** in den
Einstellungen kann jederzeit manuell geprüft werden.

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
8.11.1 (Wrapper liegt bei). Die Unit-Tests prüfen alle 2000 Worteinträge, 15
aufeinanderfolgende Rätsel auf sämtliche Layoutregeln, die Code-Verschlüsselung,
alle Rastergrößen und bildschirmabhängigen Empfehlungen des Buchstabensalats,
die Serialisierung und `update.json`.

Die APK liegt nach dem Bauen unter `app/build/outputs/apk/release/`; die im
Download-Link verlinkte Kopie unter `apk/` wird bei Bedarf von dort erneuert.
