package dev.kevin.kevdara

import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Outcome
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.model.Progress
import dev.kevin.kevdara.domain.repository.ProgressRepository
import dev.kevin.kevdara.domain.rules.Rules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Progression en mémoire pour les tests ; [fail] simule un stockage plein. */
class FakeProgressRepository(
    start: Progress = Progress(),
    var fail: Boolean = false,
) : ProgressRepository {
    private val state = MutableStateFlow(start)
    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.value = transform(state.value).let { it.copy(writes = it.writes + 1) }
        return !fail
    }

    override fun reset() {
        state.value = Progress()
    }
}

/** Raccourci : la case de la rangée [row] (0 en haut) et de la colonne [col]. */
fun c(
    row: Int,
    col: Int,
): Int = Board.cell(row, col)

fun Position.done(move: Move): Outcome.Done = Rules.apply(this, move) as Outcome.Done

fun Position.then(move: Move): Position = done(move).position
