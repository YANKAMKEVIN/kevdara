package dev.kevin.kevdara.game

import dev.kevin.kevdara.domain.campaign.Campaign
import dev.kevin.kevdara.domain.campaign.Daily
import dev.kevin.kevdara.domain.campaign.FreeTable
import dev.kevin.kevdara.domain.campaign.Tutorial
import dev.kevin.kevdara.domain.model.MatchConfig
import dev.kevin.kevdara.domain.model.Progress
import dev.kevin.kevdara.domain.model.SavedTable
import dev.kevin.kevdara.domain.session.SavedRun

/** Ce qu'il faut pour lancer une partie : sa configuration, la partie gardée et la leçon éventuelle. */
data class ModeSetup(
    val config: MatchConfig,
    val saved: SavedRun?,
    val tutorial: Tutorial? = null,
) {
    companion object {
        fun of(
            mode: GameMode,
            progress: Progress,
        ): ModeSetup =
            when (mode) {
                is GameMode.Challenge -> {
                    val challenge = Campaign.challenge(mode.number)
                    ModeSetup(challenge.config, progress.run.takeIf { mode.number == progress.level }, challenge.tutorial)
                }
                is GameMode.Daily -> ModeSetup(Daily.config(mode.day), progress.daily.run.takeIf { progress.daily.runDay == mode.day })
                is GameMode.Table -> {
                    val saved = progress.table?.takeIf { it.setup == mode.setup && it.seed == mode.seed }
                    ModeSetup(FreeTable.config(mode.setup, mode.seed), saved?.run)
                }
            }

        /** Ce qu'il faut garder d'une partie libre en cours. */
        fun table(
            mode: GameMode.Table,
            run: SavedRun?,
        ): SavedTable? = run?.let { SavedTable(mode.setup, mode.seed, it) }
    }
}
