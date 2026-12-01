package dev.kevin.kevdara.game

import dev.kevin.kevdara.FakeProgressRepository
import dev.kevin.kevdara.c
import dev.kevin.kevdara.domain.ai.Search
import dev.kevin.kevdara.domain.campaign.Campaign
import dev.kevin.kevdara.domain.campaign.Daily
import dev.kevin.kevdara.domain.campaign.Lesson
import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Progress
import dev.kevin.kevdara.domain.model.Refusal
import dev.kevin.kevdara.domain.model.SavedTable
import dev.kevin.kevdara.domain.model.Starter
import dev.kevin.kevdara.domain.model.TableSetup
import dev.kevin.kevdara.domain.rules.Rules
import dev.kevin.kevdara.domain.session.SavedRun
import dev.kevin.kevdara.domain.session.Tip
import dev.kevin.kevdara.domain.solver.Solver
import dev.kevin.kevdara.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevdara.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevdara.domain.usecase.RecordTableUseCase
import dev.kevin.kevdara.domain.usecase.RecordWinUseCase
import dev.kevin.kevdara.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevdara.domain.usecase.SaveRunUseCase
import dev.kevin.kevdara.domain.usecase.SaveTableUseCase
import dev.kevin.kevdara.scene.CueKind
import dev.kevin.kevdara.scene.Timing
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Enregistre les sons demandés, dans l'ordre. */
private class RecordingFeedback : BoardFeedback {
    val log = ArrayList<String>()

    override fun cue(kind: CueKind) {
        log += kind.name.lowercase()
    }

    override fun refused() {
        log += "refused"
    }

    override fun hint() {
        log += "hint"
    }

    override fun select() {
        log += "select"
    }

    override fun win() {
        log += "win"
    }

    override fun lose() {
        log += "lose"
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameControllerTest {
    private val feedback = RecordingFeedback()

    private fun TestScope.controller(
        mode: GameMode,
        repo: FakeProgressRepository = FakeProgressRepository(),
        timing: Timing = Timing.INSTANT,
    ): GameController {
        val deps =
            GameDeps(
                GameStore(
                    ObserveProgressUseCase(repo),
                    SaveRunUseCase(repo),
                    SaveDailyRunUseCase(repo),
                    SaveTableUseCase(repo),
                    RecordWinUseCase(repo),
                    RecordDailyWinUseCase(repo),
                    RecordTableUseCase(repo),
                ),
                feedback,
                timing,
                clock = { currentTime },
                compute = StandardTestDispatcher(testScheduler),
            )
        return GameController(mode, deps, backgroundScope).also { settle() }
    }

    /** Laisse passer assez de temps pour toutes les animations et tous les coups de l'adversaire. */
    private fun TestScope.settle() {
        advanceTimeBy(60_000)
        runCurrent()
    }

    private fun TestScope.send(
        c: GameController,
        vararg events: GameEvent,
    ) {
        events.forEach {
            c.onEvent(it)
            settle()
        }
    }

    /** Fait le coup [move] à l'écran : toucher le pion puis le trou, puis la prise s'il faut la choisir. */
    private fun TestScope.perform(
        c: GameController,
        move: Move,
    ) {
        if (move.isPlacement) {
            send(c, GameEvent.CellTapped(move.to))
            return
        }
        send(c, GameEvent.CellTapped(move.from), GameEvent.CellTapped(move.to))
        if (c.state.value.pending != null) send(c, GameEvent.CellTapped(move.capture))
    }

    @Test
    fun `le premier defi se gagne en un seul geste guide par la main fantome`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Challenge(1), repo)
            val s = c.state.value
            assertEquals(Lesson.ALIGN, s.lesson)
            assertEquals(Pointer.Slide(c(4, 3), c(3, 3)), s.pointer)
            assertTrue(s.myTurn)
            send(c, GameEvent.Dragged(c(4, 3), c(3, 3)))
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertTrue(won.puzzle)
            assertEquals(1, won.moves)
            assertEquals(2, repo.progress.value.level)
            assertTrue("win" in feedback.log)
            assertTrue("capture" in feedback.log)
        }

