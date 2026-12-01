package dev.kevin.kevdara.presentation.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Progress
import dev.kevin.kevdara.domain.model.Starter
import dev.kevin.kevdara.domain.model.TableSetup
import dev.kevin.kevdara.domain.usecase.NewSeedUseCase
import dev.kevin.kevdara.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevdara.domain.usecase.SaveSetupUseCase
import dev.kevin.kevdara.game.GameMode
import dev.kevin.kevdara.presentation.navigation.AppNavigator
import dev.kevin.kevdara.presentation.navigation.Route
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class SetupUiState(
    val setup: TableSetup,
    /** Une partie libre de ce genre (seul ou à deux) est en cours : on peut la reprendre. */
    val canResume: Boolean = false,
    /** Parties libres gagnées et jouées contre les adversaires. */
    val wins: Int = 0,
    val played: Int = 0,
    /** Victoires contre chaque adversaire, dans l'ordre de [Opponent.entries]. */
    val beaten: List<Int> = emptyList(),
)

sealed interface SetupEvent {
    data class OpponentChosen(
        val opponent: Opponent,
    ) : SetupEvent

    data class StarterChosen(
        val starter: Starter,
    ) : SetupEvent

    data object PlayClicked : SetupEvent

    data object ResumeClicked : SetupEvent

    data object BackClicked : SetupEvent
}

/** La partie libre : l'adversaire (seul) et qui commence ; à deux, seulement qui commence. */
class SetupViewModel(
    private val duo: Boolean,
    observeProgress: ObserveProgressUseCase,
    private val saveSetup: SaveSetupUseCase,
    private val newSeed: NewSeedUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val progress = observeProgress()

    val state: StateFlow<SetupUiState> =
        progress
            .map(::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(progress.value))

    fun onEvent(event: SetupEvent) {
        val setup = state.value.setup
        when (event) {
            is SetupEvent.OpponentChosen -> saveSetup(setup.copy(opponent = event.opponent))
            is SetupEvent.StarterChosen -> saveSetup(setup.copy(starter = event.starter))
            SetupEvent.PlayClicked -> navigator.replace(Route.Game(GameMode.Table(setup, newSeed())))
            SetupEvent.ResumeClicked ->
                progress.value.table?.takeIf { it.setup.duo == duo }?.let {
                    navigator.replace(Route.Game(GameMode.Table(it.setup, it.seed)))
                }
            SetupEvent.BackClicked -> navigator.back()
        }
    }

    private fun toUiState(p: Progress): SetupUiState =
        SetupUiState(
            setup = if (duo) p.duo else p.solo,
            canResume = p.table?.setup?.duo == duo,
            wins = p.tableWins,
            played = p.tablePlayed,
            beaten = p.beaten,
        )
}
