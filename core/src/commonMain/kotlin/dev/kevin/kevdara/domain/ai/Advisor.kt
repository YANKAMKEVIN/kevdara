package dev.kevin.kevdara.domain.ai

import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.Goal
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.rules.Lines
import dev.kevin.kevdara.domain.rules.Rules
import dev.kevin.kevdara.domain.solver.Solver

/** Pourquoi l'indice montre cette case : c'est le raisonnement qui apprend à jouer. */
enum class Reason {
    /** Ce pion ferme une ligne de trois tout de suite. */
    CAPTURE_NOW,

    /** L'adversaire peut fermer une ligne au prochain coup : il faut boucher ce trou ou s'écarter. */
    BLOCK,

    /** Ce pion prépare deux lignes à la fois : on ne peut en boucher qu'une. */
    FORK,

    /** Ce pion prépare une ligne pour le coup suivant. */
    PREPARE,

    /** Pendant la pose : ce trou prépare tes lignes sans en aligner trois. */
    PLACE_BUILD,

    /** Pendant la pose : ce trou gêne les lignes que l'adversaire prépare. */
    PLACE_DENY,

    /** Rien d'urgent : rapproche ce pion des tiens, sans ouvrir de passage. */
    WAIT,
}

/** Un indice : la case à regarder (le joueur fait le coup lui-même) et sa raison. */
data class Advice(
    val reason: Reason,
    val cell: Int,
)

/**
 * Le conseiller : il cherche le bon coup (le solveur pour un problème, une recherche alpha-bêta pour
 * une partie) mais ne montre que le pion à jouer, ou le danger à parer, avec la raison.
 */
object Advisor {
    fun advise(
        p: Position,
        goal: Goal? = null,
        movesLeft: Int = 0,
    ): Advice? {
        if (Rules.moves(p).isEmpty()) return null
        if (goal != null) return puzzle(p, goal, movesLeft)
        val best = Search(DEPTH, BUDGET).best(p)?.move ?: return null
        return if (p.placing) placement(p, best) else movement(p, best)
    }

    private fun movement(
        p: Position,
        best: Move,
    ): Advice {
        if (best.captures) return Advice(Reason.CAPTURE_NOW, best.from)
        danger(p, 1 - p.turn)?.let { return Advice(Reason.BLOCK, it) }
        val after = Rules.play(p, best)
        return if (Evaluator.threats(after, p.turn) > 0) Advice(Reason.PREPARE, best.from) else Advice(Reason.WAIT, best.from)
    }

    private fun puzzle(
        p: Position,
        goal: Goal,
        movesLeft: Int,
    ): Advice? {
        val move = Solver.of(goal, p.turn).winningMoves(p, movesLeft.coerceAtLeast(1)).firstOrNull() ?: return null
        val cell = if (move.isPlacement) move.to else move.from
        val after = Rules.play(p, move)
        return when {
            move.captures -> Advice(Reason.CAPTURE_NOW, cell)
            Evaluator.threats(after, p.turn) >= 2 -> Advice(Reason.FORK, cell)
            move.isPlacement -> Advice(Reason.PLACE_BUILD, cell)
            else -> Advice(Reason.PREPARE, cell)
        }
    }

    private fun placement(
        p: Position,
        best: Move,
    ): Advice {
        val theirs = p.stones(1 - p.turn)
        val denies = Board.NEIGHBORS[best.to].any { Lines.rowRun(theirs, it) >= 2 || Lines.colRun(theirs, it) >= 2 }
        return Advice(if (denies) Reason.PLACE_DENY else Reason.PLACE_BUILD, best.to)
    }

    /** Le trou où [player] fermerait une ligne s'il jouait maintenant, ou `null`. */
    fun danger(
        p: Position,
        player: Int,
    ): Int? {
        val mine = p.stones(player)
        for (from in Board.cells(mine)) {
            for (to in Board.NEIGHBORS[from]) {
                if (Board.has(p.empty, to) && Lines.makesThree((mine xor Board.bit(from)) or Board.bit(to), to)) return to
            }
        }
        return null
    }

    private const val DEPTH = 4
    private const val BUDGET = 60_000L
}
