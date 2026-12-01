package dev.kevin.kevdara.domain.rules

import dev.kevin.kevdara.domain.model.Board

/** Les alignements : combien de pions se suivent en ligne ou en colonne à travers une case. */
object Lines {
    /** Longueur de la suite horizontale de pions de [stones] qui passe par [cell] (0 si la case est vide). */
    fun rowRun(
        stones: Long,
        cell: Int,
    ): Int {
        if (!Board.has(stones, cell)) return 0
        val r = Board.row(cell)
        var n = 1
        var c = cell - 1
        while (c >= 0 && Board.row(c) == r && Board.has(stones, c)) {
            n++
            c--
        }
        c = cell + 1
        while (c < Board.CELLS && Board.row(c) == r && Board.has(stones, c)) {
            n++
            c++
        }
        return n
    }

    /** Longueur de la suite verticale de pions de [stones] qui passe par [cell]. */
    fun colRun(
        stones: Long,
        cell: Int,
    ): Int {
        if (!Board.has(stones, cell)) return 0
        var n = 1
        var c = cell - Board.COLS
        while (c >= 0 && Board.has(stones, c)) {
            n++
            c -= Board.COLS
        }
        c = cell + Board.COLS
        while (c < Board.CELLS && Board.has(stones, c)) {
            n++
            c += Board.COLS
        }
        return n
    }

    /** Le pion de [cell] ferme-t-il une ligne d'exactement trois ? */
    fun makesThree(
        stones: Long,
        cell: Int,
    ): Boolean = rowRun(stones, cell) == Board.LINE || colRun(stones, cell) == Board.LINE

    /** Le pion de [cell] fait-il partie d'une suite de trois ou plus (interdit pendant la pose) ? */
    fun threeOrMore(
        stones: Long,
        cell: Int,
    ): Boolean = rowRun(stones, cell) >= Board.LINE || colRun(stones, cell) >= Board.LINE

    /** Le pion de [cell] fait-il une suite de quatre ou plus (qui ne compte pas) ? */
    fun tooLong(
        stones: Long,
        cell: Int,
    ): Boolean = rowRun(stones, cell) > Board.LINE || colRun(stones, cell) > Board.LINE

    /** Les cases des lignes d'exactement trois qui passent par [cell]. */
    fun lineCells(
        stones: Long,
        cell: Int,
    ): List<Int> {
        val out = ArrayList<Int>()
        if (rowRun(stones, cell) == Board.LINE) {
            var c = cell
            while (Board.col(c) > 0 && Board.has(stones, c - 1)) c--
            repeat(Board.LINE) { out += c + it }
        }
        if (colRun(stones, cell) == Board.LINE) {
            var c = cell
            while (c - Board.COLS >= 0 && Board.has(stones, c - Board.COLS)) c -= Board.COLS
            repeat(Board.LINE) { if (c + it * Board.COLS !in out) out += c + it * Board.COLS }
        }
        return out
    }
}
