package dev.kevin.kevdara.domain.model

import kotlin.jvm.JvmInline

/**
 * Le plateau de dara : 5 rangées de 6 trous creusés dans le sable. Une case se numérote
 * `rangée * 6 + colonne`, de 0 (en haut à gauche) à 29 (en bas à droite). Les pions d'un joueur
 * tiennent dans un entier de 30 bits.
 */
object Board {
    const val ROWS = 5
    const val COLS = 6
    const val CELLS = ROWS * COLS

    /** Pions de chaque joueur dans une partie complète. */
    const val PIECES = 12

    /** Il faut au moins trois pions pour aligner trois : à deux, on a perdu. */
    const val MIN_PIECES = 3

    /** Alignement qui permet de prendre : exactement trois, ni plus ni moins. */
    const val LINE = 3

    /** Demi-coups de déplacement sans prise avant la partie nulle. */
    const val QUIET_LIMIT = 60

    const val FULL: Long = (1L shl CELLS) - 1

    fun row(cell: Int): Int = cell / COLS

    fun col(cell: Int): Int = cell % COLS

    fun cell(
        row: Int,
        col: Int,
    ): Int = row * COLS + col

    fun bit(cell: Int): Long = 1L shl cell

    fun has(
        stones: Long,
        cell: Int,
    ): Boolean = stones and (1L shl cell) != 0L

    /** Les cases d'un ensemble, dans l'ordre. */
    fun cells(stones: Long): List<Int> {
        val out = ArrayList<Int>(stones.countOneBits())
        var rest = stones
        while (rest != 0L) {
            val c = rest.countTrailingZeroBits()
            out += c
            rest = rest and (rest - 1)
        }
        return out
    }

    /** Voisins orthogonaux de chaque case (haut, bas, gauche, droite). */
    val NEIGHBORS: Array<IntArray> =
        Array(CELLS) { c ->
            val r = row(c)
            val k = col(c)
            buildList {
                if (r > 0) add(c - COLS)
                if (r < ROWS - 1) add(c + COLS)
                if (k > 0) add(c - 1)
                if (k < COLS - 1) add(c + 1)
            }.toIntArray()
        }

    fun adjacent(
        a: Int,
        b: Int,
    ): Boolean = a in 0 until CELLS && b in NEIGHBORS[a]
}

/** Phase de la partie : on pose d'abord tous ses pions, puis on les déplace d'une case. */
enum class Phase { PLACEMENT, MOVEMENT }

/**
 * Une position : les pions des deux joueurs ([stones0] en bas, [stones1] en haut), ceux qui restent
 * à poser, le joueur au trait, celui qui ouvre la phase de déplacement et les demi-coups sans prise.
 */
data class Position(
    val stones0: Long = 0L,
    val stones1: Long = 0L,
    val hand0: Int = Board.PIECES,
    val hand1: Int = Board.PIECES,
    val turn: Int = 0,
    val starter: Int = 0,
    val quiet: Int = 0,
) {
    fun stones(player: Int): Long = if (player == 0) stones0 else stones1

    fun hand(player: Int): Int = if (player == 0) hand0 else hand1

    /** Pions d'un joueur, posés ou encore en main. */
    fun count(player: Int): Int = stones(player).countOneBits() + hand(player)

    fun onBoard(player: Int): Int = stones(player).countOneBits()

    val occupied: Long get() = stones0 or stones1

    val empty: Long get() = Board.FULL and occupied.inv()

    val phase: Phase get() = if (hand0 + hand1 > 0) Phase.PLACEMENT else Phase.MOVEMENT

    val placing: Boolean get() = hand0 + hand1 > 0

    /** Propriétaire du pion de [cell] : 0, 1, ou -1 si le trou est vide. */
    fun owner(cell: Int): Int =
        when {
            Board.has(stones0, cell) -> 0
            Board.has(stones1, cell) -> 1
            else -> -1
        }

    fun with(
        player: Int,
        stones: Long,
        hand: Int = hand(player),
    ): Position = if (player == 0) copy(stones0 = stones, hand0 = hand) else copy(stones1 = stones, hand1 = hand)

    companion object {
        /** Une position de déplacement à partir de deux listes de cases (problèmes, tests). */
        fun of(
            mine: List<Int>,
            theirs: List<Int>,
            turn: Int = 0,
            hand0: Int = 0,
            hand1: Int = 0,
        ): Position =
            Position(
                stones0 = mine.fold(0L) { acc, c -> acc or Board.bit(c) },
                stones1 = theirs.fold(0L) { acc, c -> acc or Board.bit(c) },
                hand0 = hand0,
                hand1 = hand1,
                turn = turn,
                starter = turn,
            )
    }
}

