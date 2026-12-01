package dev.kevin.kevdara.domain

import dev.kevin.kevdara.FakeProgressRepository
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Progress
import dev.kevin.kevdara.domain.model.SavedTable
import dev.kevin.kevdara.domain.model.Starter
import dev.kevin.kevdara.domain.model.TableSetup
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UseCasesTest {
    private val repo = FakeProgressRepository()
    private val progress get() = ObserveProgressUseCase(repo)().value

    @Test
    fun `la partie en cours est gardee puis effacee`() {
        val save = SaveRunUseCase(repo)
        assertTrue(save(SavedRun(listOf(1, 2))))
        assertEquals(SavedRun(listOf(1, 2)), progress.run)
        save(SavedRun(emptyList()))
        assertNull(progress.run)
        save(SavedRun(emptyList(), hints = 3))
        assertEquals(3, progress.run?.hints)
        save(SavedRun(emptyList(), undos = 1))
        assertEquals(1, progress.run?.undos)
        save(null)
        assertNull(progress.run)
    }

    @Test
    fun `la partie du jour et la partie libre sont gardees a part`() {
        SaveDailyRunUseCase(repo)(20_000, SavedRun(listOf(4)))
        assertEquals(20_000, progress.daily.runDay)
        assertEquals(SavedRun(listOf(4)), progress.daily.run)
        val table = SavedTable(TableSetup(), 7, SavedRun(listOf(3)))
        SaveTableUseCase(repo)(table)
        assertEquals(table, progress.table)
        SaveTableUseCase(repo)(table.copy(run = SavedRun()))
        assertNull(progress.table)
    }

    @Test
    fun `une victoire ouvre le defi suivant une seule fois`() {
        val win = RecordWinUseCase(repo)
        SaveRunUseCase(repo)(SavedRun(listOf(1)))
        win(1, 3)
        assertEquals(2, progress.level)
        assertEquals(listOf(3), progress.stars)
        assertNull(progress.run)
        win(1, 3)
        assertEquals(2, progress.level)
        win(2, 9)
        assertEquals(listOf(3, 3), progress.stars)
    }

    @Test
    fun `la serie du jour avance une fois par jour`() {
        val daily = RecordDailyWinUseCase(repo)
        daily(100)
        daily(100)
        daily(101)
        assertEquals(2, progress.daily.streak)
        daily(105)
        assertEquals(1, progress.daily.streak)
        assertEquals(2, progress.daily.bestStreak)
        assertEquals(105, progress.daily.lastWin)
    }

    @Test
    fun `les parties libres comptent les victoires par adversaire`() {
        val record = RecordTableUseCase(repo)
        SaveTableUseCase(repo)(SavedTable(TableSetup(), 7, SavedRun(listOf(3))))
        record(Opponent.SEYDOU, true)
        record(Opponent.SEYDOU, false)
        record(Opponent.ISSA, true)
        assertEquals(listOf(1, 0, 1, 0), progress.beaten)
        assertEquals(3, progress.tablePlayed)
        assertEquals(2, progress.tableWins)
        assertNull(progress.table)
    }

    @Test
    fun `reglages de partie libre plateau et options`() {
        SaveSetupUseCase(repo)(TableSetup(Opponent.MARIAMA, starter = Starter.ME))
        SaveSetupUseCase(repo)(TableSetup(duo = true, starter = Starter.THEM))
        assertEquals(Opponent.MARIAMA, progress.solo.opponent)
        assertEquals(Starter.THEM, progress.duo.starter)
        assertTrue(ChooseBoardUseCase(repo)(0))
        ChooseBoardUseCase(repo)(3)
        assertEquals(0, progress.board)
        repo.update { it.copy(level = 31) }
        ChooseBoardUseCase(repo)(3)
        assertEquals(3, progress.board)
        UpdateSettingsUseCase(repo).invoke { it.copy(haptics = false) }
        assertFalse(progress.settings.haptics)
    }

    @Test
    fun `tout effacer garde les reglages`() {
        UpdateSettingsUseCase(repo).invoke { it.copy(music = 0.1) }
        RecordWinUseCase(repo)(1, 2)
        ResetProgressUseCase(repo)()
        assertEquals(1, progress.level)
        assertEquals(0.1, progress.settings.music)
        assertEquals(Progress().stars, progress.stars)
    }

    @Test
    fun `le jour et la graine viennent des horloges`() {
        assertEquals(42L, TodayUseCase { 42L }())
        assertEquals(1_234L, NewSeedUseCase { 5_000_001_234L }())
    }
}
