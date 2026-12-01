package dev.kevin.kevdara.domain

import dev.kevin.kevdara.domain.ai.Brains
import dev.kevin.kevdara.domain.ai.Search
import dev.kevin.kevdara.domain.campaign.Campaign
import dev.kevin.kevdara.domain.campaign.Daily
import dev.kevin.kevdara.domain.campaign.Feature
import dev.kevin.kevdara.domain.campaign.FreeTable
import dev.kevin.kevdara.domain.campaign.Lesson
import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.GoalKind
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Seat
import dev.kevin.kevdara.domain.model.Starter
import dev.kevin.kevdara.domain.model.TableSetup
import dev.kevin.kevdara.domain.session.Result
import dev.kevin.kevdara.domain.session.Session
import dev.kevin.kevdara.domain.solver.PuzzleGenerator
import dev.kevin.kevdara.domain.solver.Solver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignTest {
    @Test
    fun `chaque probleme de la campagne a une solution et une seule`() {
        for (n in 1..Campaign.LEVELS) {
            val challenge = Campaign.challenge(n)
            val goal = challenge.config.goal ?: continue
            if (challenge.tutorial?.position != null) continue
            assertTrue(PuzzleGenerator.fits(challenge.config.start, goal), "défi $n")
            assertEquals(Campaign.spec(n).goal, goal, "défi $n")
        }
    }

    /** Joue une partie complète, le joueur du bas tenu par une recherche de profondeur [depth]. */
    private fun humanWins(
        number: Int,
        depth: Int,
        budget: Long,
    ): Boolean {
        val config = Campaign.challenge(number).config
        val session = Session(config)
        val rival = assertNotNull(config.rival)
        while (!session.isOver) {
            val p = session.position
            val move =
                if (session.isHumanTurn) {
                    Search(depth, budget).best(p)!!.move
                } else {
                    Brains.decide(p, rival, config.seed, session.moves.size)!!
                }
            session.play(move)
        }
        return session.result == Result.Won(0)
    }

    @Test
    fun `chaque partie complete de la campagne se gagne en jouant bien`() {
        for (n in (1..Campaign.LEVELS).filter { Campaign.isMatch(it) }) {
            assertTrue(humanWins(n, VERIFY_DEPTH, VERIFY_BUDGET), "défi $n")
        }
    }

    @Test
    fun `soixante defis en six etapes avec deux parties completes par etape`() {
        assertEquals(60, Campaign.LEVELS)
        assertEquals(6, Campaign.STAGES)
        for (stage in 0 until Campaign.STAGES) {
            val numbers = (1..10).map { stage * 10 + it }
            assertEquals(listOf(stage * 10 + 5, stage * 10 + 10), numbers.filter { Campaign.isMatch(it) })
        }
        val first = Campaign.challenge(5)
        assertTrue(first.isMatch)
        assertEquals(12, first.config.start.hand0)
        assertEquals(9, first.config.start.hand1)
        assertEquals(Seat.Bot(Opponent.ISSA), first.config.seats[1])
        assertEquals(Opponent.MARIAMA, Campaign.challenge(60).config.rival)
        assertEquals(
            Board.PIECES - 1,
            Campaign
                .challenge(60)
                .config.start.hand1,
        )
        assertEquals(
            Board.PIECES,
            Campaign
                .challenge(70)
                .config.start.hand1,
        )
    }

    @Test
    fun `les trois premiers defis sont les lecons et le premier se gagne en un coup`() {
        assertEquals(Lesson.ALIGN, Campaign.challenge(1).tutorial?.lesson)
        assertEquals(Lesson.EXACTLY_THREE, Campaign.challenge(2).tutorial?.lesson)
        assertEquals(Lesson.PLACEMENT, Campaign.challenge(3).tutorial?.lesson)
        assertEquals(
            1,
            Campaign
                .challenge(1)
                .config.goal
                ?.moves,
        )
        assertEquals(Lesson.FULL_GAME, Campaign.challenge(5).tutorial?.lesson)
        assertEquals(Lesson.TWO_MOVES, Campaign.challenge(11).tutorial?.lesson)
        assertNull(Campaign.challenge(12).tutorial)
    }

    @Test
    fun `la difficulte monte d une etape a l autre`() {
        val moves =
            (1..Campaign.LEVELS)
                .filterNot { Campaign.isMatch(it) || it <= 3 }
                .map {
                    Campaign.stage(it) to
                        Campaign
                            .challenge(it)
                            .config.goal!!
                            .moves
                }
        for (stage in 1 until Campaign.STAGES) {
            val before = moves.filter { it.first == stage - 1 }.maxOf { it.second }
            val now = moves.filter { it.first == stage }.minOf { it.second }
            assertTrue(now >= before - 1, "étape $stage")
        }
        assertTrue(moves.filter { it.first == 5 }.all { it.second == 3 })
        val rivals = (1..Campaign.LEVELS).map { Campaign.rival(it).ordinal }
        assertEquals(rivals.sorted(), rivals)
        val handicaps = (1..Campaign.LEVELS).mapNotNull { Campaign.match(it) }
        assertEquals(12, handicaps.size)
        assertTrue(handicaps.all { it in 9..12 })
    }

    @Test
    fun `les nouveautes s annoncent a l avance et dans l ordre`() {
        assertEquals(Feature.TWO_MOVES, Campaign.upcoming(1))
        assertEquals(Feature.AWA, Campaign.upcoming(11))
        assertEquals(Feature.TWO_MOVES, Campaign.newFeatureAt(11))
        assertNull(Campaign.newFeatureAt(12))
        assertNull(Campaign.upcoming(60))
        assertEquals(Opponent.AWA, Campaign.rival(Feature.AWA.at))
        assertEquals(Opponent.SEYDOU, Campaign.rival(Feature.SEYDOU.at))
        assertEquals(Opponent.MARIAMA, Campaign.rival(Feature.MARIAMA.at))
        assertEquals(
            GoalKind.WIN,
            Campaign
                .challenge(Feature.FINISH.at)
                .config.goal
                ?.kind,
        )
        assertEquals(
            3,
            Campaign
                .challenge(Feature.THREE_MOVES.at)
                .config.goal
                ?.moves,
        )
        val ats = Feature.entries.map { it.at }
        assertEquals(ats.sorted(), ats)
    }

    @Test
    fun `coffres et etapes`() {
        assertEquals(10, Campaign.toNextChest(0))
        assertEquals(1, Campaign.toNextChest(9))
        assertEquals(10, Campaign.toNextChest(10))
        assertEquals(0, Campaign.chests(9))
        assertEquals(6, Campaign.chests(500))
        assertEquals(5, Campaign.stage(1000))
        assertEquals(0, Campaign.step(1))
        assertTrue(Campaign.isHard(61))
        assertTrue(Campaign.isHard(10))
        assertTrue(!Campaign.isHard(11))
        assertFailsWith<IllegalArgumentException> { Campaign.challenge(0) }
    }

    @Test
    fun `apres la campagne les defis continuent sans fin et restent bons`() {
        for (n in 61..68) {
            val challenge = Campaign.challenge(n)
            val goal = challenge.config.goal
            if (goal == null) {
                assertTrue(Campaign.isMatch(n))
                assertEquals(Board.PIECES, challenge.config.start.hand1)
            } else {
                assertTrue(Solver.of(goal).wins(challenge.config.start, goal.moves), "défi $n")
            }
        }
        assertEquals(Opponent.MARIAMA, Campaign.rival(70))
        assertEquals(Opponent.SEYDOU, Campaign.rival(65))
        assertEquals(Opponent.SEYDOU, Campaign.rival(61))
    }

    @Test
    fun `le probleme du jour est bon et change chaque jour`() {
        val days = (20_000L..20_005L).map { Daily.config(it) }
        for (config in days) {
            val goal = assertNotNull(config.goal)
            assertTrue(PuzzleGenerator.fits(config.start, goal))
        }
        assertEquals(days.size, days.map { it.start }.distinct().size)
        assertEquals(Daily.config(20_000L), Daily.config(20_000L))
        assertEquals(Opponent.entries.size, (0L..3L).map { Daily.rival(it) }.distinct().size)
    }

    @Test
    fun `la serie du jour avance ou retombe`() {
        assertEquals(1, Daily.nextStreak(10, -1, 0))
        assertEquals(4, Daily.nextStreak(10, 9, 3))
        assertEquals(3, Daily.nextStreak(10, 10, 3))
        assertEquals(1, Daily.nextStreak(10, 7, 3))
        assertEquals(3, Daily.liveStreak(10, 9, 3))
        assertEquals(0, Daily.liveStreak(10, 8, 3))
    }

    @Test
    fun `la partie libre tire qui commence avec la graine`() {
        val solo = FreeTable.config(TableSetup(Opponent.SEYDOU, starter = Starter.ME), 5)
        assertEquals(Seat.Bot(Opponent.SEYDOU), solo.seats[1])
        assertEquals(0, solo.start.turn)
        assertEquals(1, FreeTable.config(TableSetup(starter = Starter.THEM), 5).start.turn)
        val draws = (0L..20L).map { FreeTable.starter(Starter.DRAW, it) }
        assertEquals(setOf(0, 1), draws.toSet())
        assertEquals(FreeTable.starter(Starter.DRAW, 99), FreeTable.starter(Starter.DRAW, 99))
        val duo = FreeTable.config(TableSetup.DUO, 3)
        assertTrue(duo.duo)
        assertNull(duo.rival)
        assertEquals(123L, FreeTable.freshSeed(1_000_000_123L))
        assertEquals(5L, FreeTable.freshSeed(-5L))
        assertEquals(1, FreeTable.boardsOpen(0))
        assertEquals(FreeTable.BOARDS, FreeTable.boardsOpen(999))
    }

    private companion object {
        /** Le joueur de vérification voit six demi-coups (plus loin que Seydou, moins que Mariama). */
        const val VERIFY_DEPTH = 6
        const val VERIFY_BUDGET = 300_000L
    }
}
