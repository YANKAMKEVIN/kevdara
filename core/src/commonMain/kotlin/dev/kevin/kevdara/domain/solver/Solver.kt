package dev.kevin.kevdara.domain.solver

import dev.kevin.kevdara.domain.model.Goal
import dev.kevin.kevdara.domain.model.GoalKind
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.model.Status
import dev.kevin.kevdara.domain.rules.Rules

/**
 * Le solveur des problèmes : le camp au trait (l'attaquant) peut-il atteindre son but en n coups au
 * plus, quelle que soit la défense ? Recherche exhaustive (ET/OU) : un coup de l'attaquant suffit,
 * toutes les réponses de la défense doivent échouer. Sert à vérifier que chaque problème a une
 * solution, et une seule, et à choisir la meilleure défense.
 */
class Solver(
    private val kind: GoalKind,
    private val attacker: Int,
) {
    private val buffers = Array(MAX_DEPTH) { IntArray(Rules.MAX_MOVES) }

    /** Ce coup de l'attaquant atteint-il le but tout de suite ? */
    fun reached(
        move: Move,
        after: Position,
    ): Boolean {
        val status = Rules.status(after)
        return status is Status.Won && status.player == attacker || kind == GoalKind.CAPTURE && move.captures
    }

    /** Depuis [p], l'attaquant atteint-il le but en [moves] coups au plus ? */
    fun wins(
        p: Position,
        moves: Int,
    ): Boolean = solve(p, moves, 0)

    /** Les premiers coups de l'attaquant qui gagnent en [moves] coups. */
    fun winningMoves(
        p: Position,
        moves: Int,
    ): List<Move> =
        Rules.moves(p).filter { m ->
            val after = Rules.play(p, m)
            reached(m, after) || moves > 1 && solve(after, moves - 1, 1)
        }

    private fun solve(
        p: Position,
        moves: Int,
        depth: Int,
    ): Boolean {
        val status = Rules.status(p)
        if (status is Status.Won) return status.player == attacker
        if (status == Status.Draw || moves <= 0 || depth >= MAX_DEPTH) return false
        val buf = buffers[depth]
        val count = Rules.fill(p, buf)
        return if (p.turn == attacker) {
            (0 until count).any { i ->
                val m = Move(buf[i])
                val after = Rules.play(p, m)
                reached(m, after) || moves > 1 && solve(after, moves - 1, depth + 1)
            }
        } else {
            (0 until count).all { i -> solve(Rules.play(p, Move(buf[i])), moves, depth + 1) }
        }
    }

    /** Plus petit nombre de coups (jusqu'à [max]) qui gagne, ou `null`. */
    fun shortest(
        p: Position,
        max: Int,
    ): Int? = (1..max).firstOrNull { wins(p, it) }

    companion object {
        private const val MAX_DEPTH = 12

        fun of(
            goal: Goal,
            attacker: Int = 0,
        ): Solver = Solver(goal.kind, attacker)
    }
}
