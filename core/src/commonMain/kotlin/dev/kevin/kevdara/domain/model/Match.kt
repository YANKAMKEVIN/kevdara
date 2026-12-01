package dev.kevin.kevdara.domain.model

/**
 * Les quatre adversaires, du plus tendre au plus redoutable. [depth] est la profondeur de leur
 * réflexion (en demi-coups), [slip] la part de coups joués à l'instinct, [budget] le nombre de
 * positions qu'ils examinent au plus.
 */
enum class Opponent(
    val depth: Int,
    val slip: Double,
    val budget: Long,
) {
    /** Issa, le petit cousin : il fonce, voit les prises immédiates… quand il y pense. */
    ISSA(1, 0.35, 5_000),

    /** Awa, l'étudiante prudente : elle regarde ta réponse avant de jouer. */
    AWA(2, 0.1, 20_000),

    /** Tonton Seydou, le berger : il prépare ses lignes deux coups à l'avance. */
    SEYDOU(4, 0.0, 120_000),

    /** Mariama, championne du grin : elle calcule loin et ne laisse rien passer. */
    MARIAMA(8, 0.0, 400_000),
}

/** Qui tient un camp : un joueur humain (0 ou 1 à deux sur le même écran) ou un adversaire. */
sealed interface Seat {
    data class Human(
        val index: Int = 0,
    ) : Seat

    data class Bot(
        val opponent: Opponent,
    ) : Seat
}

/** Ce que demande un problème : prendre un pion, ou gagner la partie. */
enum class GoalKind { CAPTURE, WIN }

/** Le but d'un problème : [kind] en [moves] coups au plus, quelle que soit la défense. */
data class Goal(
    val kind: GoalKind,
    val moves: Int,
)

/**
 * Tout ce qui définit une partie : les deux camps (0 en bas de l'écran, 1 en haut), la position de
 * départ, le but éventuel (un problème) et la graine (qui commence, et les coups d'instinct des
 * adversaires). Même configuration et mêmes coups : même partie.
 */
data class MatchConfig(
    val seats: List<Seat>,
    val start: Position,
    val seed: Long,
    /** Problème : le camp 0 doit atteindre ce but ; `null` pour une partie complète. */
    val goal: Goal? = null,
) {
    val isPuzzle: Boolean get() = goal != null

    /** L'adversaire du camp 1, s'il y en a un. */
    val rival: Opponent? get() = (seats.getOrNull(1) as? Seat.Bot)?.opponent

    /** Deux joueurs humains sur le même écran. */
    val duo: Boolean get() = seats.all { it is Seat.Human }

    companion object {
        /** Une partie complète depuis le plateau vide, chacun avec ses pions, [starter] commence. */
        fun full(
            seats: List<Seat>,
            seed: Long,
            starter: Int = 0,
            pieces0: Int = Board.PIECES,
            pieces1: Int = Board.PIECES,
        ): MatchConfig = MatchConfig(seats, Position(hand0 = pieces0, hand1 = pieces1, turn = starter, starter = starter), seed)
    }
}
