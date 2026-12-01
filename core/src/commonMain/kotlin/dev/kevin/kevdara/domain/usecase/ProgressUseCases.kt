package dev.kevin.kevdara.domain.usecase

import dev.kevin.kevdara.domain.campaign.Daily
import dev.kevin.kevdara.domain.campaign.FreeTable
import dev.kevin.kevdara.domain.model.GameSettings
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Progress
import dev.kevin.kevdara.domain.model.SavedTable
import dev.kevin.kevdara.domain.model.TableSetup
import dev.kevin.kevdara.domain.repository.Calendar
import dev.kevin.kevdara.domain.repository.ProgressRepository
import dev.kevin.kevdara.domain.repository.WallClock
import dev.kevin.kevdara.domain.session.SavedRun
import kotlinx.coroutines.flow.StateFlow

class ObserveProgressUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(): StateFlow<Progress> = repository.progress
}

/** Une partie qui vaut d'être gardée : au moins un coup, un indice ou un retour. */
private fun SavedRun.worth(): Boolean = moves.isNotEmpty() || hints > 0 || undos > 0

/** Garde la partie en cours du défi de la campagne (`null` pour l'effacer). */
class SaveRunUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(run: SavedRun?): Boolean = repository.update { it.copy(run = run?.takeIf { r -> r.worth() }) }
}

/** Garde la partie en cours du problème du jour. */
class SaveDailyRunUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(
        day: Long,
        run: SavedRun?,
    ): Boolean = repository.update { it.copy(daily = it.daily.copy(runDay = day, run = run?.takeIf { r -> r.worth() })) }
}

/** Garde la partie libre en cours (`null` ou vide : effacée). */
class SaveTableUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(table: SavedTable?): Boolean = repository.update { it.copy(table = table?.takeIf { t -> t.run.worth() }) }
}

/** Victoire sur le défi [level] de la campagne : étoiles enregistrées, défi suivant ouvert. */
class RecordWinUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(
        level: Int,
        stars: Int,
    ): Boolean =
        repository.update { p ->
            if (level != p.level) p else p.copy(level = p.level + 1, stars = p.stars + stars.coerceIn(1, MAX_STARS), run = null)
        }

    private companion object {
        const val MAX_STARS = 3
    }
}

/** Victoire sur le problème du jour : la série avance (une fois par jour). */
class RecordDailyWinUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(day: Long): Boolean =
        repository.update { p ->
            val d = p.daily
            val streak = Daily.nextStreak(day, d.lastWin, d.streak)
            p.copy(daily = d.copy(run = null, runDay = day, lastWin = day, streak = streak, bestStreak = maxOf(d.bestStreak, streak)))
        }
}

/** Fin d'une partie libre contre [opponent] : comptée, gagnée ou non ; la partie en cours s'efface. */
class RecordTableUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(
        opponent: Opponent,
        won: Boolean,
    ): Boolean =
        repository.update { p ->
            val beaten = p.beaten.mapIndexed { i, n -> if (won && i == opponent.ordinal) n + 1 else n }
            p.copy(table = null, tablePlayed = p.tablePlayed + 1, beaten = beaten)
        }
}

/** Retient le réglage de la partie libre (seul ou à deux). */
class SaveSetupUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(setup: TableSetup): Boolean = repository.update { if (setup.duo) it.copy(duo = setup) else it.copy(solo = setup) }
}

/** Choisit le plateau, parmi ceux ouverts par les coffres. */
class ChooseBoardUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(board: Int): Boolean =
        repository.update { p -> if (board in 0 until FreeTable.boardsOpen(p.won)) p.copy(board = board) else p }
}

class UpdateSettingsUseCase(
    private val repository: ProgressRepository,
) {
    operator fun invoke(
        transform: (GameSettings) -> GameSettings,
    ): Boolean = repository.update { it.copy(settings = transform(it.settings)) }
}

class ResetProgressUseCase(
    private val repository: ProgressRepository,
) {
    /** Efface la progression mais garde les réglages. */
    operator fun invoke() {
        val settings = repository.progress.value.settings
        repository.reset()
        repository.update { it.copy(settings = settings) }
    }
}

class TodayUseCase(
    private val calendar: Calendar,
) {
    operator fun invoke(): Long = calendar.today()
}

/** Graine d'une nouvelle partie libre (affichée en fin de partie, elle permet de la rejouer). */
class NewSeedUseCase(
    private val clock: WallClock,
) {
    operator fun invoke(): Long = FreeTable.freshSeed(clock.millis())
}
