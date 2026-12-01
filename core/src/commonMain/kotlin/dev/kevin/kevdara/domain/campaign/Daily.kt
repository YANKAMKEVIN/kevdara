package dev.kevin.kevdara.domain.campaign

import dev.kevin.kevdara.domain.model.Goal
import dev.kevin.kevdara.domain.model.GoalKind
import dev.kevin.kevdara.domain.model.MatchConfig
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Seat
import dev.kevin.kevdara.domain.solver.PuzzleGenerator
import dev.kevin.kevdara.domain.solver.PuzzleSpec

/**
 * Le problème du jour : le même pour tout le monde (la graine vient du jour), tiré puis vérifié par
 * le solveur (une solution, une seule). Les jours alternent prises et fins de partie, en deux ou
 * trois coups ; un adversaire différent défend chaque jour.
 */
object Daily {
    private val SPECS =
        listOf(
            PuzzleSpec(Goal(GoalKind.CAPTURE, 2), 6, 6),
            PuzzleSpec(Goal(GoalKind.WIN, 2), 6, 4),
            PuzzleSpec(Goal(GoalKind.CAPTURE, 3), 6, 6),
            PuzzleSpec(Goal(GoalKind.WIN, 3), 6, 4),
        )

    fun spec(day: Long): PuzzleSpec = SPECS[(day.mod(SPECS.size.toLong())).toInt()]

    fun rival(day: Long): Opponent = Opponent.entries[(day.mod(Opponent.entries.size.toLong())).toInt()]

    fun config(day: Long): MatchConfig {
        val puzzle = PuzzleGenerator.first(spec(day), DAY_SEED + day * DAY_STRIDE)
        return MatchConfig(listOf(Seat.Human(), Seat.Bot(rival(day))), puzzle.position, puzzle.seed, puzzle.goal)
    }

    /** Série après une victoire le jour [day], sachant la dernière victoire [lastDay] et la série [streak]. */
    fun nextStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int =
        when (day) {
            lastDay -> streak
            lastDay + 1 -> streak + 1
            else -> 1
        }

    /** Série encore vivante le jour [day] (elle tombe si un jour entier a été sauté). */
    fun liveStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int = if (day - lastDay <= 1) streak else 0

    private const val DAY_SEED = 500_000L
    private const val DAY_STRIDE = 1_000L
}