    @Test
    fun `quatre en ligne fait echouer la deuxieme lecon et se relance d un toucher`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 2, stars = listOf(3)))
            val c = controller(GameMode.Challenge(2), repo)
            send(c, GameEvent.CellTapped(c(3, 1)), GameEvent.CellTapped(c(3, 2)))
            val lost = assertIs<Overlay.Lost>(c.state.value.overlay)
            assertEquals(Tip.FOUR_IN_ROW, lost.tip)
            assertEquals(Opponent.ISSA, lost.rival)
            assertNull(repo.progress.value.run)
            assertTrue("lose" in feedback.log)
            send(c, GameEvent.RestartClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            assertEquals(1, c.state.value.movesLeft)
        }

    @Test
    fun `la troisieme lecon montre les trous interdits puis la prise`() =
        runTest {
            val c = controller(GameMode.Challenge(3), FakeProgressRepository(Progress(level = 3, stars = listOf(3, 3))))
            assertEquals(listOf(c(3, 3), c(4, 2)), c.state.value.forbidden)
            send(c, GameEvent.CellTapped(c(4, 2)))
            assertEquals(
                Refusal.THREE_AT_PLACEMENT,
                c.state.value.refused
                    ?.reason,
            )
            assertEquals(Pointer.Tap(c(3, 2)), c.state.value.pointer)
            send(c, GameEvent.CellTapped(c(3, 2)))
            val pointer = assertIs<Pointer.Slide>(c.state.value.pointer)
            send(c, GameEvent.Dragged(pointer.from, pointer.to))
            assertIs<Overlay.Won>(c.state.value.overlay)
        }

    @Test
    fun `un alignement sans victoire attend le choix du pion a prendre`() =
        runTest {
            val n =
                (12..30).first {
                    Campaign
                        .challenge(it)
                        .config.goal
                        ?.let { g -> g.kind.name == "WIN" && g.moves == 2 } == true
                }
            val repo = FakeProgressRepository(Progress(level = n, stars = List(n - 1) { 1 }))
            val c = controller(GameMode.Challenge(n), repo)
            val config = Campaign.challenge(n).config
            val move = Solver.of(config.goal!!).winningMoves(config.start, 2).first { it.captures }
            send(c, GameEvent.CellTapped(move.from), GameEvent.CellTapped(move.to))
            val pending = assertNotNull(c.state.value.pending)
            assertEquals(move.to, pending.to)
            assertTrue(move.capture in pending.prey)
            send(c, GameEvent.CellTapped(c(0, 0).takeIf { it !in pending.prey && it != pending.to } ?: 29))
            send(c, GameEvent.CellTapped(pending.to))
            assertNull(c.state.value.pending)
            send(c, GameEvent.CellTapped(move.from), GameEvent.CellTapped(move.to), GameEvent.CellTapped(move.capture))
            assertNull(c.state.value.pending)
            assertEquals(1, c.state.value.taken[0])
            assertTrue(c.state.value.myTurn || c.state.value.overlay != Overlay.None)
            assertNotNull(repo.progress.value.run)
        }

    @Test
    fun `contre un adversaire chacun son tour puis retour en arriere`() =
        runTest {
            val repo = FakeProgressRepository()
            val mode = GameMode.Table(TableSetup(Opponent.ISSA, starter = Starter.ME), 11)
            val c = controller(mode, repo)
            assertTrue(c.state.value.myTurn)
            assertEquals(Opponent.ISSA, c.state.value.rival)
            send(c, GameEvent.CellTapped(c(2, 2)))
            assertTrue(c.state.value.myTurn)
            assertEquals(
                2,
                repo.progress.value.table
                    ?.run
                    ?.moves
                    ?.size,
            )
            assertEquals(22, c.state.value.position.hand0 + c.state.value.position.hand1)
            assertTrue(c.state.value.canUndo)
            send(c, GameEvent.UndoClicked)
            assertEquals(24, c.state.value.position.hand0 + c.state.value.position.hand1)
            assertEquals(
                1,
                repo.progress.value.table
                    ?.run
                    ?.undos,
            )
            assertTrue("place" in feedback.log)
        }

    @Test
    fun `une partie libre se reprend la ou on l a laissee`() =
        runTest {
            val setup = TableSetup(Opponent.AWA, starter = Starter.ME)
            val saved = SavedRun(listOf(Move.place(0).code, Move.place(29).code, Move.place(7).code), hints = 1)
            val repo = FakeProgressRepository(Progress(table = SavedTable(setup, 5, saved)))
            val c = controller(GameMode.Table(setup, 5), repo)
            assertEquals(
                4,
                repo.progress.value.table
                    ?.run
                    ?.moves
                    ?.size,
            )
            assertTrue(c.state.value.myTurn)
            assertEquals(
                0,
                c.state.value.position
                    .owner(0),
            )
            assertEquals(
                1,
                c.state.value.position
                    .owner(29),
            )
        }

    @Test
    fun `les gestes refuses disent pourquoi`() =
        runTest {
            val n = (12..30).first { Campaign.challenge(it).config.goal != null }
            val c = controller(GameMode.Challenge(n), FakeProgressRepository(Progress(level = n, stars = List(n - 1) { 1 })))
            val p = c.state.value.position
            val theirs = Board.cells(p.stones1).first()
            send(c, GameEvent.CellTapped(theirs))
            assertEquals(
                Refusal.NOT_YOURS,
                c.state.value.refused
                    ?.reason,
            )
            val mine = Board.cells(p.stones0)
            val free = mine.first { Rules.targets(p, it).isNotEmpty() }
            send(c, GameEvent.CellTapped(free))
            assertEquals(free, c.state.value.selected)
            assertTrue(
                c.state.value.targets
                    .isNotEmpty(),
            )
            val far = (0 until 30).first { it !in c.state.value.targets && p.owner(it) < 0 }
            send(c, GameEvent.CellTapped(far))
            assertEquals(
                Refusal.NOT_ADJACENT,
                c.state.value.refused
                    ?.reason,
            )
            send(c, GameEvent.Dragged(free, far))
            assertEquals(
                Refusal.NOT_ADJACENT,
                c.state.value.refused
                    ?.reason,
            )
            send(c, GameEvent.CellTapped(free))
            assertEquals(-1, c.state.value.selected)
            assertTrue("refused" in feedback.log)
            assertTrue("select" in feedback.log)
        }

    @Test
    fun `l indice montre une case sans jouer et compte`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Table(TableSetup(Opponent.SEYDOU, starter = Starter.ME), 3), repo)
            send(c, GameEvent.HintClicked)
            assertNotNull(c.state.value.hint)
            assertEquals(24, c.state.value.position.hand0 + c.state.value.position.hand1)
            assertEquals(
                1,
                repo.progress.value.table
                    ?.run
                    ?.hints,
            )
            assertTrue("hint" in feedback.log)
        }

    @Test
    fun `pause et reprise`() =
        runTest {
            val c = controller(GameMode.Challenge(1))
            send(c, GameEvent.PauseClicked)
            assertEquals(Overlay.Pause, c.state.value.overlay)
            send(c, GameEvent.CellTapped(c(4, 3)))
            assertEquals(-1, c.state.value.selected)
            send(c, GameEvent.ResumeClicked, GameEvent.NextClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
        }

    @Test
    fun `a deux sur le meme ecran chacun pose a son tour`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Table(TableSetup(duo = true, starter = Starter.ME), 4), repo)
            assertNull(c.state.value.rival)
            send(c, GameEvent.CellTapped(0))
            assertEquals(1, c.state.value.position.turn)
            assertTrue(c.state.value.myTurn)
            send(c, GameEvent.CellTapped(29))
            assertEquals(0, c.state.value.position.turn)
            send(c, GameEvent.UndoClicked)
            assertEquals(1, c.state.value.position.turn)
            assertEquals(
                1,
                repo.progress.value.table
                    ?.run
                    ?.moves
                    ?.size,
            )
        }

    @Test
    fun `le probleme du jour gagne fait avancer la serie`() =
        runTest {
            val repo = FakeProgressRepository()
            val day = 20_001L
            val c = controller(GameMode.Daily(day), repo)
            val config = Daily.config(day)
            var guard = 0
            while (c.state.value.overlay == Overlay.None && guard++ < 10) {
                val s = c.state.value
                val move = Solver.of(config.goal!!).winningMoves(s.position, s.movesLeft!!).first()
                perform(c, move)
            }
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(1, won.streak)
            assertEquals(day, repo.progress.value.daily.lastWin)
        }

    @Test
    fun `une partie complete contre issa se gagne en jouant bien`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 5, stars = List(4) { 3 }))
            val c = controller(GameMode.Challenge(5), repo)
            assertEquals(Lesson.FULL_GAME, c.state.value.lesson)
            var guard = 0
            while (c.state.value.overlay == Overlay.None && guard++ < 200) {
                val move = Search(3, 20_000).best(c.state.value.position)!!.move
                perform(c, move)
            }
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertTrue(!won.puzzle)
            assertTrue(won.piecesLeft >= 3)
            assertEquals(6, repo.progress.value.level)
        }

    @Test
    fun `l animation retarde la fenetre de fin`() =
        runTest {
            val c = controller(GameMode.Challenge(1), timing = Timing())
            c.onEvent(GameEvent.Dragged(c(4, 3), c(3, 3)))
            runCurrent()
            assertEquals(Overlay.None, c.state.value.overlay)
            assertTrue(c.scene.animating(currentTime))
            settle()
            assertIs<Overlay.Won>(c.state.value.overlay)
        }
}
