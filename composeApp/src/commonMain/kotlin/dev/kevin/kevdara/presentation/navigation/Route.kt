package dev.kevin.kevdara.presentation.navigation

import dev.kevin.kevdara.game.GameMode

/** Les écrans du jeu. */
sealed interface Route {
    data object Home : Route

    data class Game(
        val mode: GameMode,
    ) : Route

    /** Réglage d'une partie libre, seul contre les adversaires ou à deux sur le même écran. */
    data class Setup(
        val duo: Boolean,
    ) : Route

    data object Settings : Route

    data object Album : Route
}

/** Une entrée de la pile : un écran et son identifiant unique (durée de vie de ses ViewModels). */
data class Entry(
    val id: Long,
    val route: Route,
)
