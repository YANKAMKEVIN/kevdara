package dev.kevin.kevdara.presentation

import dev.kevin.kevdara.domain.campaign.Campaign
import dev.kevin.kevdara.domain.campaign.Feature
import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.DailyProgress
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Progress
import dev.kevin.kevdara.domain.model.SavedTable
import dev.kevin.kevdara.domain.model.Starter
import dev.kevin.kevdara.domain.model.TableSetup
import dev.kevin.kevdara.domain.repository.Calendar
import dev.kevin.kevdara.domain.session.SavedRun
import dev.kevin.kevdara.domain.usecase.ChooseBoardUseCase
import dev.kevin.kevdara.domain.usecase.NewSeedUseCase
import dev.kevin.kevdara.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevdara.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevdara.domain.usecase.RecordTableUseCase
import dev.kevin.kevdara.domain.usecase.RecordWinUseCase
import dev.kevin.kevdara.domain.usecase.ResetProgressUseCase
import dev.kevin.kevdara.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevdara.domain.usecase.SaveRunUseCase
import dev.kevin.kevdara.domain.usecase.SaveSetupUseCase
import dev.kevin.kevdara.domain.usecase.SaveTableUseCase
import dev.kevin.kevdara.domain.usecase.TodayUseCase
import dev.kevin.kevdara.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevdara.game.GameDeps
import dev.kevin.kevdara.game.GameEvent
import dev.kevin.kevdara.game.GameMode
import dev.kevin.kevdara.game.GameStore
import dev.kevin.kevdara.game.Overlay
import dev.kevin.kevdara.presentation.album.AlbumViewModel
import dev.kevin.kevdara.presentation.feedback.Sounds
import dev.kevin.kevdara.presentation.game.GameViewModel
import dev.kevin.kevdara.presentation.home.HomeEvent
import dev.kevin.kevdara.presentation.home.HomeViewModel
import dev.kevin.kevdara.presentation.navigation.AppNavigator
import dev.kevin.kevdara.presentation.navigation.Route
import dev.kevin.kevdara.presentation.settings.SettingsEvent
import dev.kevin.kevdara.presentation.settings.SettingsViewModel
import dev.kevin.kevdara.presentation.setup.SetupEvent
import dev.kevin.kevdara.presentation.setup.SetupViewModel
import dev.kevin.kevdara.scene.Timing
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ViewModelsTest {
    private val day = 20_000L
    private val calendar = Calendar { day }
    private val navigator = AppNavigator()
    private val config = AppConfig(fast = true, version = "1.2.3")
    private val seeds = NewSeedUseCase { 4_242L }

    private fun c(
        row: Int,
        col: Int,
    ) = Board.cell(row, col)

    private fun home(repo: FakeProgressRepository) = HomeViewModel(ObserveProgressUseCase(repo), TodayUseCase(calendar), navigator, config)

    private fun game(
        repo: FakeProgressRepository,
        mode: GameMode,
        sounds: RecordingSounds = RecordingSounds(),
    ): GameViewModel {
        val feedback = feedbackFor(repo, sounds)
        val clock = GameClock()
        val store =
            GameStore(
                ObserveProgressUseCase(repo),
                SaveRunUseCase(repo),
                SaveDailyRunUseCase(repo),
                SaveTableUseCase(repo),
                RecordWinUseCase(repo),
                RecordDailyWinUseCase(repo),
                RecordTableUseCase(repo),
            )
        val deps = GameDeps(store, feedback, Timing.INSTANT, clock::now, Dispatchers.Unconfined)
        return GameViewModel(mode, deps, navigator, feedback, clock, seeds)
    }

    private fun setup(
        repo: FakeProgressRepository,
        duo: Boolean,
    ) = SetupViewModel(duo, ObserveProgressUseCase(repo), SaveSetupUseCase(repo), seeds, navigator)

    @Test
    fun `l'accueil d'un nouveau joueur propose le defi 1 - annonce les problemes en deux coups et ferme le defi du jour`() =
        withMain {
            val vm = home(FakeProgressRepository())
            val s = vm.state.value
            assertEquals(1, s.level)
            assertEquals(0, s.stage)
            assertFalse(s.inProgress)
            assertFalse(s.dailyOpen)
            assertEquals(Feature.TWO_MOVES, s.nextFeature)
            assertEquals(Campaign.STAGE, s.toChest)
            assertEquals("1.2.3", s.version)
            vm.onEvent(HomeEvent.DailyClicked)
            assertEquals(Route.Home, navigator.current)
            vm.onEvent(HomeEvent.PlayClicked)
            assertEquals(Route.Game(GameMode.Challenge(1)), navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.FreeClicked)
            assertEquals(Route.Setup(duo = false), navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.DuoClicked)
            assertEquals(Route.Setup(duo = true), navigator.current)
        }

    @Test
    fun `l'accueil suit la progression - partie en cours - etoiles - coffre - nouveaute qui vient et serie`() =
        withMain {
            val repo =
                FakeProgressRepository(
                    Progress(
                        level = 14,
                        stars = List(13) { 2 },
                        run = SavedRun(listOf(Move.place(0).code)),
                        daily = DailyProgress(lastWin = day - 1, streak = 4, bestStreak = 6),
                    ),
                )
            val vm = home(repo)
            val s = vm.state.value
            assertEquals(14, s.level)
            assertEquals(1, s.stage)
            assertTrue(s.inProgress)
            assertEquals(26, s.stars)
            assertEquals(7, s.toChest)
            assertEquals(Feature.AWA, s.nextFeature)
            assertTrue(s.dailyOpen)
            assertFalse(s.dailyDone)
            assertEquals(4, s.streak)
            vm.onEvent(HomeEvent.DailyClicked)
            assertEquals(Route.Game(GameMode.Daily(day)), navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.AlbumClicked)
            assertEquals(Route.Album, navigator.current)
            navigator.home()
            vm.onEvent(HomeEvent.SettingsClicked)
            assertEquals(Route.Settings, navigator.current)
        }

    @Test
    fun `une serie interrompue retombe a zero et le defi du jour gagne se ferme`() =
        withMain {
            val broken = home(FakeProgressRepository(Progress(level = 12, daily = DailyProgress(lastWin = day - 3, streak = 5))))
            assertEquals(0, broken.state.value.streak)
            val done = home(FakeProgressRepository(Progress(level = 12, daily = DailyProgress(lastWin = day, streak = 5))))
            assertTrue(done.state.value.dailyDone)
            assertEquals(5, done.state.value.streak)
        }

    @Test
    fun `les reglages s'ecrivent tout de suite et l'effacement demande deux touchers`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 8, stars = List(7) { 3 }))
            navigator.open(Route.Settings)
            val vm =
                SettingsViewModel(ObserveProgressUseCase(repo), UpdateSettingsUseCase(repo), ResetProgressUseCase(repo), navigator, config)
            vm.onEvent(SettingsEvent.MusicChanged(0.2f))
            vm.onEvent(SettingsEvent.SfxChanged(7f))
            vm.onEvent(SettingsEvent.HapticsToggled)
            assertEquals(0.2f, vm.state.value.music)
            assertEquals(1f, vm.state.value.sfx)
            assertFalse(vm.state.value.haptics)
            vm.onEvent(SettingsEvent.ResetClicked)
            assertTrue(vm.state.value.isResetArmed)
            assertEquals(8, repo.progress.value.level)
            vm.onEvent(SettingsEvent.ResetClicked)
            assertFalse(vm.state.value.isResetArmed)
            assertEquals(1, repo.progress.value.level)
            assertFalse(repo.progress.value.settings.haptics)
            vm.onEvent(SettingsEvent.BackClicked)
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `le carnet tamponne les etapes finies - ouvre les plateaux gagnes et compte les parties libres`() =
        withMain {
            val repo =
                FakeProgressRepository(
                    Progress(
                        level = 14,
                        stars = List(13) { 3 },
                        daily = DailyProgress(bestStreak = 6),
                        beaten = listOf(2, 0, 0, 0),
                        tablePlayed = 5,
                    ),
                )
            navigator.open(Route.Album)
            val vm = AlbumViewModel(ObserveProgressUseCase(repo), ChooseBoardUseCase(repo), navigator)
            val s = vm.state.value
            assertEquals(Campaign.STAGES, s.stages.size)
            assertTrue(s.stages[0].stamped)
            assertEquals(30, s.stages[0].stars)
            assertEquals(3, s.stages[1].won)
            assertTrue(s.stages[1].current)
            assertFalse(s.stages[1].stamped)
            assertEquals(0, s.stages[2].won)
            assertEquals(39, s.stars)
            assertEquals(6, s.bestStreak)
            assertEquals(0, s.beyond)
            assertEquals(2, s.boardsOpen)
            assertEquals(2 to 5, s.tableWins to s.tablePlayed)
            assertTrue(vm.onBoardChosen(1))
            assertEquals(1, vm.state.value.board)
            vm.onBoardChosen(5)
            assertEquals(1, vm.state.value.board)
            vm.onBack()
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `apres la campagne le carnet compte les defis en plus`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 64, stars = List(63) { 1 }))
            val s = AlbumViewModel(ObserveProgressUseCase(repo), ChooseBoardUseCase(repo), navigator).state.value
            assertTrue(s.stages.all { it.stamped && !it.current })
            assertEquals(3, s.beyond)
            assertEquals(Campaign.STAGES + 1, s.boardsOpen)
        }

    @Test
    fun `gagner le defi 1 d'un glisse - puis suivant ouvre le defi 2 a la place`() =
        withMain {
            val repo = FakeProgressRepository()
            val sounds = RecordingSounds()
            navigator.open(Route.Game(GameMode.Challenge(1)))
            val vm = game(repo, GameMode.Challenge(1), sounds)
            assertTrue(vm.now() >= 0)
            assertEquals(0, vm.board)
            vm.onEvent(GameEvent.Dragged(c(4, 3), c(3, 3)))
            val won = assertIs<Overlay.Won>(vm.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(2, repo.progress.value.level)
            vm.starShown(0)
            vm.chestShown()
            assertEquals(listOf(Sounds.star(0), Sounds.CHEST), sounds.played.takeLast(2))
            vm.onEvent(GameEvent.NextClicked)
            assertEquals(listOf(Route.Home, Route.Game(GameMode.Challenge(2))), navigator.entries.value.map { it.route })
        }

    @Test
    fun `le retour systeme ouvre la pause puis la referme et quitte une partie finie`() =
        withMain {
            val repo = FakeProgressRepository()
            navigator.open(Route.Game(GameMode.Challenge(1)))
            val vm = game(repo, GameMode.Challenge(1))
            vm.onBack()
            assertEquals(Overlay.Pause, vm.state.value.overlay)
            vm.onBack()
            assertEquals(Overlay.None, vm.state.value.overlay)
            vm.onEvent(GameEvent.Dragged(c(4, 3), c(3, 3)))
            vm.onBack()
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `toucher un pion le choisit et montre ses trous - l'indice explique sans jouer`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 2, stars = listOf(3)))
            val vm = game(repo, GameMode.Challenge(2))
            val before = vm.state.value.position
            vm.onEvent(GameEvent.CellTapped(c(4, 2)))
            assertEquals(c(4, 2), vm.state.value.selected)
            assertTrue(c(3, 2) in vm.state.value.targets)
            vm.onEvent(GameEvent.HintClicked)
            assertTrue(vm.state.value.hint != null)
            assertEquals(before, vm.state.value.position)
        }

    @Test
    fun `accueil depuis la pause et suite du defi du jour ramenent a l'accueil`() =
        withMain {
            val repo = FakeProgressRepository(Progress(level = 12))
            navigator.open(Route.Game(GameMode.Daily(day)))
            val vm = game(repo, GameMode.Daily(day))
            vm.onEvent(GameEvent.PauseClicked)
            vm.onEvent(GameEvent.HomeClicked)
            assertEquals(Route.Home, navigator.current)
            navigator.open(Route.Game(GameMode.Daily(day)))
            vm.onEvent(GameEvent.NextClicked)
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `la partie libre se regle - se lance et se reprend`() =
        withMain {
            val repo = FakeProgressRepository()
            navigator.open(Route.Setup(duo = false))
            val vm = setup(repo, duo = false)
            assertEquals(Opponent.AWA, vm.state.value.setup.opponent)
            vm.onEvent(SetupEvent.OpponentChosen(Opponent.SEYDOU))
            vm.onEvent(SetupEvent.StarterChosen(Starter.ME))
            val s = vm.state.value.setup
            assertEquals(Opponent.SEYDOU, s.opponent)
            assertEquals(Starter.ME, s.starter)
            assertEquals(s, repo.progress.value.solo)
            assertFalse(vm.state.value.canResume)
            vm.onEvent(SetupEvent.ResumeClicked)
            assertEquals(Route.Setup(duo = false), navigator.current)
            vm.onEvent(SetupEvent.PlayClicked)
            assertEquals(Route.Game(GameMode.Table(s, 4_242L)), navigator.current)
            repo.update { it.copy(table = SavedTable(s, 77L, SavedRun(listOf(Move.place(0).code)))) }
            navigator.home()
            navigator.open(Route.Setup(duo = false))
            assertTrue(vm.state.value.canResume)
            vm.onEvent(SetupEvent.ResumeClicked)
            assertEquals(Route.Game(GameMode.Table(s, 77L)), navigator.current)
            vm.onEvent(SetupEvent.BackClicked)
            assertEquals(Route.Home, navigator.current)
        }

    @Test
    fun `a deux - pas d'adversaire et la partie libre finie ramene a l'accueil`() =
        withMain {
            val repo = FakeProgressRepository()
            val vm = setup(repo, duo = true)
            assertTrue(vm.state.value.setup.duo)
            vm.onEvent(SetupEvent.StarterChosen(Starter.THEM))
            assertEquals(Starter.THEM, repo.progress.value.duo.starter)
            assertTrue(repo.progress.value.duo.duo)
            val table = game(repo, GameMode.Table(TableSetup.DUO, 9L))
            assertEquals(null, table.state.value.rival)
            assertTrue(table.state.value.myTurn)
            navigator.open(Route.Game(GameMode.Table(TableSetup.DUO, 9L)))
            table.onEvent(GameEvent.NextClicked)
            assertEquals(Route.Home, navigator.current)
        }
}
