package dev.kevin.kevdara.domain

import dev.kevin.kevdara.c
import dev.kevin.kevdara.domain.ai.Advisor
import dev.kevin.kevdara.domain.ai.Brains
import dev.kevin.kevdara.domain.ai.Evaluator
import dev.kevin.kevdara.domain.ai.Reason
import dev.kevin.kevdara.domain.ai.Search
import dev.kevin.kevdara.domain.model.Goal
import dev.kevin.kevdara.domain.model.GoalKind
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.model.Status
import dev.kevin.kevdara.domain.rules.Rules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AiTest {
    /** Le joueur du bas peut fermer une ligne en montant le pion du bas. */
    private val capture = Position.of(listOf(c(3, 1), c(3, 2), c(4, 3), c(0, 5)), listOf(c(0, 0), c(0, 2), c(1, 4), c(2, 5)))

    /** L'adversaire (en haut) menace de fermer une ligne en (1, 2). */
    private val threatened =
        Position.of(listOf(c(4, 0), c(4, 2), c(3, 4), c(4, 5)), listOf(c(1, 0), c(1, 1), c(0, 2), c(2, 4)))

    @Test
    fun `la recherche prend quand elle peut`() {
        val found = assertNotNull(Search(2).best(capture))
        assertEquals(Move.step(c(4, 3), c(3, 3)), found.move.withoutCapture())
        assertTrue(found.move.captures)
        assertTrue(found.depth >= 1)
    }

    @Test
    fun `la recherche voit une victoire et s arrete tot`() {
        val p = Position.of(listOf(c(3, 1), c(3, 2), c(4, 3)), listOf(c(0, 0), c(0, 2), c(0, 4)))
        val found = assertNotNull(Search(6).best(p))
        assertTrue(found.score > Search.WIN / 2)
        assertEquals(Status.Won(0), Rules.status(Rules.play(p, found.move)))
    }

    @Test
    fun `la recherche pare la menace adverse`() {
        val blockable = Position.of(listOf(c(4, 0), c(2, 2), c(3, 4), c(4, 5)), listOf(c(1, 0), c(1, 1), c(0, 2), c(2, 4)))
        assertEquals(1, Evaluator.threats(blockable, 1))
        val found = assertNotNull(Search(3).best(blockable))
        val after = Rules.play(blockable, found.move)
        assertEquals(0, Evaluator.threats(after, 1))
    }

    @Test
    fun `le budget et la limite de temps arretent la recherche avec un coup`() {
        val tiny = assertNotNull(Search(8, budget = 50).best(Position()))
        assertTrue(Rules.moves(Position()).contains(tiny.move))
        var calls = 0
        val timed = assertNotNull(Search(8) { ++calls > 1 }.best(Position()))
        assertTrue(timed.depth <= 2)
        assertNull(
            Search(2).best(Position.of(listOf(c(0, 0), c(4, 5), c(4, 0)), listOf(c(0, 1), c(1, 0), c(3, 5), c(4, 4), c(3, 0), c(4, 1)))),
        )
    }

    @Test
    fun `un seul coup possible est joue sans chercher`() {
        val p = Position.of(listOf(c(0, 0), c(2, 5), c(4, 5)), listOf(c(0, 1), c(3, 5), c(4, 4), c(1, 5), c(2, 4)))
        val found = assertNotNull(Search(4).best(p))
        assertEquals(Move.step(c(0, 0), c(1, 0)), found.move)
        assertEquals(0L, found.nodes)
    }

    @Test
    fun `la note d une position suit les pions`() {
        assertTrue(Search(2).score(capture, 1) > 0)
        assertEquals(0, Evaluator.evaluate(Position()))
        assertTrue(Evaluator.setups(Position.of(listOf(c(0, 0), c(0, 1)), emptyList(), hand0 = 3, hand1 = 3), 0) == 1)
        assertTrue(Evaluator.evaluate(Position.of(listOf(c(0, 0), c(0, 1)), listOf(c(4, 4)), hand0 = 3, hand1 = 3)) > 0)
        assertEquals(1, Evaluator.threats(capture, 0))
        assertTrue(Evaluator.mobility(capture, 0) > 0)
    }

    @Test
    fun `chaque adversaire joue un coup permis et toujours le meme`() {
        for (opponent in Opponent.entries) {
            val a = assertNotNull(Brains.decide(capture, opponent, seed = 7, ply = 3))
            val b = assertNotNull(Brains.decide(capture, opponent, seed = 7, ply = 3))
            assertEquals(a, b)
            assertTrue(a in Rules.moves(capture))
        }
        assertNull(
            Brains.decide(
                Position.of(listOf(c(0, 0), c(4, 5), c(4, 0)), listOf(c(0, 1), c(1, 0), c(3, 5), c(4, 4), c(3, 0), c(4, 1))),
                Opponent.ISSA,
                1,
                0,
            ),
        )
    }

    @Test
    fun `issa joue parfois a l instinct et mariama jamais`() {
        val issa = (0 until 40).map { Brains.decide(capture, Opponent.ISSA, seed = it.toLong(), ply = 0) }
        assertTrue(issa.any { it?.captures == false })
        assertTrue(issa.any { it?.captures == true })
        val mariama = (0 until 5).map { Brains.decide(capture, Opponent.MARIAMA, seed = it.toLong(), ply = 0) }
        assertTrue(mariama.all { it?.captures == true })
    }

    @Test
    fun `les adversaires sont ranges du plus tendre au plus fort`() {
        val depths = Opponent.entries.map { it.depth }
        assertEquals(depths.sorted(), depths)
        val slips = Opponent.entries.map { it.slip }
        assertEquals(slips.sortedDescending(), slips)
    }

    @Test
    fun `l indice montre la prise sans la jouer`() {
        val advice = assertNotNull(Advisor.advise(capture))
        assertEquals(Reason.CAPTURE_NOW, advice.reason)
        assertEquals(c(4, 3), advice.cell)
    }

    @Test
    fun `l indice signale le danger`() {
        val advice = assertNotNull(Advisor.advise(threatened))
        assertTrue(advice.reason == Reason.BLOCK || advice.reason == Reason.CAPTURE_NOW)
        assertEquals(c(1, 2), Advisor.danger(threatened, 1))
        assertNull(Advisor.danger(threatened, 0))
    }

    @Test
    fun `l indice de pose et l indice calme`() {
        val advice = assertNotNull(Advisor.advise(Position()))
        assertTrue(advice.reason == Reason.PLACE_BUILD || advice.reason == Reason.PLACE_DENY)
        val quiet = Position.of(listOf(c(0, 0), c(0, 2), c(2, 0)), listOf(c(4, 5), c(4, 3), c(2, 5)))
        val calm = assertNotNull(Advisor.advise(quiet))
        assertTrue(calm.reason == Reason.PREPARE || calm.reason == Reason.WAIT)
        val near = Position.of(listOf(c(0, 0)), listOf(c(2, 1), c(2, 2)), hand0 = 3, hand1 = 3)
        val deny = assertNotNull(Advisor.advise(near))
        assertTrue(deny.reason == Reason.PLACE_DENY || deny.reason == Reason.PLACE_BUILD)
    }

    @Test
    fun `l indice d un probleme suit le solveur`() {
        val p = Position.of(listOf(c(3, 1), c(3, 2), c(4, 4), c(0, 5)), listOf(c(0, 0), c(0, 2), c(1, 4), c(2, 5), c(1, 0)))
        val advice = assertNotNull(Advisor.advise(p, Goal(GoalKind.CAPTURE, 2), 2))
        assertTrue(advice.reason == Reason.PREPARE || advice.reason == Reason.FORK)
        val now = assertNotNull(Advisor.advise(capture, Goal(GoalKind.CAPTURE, 1), 1))
        assertEquals(Reason.CAPTURE_NOW, now.reason)
        assertNull(
            Advisor.advise(Position.of(listOf(c(0, 0), c(4, 5), c(4, 0)), listOf(c(0, 1), c(1, 0), c(3, 5), c(4, 4), c(3, 0), c(4, 1)))),
        )
    }
}
