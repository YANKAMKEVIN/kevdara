package dev.kevin.kevdara.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.game.GameEvent
import dev.kevin.kevdara.game.GameUiState
import dev.kevin.kevdara.game.Overlay
import dev.kevin.kevdara.game.Pointer
import dev.kevin.kevdara.resources.Res
import dev.kevin.kevdara.resources.board_label
import dev.kevin.kevdara.resources.reserve_label
import dev.kevin.kevdara.scene.BoardGeometry
import dev.kevin.kevdara.scene.BoardScene
import dev.kevin.kevdara.scene.Pt
import dev.kevin.kevdara.ui.components.GhostHand
import dev.kevin.kevdara.ui.components.LocalAnimated
import dev.kevin.kevdara.ui.components.pulse
import dev.kevin.kevdara.ui.text.campName
import dev.kevin.kevdara.ui.text.cellLabel
import dev.kevin.kevdara.ui.theme.Dimens
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * Le plateau : dessiné d'après la scène à l'instant présent, il ne redessine en continu que pendant
 * qu'une animation court (ou qu'un repère bat) ; au repos, il ne coûte rien. On joue en touchant
 * (le pion, puis le trou) ou en faisant glisser le pion du doigt : le glissé est suivi par la boîte
 * qui contient les cibles, pour qu'il passe par-dessus elles. Chaque trou est aussi une cible d'une
 * case de côté (44 dp au moins), lisible par un lecteur d'écran.
 */
@Composable
fun BoardView(
    state: GameUiState,
    scene: BoardScene,
    now: () -> Long,
    board: Int,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animated = LocalAnimated.current
    var frame by remember { mutableLongStateOf(now()) }
    val beating = animated && state.beating()
    val beat by pulse(beating)
    LaunchedEffect(state.position, state.refused?.stamp, state.overlay, state.pending) {
        do {
            withFrameNanos { }
            frame = now()
        } while (scene.animating(frame))
    }
    val events by rememberUpdatedState(onEvent)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val g = remember(width, height) { BoardGeometry(width, height) }
        val paint = BoardPaint(board, beat)
        val boardLabel = stringResource(Res.string.board_label)
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(g) {
                    var start = Offset.Zero
                    var current = Offset.Zero
                    detectDragGestures(
                        onDragStart = {
                            start = it
                            current = it
                        },
                        onDrag = { change, _ -> current = change.position },
                        onDragEnd = {
                            val from = g.cellAt(start.x, start.y)
                            val to = g.cellAt(current.x, current.y)
                            if (from >= 0 && to >= 0 && from != to) events(GameEvent.Dragged(from, to))
                        },
                    )
                },
        ) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer()
                    .testTag("plateau")
                    .semantics { contentDescription = boardLabel },
            ) { drawDara(g, state, scene, frame, paint) }
            if (state.overlay == Overlay.None) Targets(g, state, onEvent)
            Reserves(g, state)
            GuideHand(g, state)
        }
    }
}

/** Chaque trou : une cible tactile (toucher un pion le choisit, toucher un trou y joue), dite au lecteur d'écran. */
@Composable
private fun Targets(
    g: BoardGeometry,
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val density = LocalDensity.current
    val side = with(density) { g.cell.toDp() }
    for (cell in 0 until Board.CELLS) {
        val c = g.center(cell)
        val interaction = remember(cell) { MutableInteractionSource() }
        val label = cellLabel(state, cell)
        Box(
            Modifier
                .offset { IntOffset((c.x - g.cell / 2).roundToInt(), (c.y - g.cell / 2).roundToInt()) }
                .size(side)
                .testTag("trou-$cell")
                .semantics { contentDescription = label }
                .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                    onEvent(GameEvent.CellTapped(cell))
                },
        )
    }
}

/** Les deux réserves, dites au lecteur d'écran : pions à poser et pions pris de chaque camp. */
@Composable
private fun Reserves(
    g: BoardGeometry,
    state: GameUiState,
) {
    val density = LocalDensity.current
    for (camp in 0..1) {
        val label =
            stringResource(
                Res.string.reserve_label,
                campName(camp, state),
                state.position.hand(camp),
                state.taken.getOrElse(camp) { 0 },
            )
        val top = g.trayY(camp) - g.tray / 2
        Box(
            Modifier
                .offset { IntOffset(g.left.roundToInt(), top.roundToInt()) }
                .size(with(density) { g.boardWidth.toDp() }, with(density) { g.tray.toDp() })
                .testTag(if (camp == 0) "reserve-bas" else "reserve-haut")
                .semantics { contentDescription = label },
        )
    }
}

/** La main fantôme des leçons : elle tapote le trou à toucher, ou fait le trajet du pion à faire glisser. */
@Composable
private fun GuideHand(
    g: BoardGeometry,
    state: GameUiState,
) {
    if (state.overlay != Overlay.None) return
    val pointer = state.pointer ?: return
    val travel by pulse(pointer is Pointer.Slide, periodMs = SLIDE_MS, rest = 1f)
    val at: Pt =
        when (pointer) {
            is Pointer.Tap -> g.center(pointer.cell)
            is Pointer.Slide -> {
                val a = g.center(pointer.from)
                val b = g.center(pointer.to)
                Pt(a.x + (b.x - a.x) * travel, a.y + (b.y - a.y) * travel)
            }
        }
    val hand = with(LocalDensity.current) { Dimens.hand.toPx() }
    GhostHand(
        Modifier
            .testTag("main-fantome")
            .offset { IntOffset((at.x - hand * HAND_TIP_X).roundToInt(), (at.y - hand * HAND_TIP_Y).roundToInt()) },
    )
}

/** Quelque chose bat en continu : un pion choisi, des trous permis, un conseil, des proies, la main fantôme. */
private fun GameUiState.beating(): Boolean = selected >= 0 || hint != null || pending != null || pointer != null

private const val SLIDE_MS = 900
private const val HAND_TIP_X = 0.38f
private const val HAND_TIP_Y = 0.12f
