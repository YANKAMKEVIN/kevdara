package dev.kevin.kevdara.domain

import dev.kevin.kevdara.c
import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.MoveEvent
import dev.kevin.kevdara.domain.model.Outcome
import dev.kevin.kevdara.domain.model.Phase
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.model.Refusal
import dev.kevin.kevdara.domain.model.Status
import dev.kevin.kevdara.domain.rules.Lines
import dev.kevin.kevdara.domain.rules.Rules
import dev.kevin.kevdara.done
import dev.kevin.kevdara.then
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RulesTest {
    private fun stones(vararg cells: Int): Long = cells.fold(0L) { acc, x -> acc or Board.bit(x) }

    private fun refused(
        p: Position,
        move: Move,
    ): Refusal = (Rules.apply(p, move) as Outcome.Refused).reason

    @Test
    fun `le plateau a 30 trous et chaque case connait ses voisins`() {
        assertEquals(30, Board.CELLS)
        assertEquals(listOf(c(1, 0), c(0, 1)), Board.NEIGHBORS[0].toList())
        assertEquals(4, Board.NEIGHBORS[c(2, 2)].size)
        assertTrue(Board.adjacent(c(2, 2), c(2, 3)))
        assertFalse(Board.adjacent(c(2, 2), c(3, 3)))
        assertFalse(Board.adjacent(c(0, 5), c(1, 0)))
        assertEquals(listOf(3, 7), Board.cells(stones(7, 3)))
    }

    @Test
    fun `les suites se comptent en ligne et en colonne`() {
        val s = stones(c(2, 1), c(2, 2), c(2, 3), c(1, 2), c(3, 2), c(4, 2))
        assertEquals(3, Lines.rowRun(s, c(2, 2)))
        assertEquals(4, Lines.colRun(s, c(2, 2)))
        assertEquals(0, Lines.rowRun(s, c(0, 0)))
        assertEquals(0, Lines.colRun(s, c(0, 0)))
        assertTrue(Lines.makesThree(s, c(2, 1)))
        assertTrue(Lines.tooLong(s, c(3, 2)))
        assertEquals(listOf(c(2, 1), c(2, 2), c(2, 3)), Lines.lineCells(s, c(2, 3)))
        assertEquals(emptyList(), Lines.lineCells(s, c(4, 2)))
    }

    @Test
    fun `une croix de deux lignes de trois donne six cases`() {
        val s = stones(c(2, 0), c(2, 1), c(2, 2), c(0, 2), c(1, 2))
        assertEquals(5, Lines.lineCells(s, c(2, 2)).size)
        assertTrue(Lines.makesThree(s, c(2, 2)))
    }

    @Test
    fun `quatre en ligne ne compte pas`() {
        val s = stones(c(0, 0), c(0, 1), c(0, 2), c(0, 3))
        assertFalse(Lines.makesThree(s, c(0, 3)))
        assertTrue(Lines.threeOrMore(s, c(0, 3)))
    }

    @Test
    fun `la pose alterne et interdit trois alignes`() {
        var p = Position()
        assertEquals(Phase.PLACEMENT, p.phase)
        assertEquals(30, Rules.moves(p).size)
        p = p.then(Move.place(c(0, 0)))
        assertEquals(1, p.turn)
        p = p.then(Move.place(c(4, 5)))
        p = p.then(Move.place(c(0, 1)))
        p = p.then(Move.place(c(4, 4)))
        assertEquals(listOf(c(0, 2)), Rules.forbidden(p))
        assertEquals(Refusal.THREE_AT_PLACEMENT, refused(p, Move.place(c(0, 2))))
        assertEquals(Refusal.OCCUPIED, refused(p, Move.place(c(0, 0))))
        assertEquals(Refusal.MUST_PLACE, refused(p, Move.step(c(0, 1), c(1, 1))))
        assertFalse(Rules.canPlace(p, c(0, 2)))
        assertTrue(Rules.canPlace(p, c(0, 2), player = 1))
        assertEquals(emptyList(), Rules.targets(p, c(0, 0)))
    }

    @Test
    fun `une partie complete pose 24 pions puis le premier joueur deplace`() {
        var p = Position()
        var placed = 0
        while (p.placing) {
            val move = Rules.moves(p).first()
            val done = p.done(move)
            p = done.position
            placed++
            if (!p.placing) assertTrue(MoveEvent.MovementBegins in done.events)
        }
        assertEquals(24, placed)
        assertEquals(0, p.turn)
        assertEquals(Phase.MOVEMENT, p.phase)
        assertEquals(12, p.onBoard(0))
        assertEquals(12, p.onBoard(1))
    }

    @Test
    fun `avec moins de pions l autre pose ses derniers pions a la suite`() {
        var p = Position(hand0 = 5, hand1 = 3, turn = 1, starter = 1)
        for (cell in listOf(c(0, 0), c(4, 0), c(0, 2), c(4, 2), c(0, 4), c(2, 0))) p = p.then(Move.place(cell))
        assertEquals(0, p.hand1)
        assertEquals(0, p.turn)
        p = p.then(Move.place(c(2, 2)))
        assertEquals(0, p.turn)
        p = p.then(Move.place(c(2, 4)))
        assertEquals(Phase.MOVEMENT, p.phase)
        assertEquals(1, p.turn)
    }

    @Test
    fun `qui ne peut plus poser perd ses pions en main`() {
        // Damier plein, sauf deux trous : le dernier trou ferait trois au joueur du bas.
        val a = c(4, 5)
        val b = c(0, 2)
        var s0 = 0L
        var s1 = 0L
        for (cell in 0 until Board.CELLS) {
            if (cell == a || cell == b) continue
            val mine = (Board.row(cell) + Board.col(cell)) % 2 == 0 || cell == c(0, 1)
            if (mine) s0 = s0 or Board.bit(cell) else s1 = s1 or Board.bit(cell)
        }
        val p = Position(s0, s1, hand0 = 1, hand1 = 1, turn = 1, starter = 0)
        assertFalse(Rules.canPlace(p, b, player = 0))
        val done = p.done(Move.place(a))
        assertTrue(MoveEvent.Forfeited(0, 1) in done.events)
        assertTrue(MoveEvent.MovementBegins in done.events)
        assertEquals(0, done.position.hand0)
        assertEquals(Phase.MOVEMENT, done.position.phase)
    }

    @Test
    fun `un deplacement qui ferme trois exige une prise`() {
        val p = Position.of(listOf(c(3, 1), c(3, 2), c(4, 3)), listOf(c(0, 0), c(0, 2), c(0, 4), c(1, 5)))
        assertTrue(Rules.closesLine(p, c(4, 3), c(3, 3)))
        assertEquals(Refusal.CAPTURE_REQUIRED, refused(p, Move.step(c(4, 3), c(3, 3))))
        assertEquals(Refusal.BAD_CAPTURE, refused(p, Move.step(c(4, 3), c(3, 3), c(3, 1))))
        assertEquals(Refusal.BAD_CAPTURE, refused(p, Move.step(c(4, 3), c(4, 4), c(0, 0))))
        val done = p.done(Move.step(c(4, 3), c(3, 3), c(0, 0)))
        assertEquals(3, done.position.count(1))
        assertEquals(1, done.position.turn)
        assertEquals(0, done.position.quiet)
        assertEquals(
            listOf(
                MoveEvent.Moved(c(4, 3), c(3, 3), 0),
                MoveEvent.Line(listOf(c(3, 1), c(3, 2), c(3, 3)), 0),
                MoveEvent.Captured(c(0, 0), 1),
            ),
            done.events,
        )
        val captures = Rules.moves(p).filter { it.captures }
        assertEquals(4, captures.size)
    }

    @Test
    fun `les deplacements refuses disent pourquoi`() {
        val p = Position.of(listOf(c(3, 1), c(3, 2), c(4, 3)), listOf(c(0, 0), c(0, 2), c(4, 4)))
        assertEquals(Refusal.NOT_YOURS, refused(p, Move.step(c(0, 0), c(1, 0))))
        assertEquals(Refusal.NOT_ADJACENT, refused(p, Move.step(c(3, 1), c(1, 1))))
        assertEquals(Refusal.OCCUPIED, refused(p, Move.step(c(4, 3), c(4, 4))))
        assertEquals(Refusal.NOT_YOURS, refused(p, Move.place(c(2, 2))))
        assertEquals(Refusal.OCCUPIED, refused(p, Move.place(c(0, 0))))
        assertEquals(Refusal.NOT_ADJACENT, refused(p, Move(Move.step(-1, 63).code)))
        assertEquals(listOf(c(2, 1), c(4, 1), c(3, 0)), Rules.targets(p, c(3, 1)))
        assertEquals(emptyList(), Rules.targets(p, c(0, 0)))
        val next = p.then(Move.step(c(3, 1), c(2, 1)))
        assertEquals(1, next.quiet)
        assertEquals(c(2, 1), Board.cells(Rules.slide(p, c(3, 1), c(2, 1)).stones0).first())
    }

    @Test
    fun `a deux pions on a perdu`() {
        val p = Position.of(listOf(c(3, 1), c(3, 2), c(4, 3)), listOf(c(0, 0), c(0, 2), c(0, 4)))
        val after = p.then(Move.step(c(4, 3), c(3, 3), c(0, 0)))
        assertEquals(Status.Won(0), Rules.status(after))
        assertEquals(Refusal.GAME_OVER, refused(after, Move.step(c(0, 2), c(1, 2))))
        assertEquals(Status.Won(1), Rules.status(Position.of(listOf(c(0, 0), c(0, 1)), listOf(c(4, 0), c(4, 1), c(4, 3)))))
    }

    @Test
    fun `sans coup possible on a perdu`() {
        // Le pion du coin est muré par l'adversaire, les deux autres aussi.
        val mine = listOf(c(0, 0), c(4, 5), c(4, 0))
        val theirs = listOf(c(0, 1), c(1, 0), c(3, 5), c(4, 4), c(3, 0), c(4, 1))
        val p = Position.of(mine, theirs)
        assertFalse(Rules.hasMove(p))
        assertEquals(Status.Won(1, blocked = true), Rules.status(p))
        assertEquals(emptyList(), Rules.moves(p))
    }

    @Test
    fun `soixante demi-coups sans prise font une nulle`() {
        val p = Position.of(listOf(c(0, 0), c(0, 2), c(2, 0)), listOf(c(4, 5), c(4, 3), c(2, 5))).copy(quiet = Board.QUIET_LIMIT)
        assertEquals(Status.Draw, Rules.status(p))
    }

    @Test
    fun `les codes de coup sont stables et verifies`() {
        val m = Move.step(c(2, 2), c(2, 3), c(0, 0))
        assertEquals(c(2, 2), m.from)
        assertEquals(c(2, 3), m.to)
        assertEquals(c(0, 0), m.capture)
        assertTrue(m.captures)
        assertFalse(m.isPlacement)
        assertEquals(Move.step(c(2, 2), c(2, 3)), m.withoutCapture())
        assertEquals(m, m.withoutCapture().withCapture(c(0, 0)))
        assertTrue(Move.place(5).isPlacement)
        assertTrue(Move.isValid(m.code))
        assertTrue(Move.isValid(Move.place(29).code))
        assertFalse(Move.isValid(-1))
        assertFalse(Move.isValid(Move.step(c(0, 0), c(2, 2)).code))
        assertFalse(Move.isValid(999_999))
        assertEquals("pose 5", Move.place(5).toString())
        assertEquals("14→15 x0", m.toString())
    }

    @Test
    fun `la position sait qui occupe un trou`() {
        val p = Position.of(listOf(1), listOf(2), turn = 1)
        assertEquals(0, p.owner(1))
        assertEquals(1, p.owner(2))
        assertEquals(-1, p.owner(3))
        assertEquals(1, p.starter)
        assertEquals(28, Board.cells(p.empty).size)
        assertIs<Outcome.Refused>(Rules.apply(p, Move.place(3)))
    }
}
