package de.kreuzwortraetsel.domain.model

/**
 * Rastergrößen für den Buchstabensalat, abgeleitet aus dem verfügbaren Platz.
 * Ziel ist eine Kachel von mindestens [SALAT_ZIEL_ZELLEN_DP] dp: dann bleiben
 * Buchstaben lesbar und Wischgesten treffsicher, ohne Zoomen oder Verschieben.
 */
const val SALAT_MIN_GROESSE = 8
const val SALAT_MAX_GROESSE = 20
const val SALAT_STANDARD_GROESSE = 10
const val SALAT_ZIEL_ZELLEN_DP = 32
/** Platz für Statuszeile, Fortschritt, Schaltfläche und Wortliste unter dem Raster. */
const val SALAT_RESERVE_DP = 300
const val SALAT_RAND_DP = 16

val SALAT_GROESSEN: List<Int> = (SALAT_MIN_GROESSE..SALAT_MAX_GROESSE step 2).toList()

/** Seitenlänge in dp, die das quadratische Raster höchstens einnehmen darf. */
fun verfuegbareSalatSeiteDp(breiteDp: Int, hoeheDp: Int): Int =
    minOf(breiteDp - SALAT_RAND_DP, hoeheDp - SALAT_RESERVE_DP).coerceAtLeast(0)

/** Alle Größen, die auf diesem Bildschirm ohne Zoomen bedienbar sind. */
fun passendeSalatGroessen(breiteDp: Int, hoeheDp: Int): List<Int> {
    val seite = verfuegbareSalatSeiteDp(breiteDp, hoeheDp)
    return SALAT_GROESSEN
        .filter { seite / it >= SALAT_ZIEL_ZELLEN_DP }
        .ifEmpty { listOf(SALAT_MIN_GROESSE) }
}

/** Größte passende Rastergröße; Standard für "Automatisch". */
fun empfohleneSalatGroesse(breiteDp: Int, hoeheDp: Int): Int =
    passendeSalatGroessen(breiteDp, hoeheDp).last()
