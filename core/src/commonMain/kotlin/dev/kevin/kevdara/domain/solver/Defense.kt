package dev.kevin.kevdara.domain.solver

import dev.kevin.kevdara.domain.ai.Search
import dev.kevin.kevdara.domain.model.Goal
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.rules.Rules

/**
 * La défense d'un problème : parmi les réponses qui empêchent encore l'attaquant d'atteindre son but
 * avec les coups qui lui restent, la plus solide ; s'il n'y en a aucune (le joueur a trouvé la
 * solution), la réponse la plus naturelle. Toujours la même réponse à la même position.
 */
object Defense {
    fun reply(
        p: Position,
        goal: Goal,
        movesLeft: Int,
        attacker: Int = 0,
    ): Move? {
        val moves = Rules.moves(p)
        if (moves.isEmpty()) return null
        val solver = Solver.of(goal, attacker)
        val refuting = if (movesLeft > 0) moves.filter { !solver.wins(Rules.play(p, it), movesLeft) } else moves
        val pool = refuting.ifEmpty { moves }
        val search = Search(LOOK)
        return pool.maxBy { -search.score(Rules.play(p, it), LOOK - 1) }
    }

    private const val LOOK = 2
}
