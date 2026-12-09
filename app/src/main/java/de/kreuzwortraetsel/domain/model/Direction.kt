package de.kreuzwortraetsel.domain.model

import kotlinx.serialization.Serializable

/** Schreibrichtung eines Wortes im Raster. */
@Serializable
enum class Direction {
    ACROSS,
    DOWN,
    ;

    val label: String
        get() = when (this) {
            ACROSS -> "Waagerecht"
            DOWN -> "Senkrecht"
        }
}
