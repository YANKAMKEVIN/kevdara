package dev.kevin.kevdara.domain

import dev.kevin.kevdara.c
import dev.kevin.kevdara.domain.campaign.Tutorials
import dev.kevin.kevdara.domain.model.Goal
import dev.kevin.kevdara.domain.model.GoalKind
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.rules.Lines
import dev.kevin.kevdara.domain.rules.Rules
import dev.kevin.kevdara.domain.solver.Defense
import dev.kevin.kevdara.domain.solver.PuzzleGenerator
import dev.kevin.kevdara.domain.solver.PuzzleSpec
import dev.kevin.kevdara.domain.solver.Solver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SolverTest {
    @Test
    fun `les trois lecons se gagnent et leur script est le bon`() {
        for (t in listOf(Tutorials.ALIGN, Tutorials.EXACTLY_THREE, Tutorials.PLACEMENT)) {
            val p = assertNotNull(t.position)
            val goal = assertNotNull(t.goal)
            val solver = Solver.of(goal)
            assertTrue(solver.wins(p, goal.moves), "${t.lesson}")
            val firsts = solver.winningMoves(p, goal.moves).map { it.withoutCapture() }
            assertTrue(t.script.first().withoutCapture() in firsts, "${t.lesson}")
        }
    }

    @Test
    fun `la premiere lecon se gagne d un seul coup et un seul`() {
        val t = Tutorials.ALIGN
        val firsts =
            Solver
                .of(t.goal!!)
                .winningMoves(t.position!!, 1)
                .map { it.withoutCapture() }
                .distinct()
        assertEquals(listOf(Move.step(c(4, 3), c(3, 3))), firsts)
    }

    @Test
    fun `la deuxieme lecon montre que quatre ne compte pas`() {
        val p = Tutorials.EXACTLY_THREE.position!!
        val four = Rules.slide(p, c(3, 1), c(3, 2))
        assertTrue(Lines.tooLong(four.stones0, c(3, 2)))
        assertFalse(Rules.closesLine(p, c(3, 1), c(3, 2)))
        assertTrue(Rules.closesLine(p, c(4, 2), c(3, 2)))
    }

    @Test
    fun `la troisieme lecon interdit les trous qui alignent trois`() {
        val p = Tutorials.PLACEMENT.position!!
        assertTrue(p.placing)
        assertEquals(listOf(c(3, 3), c(4, 2)), Rules.forbidden(p))
    }

    @Test
    fun `le solveur compte les coups`() {
        val p = PuzzleGenerator.draw(PuzzleSpec(Goal(GoalKind.CAPTURE, 2), 5, 5), 11_013)
        val solver = Solver(GoalKind.CAPTURE, 0)
        val shortest = solver.shortest(p, 3)
        assertNotNull(shortest)
        assertFalse(solver.wins(p, 0))
        assertNull(solver.shortest(Position.of(listOf(c(0, 0), c(0, 2), c(4, 5)), listOf(c(2, 2), c(2, 4), c(4, 0))), 1))
    }

    @Test
    fun `le generateur est reproductible et ses problemes sont bons`() {
        val spec = PuzzleSpec(Goal(GoalKind.CAPTURE, 2), 5, 5)
        assertEquals(PuzzleGenerator.draw(spec, 42), PuzzleGenerator.draw(spec, 42))
        val puzzle = PuzzleGenerator.first(spec, 1_000)
        assertTrue(PuzzleGenerator.fits(puzzle.position, puzzle.goal))
        assertEquals(5, puzzle.position.onBoard(0))
        assertEquals(5, puzzle.position.onBoard(1))
        val firsts =
            Solver
                .of(puzzle.goal)
                .winningMoves(puzzle.position, 2)
                .map { it.withoutCapture() }
                .distinct()
        assertEquals(1, firsts.size)
    }

    @Test
    fun `sans bon tirage le but se raccourcit`() {
        val spec = PuzzleSpec(Goal(GoalKind.WIN, 3), 5, 4)
        val puzzle = PuzzleGenerator.first(spec, 77, tries = 1)
        assertTrue(puzzle.goal.moves <= 3)
        assertTrue(PuzzleGenerator.fits(puzzle.position, puzzle.goal))
    }

    @Test
    fun `une position deja gagnee ou bloquee n est pas un probleme`() {
        val blocked = Position.of(listOf(c(0, 0), c(4, 5), c(4, 0)), listOf(c(0, 1), c(1, 0), c(3, 5), c(4, 4), c(3, 0), c(4, 1)))
        assertFalse(PuzzleGenerator.fits(blocked, Goal(GoalKind.CAPTURE, 1)))
    }

    @Test
    fun `la defense bouche la ligne quand le joueur s est trompe`() {
        // Le joueur du bas menace (3,3) ; c'est à la défense : elle bouche le trou, ou prend.
        val p = Position.of(listOf(c(3, 1), c(3, 2), c(4, 3), c(0, 5)), listOf(c(0, 0), c(2, 3), c(1, 4), c(2, 5)), turn = 1)
        val reply = assertNotNull(Defense.reply(p, Goal(GoalKind.CAPTURE, 1), 1))
        assertFalse(Solver.of(Goal(GoalKind.CAPTURE, 1)).wins(Rules.play(p, reply), 1))
        val any = assertNotNull(Defense.reply(p, Goal(GoalKind.CAPTURE, 1), 0))
        assertTrue(any in Rules.moves(p))
        assertNull(
            Defense.reply(
                Position.of(listOf(c(0, 0), c(4, 5), c(4, 0)), listOf(c(0, 1), c(1, 0), c(3, 5), c(4, 4), c(3, 0), c(4, 1)), turn = 0),
                Goal(GoalKind.WIN, 1),
                1,
            ),
        )
    }
}
