package dev.kevin.kevdara.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevdara.domain.usecase.NewSeedUseCase
import dev.kevin.kevdara.game.GameController
import dev.kevin.kevdara.game.GameDeps
import dev.kevin.kevdara.game.GameEvent
import dev.kevin.kevdara.game.GameMode
import dev.kevin.kevdara.game.GameUiState
import dev.kevin.kevdara.game.Overlay
import dev.kevin.kevdara.presentation.GameClock
import dev.kevin.kevdara.presentation.feedback.GameFeedback
import dev.kevin.kevdara.presentation.navigation.AppNavigator
import dev.kevin.kevdara.presentation.navigation.Route
import dev.kevin.kevdara.scene.BoardScene
import kotlinx.coroutines.flow.StateFlow

/** Une partie à l'écran : le déroulé vit dans [GameController] (Kotlin pur), ici la navigation. */
class GameViewModel(
    mode: GameMode,
    deps: GameDeps,
    private val navigator: AppNavigator,
    private val feedback: GameFeedback,
    private val clock: GameClock,
    private val newSeed: NewSeedUseCase,
) : ViewModel() {
    private val controller = GameController(mode, deps, viewModelScope)

    val state: StateFlow<GameUiState> = controller.state

    val scene: BoardScene get() = controller.scene

    /** Plateau choisi dans le carnet. */
    val board: Int =
        deps.store
            .observeProgress()
            .value.board

    fun now(): Long = clock.now()

    fun onEvent(event: GameEvent) {
        when (event) {
            GameEvent.NextClicked -> next()
            GameEvent.HomeClicked -> navigator.home()
            else -> controller.onEvent(event)
        }
    }

    /** Retour système : ouvre la pause, ou la referme ; ailleurs, retour à l'accueil. */
    fun onBack() {
        when (state.value.overlay) {
            Overlay.None -> controller.onEvent(GameEvent.PauseClicked)
            Overlay.Pause -> controller.onEvent(GameEvent.ResumeClicked)
            else -> navigator.home()
        }
    }

    fun starShown(index: Int) = feedback.star(index)

    fun chestShown() = feedback.chest()

    /** Après une victoire : défi suivant, nouvelle partie libre (même table), ou accueil après le défi du jour. */
    private fun next() {
        if (state.value.overlay !is Overlay.Won) {
            navigator.home()
            return
        }
        when (val mode = controller.mode) {
            is GameMode.Challenge -> navigator.replace(Route.Game(GameMode.Challenge(mode.number + 1)))
            is GameMode.Table -> navigator.replace(Route.Game(GameMode.Table(mode.setup, newSeed())))
            is GameMode.Daily -> navigator.home()
        }
    }
}
