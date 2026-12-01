package dev.kevin.kevdara.domain.rules

import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.MoveEvent
import dev.kevin.kevdara.domain.model.Outcome
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.model.Refusal
import dev.kevin.kevdara.domain.model.Status

/**
 * Les règles du dara. Pose : chacun son tour, un pion dans un trou libre, sans jamais aligner trois.
 * Déplacement : un pion avance d'une case (haut, bas, gauche, droite) dans un trou libre ; s'il
 * ferme une ligne d'exactement trois, on prend un pion adverse au choix. À deux pions, ou sans coup
 * possible, on a perdu ; soixante demi-coups sans prise font une partie nulle.
 */
object Rules {
    /** Taille du tampon de [fill] : 12 pions × 4 directions × 12 prises, au plus. */
    const val MAX_MOVES = 640

    /** Remplit [buf] avec les codes des coups permis au joueur au trait ; renvoie leur nombre. */
    fun fill(
        p: Position,
        buf: IntArray,
    ): Int {
        val me = p.turn
        val mine = p.stones(me)
        var n = 0
        if (p.placing) {
            var rest = p.empty
            while (rest != 0L) {
                val c = rest.countTrailingZeroBits()
                rest = rest and (rest - 1)
                if (!Lines.threeOrMore(mine or Board.bit(c), c)) buf[n++] = Move.place(c).code
            }
            return n
        }
        val theirs = p.stones(1 - me)
        val empty = p.empty
        var pieces = mine
        while (pieces != 0L) {
            val from = pieces.countTrailingZeroBits()
            pieces = pieces and (pieces - 1)
            for (to in Board.NEIGHBORS[from]) {
                if (!Board.has(empty, to)) continue
                val after = (mine xor Board.bit(from)) or Board.bit(to)
                if (Lines.makesThree(after, to)) {
                    var prey = theirs
                    while (prey != 0L) {
                        val cap = prey.countTrailingZeroBits()
                        prey = prey and (prey - 1)
                        buf[n++] = Move.step(from, to, cap).code
                    }
                } else {
                    buf[n++] = Move.step(from, to).code
                }
            }
        }
        return n
    }

    /** Les coups permis au joueur au trait (une entrée par prise possible). */
    fun moves(p: Position): List<Move> {
        val buf = IntArray(MAX_MOVES)
        val n = fill(p, buf)
        return List(n) { Move(buf[it]) }
    }

    /** Le joueur au trait peut-il encore jouer ? */
    fun hasMove(p: Position): Boolean {
        if (p.placing) return true
        val mine = p.stones(p.turn)
        val empty = p.empty
        var pieces = mine
        while (pieces != 0L) {
            val from = pieces.countTrailingZeroBits()
            pieces = pieces and (pieces - 1)
            if (Board.NEIGHBORS[from].any { Board.has(empty, it) }) return true
        }
        return false
    }

    /** Peut-on poser un pion de [player] en [cell] sans aligner trois ? */
    fun canPlace(
        p: Position,
        cell: Int,
        player: Int = p.turn,
    ): Boolean = Board.has(p.empty, cell) && !Lines.threeOrMore(p.stones(player) or Board.bit(cell), cell)

    /** Trous libres où le joueur au trait ne peut pas poser (il alignerait trois). */
    fun forbidden(p: Position): List<Int> = Board.cells(p.empty).filter { !canPlace(p, it) }

    /** Trous où le pion de [from] peut aller. */
    fun targets(
        p: Position,
        from: Int,
    ): List<Int> {
        if (p.placing || p.owner(from) != p.turn) return emptyList()
        return Board.NEIGHBORS[from].filter { Board.has(p.empty, it) }
    }

    /** Ce déplacement ferme-t-il une ligne d'exactement trois (donc une prise) ? */
    fun closesLine(
        p: Position,
        from: Int,
        to: Int,
    ): Boolean = Lines.makesThree((p.stones(p.turn) xor Board.bit(from)) or Board.bit(to), to)

    /** La position juste après le déplacement, avant la prise (pour la montrer pendant le choix). */
    fun slide(
        p: Position,
        from: Int,
        to: Int,
    ): Position = p.with(p.turn, (p.stones(p.turn) xor Board.bit(from)) or Board.bit(to))

