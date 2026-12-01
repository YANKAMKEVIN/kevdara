package dev.kevin.kevdara.domain.model

import dev.kevin.kevdara.domain.session.SavedRun

/** Réglages du joueur. Volumes dans 0..1. */
data class GameSettings(
    val music: Double = 0.45,
    val sfx: Double = 0.8,
    val haptics: Boolean = true,
)

/** Le problème du jour : partie en cours et série de jours gagnés d'affilée. */
data class DailyProgress(
    /** Jour (depuis 1970) de la partie en cours, si [run] existe. */
    val runDay: Long = 0,
    val run: SavedRun? = null,
    /** Dernier jour gagné, ou -1. */
    val lastWin: Long = -1,
    val streak: Int = 0,
    val bestStreak: Int = 0,
)

/** Qui ouvre une partie libre. */
enum class Starter { ME, THEM, DRAW }

/** Une partie libre telle que le joueur l'a réglée : l'adversaire (ou deux joueurs) et qui commence. */
data class TableSetup(
    val opponent: Opponent = Opponent.AWA,
    /** Deux joueurs humains sur le même écran, face à face. */
    val duo: Boolean = false,
    val starter: Starter = Starter.DRAW,
) {
    companion object {
        val DUO = TableSetup(duo = true)
    }
}

/** Une partie libre en cours : son réglage, sa graine et les coups joués. */
data class SavedTable(
    val setup: TableSetup,
    val seed: Long,
    val run: SavedRun,
)

/**
 * Progression du joueur. [level] est le prochain défi à jouer (1 au départ), [stars] les étoiles des
 * défis gagnés dans l'ordre, [run] la partie en cours sur [level].
 */
data class Progress(
    val level: Int = 1,
    val stars: List<Int> = emptyList(),
    val run: SavedRun? = null,
    val daily: DailyProgress = DailyProgress(),
    /** Partie libre en cours (seul ou à deux). */
    val table: SavedTable? = null,
    /** Derniers réglages de partie libre, seul et à deux. */
    val solo: TableSetup = TableSetup(),
    val duo: TableSetup = TableSetup.DUO,
    /** Plateau choisi (0 = le sable de départ ; les autres s'ouvrent avec les coffres). */
    val board: Int = 0,
    /** Parties libres gagnées contre chaque adversaire (dans l'ordre de [Opponent]). */
    val beaten: List<Int> = List(Opponent.entries.size) { 0 },
    /** Parties libres jouées contre les adversaires. */
    val tablePlayed: Int = 0,
    val settings: GameSettings = GameSettings(),
    /** Nombre d'écritures : sert à vérifier qu'une sauvegarde plus récente n'est pas écrasée. */
    val writes: Long = 0,
) {
    val won: Int get() = level - 1

    val totalStars: Int get() = stars.sum()

    val tableWins: Int get() = beaten.sum()
}
