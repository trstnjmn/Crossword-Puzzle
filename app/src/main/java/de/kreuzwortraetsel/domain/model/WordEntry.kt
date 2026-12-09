package de.kreuzwortraetsel.domain.model

import kotlinx.serialization.Serializable

/** Ein Wort aus dem deutschen Wortpool mit seiner Rätselfrage. */
@Serializable
data class WordEntry(
    val word: String,
    val clue: String,
)
