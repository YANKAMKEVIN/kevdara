package dev.kevin.kevdara.game

import dev.kevin.kevdara.domain.ai.Advisor
import dev.kevin.kevdara.domain.ai.Brains
import dev.kevin.kevdara.domain.campaign.Campaign
import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.GoalKind
import dev.kevin.kevdara.domain.model.MatchConfig
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.MoveEvent
import dev.kevin.kevdara.domain.model.Outcome
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.model.Refusal
import dev.kevin.kevdara.domain.model.Seat
import dev.kevin.kevdara.domain.rules.Rules
import dev.kevin.kevdara.domain.session.SavedRun
import dev.kevin.kevdara.domain.session.Session
import dev.kevin.kevdara.domain.solver.Defense
import dev.kevin.kevdara.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevdara.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevdara.domain.usecase.RecordTableUseCase
import dev.kevin.kevdara.domain.usecase.RecordWinUseCase
import dev.kevin.kevdara.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevdara.domain.usecase.SaveRunUseCase
import dev.kevin.kevdara.domain.usecase.SaveTableUseCase
import dev.kevin.kevdara.scene.BoardScene
import dev.kevin.kevdara.scene.Cue
import dev.kevin.kevdara.scene.Timing
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** La progression vue d'une partie : garder la partie en cours, enregistrer son issue. */
class GameStore(
    val observeProgress: ObserveProgressUseCase,
    val saveRun: SaveRunUseCase,
    val saveDailyRun: SaveDailyRunUseCase,
    val saveTable: SaveTableUseCase,
    val recordWin: RecordWinUseCase,
    val recordDailyWin: RecordDailyWinUseCase,
    val recordTable: RecordTableUseCase,
)

/** Ce dont une partie a besoin, fourni par l'appli. */
class GameDeps(
    val store: GameStore,
    val feedback: BoardFeedback,
    val timing: Timing,
    /** Horloge monotone en millisecondes, partagée avec l'écran qui dessine la scène. */
    val clock: () -> Long,
    /** Fil de calcul de l'adversaire et des indices (jamais le fil de l'écran). */
    val compute: CoroutineDispatcher,
    /** Temps de calcul maximal d'un adversaire, en millisecondes. */
    val thinkLimitMs: Long = THINK_LIMIT_MS,
) {
    companion object {
        const val THINK_LIMIT_MS = 1_500L
    }
}

/**
 * Le déroulé d'une partie, en Kotlin pur : il applique les gestes du joueur aux règles, fait réfléchir
 * l'adversaire hors du fil de l'écran (avec une limite de temps), programme la scène animée et les
 * sons, sauvegarde à chaque coup, montre la main fantôme des leçons et présente l'issue une fois les
 * animations finies.
 */
