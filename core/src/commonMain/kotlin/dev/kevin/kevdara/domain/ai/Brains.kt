package dev.kevin.kevdara.domain.ai

import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.rules.Rules
import dev.kevin.kit.random.Mulberry32

/**
 * Les quatre adversaires. Chacun réfléchit à sa profondeur, avec son budget de positions ; les plus
 * tendres jouent parfois à l'instinct. Le tirage vient de la graine de la partie et du numéro du
 * coup : une même partie rejouée donne les mêmes décisions (hors limite de temps).
 */
object Brains {
    fun decide(
        p: Position,
        opponent: Opponent,
        seed: Long,
        ply: Int,
        timeUp: () -> Boolean = { false },
    ): Move? {
        val moves = Rules.moves(p)
        if (moves.isEmpty()) return null
        val random = Mulberry32(seed * SEED_MIX + ply * PLY_MIX + opponent.ordinal)
        if (random.next() < opponent.slip) return moves[random.nextInt(moves.size)]
        return Search(opponent.depth, opponent.budget, timeUp).best(p)?.move ?: moves.first()
    }

    private const val SEED_MIX = 1_000_003L
    private const val PLY_MIX = 7_919L
}
