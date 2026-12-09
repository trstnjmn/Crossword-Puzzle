package de.kreuzwortraetsel.domain.model

import kotlinx.serialization.Serializable

/** Die drei Spielarten der App. Wird mit jedem Rätsel gespeichert. */
@Serializable
enum class Spielmodus(val titel: String, val beschreibung: String) {
    KLASSISCH(
        titel = "Kreuzworträtsel",
        beschreibung = "Klassische Fragen mit waagerechten und senkrechten Wörtern.",
    ),
    ZAHLENRAETSEL(
        titel = "Zahlenkreuzworträtsel",
        beschreibung = "Jede Zahl steht für einen Buchstaben – knacke den Code.",
    ),
    BUCHSTABENSALAT(
        titel = "Buchstabensalat",
        beschreibung = "Verbinde versteckte Wörter mit dem Finger.",
    ),
}
