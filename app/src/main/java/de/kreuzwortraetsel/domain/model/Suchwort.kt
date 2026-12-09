package de.kreuzwortraetsel.domain.model

import kotlinx.serialization.Serializable

/** Die acht Richtungen, in denen ein Wort im Buchstabensalat liegen kann. */
@Serializable
enum class Suchrichtung(val dr: Int, val dc: Int) {
    RECHTS(0, 1),
    LINKS(0, -1),
    UNTEN(1, 0),
    OBEN(-1, 0),
    RECHTS_UNTEN(1, 1),
    RECHTS_OBEN(-1, 1),
    LINKS_UNTEN(1, -1),
    LINKS_OBEN(-1, -1);

    companion object {
        /** Liefert die Richtung einer geraden Verbindung zwischen zwei Zellen. */
        fun ausDelta(dr: Int, dc: Int): Suchrichtung? =
            entries.firstOrNull { it.dr == dr && it.dc == dc }
    }
}

/** Ein im Buchstabensalat verstecktes Wort samt Frage und Position. */
@Serializable
data class Suchwort(
    val wort: String,
    val hinweis: String,
    val startRow: Int,
    val startCol: Int,
    val richtung: Suchrichtung,
) {
    fun zellen(): List<Pair<Int, Int>> = wort.indices.map { step ->
        (startRow + richtung.dr * step) to (startCol + richtung.dc * step)
    }
}
