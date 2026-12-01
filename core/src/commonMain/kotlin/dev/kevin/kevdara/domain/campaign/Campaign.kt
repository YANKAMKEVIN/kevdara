package dev.kevin.kevdara.domain.campaign

import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.Goal
import dev.kevin.kevdara.domain.model.GoalKind
import dev.kevin.kevdara.domain.model.MatchConfig
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Seat
import dev.kevin.kevdara.domain.solver.PuzzleGenerator
import dev.kevin.kevdara.domain.solver.PuzzleSpec

/** Ce qu'apporte la campagne au fil des défis, annoncé à l'avance sur l'accueil. */
enum class Feature(
    /** Le défi où la nouveauté apparaît. */
    val at: Int,
) {
    /** Problèmes en deux coups : préparer, puis fermer la ligne. */
    TWO_MOVES(11),

    /** Awa, la prudente, s'assoit en face. */
    AWA(15),

    /** Problèmes de fin : gagner la partie, pas seulement prendre. */
    FINISH(21),

    /** Tonton Seydou, le berger, entre en jeu. */
    SEYDOU(35),

    /** Combinaisons en trois coups. */
    THREE_MOVES(41),

    /** La finale contre Mariama, championne du grin. */
    MARIAMA(60),
}

/** Un défi : un problème (position et but) ou une partie complète contre un adversaire. */
data class Challenge(
    val number: Int,
    val config: MatchConfig,
    val tutorial: Tutorial?,
) {
    val isMatch: Boolean get() = config.goal == null
}

/**
 * La campagne : 60 défis en 6 étapes de 10. Les 5e et 10e défis de chaque étape sont des parties
 * complètes contre un adversaire (avec quelques pions d'avance au début) ; les autres sont des
 * problèmes tirés au hasard puis figés (les graines de [SEEDS], choisies par `outils/ChoisirGraines`) :
 * chacun a une solution, une seule, vérifiée par le solveur dans les tests. Les trois premiers défis
 * sont les leçons. Après le défi 60, la campagne continue sans fin.
 */
object Campaign {
    const val LEVELS = 60
    const val STAGE = 10
    const val STAGES = LEVELS / STAGE

    fun challenge(number: Int): Challenge {
        require(number >= 1) { "Les défis commencent à 1" }
        val tutorial = Tutorials.BY_NUMBER[number]
        val rival = rival(number)
        val seats = listOf(Seat.Human(), Seat.Bot(rival))
        if (tutorial?.position != null) {
            return Challenge(number, MatchConfig(seats, tutorial.position, number.toLong(), tutorial.goal), tutorial)
        }
        val match = match(number)
        if (match != null) {
            return Challenge(number, MatchConfig.full(seats, number.toLong(), 0, Board.PIECES, match), tutorial)
        }
        val spec = spec(number)
        val position =
            if (number <= LEVELS) {
                PuzzleGenerator.draw(spec, SEEDS[number - 1])
            } else {
                PuzzleGenerator.first(spec, ENDLESS_SEED + number * SEED_STRIDE).position
            }
        return Challenge(number, MatchConfig(seats, position, number.toLong(), spec.goal), tutorial)
    }

    /** Étape (0..5) du défi ; au-delà de la campagne, la dernière. */
    fun stage(number: Int): Int = ((number - 1) / STAGE).coerceIn(0, STAGES - 1)

    fun step(number: Int): Int = (number - 1) % STAGE

    /** Les parties complètes : le 5e et le 10e défi de chaque étape. */
    fun isMatch(number: Int): Boolean = step(number) == MATCH_A || step(number) == MATCH_B

    /** Pions de l'adversaire dans une partie complète (moins de douze : on a de l'avance), ou `null`. */
    fun match(number: Int): Int? {
        if (!isMatch(number)) return null
        if (number > LEVELS) return Board.PIECES
        val pair = HANDICAPS[stage(number)]
        return if (step(number) == MATCH_A) pair.first else pair.second
    }

    /** Qui s'assoit en face : il défend les problèmes, et joue les parties complètes. */
    fun rival(number: Int): Opponent {
        if (number > LEVELS) return if (isMatch(number) && step(number) == MATCH_B) Opponent.MARIAMA else Opponent.SEYDOU
        val trio = RIVALS[stage(number)]
        return when {
            step(number) < MATCH_A -> trio[0]
            step(number) < MATCH_B -> trio[1]
            else -> trio[2]
        }
    }

    /** Le problème du défi [number] (qui n'est ni une leçon ni une partie complète). */
    fun spec(number: Int): PuzzleSpec {
        if (number > LEVELS) return ENDLESS[number % ENDLESS.size]
        val row = SPECS[stage(number)]
        return row[step(number) % row.size]
    }

    /** Défis corsés : les parties complètes, et tout ce qui vient après la campagne. */
    fun isHard(number: Int): Boolean = number > LEVELS || isMatch(number)

    /** Nouveauté qui apparaît exactement à ce défi. */
    fun newFeatureAt(number: Int): Feature? = Feature.entries.firstOrNull { it.at == number }

