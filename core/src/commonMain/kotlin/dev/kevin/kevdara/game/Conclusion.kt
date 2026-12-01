package dev.kevin.kevdara.game

import dev.kevin.kevdara.domain.campaign.Campaign
import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.session.Result
import dev.kevin.kevdara.domain.session.Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Sauvegarde et issue d'une partie : la partie en cours est gardée coup par coup selon le mode ; à la
 * fin, le résultat est enregistré tout de suite (rien ne se perd si l'appli se ferme), puis la
 * fenêtre de victoire ou d'échec s'ouvre quand le dernier pion a fini de bouger.
 */
internal class Conclusion(
    private val mode: GameMode,
    private val deps: GameDeps,
) {
    private var job: Job? = null
    private var recorded: Session? = null

    fun cancel() {
        job?.cancel()
    }

    fun save(session: Session) {
        val run = session.snapshot().takeIf { !session.isOver }
        when (mode) {
            is GameMode.Challenge -> deps.store.saveRun(run)
            is GameMode.Daily -> deps.store.saveDailyRun(mode.day, run)
            is GameMode.Table -> deps.store.saveTable(ModeSetup.table(mode, run))
        }
    }

    fun present(
        scope: CoroutineScope,
        session: Session,
        settleAt: Long,
        show: (Overlay) -> Unit,
    ) {
        val overlay = outcome(session)
        job?.cancel()
        job =
            scope.launch {
                delay((settleAt - deps.clock()).coerceIn(0, MAX_WAIT))
                if (overlay is Overlay.Won) deps.feedback.win() else deps.feedback.lose()
                show(overlay)
            }
    }

    /** Enregistre le résultat (une seule fois par partie) et prépare la fenêtre qui l'annonce. */
    private fun outcome(session: Session): Overlay {
        val first = recorded !== session
        recorded = session
        val config = session.config
        val seed = config.seed
        val result = session.result
        val camp = (result as? Result.Won)?.camp
        if (camp == null || camp == 1 && !config.duo) {
            if (first) lost()
            return Overlay.Lost(session.tip(), config.rival, result == Result.Draw, seed)
        }
        val clean = session.hints == 0 && session.undos == 0
        val left = session.position.count(camp)
        val stars =
            if (config.isPuzzle) {
                (MAX_STARS - (if (session.hints > 0) 1 else 0) - (if (session.undos > 0) 1 else 0)).coerceAtLeast(1)
            } else {
                1 + (if (clean) 1 else 0) + (if (left >= Board.PIECES / 2) 1 else 0)
            }
        val base =
            Overlay.Won(
                stars = stars,
                title = 0,
                toChest = 0,
                chest = -1,
                unlocks = null,
                streak = 0,
                camp = camp,
                puzzle = config.isPuzzle,
                moves = session.attackerMoves,
                piecesLeft = left,
                captures = session.captures(camp),
                hints = session.hints,
                undos = session.undos,
                seed = seed,
            )
        return when (mode) {
            is GameMode.Challenge -> challengeWon(mode.number, stars, first, base)
            is GameMode.Daily -> {
                if (first) deps.store.recordDailyWin(mode.day)
                base.copy(
                    title = ((mode.day % VICTORY_TITLES).toInt() + stars) % VICTORY_TITLES,
                    streak =
                        deps.store
                            .observeProgress()
                            .value.daily.streak,
                )
            }
            is GameMode.Table -> {
                if (first) {
                    if (mode.setup.duo) deps.store.saveTable(null) else deps.store.recordTable(mode.setup.opponent, true)
                }
                base.copy(title = (seed % VICTORY_TITLES).toInt())
            }
        }
    }

    /** Défi gagné : titre, coffre à venir et nouveauté qu'ouvre le défi suivant. */
    private fun challengeWon(
        n: Int,
        stars: Int,
        first: Boolean,
        base: Overlay.Won,
    ): Overlay.Won {
        if (first) deps.store.recordWin(n, stars)
        val onRoute = n <= Campaign.LEVELS
        return base.copy(
            title = (n * TITLE_STEP + stars) % VICTORY_TITLES,
            toChest = if (onRoute) Campaign.toNextChest(n) % Campaign.STAGE else 0,
            chest = if (onRoute && n % Campaign.STAGE == 0) n / Campaign.STAGE - 1 else -1,
            unlocks = Campaign.newFeatureAt(n + 1),
        )
    }

    private fun lost() {
        when (mode) {
            is GameMode.Challenge -> deps.store.saveRun(null)
            is GameMode.Daily -> deps.store.saveDailyRun(mode.day, null)
            is GameMode.Table ->
                if (mode.setup.duo) deps.store.saveTable(null) else deps.store.recordTable(mode.setup.opponent, false)
        }
    }

    companion object {
        /** Nombre de titres de victoire différents. */
        const val VICTORY_TITLES = 8
        private const val MAX_STARS = 3
        private const val TITLE_STEP = 3
        private const val MAX_WAIT = 10_000L
    }
}
