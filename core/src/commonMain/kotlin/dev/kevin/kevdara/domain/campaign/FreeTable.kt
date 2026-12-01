package dev.kevin.kevdara.domain.campaign

import dev.kevin.kevdara.domain.model.MatchConfig
import dev.kevin.kevdara.domain.model.Seat
import dev.kevin.kevdara.domain.model.Starter
import dev.kevin.kevdara.domain.model.TableSetup
import dev.kevin.kit.random.Mulberry32

/** La partie libre : contre l'adversaire choisi ou à deux sur le même écran, et les plateaux des coffres. */
object FreeTable {
    /** La partie d'une table libre : camp 0 en bas (le joueur), camp 1 en haut (l'adversaire ou le joueur 2). */
    fun config(
        setup: TableSetup,
        seed: Long,
    ): MatchConfig {
        val top = if (setup.duo) Seat.Human(1) else Seat.Bot(setup.opponent)
        return MatchConfig.full(listOf(Seat.Human(0), top), seed, starter(setup.starter, seed))
    }

    /** Qui commence : imposé, ou tiré au sort avec la graine (le même numéro redonne le même tirage). */
    fun starter(
        starter: Starter,
        seed: Long,
    ): Int =
        when (starter) {
            Starter.ME -> 0
            Starter.THEM -> 1
            Starter.DRAW -> Mulberry32(seed).nextInt(2)
        }

    /** Graine d'une nouvelle partie, tirée de l'horloge : affichée, elle permet de rejouer la même. */
    fun freshSeed(nowMillis: Long): Long = (nowMillis % SEED_RANGE).let { if (it < 0) -it else it }

    /** Plateaux : celui de départ, puis un par coffre. */
    const val BOARDS = Campaign.STAGES + 1

    /** Plateaux disponibles après [won] défis gagnés. */
    fun boardsOpen(won: Int): Int = 1 + Campaign.chests(won)

    private const val SEED_RANGE = 1_000_000_000L
}
