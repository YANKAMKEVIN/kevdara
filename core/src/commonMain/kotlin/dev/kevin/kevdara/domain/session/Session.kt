package dev.kevin.kevdara.domain.session

import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.MatchConfig
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Outcome
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.model.Refusal
import dev.kevin.kevdara.domain.model.Seat
import dev.kevin.kevdara.domain.model.Status
import dev.kevin.kevdara.domain.rules.Lines
import dev.kevin.kevdara.domain.rules.Rules
import dev.kevin.kevdara.domain.solver.Solver

/** Partie en cours, telle qu'on la sauvegarde : tous les coups (des deux camps), les indices et les retours. */
data class SavedRun(
    val moves: List<Int> = emptyList(),
    val hints: Int = 0,
    val undos: Int = 0,
)

/** Ce qui a coûté la partie : l'écran d'échec explique la règle à retenir. */
enum class Tip {
    /** Le coup a fait quatre (ou plus) en ligne : il en faut exactement trois. */
    FOUR_IN_ROW,

    /** Une menace seule se bouche : il fallait en préparer deux à la fois. */
    TWO_THREATS,

    /** La ligne à fermer était à une case. */
    MISSED,

    /** L'adversaire a fermé ses lignes : regarder ses menaces avant chaque coup. */
    LOST_PIECES,

    /** Plus aucun coup possible : garder des trous libres autour de ses pions. */
    BLOCKED,

    /** Soixante demi-coups sans prise : partie nulle. */
    DRAW,
}

/** Issue d'une partie, vue de la table : le camp gagnant, ou nulle. */
sealed interface Result {
    data class Won(
        val camp: Int,
    ) : Result

    data object Draw : Result
}

/**
 * Une partie : la position, le journal de tous les coups (la partie se rejoue à l'identique à partir
 * de ce journal), les indices et les retours en arrière. Pour un problème, le camp 0 attaque : il
 * gagne dès qu'il atteint le but, il échoue s'il a épuisé ses coups.
 */
class Session(
    val config: MatchConfig,
    saved: SavedRun = SavedRun(),
) {
    private val log = ArrayList<Move>()
    private val before = ArrayList<Position>()
    private val solver = config.goal?.let { Solver.of(it) }

    var position: Position = config.start
        private set

    var hints: Int = saved.hints
        private set

    var undos: Int = saved.undos
        private set

    /** Problème : le but est atteint. */
    var goalReached: Boolean = false
        private set

    init {
        // Une sauvegarde abîmée s'arrête au premier coup impossible : la partie reste jouable.
        for (code in saved.moves) {
            if (!Move.isValid(code) || play(Move(code)) !is Outcome.Done) break
        }
    }

    val moves: List<Move> get() = log

    val lastMove: Move? get() = log.lastOrNull()

    /** Coups joués par le camp 0. */
    val attackerMoves: Int get() = before.count { it.turn == 0 }

    /** Problème : coups qu'il reste au joueur ; `null` pour une partie complète. */
    val movesLeft: Int? get() = config.goal?.let { (it.moves - attackerMoves).coerceAtLeast(0) }

    /** L'issue, ou `null` tant que la partie continue. */
    val result: Result?
        get() {
            val status = Rules.status(position)
            if (config.goal != null) {
                return when {
                    goalReached -> Result.Won(0)
                    status != Status.Playing || movesLeft == 0 -> Result.Won(1)
                    else -> null
                }
            }
            return when (status) {
                is Status.Won -> Result.Won(status.player)
                Status.Draw -> Result.Draw
                Status.Playing -> null
            }
        }

    val isOver: Boolean get() = result != null

    /** Qui joue maintenant. */
    val seat: Seat get() = config.seats[position.turn]

    val isHumanTurn: Boolean get() = !isOver && seat is Seat.Human

    /** Joue un coup du camp au trait (joueur ou adversaire). */
    fun play(move: Move): Outcome {
        if (isOver) return Outcome.Refused(Refusal.GAME_OVER)
        val outcome = Rules.apply(position, move)
        if (outcome is Outcome.Done) {
            if (position.turn == 0 && solver?.reached(move, outcome.position) == true) goalReached = true
            before += position
            log += move
            position = outcome.position
        }
        return outcome
    }

    /** Un coup d'un joueur humain peut être repris. */
    val canUndo: Boolean get() = !isOver && before.any { config.seats[it.turn] is Seat.Human }

    /** Revient avant le dernier coup d'un joueur humain (et la réponse de l'adversaire) ; faux s'il n'y en a pas. */
    fun undo(): Boolean {
        if (isOver) return false
        val humanAt = before.indices.lastOrNull { config.seats[before[it].turn] is Seat.Human } ?: return false
        while (log.size > humanAt) {
            log.removeAt(log.lastIndex)
            position = before.removeAt(before.lastIndex)
        }
        undos++
        return true
    }

    fun useHint() {
        hints++
    }

    fun snapshot(): SavedRun = SavedRun(log.map { it.code }, hints, undos)

    /** Prises du camp [camp] depuis le début. */
    fun captures(camp: Int): Int = log.indices.count { before[it].turn == camp && log[it].captures }

    /** La règle à rappeler après un échec. */
    fun tip(): Tip {
        val status = Rules.status(position)
        if (status == Status.Draw) return Tip.DRAW
        val goal = config.goal
        if (goal != null) {
            val four =
                log.indices.any { i ->
                    val m = log[i]
                    before[i].turn == 0 && !m.isPlacement && Lines.tooLong(stonesAfter(i), m.to)
                }
            return when {
                four -> Tip.FOUR_IN_ROW
                goal.moves > 1 -> Tip.TWO_THREATS
                else -> Tip.MISSED
            }
        }
        return if (status is Status.Won && status.blocked) Tip.BLOCKED else Tip.LOST_PIECES
    }

    private fun stonesAfter(i: Int): Long {
        val p = before[i]
        val m = log[i]
        return (p.stones(p.turn) xor Board.bit(m.from)) or Board.bit(m.to)
    }
}
