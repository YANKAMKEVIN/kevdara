package dev.kevin.kevdara.domain.campaign

import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.Goal
import dev.kevin.kevdara.domain.model.GoalKind
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Position

/** Ce que le premier passage d'un défi apprend : une règle à la fois, en jouant. */
enum class Lesson {
    /** Faire glisser un pion d'une case pour aligner trois : on prend un pion. */
    ALIGN,

    /** Quatre en ligne ne compte pas : il en faut exactement trois. */
    EXACTLY_THREE,

    /** Pendant la pose, trois alignés sont interdits : on prépare deux lignes à la fois. */
    PLACEMENT,

    /** La vraie partie : douze pions chacun, la pose, puis les déplacements. */
    FULL_GAME,

    /** Préparer : un coup pour s'approcher, le suivant pour fermer la ligne. */
    TWO_MOVES,

    /** À deux pions, on ne peut plus aligner : la partie est gagnée. */
    FINISH,

    /** Trois coups : menacer deux lignes à la fois, la défense ne peut en boucher qu'une. */
    THREE_MOVES,
}

/** Une leçon : la position arrangée, le but, et les gestes que la main fantôme montre (vide : aucun). */
data class Tutorial(
    val lesson: Lesson,
    val position: Position?,
    val goal: Goal?,
    val script: List<Move>,
)

/**
 * Les trois leçons jouées du début (défis 1, 2 et 3), puis les rappels qui accompagnent chaque
 * nouveauté. Le premier défi se gagne en un seul geste.
 */
object Tutorials {
    private fun c(
        row: Int,
        col: Int,
    ) = Board.cell(row, col)

    /** Défi 1 : le pion du bas monte d'une case et ferme la ligne ; Issa tombe à deux pions. */
    val ALIGN =
        Tutorial(
            Lesson.ALIGN,
            Position.of(listOf(c(3, 1), c(3, 2), c(4, 3)), listOf(c(0, 1), c(0, 4), c(1, 2))),
            Goal(GoalKind.WIN, 1),
            listOf(Move.step(c(4, 3), c(3, 3))),
        )

    /** Défi 2 : boucher le trou ferait quatre (rien) ; monter le pion du bas fait exactement trois. */
    val EXACTLY_THREE =
        Tutorial(
            Lesson.EXACTLY_THREE,
            Position.of(listOf(c(1, 2), c(2, 2), c(4, 2), c(3, 1)), listOf(c(0, 0), c(0, 4), c(1, 5))),
            Goal(GoalKind.WIN, 1),
            listOf(Move.step(c(4, 2), c(3, 2))),
        )

    /**
     * Défi 3 : fin de pose. Le dernier pion se pose entre deux lignes possibles (les trous qui
     * aligneraient trois sont interdits) ; Issa n'en bouche qu'une, l'autre se ferme au déplacement.
     */
    val PLACEMENT =
        Tutorial(
            Lesson.PLACEMENT,
            Position.of(
                listOf(c(4, 0), c(4, 1), c(3, 4), c(3, 5)),
                listOf(c(1, 0), c(1, 4), c(0, 2), c(2, 2)),
                hand0 = 1,
                hand1 = 1,
            ),
            Goal(GoalKind.CAPTURE, 2),
            listOf(Move.place(c(3, 2))),
        )

    private fun reminder(lesson: Lesson) = Tutorial(lesson, null, null, emptyList())

    val BY_NUMBER: Map<Int, Tutorial> =
        mapOf(
            1 to ALIGN,
            2 to EXACTLY_THREE,
            3 to PLACEMENT,
            5 to reminder(Lesson.FULL_GAME),
            11 to reminder(Lesson.TWO_MOVES),
            21 to reminder(Lesson.FINISH),
            41 to reminder(Lesson.THREE_MOVES),
        )
}
