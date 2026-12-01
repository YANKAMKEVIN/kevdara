package dev.kevin.kevdara.domain.solver

import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.Goal
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.rules.Lines
import dev.kevin.kevdara.domain.rules.Rules
import dev.kevin.kit.random.Mulberry32

/** Ce qu'un problème doit être : son but, et combien de pions de chaque côté. */
data class PuzzleSpec(
    val goal: Goal,
    val mine: Int,
    val theirs: Int,
)

/** Un problème : sa position (le joueur du bas au trait), son but et la graine qui l'a tiré. */
data class Puzzle(
    val position: Position,
    val goal: Goal,
    val seed: Long,
)

/**
 * Tire des problèmes au hasard (reproductible) et ne garde que les bons : le but s'atteint en
 * exactement le nombre de coups annoncé, par un seul premier déplacement, et la position est
 * propre (aucune ligne de trois déjà formée).
 */
object PuzzleGenerator {
    /** La position tirée par [seed] (bonne ou non). */
    fun draw(
        spec: PuzzleSpec,
        seed: Long,
    ): Position {
        val random = Mulberry32(seed)
        val cells = (0 until Board.CELLS).toMutableList()
        for (i in cells.size - 1 downTo 1) {
            val j = random.nextInt(i + 1)
            val t = cells[i]
            cells[i] = cells[j]
            cells[j] = t
        }
        var mine = 0L
        var theirs = 0L
        var placedMine = 0
        var placedTheirs = 0
        for (c in cells) {
            val bit = Board.bit(c)
            when {
                placedMine < spec.mine && !Lines.threeOrMore(mine or bit, c) -> {
                    mine = mine or bit
                    placedMine++
                }
                placedTheirs < spec.theirs && !Lines.threeOrMore(theirs or bit, c) -> {
                    theirs = theirs or bit
                    placedTheirs++
                }
            }
        }
        return Position(stones0 = mine, stones1 = theirs, hand0 = 0, hand1 = 0)
    }

    /** La position est-elle un bon problème pour [goal] ? */
    fun fits(
        p: Position,
        goal: Goal,
    ): Boolean {
        if (!Rules.hasMove(p) || !Rules.hasMove(p.copy(turn = 1))) return false
        val solver = Solver.of(goal)
        if (goal.moves > 1 && solver.wins(p, goal.moves - 1)) return false
        val firsts = solver.winningMoves(p, goal.moves).map { it.withoutCapture() }.distinct()
        return firsts.size == 1
    }

    /**
     * Le premier bon problème à partir de la graine [from]. Après [tries] essais sans succès, le but
     * se raccourcit d'un coup (un problème en un coup se trouve toujours vite).
     */
    fun first(
        spec: PuzzleSpec,
        from: Long,
        tries: Int = MAX_TRIES,
    ): Puzzle {
        var goal = spec.goal
        var seed = from
        while (true) {
            repeat(tries) {
                val p = draw(spec, seed)
                if (fits(p, goal)) return Puzzle(p, goal, seed)
                seed++
            }
            goal = goal.copy(moves = (goal.moves - 1).coerceAtLeast(1))
        }
    }

    private const val MAX_TRIES = 400
}
