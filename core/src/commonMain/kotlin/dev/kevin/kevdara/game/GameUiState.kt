package dev.kevin.kevdara.game

import dev.kevin.kevdara.domain.ai.Advice
import dev.kevin.kevdara.domain.campaign.Feature
import dev.kevin.kevdara.domain.campaign.Lesson
import dev.kevin.kevdara.domain.model.Goal
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.model.Refusal
import dev.kevin.kevdara.domain.model.TableSetup
import dev.kevin.kevdara.domain.session.Tip
import dev.kevin.kevdara.scene.CueKind

/** Ce qu'on joue : un défi de la campagne, le problème du jour, ou une partie libre (seul ou à deux). */
sealed interface GameMode {
    data class Challenge(
        val number: Int,
    ) : GameMode

    data class Daily(
        val day: Long,
    ) : GameMode

    data class Table(
        val setup: TableSetup,
        val seed: Long,
    ) : GameMode
}

/** Fenêtre affichée par-dessus le plateau (le plateau ne bouge jamais). */
sealed interface Overlay {
    data object None : Overlay

    data object Pause : Overlay

    data class Won(
        val stars: Int,
        /** Numéro du titre de victoire (ils changent à chaque fois). */
        val title: Int,
        /** Défis restants avant le prochain coffre (campagne seulement). */
        val toChest: Int,
        /** Étape dont le coffre vient de s'ouvrir (avec un nouveau plateau), ou -1. */
        val chest: Int,
        /** Nouveauté qui arrive au défi suivant. */
        val unlocks: Feature?,
        /** Série de jours après ce problème du jour, ou 0. */
        val streak: Int,
        /** Camp gagnant (0 en bas, 1 en haut : à deux sur le même écran). */
        val camp: Int,
        /** Problème : coups joués ; partie : pions restants et prises. */
        val puzzle: Boolean,
        val moves: Int,
        val piecesLeft: Int,
        val captures: Int,
        val hints: Int,
        val undos: Int,
        val seed: Long,
    ) : Overlay

    data class Lost(
        /** La règle à retenir. */
        val tip: Tip,
        val rival: Opponent?,
        val draw: Boolean,
        val seed: Long,
    ) : Overlay
}

/** Ce que la main fantôme montre pendant une leçon. */
sealed interface Pointer {
    /** Toucher ce trou (pose, ou prise). */
    data class Tap(
        val cell: Int,
    ) : Pointer

    /** Faire glisser ce pion jusqu'à ce trou. */
    data class Slide(
        val from: Int,
        val to: Int,
    ) : Pointer
}

/** Un coup refusé : l'écran dit pourquoi, le pion tremble. */
data class Refused(
    val reason: Refusal,
    val cell: Int,
    /** Change à chaque refus, pour rejouer l'effet. */
    val stamp: Int,
)

/** Un déplacement qui aligne trois et attend que le joueur choisisse le pion à prendre. */
data class Pending(
    val from: Int,
    val to: Int,
    /** Les pions adverses que l'on peut prendre. */
    val prey: List<Int>,
)

data class GameUiState(
    val mode: GameMode,
    /** La position montrée (pendant le choix d'une prise : le pion déjà glissé). */
    val position: Position,
    /** Adversaire du camp du haut, ou `null` à deux. */
    val rival: Opponent? = null,
    val goal: Goal? = null,
    /** Problème : coups qu'il reste au joueur. */
    val movesLeft: Int? = null,
    /** Un joueur humain est au trait. */
    val myTurn: Boolean = false,
    /** L'adversaire réfléchit. */
    val thinking: Boolean = false,
    /** Pion choisi (-1 : aucun) et trous où il peut aller. */
    val selected: Int = -1,
    val targets: List<Int> = emptyList(),
    /** Pendant la pose : trous interdits (ils aligneraient trois). */
    val forbidden: List<Int> = emptyList(),
    val pending: Pending? = null,
    /** Le dernier coup joué, pour le repérer d'un coup d'œil. */
    val lastMove: Move? = null,
    /** Pions pris par chaque camp. */
    val taken: List<Int> = listOf(0, 0),
    val canUndo: Boolean = false,
    val hint: Advice? = null,
    val refused: Refused? = null,
    val lesson: Lesson? = null,
    val pointer: Pointer? = null,
    val overlay: Overlay = Overlay.None,
    /** Prochaine nouveauté de la campagne, annoncée sous le plateau. */
    val upcoming: Feature? = null,
    val seed: Long = 0,
)

sealed interface GameEvent {
    data class CellTapped(
        val cell: Int,
    ) : GameEvent

    /** Un pion glissé du doigt de [from] à [to]. */
    data class Dragged(
        val from: Int,
        val to: Int,
    ) : GameEvent

    data object HintClicked : GameEvent

    data object UndoClicked : GameEvent

    data object RestartClicked : GameEvent

    data object PauseClicked : GameEvent

    data object ResumeClicked : GameEvent

    /** Gérés par l'écran (navigation) : défi suivant ou nouvelle partie, et retour à l'accueil. */
    data object NextClicked : GameEvent

    data object HomeClicked : GameEvent
}

/** Sons et vibrations du plateau (fournis par l'appli, muets en test). */
interface BoardFeedback {
    fun cue(kind: CueKind)

    fun refused()

    fun hint()

    fun select()

    fun win()

    fun lose()

    object Silent : BoardFeedback {
        override fun cue(kind: CueKind) = Unit

        override fun refused() = Unit

        override fun hint() = Unit

        override fun select() = Unit

        override fun win() = Unit

        override fun lose() = Unit
    }
}