    /** Joue un coup supposé permis (recherche) : pas de vérification, pas d'événements. */
    fun play(
        p: Position,
        move: Move,
    ): Position {
        val me = p.turn
        val other = 1 - me
        return if (move.isPlacement) {
            advance(p.with(me, p.stones(me) or Board.bit(move.to), p.hand(me) - 1), me)
        } else {
            var next = p.with(me, (p.stones(me) xor Board.bit(move.from)) or Board.bit(move.to))
            next =
                if (move.captures) {
                    next.with(other, next.stones(other) xor Board.bit(move.capture)).copy(quiet = 0)
                } else {
                    next.copy(quiet = p.quiet + 1)
                }
            next.copy(turn = other)
        }
    }

    /** Joue un coup en le vérifiant ; renvoie la nouvelle position et ce qui s'est passé. */
    fun apply(
        p: Position,
        move: Move,
    ): Outcome {
        if (status(p) != Status.Playing) return Outcome.Refused(Refusal.GAME_OVER)
        refusal(p, move)?.let { return Outcome.Refused(it) }
        val me = p.turn
        val next = play(p, move)
        val events = ArrayList<MoveEvent>()
        if (move.isPlacement) {
            events += MoveEvent.Placed(move.to, me)
            for (player in 0..1) {
                val lost = (if (player == me) p.hand(player) - 1 else p.hand(player)) - next.hand(player)
                if (lost > 0) events += MoveEvent.Forfeited(player, lost)
            }
            if (!next.placing) events += MoveEvent.MovementBegins
        } else {
            events += MoveEvent.Moved(move.from, move.to, me)
            if (move.captures) {
                events += MoveEvent.Line(Lines.lineCells(next.stones(me), move.to), me)
                events += MoveEvent.Captured(move.capture, 1 - me)
            }
        }
        return Outcome.Done(next, events)
    }

    private fun refusal(
        p: Position,
        move: Move,
    ): Refusal? =
        when {
            move.to !in 0 until Board.CELLS -> Refusal.NOT_ADJACENT
            p.placing -> placementRefusal(p, move)
            else -> movementRefusal(p, move)
        }

    private fun placementRefusal(
        p: Position,
        move: Move,
    ): Refusal? =
        when {
            !move.isPlacement -> Refusal.MUST_PLACE
            !Board.has(p.empty, move.to) -> Refusal.OCCUPIED
            !canPlace(p, move.to) -> Refusal.THREE_AT_PLACEMENT
            else -> null
        }

    private fun movementRefusal(
        p: Position,
        move: Move,
    ): Refusal? {
        val me = p.turn
        return when {
            move.isPlacement -> if (Board.has(p.empty, move.to)) Refusal.NOT_YOURS else Refusal.OCCUPIED
            p.owner(move.from) != me -> Refusal.NOT_YOURS
            !Board.adjacent(move.from, move.to) -> Refusal.NOT_ADJACENT
            !Board.has(p.empty, move.to) -> Refusal.OCCUPIED
            closesLine(p, move.from, move.to) && !move.captures -> Refusal.CAPTURE_REQUIRED
            move.captures && (!closesLine(p, move.from, move.to) || p.owner(move.capture) != 1 - me) -> Refusal.BAD_CAPTURE
            else -> null
        }
    }

    /**
     * Le trait après une pose de [mover] : à l'autre s'il lui reste des pions, sinon encore à lui ; tous
     * posés, celui qui a ouvert la partie commence les déplacements. Un joueur qui ne peut plus poser
     * sans aligner trois perd les pions qui lui restent en main.
     */
    private fun advance(
        p: Position,
        mover: Int,
    ): Position {
        var next = p
        var guard = 0
        while (guard++ < 2) {
            val other = 1 - mover
            val turn =
                when {
                    next.hand(other) > 0 -> other
                    next.hand(mover) > 0 -> mover
                    else -> return next.copy(turn = next.starter)
                }
            next = next.copy(turn = turn)
            if (Board.cells(next.empty).any { canPlace(next, it) }) return next
            next = next.with(turn, next.stones(turn), 0)
        }
        return if (next.placing) next else next.copy(turn = next.starter)
    }

    /** Partie en cours, gagnée (à deux pions, ou sans coup possible) ou nulle. */
    fun status(p: Position): Status =
        when {
            p.count(0) < Board.MIN_PIECES -> Status.Won(1)
            p.count(1) < Board.MIN_PIECES -> Status.Won(0)
            !hasMove(p) -> Status.Won(1 - p.turn, blocked = true)
            p.quiet >= Board.QUIET_LIMIT -> Status.Draw
            else -> Status.Playing
        }
}