    /** Prochaine nouveauté après le défi [number], annoncée à l'avance. */
    fun upcoming(number: Int): Feature? = Feature.entries.firstOrNull { it.at > number }

    /** Défis qu'il reste à gagner avant le prochain coffre, une fois [won] défis gagnés (1..10). */
    fun toNextChest(won: Int): Int = STAGE - won % STAGE

    /** Coffres ouverts après [won] défis gagnés. */
    fun chests(won: Int): Int = (won / STAGE).coerceAtMost(STAGES)

    private const val MATCH_A = 4
    private const val MATCH_B = 9
    private const val ENDLESS_SEED = 9_000_000L
    private const val SEED_STRIDE = 1_000L

    private fun cap(
        moves: Int,
        mine: Int,
        theirs: Int,
    ) = PuzzleSpec(Goal(GoalKind.CAPTURE, moves), mine, theirs)

    private fun win(
        moves: Int,
        mine: Int,
        theirs: Int,
    ) = PuzzleSpec(Goal(GoalKind.WIN, moves), mine, theirs)

    /** Les problèmes de chaque étape, par rang dans l'étape (les rangs 4 et 9 sont des parties). */
    private val SPECS: List<List<PuzzleSpec>> =
        listOf(
            listOf(
                cap(1, 5, 5),
                cap(1, 5, 5),
                cap(1, 5, 5),
                cap(1, 5, 5),
                cap(1, 5, 5),
                cap(1, 6, 6),
                cap(1, 6, 6),
                cap(1, 7, 7),
                cap(1, 7, 7),
            ),
            listOf(
                cap(2, 5, 5),
                cap(2, 5, 5),
                cap(2, 5, 5),
                cap(2, 6, 6),
                cap(2, 6, 6),
                cap(2, 6, 6),
                cap(2, 7, 7),
                cap(2, 7, 7),
                cap(2, 7, 7),
            ),
            listOf(
                win(1, 5, 3),
                win(2, 5, 4),
                win(2, 5, 4),
                cap(2, 7, 7),
                cap(2, 7, 7),
                win(2, 6, 4),
                win(2, 6, 4),
                cap(2, 8, 8),
                win(2, 6, 4),
            ),
            listOf(
                win(2, 6, 4),
                cap(2, 8, 8),
                win(2, 6, 4),
                win(2, 7, 4),
                cap(2, 8, 8),
                win(2, 7, 4),
                cap(2, 8, 8),
                win(2, 7, 4),
                win(2, 7, 4),
            ),
            listOf(
                cap(3, 5, 5),
                cap(3, 5, 5),
                win(3, 5, 4),
                cap(3, 6, 6),
                cap(3, 6, 6),
                win(3, 6, 4),
                cap(3, 6, 6),
                win(3, 6, 4),
                cap(3, 7, 7),
            ),
            listOf(
                win(3, 6, 4),
                cap(3, 7, 7),
                win(3, 6, 4),
                cap(3, 7, 7),
                win(3, 7, 5),
                cap(3, 8, 8),
                win(3, 7, 5),
                cap(3, 8, 8),
                win(3, 7, 5),
            ),
        )

    private val ENDLESS = listOf(win(3, 7, 5), cap(3, 8, 8), win(3, 6, 4), cap(3, 7, 7))

    /** Par étape : qui défend les premiers problèmes, qui joue le 5e défi (et défend la suite), qui joue le 10e. */
    private val RIVALS: List<List<Opponent>> =
        listOf(
            listOf(Opponent.ISSA, Opponent.ISSA, Opponent.ISSA),
            listOf(Opponent.ISSA, Opponent.AWA, Opponent.AWA),
            listOf(Opponent.AWA, Opponent.AWA, Opponent.AWA),
            listOf(Opponent.AWA, Opponent.SEYDOU, Opponent.SEYDOU),
            listOf(Opponent.SEYDOU, Opponent.SEYDOU, Opponent.SEYDOU),
            listOf(Opponent.SEYDOU, Opponent.SEYDOU, Opponent.MARIAMA),
        )

    /** Par étape : pions de l'adversaire au 5e et au 10e défi (douze : partie à égalité). */
    private val HANDICAPS: List<Pair<Int, Int>> =
        listOf(9 to 11, 10 to 11, 12 to 12, 10 to 11, 11 to 11, 11 to 11)

    /** Graines retenues par `outils/ChoisirGraines` (0 pour les leçons et les parties complètes). */
    private val SEEDS: LongArray =
        longArrayOf(
            0,
            0,
            0,
            4001,
            0,
            6001,
            7000,
            8002,
            9006,
            0,
            11013,
            12006,
            13011,
            14011,
            0,
            16020,
            17058,
            18040,
            19007,
            0,
            21003,
            22007,
            23310,
            24036,
            0,
            26010,
            27016,
            28106,
            29080,
            0,
            31012,
            32041,
            33032,
            34003,
            0,
            36009,
            37059,
            38001,
            39000,
            0,
            41012,
            42046,
            43004,
            44005,
            0,
            46001,
            47110,
            48006,
            49009,
            0,
            51008,
            52008,
            53015,
            54014,
            0,
            56242,
            57018,
            58031,
            59008,
            0,
        )
}
