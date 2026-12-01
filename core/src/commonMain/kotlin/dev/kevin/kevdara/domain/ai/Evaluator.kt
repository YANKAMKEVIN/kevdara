package dev.kevin.kevdara.domain.ai

import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.rules.Lines

/**
 * Estime une position du point de vue du joueur au trait : les pions d'abord, puis les menaces
 * (déplacements qui fermeraient une ligne de trois) et la liberté de mouvement. Une menace du joueur
 * au trait vaut presque un pion (il prend au coup suivant) ; une menace adverse se pare, sauf s'il y
 * en a deux à la fois.
 */
object Evaluator {
    const val PIECE = 100
    const val CAPTURE_READY = 80
    const val THREAT = 15
    const val DOUBLE_THREAT = 60
    const val MOBILITY = 2
    const val SETUP = 4

    fun evaluate(p: Position): Int {
        val me = p.turn
        val other = 1 - me
        val material = (p.count(me) - p.count(other)) * PIECE
        val mine = threats(p, me)
        val theirs = threats(p, other)
        // Pendant la pose, personne ne peut encore déplacer : les menaces se comptent à égalité.
        val threats =
            when {
                p.placing -> (mine - theirs) * THREAT
                else -> (if (mine > 0) CAPTURE_READY else 0) - if (theirs >= 2) DOUBLE_THREAT else theirs * THREAT
            }
        val mobility = (mobility(p, me) - mobility(p, other)) * MOBILITY
        val setups = if (p.placing) (setups(p, me) - setups(p, other)) * SETUP else 0
        return material + threats + mobility + setups
    }

    /** Déplacements distincts de [player] qui fermeraient une ligne de trois (comme si c'était son tour). */
    fun threats(
        p: Position,
        player: Int,
    ): Int {
        val mine = p.stones(player)
        val empty = p.empty
        var n = 0
        var pieces = mine
        while (pieces != 0L) {
            val from = pieces.countTrailingZeroBits()
            pieces = pieces and (pieces - 1)
            for (to in Board.NEIGHBORS[from]) {
                if (Board.has(empty, to) && Lines.makesThree((mine xor Board.bit(from)) or Board.bit(to), to)) n++
            }
        }
        return n
    }

    /** Déplacements possibles de [player]. */
    fun mobility(
        p: Position,
        player: Int,
    ): Int {
        val empty = p.empty
        var n = 0
        var pieces = p.stones(player)
        while (pieces != 0L) {
            val from = pieces.countTrailingZeroBits()
            pieces = pieces and (pieces - 1)
            for (to in Board.NEIGHBORS[from]) if (Board.has(empty, to)) n++
        }
        return n
    }

    /** Pendant la pose : paires de pions voisins, qui prépareront des lignes. */
    fun setups(
        p: Position,
        player: Int,
    ): Int {
        val mine = p.stones(player)
        var n = 0
        var pieces = mine
        while (pieces != 0L) {
            val c = pieces.countTrailingZeroBits()
            pieces = pieces and (pieces - 1)
            if (Board.col(c) < Board.COLS - 1 && Board.has(mine, c + 1)) n++
            if (c + Board.COLS < Board.CELLS && Board.has(mine, c + Board.COLS)) n++
        }
        return n
    }
}
