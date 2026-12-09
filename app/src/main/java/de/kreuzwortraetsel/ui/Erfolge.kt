package de.kreuzwortraetsel.ui

/** Zählerstände, aus denen Erfolge freigeschaltet werden. */
data class ErfolgStatistik(
    val geloesteRaetsel: Int = 0,
    val bestaetigteWoerter: Int = 0,
    val groesstesRaster: Int = 0,
    val raetselOhneHinweise: Int = 0,
    val geloesteZahlenraetsel: Int = 0,
    val gefundeneSalatwoerter: Int = 0,
)

/** Ein Erfolg mit deutscher Bezeichnung, Bedingung und Punktbelohnung. */
data class Erfolg(
    val id: String,
    val titel: String,
    val beschreibung: String,
    val punkte: Int,
    val erreicht: (ErfolgStatistik) -> Boolean,
)

val ERFOLGE: List<Erfolg> = listOf(
    Erfolg(
        id = "einsteiger",
        titel = "Einsteiger",
        beschreibung = "Löse dein erstes Rätsel.",
        punkte = 25,
        erreicht = { it.geloesteRaetsel >= 1 },
    ),
    Erfolg(
        id = "wortjaeger",
        titel = "Wortjäger",
        beschreibung = "Bestätige 10 Wörter.",
        punkte = 50,
        erreicht = { it.bestaetigteWoerter >= 10 },
    ),
    Erfolg(
        id = "ohne_hilfe",
        titel = "Ohne Hilfe",
        beschreibung = "Löse ein Rätsel ohne aufgedeckte Hinweise.",
        punkte = 50,
        erreicht = { it.raetselOhneHinweise >= 1 },
    ),
    Erfolg(
        id = "grosses_raster",
        titel = "Großes Raster",
        beschreibung = "Löse ein Rätsel mit mindestens 20x20 Zellen.",
        punkte = 75,
        erreicht = { it.groesstesRaster >= 20 },
    ),
    Erfolg(
        id = "raeetselfuchs",
        titel = "Rätselfuchs",
        beschreibung = "Löse 5 Rätsel.",
        punkte = 100,
        erreicht = { it.geloesteRaetsel >= 5 },
    ),
    Erfolg(
        id = "wortmeister",
        titel = "Wortmeister",
        beschreibung = "Bestätige 50 Wörter.",
        punkte = 150,
        erreicht = { it.bestaetigteWoerter >= 50 },
    ),
    Erfolg(
        id = "codeknacker",
        titel = "Codeknacker",
        beschreibung = "Löse dein erstes Zahlenkreuzworträtsel.",
        punkte = 100,
        erreicht = { it.geloesteZahlenraetsel >= 1 },
    ),
    Erfolg(
        id = "salatmeister",
        titel = "Salatmeister",
        beschreibung = "Finde 25 Wörter im Buchstabensalat.",
        punkte = 100,
        erreicht = { it.gefundeneSalatwoerter >= 25 },
    ),
)