/**
 * Un coup, en un entier : la pose d'un pion ([from] = -1) ou le déplacement d'une case, avec la
 * prise éventuelle ([capture] = -1 sans prise).
 */
@JvmInline
value class Move(
    val code: Int,
) {
    val from: Int get() = (code shr FROM_SHIFT) - 1

    val to: Int get() = (code shr TO_SHIFT) and MASK

    val capture: Int get() = (code and MASK) - 1

    val isPlacement: Boolean get() = from < 0

    val captures: Boolean get() = capture >= 0

    /** Le même coup, sans sa prise. */
    fun withoutCapture(): Move = step(from, to, -1)

    fun withCapture(cell: Int): Move = step(from, to, cell)

    override fun toString(): String = if (isPlacement) "pose $to" else "$from→$to" + if (captures) " x$capture" else ""

    companion object {
        private const val FROM_SHIFT = 12
        private const val TO_SHIFT = 6
        private const val MASK = 63

        fun place(cell: Int): Move = step(-1, cell, -1)

        fun step(
            from: Int,
            to: Int,
            capture: Int = -1,
        ): Move = Move(((from + 1) shl FROM_SHIFT) or (to shl TO_SHIFT) or (capture + 1))

        /** Le code est-il un coup possible sur ce plateau (sauvegarde abîmée) ? */
        fun isValid(code: Int): Boolean {
            if (code < 0) return false
            val m = Move(code)
            val fromOk = m.from in -1 until Board.CELLS
            val shapeOk = m.from < 0 && m.capture < 0 || m.from >= 0 && Board.adjacent(m.from, m.to)
            return fromOk && m.to in 0 until Board.CELLS && m.capture in -1 until Board.CELLS && shapeOk &&
                code == step(m.from, m.to, m.capture).code
        }
    }
}

/** Où en est la partie. */
sealed interface Status {
    data object Playing : Status

    /** [player] a gagné ; [blocked] : l'autre n'avait plus de coup. */
    data class Won(
        val player: Int,
        val blocked: Boolean = false,
    ) : Status

    /** Trop de coups sans prise : partie nulle. */
    data object Draw : Status
}

/** Pourquoi un coup est refusé : l'écran le dit en clair. */
enum class Refusal {
    GAME_OVER,
    NOT_YOUR_TURN,

    /** Pendant la pose, on pose : on ne déplace pas encore. */
    MUST_PLACE,

    /** Ce trou est déjà pris. */
    OCCUPIED,

    /** Pendant la pose, trois pions alignés sont interdits. */
    THREE_AT_PLACEMENT,

    /** Ce pion n'est pas à toi. */
    NOT_YOURS,

    /** Un pion avance d'une seule case, sans diagonale. */
    NOT_ADJACENT,

    /** Ce pion n'a aucun trou libre à côté de lui. */
    STUCK,

    /** Le coup aligne trois : il faut choisir un pion à prendre. */
    CAPTURE_REQUIRED,

    /** On ne prend qu'un pion adverse, et seulement après avoir aligné trois. */
    BAD_CAPTURE,
}

/** Ce qu'un coup a fait, pour la scène animée et les sons. */
sealed interface MoveEvent {
    data class Placed(
        val cell: Int,
        val player: Int,
    ) : MoveEvent

    data class Moved(
        val from: Int,
        val to: Int,
        val player: Int,
    ) : MoveEvent

    /** Les cases de l'alignement formé (trois, ou six si deux lignes se croisent). */
    data class Line(
        val cells: List<Int>,
        val player: Int,
    ) : MoveEvent

    data class Captured(
        val cell: Int,
        val player: Int,
    ) : MoveEvent

    /** Tous les pions sont posés : on passe aux déplacements. */
    data object MovementBegins : MoveEvent

    /** Un joueur ne pouvait plus poser sans aligner trois : ses pions restants sont perdus. */
    data class Forfeited(
        val player: Int,
        val pieces: Int,
    ) : MoveEvent
}

sealed interface Outcome {
    data class Done(
        val position: Position,
        val events: List<MoveEvent>,
    ) : Outcome

    data class Refused(
        val reason: Refusal,
    ) : Outcome
}
