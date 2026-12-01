package dev.kevin.kevdara.domain

import dev.kevin.kevdara.c
import dev.kevin.kevdara.domain.ai.Brains
import dev.kevin.kevdara.domain.campaign.Tutorials
import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.Goal
import dev.kevin.kevdara.domain.model.GoalKind
import dev.kevin.kevdara.domain.model.MatchConfig
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Outcome
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.model.Refusal
import dev.kevin.kevdara.domain.model.Seat
import dev.kevin.kevdara.domain.rules.Rules
import dev.kevin.kevdara.domain.session.Result
import dev.kevin.kevdara.domain.session.SavedRun
import dev.kevin.kevdara.domain.session.Session
import dev.kevin.kevdara.domain.session.Tip
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SessionTest {
    private val vsIssa = listOf(Seat.Human(), Seat.Bot(Opponent.ISSA))

    private fun lesson(n: Int): MatchConfig {
        val t = listOf(Tutorials.ALIGN, Tutorials.EXACTLY_THREE, Tutorials.PLACEMENT)[n]
        return MatchConfig(vsIssa, t.position!!, 1, t.goal)
    }

    @Test
    fun `la premiere lecon se gagne en un coup`() {
        val s = Session(lesson(0))
        assertTrue(s.isHumanTurn)
        assertEquals(1, s.movesLeft)
        assertIs<Outcome.Done>(s.play(Move.step(c(4, 3), c(3, 3), c(0, 1))))
        assertTrue(s.goalReached)
        assertEquals(Result.Won(0), s.result)
        assertEquals(1, s.captures(0))
        assertEquals(Refusal.GAME_OVER, (s.play(Move.step(c(0, 4), c(1, 4))) as Outcome.Refused).reason)
    }

    @Test
    fun `un probleme rate s explique`() {
        val s = Session(lesson(1))
        s.play(Move.step(c(3, 1), c(3, 2)))
        assertEquals(0, s.movesLeft)
        assertEquals(Result.Won(1), s.result)
        assertEquals(Tip.FOUR_IN_ROW, s.tip())
        val other = Session(lesson(1))
        other.play(Move.step(c(1, 2), c(1, 1)))
        assertEquals(Tip.MISSED, other.tip())
        val placement = Session(lesson(2))
        placement.play(Move.place(c(0, 5)))
        val defense = Rules.moves(placement.position).first()
        placement.play(defense)
        val quiet = Rules.moves(placement.position).first { !it.captures }
        placement.play(quiet)
        assertEquals(Tip.TWO_THREATS, placement.tip())
    }

    @Test
    fun `la partie se rejoue a l identique depuis la sauvegarde`() {
        val config = MatchConfig.full(vsIssa, 9)
        val s = Session(config)
        repeat(10) {
            val move =
                if (s.isHumanTurn) {
                    Rules
                        .moves(
                            s.position,
                        ).first()
                } else {
                    Brains.decide(s.position, Opponent.ISSA, config.seed, s.moves.size)!!
                }
            s.play(move)
        }
        s.useHint()
        val saved = s.snapshot()
        assertEquals(10, saved.moves.size)
        assertEquals(1, saved.hints)
        val again = Session(config, saved)
        assertEquals(s.position, again.position)
        assertEquals(1, again.hints)
        assertEquals(s.moves, again.moves)
    }

    @Test
    fun `une sauvegarde abimee s arrete au premier coup impossible`() {
        val config = MatchConfig.full(vsIssa, 9)
        val first = Move.place(0).code
        val s = Session(config, SavedRun(listOf(first, first, -5, Move.place(4).code)))
        assertEquals(1, s.moves.size)
        assertEquals(1, s.position.turn)
    }

    @Test
    fun `revenir en arriere reprend le coup du joueur et la reponse`() {
        val config = MatchConfig.full(vsIssa, 9)
        val s = Session(config)
        assertFalse(s.canUndo)
        assertFalse(s.undo())
        s.play(Move.place(0))
        s.play(Move.place(29))
        assertTrue(s.canUndo)
        assertTrue(s.undo())
        assertEquals(config.start, s.position)
        assertEquals(1, s.undos)
        assertEquals(0, s.moves.size)
        assertNull(s.lastMove)
    }

    @Test
    fun `une partie complete finit gagnee perdue ou nulle`() {
        val won = Session(MatchConfig(vsIssa, Position.of(listOf(c(3, 1), c(3, 2), c(4, 3)), listOf(c(0, 0), c(0, 2), c(0, 4))), 1))
        won.play(Move.step(c(4, 3), c(3, 3), c(0, 0)))
        assertEquals(Result.Won(0), won.result)
        assertFalse(won.canUndo)
        val blocked = Position.of(listOf(c(0, 0), c(4, 5), c(4, 0)), listOf(c(0, 1), c(1, 0), c(3, 5), c(4, 4), c(3, 0), c(4, 1)))
        val lost = Session(MatchConfig(vsIssa, blocked, 1))
        assertEquals(Result.Won(1), lost.result)
        assertEquals(Tip.BLOCKED, lost.tip())
        val drawn = Position.of(listOf(c(0, 0), c(0, 2), c(2, 0)), listOf(c(4, 5), c(4, 3), c(2, 5))).copy(quiet = Board.QUIET_LIMIT)
        val draw = Session(MatchConfig(vsIssa, drawn, 1))
        assertEquals(Result.Draw, draw.result)
        assertEquals(Tip.DRAW, draw.tip())
        val pieces = Session(MatchConfig(vsIssa, Position.of(listOf(c(0, 0), c(0, 2)), listOf(c(4, 5), c(4, 3), c(2, 5))), 1))
        assertEquals(Tip.LOST_PIECES, pieces.tip())
        assertFalse(pieces.isHumanTurn)
    }

    @Test
    fun `un probleme de fin compte les coups qui restent`() {
        val config = MatchConfig(vsIssa, Tutorials.ALIGN.position!!, 1, Goal(GoalKind.WIN, 2))
        val s = Session(config)
        assertEquals(2, s.movesLeft)
        s.play(Move.step(c(3, 1), c(2, 1)))
        assertEquals(1, s.movesLeft)
        assertEquals(1, s.attackerMoves)
        assertFalse(s.isHumanTurn)
    }
}