class GameController(
    val mode: GameMode,
    private val deps: GameDeps,
    private val scope: CoroutineScope,
) {
    private val setup = ModeSetup.of(mode, deps.store.observeProgress().value)
    private val config: MatchConfig = setup.config
    private var session = Session(config, setup.saved ?: SavedRun())
    val scene = BoardScene(deps.timing)
    private val conclusion = Conclusion(mode, deps)
    private val mutable: MutableStateFlow<GameUiState>
    private var refusals = 0
    private var bot: Job? = null
    private var helper: Job? = null
    private var selected = -1
    private var pending: Pending? = null

    val state: StateFlow<GameUiState>

    init {
        val first =
            GameUiState(
                mode = mode,
                position = session.position,
                rival = config.rival,
                goal = config.goal,
                seed = config.seed,
                lesson = setup.tutorial?.lesson,
                upcoming = (mode as? GameMode.Challenge)?.let { Campaign.upcoming(it.number) },
            )
        mutable = MutableStateFlow(snapshot(first))
        state = mutable.asStateFlow()
        pump()
    }

    fun onEvent(event: GameEvent) {
        val free = state.value.overlay == Overlay.None
        when (event) {
            is GameEvent.CellTapped -> if (free) tap(event.cell)
            is GameEvent.Dragged -> if (free) drag(event.from, event.to)
            GameEvent.HintClicked -> if (free) hint()
            GameEvent.UndoClicked -> if (free) undo()
            GameEvent.RestartClicked -> restart()
            GameEvent.PauseClicked -> if (free) mutable.update { it.copy(overlay = Overlay.Pause) }
            GameEvent.ResumeClicked -> if (state.value.overlay == Overlay.Pause) mutable.update { it.copy(overlay = Overlay.None) }
            else -> Unit
        }
    }

    private fun tap(cell: Int) {
        if (!session.isHumanTurn || cell !in 0 until Board.CELLS) return
        val p = session.position
        val waiting = pending
        if (waiting != null) {
            when (cell) {
                in waiting.prey -> commit(Move.step(waiting.from, waiting.to, cell))
                waiting.to -> cancelPending()
                else -> refuse(Refusal.CAPTURE_REQUIRED, waiting.to)
            }
            return
        }
        if (p.placing) {
            commit(Move.place(cell))
            return
        }
        val owner = p.owner(cell)
        when {
            owner == p.turn -> select(cell)
            selected >= 0 && cell in Rules.targets(p, selected) -> move(selected, cell)
            selected >= 0 && owner < 0 -> refuse(Refusal.NOT_ADJACENT, selected)
            owner >= 0 -> refuse(Refusal.NOT_YOURS, cell)
        }
    }

    private fun drag(
        from: Int,
        to: Int,
    ) {
        if (!session.isHumanTurn || pending != null) return
        val p = session.position
        if (p.placing || p.owner(from) != p.turn) {
            tap(to)
            return
        }
        when (to) {
            in Rules.targets(p, from) -> move(from, to)
            from -> select(from)
            else -> refuse(Refusal.NOT_ADJACENT, from)
        }
    }

    private fun select(cell: Int) {
        val p = session.position
        if (Rules.targets(p, cell).isEmpty()) {
            refuse(Refusal.STUCK, cell)
            return
        }
        selected = if (selected == cell) -1 else cell
        deps.feedback.select()
        mutable.update { snapshot(it).copy(refused = null) }
    }

    /** Un déplacement : il part tout de suite, ou glisse puis attend le choix du pion à prendre. */
    private fun move(
        from: Int,
        to: Int,
    ) {
        val p = session.position
        if (!Rules.closesLine(p, from, to)) {
            commit(Move.step(from, to))
            return
        }
        val prey = Board.cells(p.stones(1 - p.turn))
        // Quand le choix ne change rien (toute prise gagne, ou toute prise atteint le but), la prise se fait seule.
        val anyWins = p.count(1 - p.turn) - 1 < Board.MIN_PIECES
        val anyReaches = config.goal?.kind == GoalKind.CAPTURE && p.turn == 0
        if (anyWins || anyReaches) {
            commit(Move.step(from, to, prey.first()))
            return
        }
        pending = Pending(from, to, prey)
        selected = -1
        scene.slide(from, to, deps.clock())
        deps.feedback.select()
        mutable.update { snapshot(it).copy(refused = null, hint = null) }
    }

    private fun cancelPending() {
        val waiting = pending ?: return
        pending = null
        scene.slide(waiting.to, waiting.from, deps.clock())
        mutable.update { snapshot(it) }
    }

    private fun commit(move: Move) {
        val wasPending = pending != null
        val taken = listOf(session.captures(0), session.captures(1))
        when (val outcome = session.play(move)) {
            is Outcome.Refused -> refuse(outcome.reason, if (move.isPlacement) move.to else move.from)
            is Outcome.Done -> {
                val events = if (wasPending) outcome.events.filterNot { it is MoveEvent.Moved } else outcome.events
                cues(scene.apply(events, deps.clock(), taken))
                selected = -1
                pending = null
                save()
                mutable.update { snapshot(it).copy(hint = null, refused = null) }
                pump()
            }
        }
    }

    private fun refuse(
        reason: Refusal,
        cell: Int,
    ) {
        scene.shake(cell, deps.clock())
        deps.feedback.refused()
        mutable.update { snapshot(it).copy(refused = Refused(reason, cell, ++refusals)) }
    }

    /** Enchaîne : issue de la partie, ou réflexion de l'adversaire, ou main au joueur. */
    private fun pump() {
        if (session.isOver) {
            bot?.cancel()
            mutable.update { snapshot(it).copy(thinking = false) }
            conclusion.present(scope, session, scene.settleAt) { overlay -> mutable.update { it.copy(overlay = overlay) } }
            return
        }
        if (session.seat is Seat.Bot) think() else mutable.update { snapshot(it).copy(thinking = false) }
    }

    private fun think() {
        bot?.cancel()
        mutable.update { snapshot(it).copy(thinking = true) }
        val current = session
        bot =
            scope.launch {
                val wait = (scene.busyUntil - deps.clock()).coerceAtLeast(0) + deps.timing.thinkMs
                delay(wait.coerceAtMost(MAX_WAIT))
                val position = current.position
                val ply = current.moves.size
                val left = current.movesLeft ?: 0
                val move = withContext(deps.compute) { decide(position, ply, left) }
                if (move == null || current !== session || current.position != position) return@launch
                val taken = listOf(current.captures(0), current.captures(1))
                val outcome = current.play(move) as? Outcome.Done ?: return@launch
                cues(scene.apply(outcome.events, deps.clock(), taken))
                save()
                mutable.update { snapshot(it).copy(thinking = false) }
                pump()
            }
    }

    /** Le coup de l'adversaire (calculé hors du fil de l'écran). */
    private fun decide(
        p: Position,
        ply: Int,
        movesLeft: Int,
    ): Move? {
        val goal = config.goal
        if (goal != null) return Defense.reply(p, goal, movesLeft)
        val opponent = config.rival ?: return Rules.moves(p).firstOrNull()
        val deadline = deps.clock() + deps.thinkLimitMs
        return Brains.decide(p, opponent, config.seed, ply) { deps.clock() > deadline }
    }

    private fun hint() {
        if (!session.isHumanTurn) return
        deps.feedback.hint()
        session.useHint()
        save()
        val p = session.position
        val left = session.movesLeft ?: 0
        helper?.cancel()
        helper =
            scope.launch {
                val advice = withContext(deps.compute) { Advisor.advise(p, config.goal, left) }
                if (session.position == p) mutable.update { snapshot(it).copy(hint = advice, refused = null) }
            }
    }

    private fun undo() {
        bot?.cancel()
        pending = null
        selected = -1
        if (!session.undo()) {
            mutable.update { snapshot(it) }
            return
        }
        scene.reset()
        save()
        mutable.update { snapshot(it).copy(hint = null, refused = null) }
        pump()
    }

    private fun restart() {
        bot?.cancel()
        helper?.cancel()
        conclusion.cancel()
        session = Session(config)
        pending = null
        selected = -1
        scene.reset()
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null, refused = null) }
        pump()
    }

    private fun cues(list: List<Cue>) {
        if (list.isEmpty()) return
        scope.launch {
            for (cue in list) {
                delay((cue.at - deps.clock()).coerceIn(0, MAX_WAIT))
                deps.feedback.cue(cue.kind)
            }
        }
    }

    private fun save() = conclusion.save(session)

    private fun snapshot(previous: GameUiState): GameUiState {
        val p = session.position
        val myTurn = session.isHumanTurn
        val waiting = pending
        val next =
            previous.copy(
                position = waiting?.let { Rules.slide(p, it.from, it.to) } ?: p,
                movesLeft = session.movesLeft,
                myTurn = myTurn,
                selected = selected,
                targets = if (myTurn && selected >= 0) Rules.targets(p, selected) else emptyList(),
                forbidden = if (myTurn && p.placing) Rules.forbidden(p) else emptyList(),
                pending = waiting,
                lastMove = session.lastMove,
                taken = listOf(session.captures(0), session.captures(1)),
                canUndo = myTurn && session.canUndo,
            )
        val pointer = if (myTurn && next.overlay == Overlay.None) Tutor.pointer(setup.tutorial, session, waiting) else null
        return next.copy(pointer = pointer)
    }

    private companion object {
        const val MAX_WAIT = 5_000L
    }
}
