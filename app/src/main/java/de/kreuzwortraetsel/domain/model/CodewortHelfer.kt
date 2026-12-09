package de.kreuzwortraetsel.domain.model

/** Alle im Raster vorkommenden Codezahlen, aufsteigend sortiert. */
fun CrosswordPuzzle.codeZahlen(): List<Int> =
    cells.mapNotNull { if (it.isBlocked) null else it.number }.distinct().sorted()

/** Vom Spieler (oder als Starthilfe) gewählte Buchstaben je Codezahl. */
fun CrosswordPuzzle.codeBelegung(): Map<Int, Char> {
    val belegung = LinkedHashMap<Int, Char>()
    for (zelle in cells) {
        if (zelle.isBlocked) continue
        val code = zelle.number ?: continue
        val buchstabe = zelle.userChar ?: continue
        belegung.putIfAbsent(code, buchstabe)
    }
    return belegung
}

/** Codezahlen, die durch Starthilfe oder Hinweis fest vorgegeben sind. */
fun CrosswordPuzzle.gegebeneCodes(): Set<Int> =
    cells.filter { !it.isBlocked && it.isHintRevealed && it.number != null }
        .mapTo(mutableSetOf()) { it.number!! }
