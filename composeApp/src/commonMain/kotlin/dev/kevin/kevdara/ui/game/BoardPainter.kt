package dev.kevin.kevdara.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.game.GameUiState
import dev.kevin.kevdara.scene.BoardGeometry
import dev.kevin.kevdara.scene.BoardScene
import dev.kevin.kevdara.scene.Pt
import dev.kevin.kevdara.ui.pieces.drawBoard
import dev.kevin.kevdara.ui.pieces.drawPiece
import dev.kevin.kevdara.ui.sable.drawStick
import dev.kevin.kevdara.ui.theme.DaraColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Ce que le dessin d'une image du plateau doit savoir en plus de l'état et de la scène. */
class BoardPaint(
    /** Plateau choisi par le joueur. */
    val board: Int,
    /** Battement des repères (0..1), immobile pendant les parcours automatisés. */
    val beat: Float,
)

/**
 * Tout le plateau à l'instant [t] : les deux réserves (pions à poser à gauche, pions pris à droite),
 * le plateau et ses trous, la ligne qui brille, les repères (dernier coup, trous permis ou interdits,
 * conseil), les pions avec leur rebond, les proies à choisir et les pions pris en vol.
 */
fun DrawScope.drawDara(
    g: BoardGeometry,
    state: GameUiState,
    scene: BoardScene,
    t: Long,
    paint: BoardPaint,
) {
    drawTrays(g)
    drawBoard(paint.board, Offset(g.left, g.top), Size(g.boardWidth, g.boardHeight), g.cell, Board.COLS, Board.ROWS)
    drawGlow(g, scene, t)
    drawMarks(g, state, paint)
    drawStones(g, state, scene, t)
    drawSelection(g, state, paint)
    drawReserves(g, state, scene, t)
    drawGhosts(g, scene, t)
}

private fun Pt.offset() = Offset(x, y)

/**
 * Les deux réserves, au-dessus et au-dessous du plateau : deux rigoles lissées dans le sable, coupées
 * en leur milieu par un bâtonnet (pions à poser d'un côté, pions pris de l'autre).
 */
private fun DrawScope.drawTrays(g: BoardGeometry) {
    for (camp in 0..1) {
        val y = g.trayY(camp)
        val corner = CornerRadius(g.tray / 2)
        val topLeft = Offset(g.left, y - g.tray / 2)
        val line = g.cell * THIN
        drawRoundRect(DaraColors.SandLight, topLeft + Offset(line, line), Size(g.boardWidth, g.tray), corner, style = Stroke(line))
        drawRoundRect(DaraColors.SandDamp, topLeft, Size(g.boardWidth, g.tray), corner, alpha = TRAY_ALPHA)
        drawRoundRect(DaraColors.Groove, topLeft, Size(g.boardWidth, g.tray), corner, alpha = TRAY_LINE, style = Stroke(line))
        val mid = (g.left + g.right) / 2
        drawStick(Offset(mid - line, y - g.tray * 0.3f), Offset(mid + line, y + g.tray * 0.3f), line * 2)
    }
}

/** L'alignement de trois qui vient de se fermer : un large trait blanc, lissé de la paume, sous les pions. */
private fun DrawScope.drawGlow(
    g: BoardGeometry,
    scene: BoardScene,
    t: Long,
) {
    val glow = scene.glow(t) ?: return
    if (glow.cells.isEmpty()) return
    val first = g.center(glow.cells.first()).offset()
    val last = g.center(glow.cells.last()).offset()
    drawLine(DaraColors.White, first, last, g.cell * GLOW, StrokeCap.Round, alpha = glow.intensity * GLOW_ALPHA)
}

/** Dernier coup (cercle fin, point de départ), trous interdits (croix), trous permis (point d'action), conseil (anneau blanc cerné). */
private fun DrawScope.drawMarks(
    g: BoardGeometry,
    state: GameUiState,
    paint: BoardPaint,
) {
    val last = state.lastMove
    if (last != null && state.pending == null) {
        val to = g.center(last.to).offset()
        drawCircle(DaraColors.InkSoft, g.radius * LAST_RING, to, style = Stroke(g.cell * THIN))
        if (!last.isPlacement) drawCircle(DaraColors.InkSoft, g.cell * DOT, g.center(last.from).offset(), alpha = HALF)
    }
    val k = g.cell * CROSS
    for (cell in state.forbidden) {
        val c = g.center(cell).offset()
        drawLine(DaraColors.InkFaint, c + Offset(-k, -k), c + Offset(k, k), g.cell * THIN, StrokeCap.Round)
        drawLine(DaraColors.InkFaint, c + Offset(-k, k), c + Offset(k, -k), g.cell * THIN, StrokeCap.Round)
    }
    for (cell in state.targets) {
        val c = g.center(cell).offset()
        drawCircle(DaraColors.Action, g.cell * (TARGET + paint.beat * TARGET_BEAT), c)
        drawCircle(DaraColors.White, g.cell * TARGET * HALF, c)
    }
    val hint = state.hint?.cell ?: -1
    if (hint in 0 until Board.CELLS) {
        val c = g.center(hint).offset()
        drawCircle(DaraColors.White, g.radius * (HINT + paint.beat * HINT_BEAT), c, style = Stroke(g.cell * THICK))
        drawCircle(DaraColors.Ink, g.radius * (HINT + paint.beat * HINT_BEAT) + g.cell * THICK / 2, c, style = Stroke(g.cell * THIN))
    }
}

/** Les pions posés, chacun à sa pose du moment (en route, rebond, tremblement). */
private fun DrawScope.drawStones(
    g: BoardGeometry,
    state: GameUiState,
    scene: BoardScene,
    t: Long,
) {
    val p = state.position
    for (cell in Board.cells(p.occupied)) {
        val owner = p.owner(cell)
        val pose = scene.pose(cell, t)
        val at = g.piece(cell, pose, g.handSlot(owner, p.hand(owner)))
        drawPiece(owner, Offset(at.x, at.y), g.radius * at.scale, at.alpha)
    }
}

/** Le pion choisi (anneau d'action) et, pendant une prise, les pions qu'on peut prendre (mire). */
private fun DrawScope.drawSelection(
    g: BoardGeometry,
    state: GameUiState,
    paint: BoardPaint,
) {
    if (state.selected in 0 until Board.CELLS) {
        val c = g.center(state.selected).offset()
        drawCircle(DaraColors.Action, g.radius * (SELECT + paint.beat * SELECT_BEAT), c, style = Stroke(g.cell * THICK))
    }
    val prey = state.pending?.prey ?: return
    val r = g.radius * (PREY + paint.beat * PREY_BEAT)
    for (cell in prey) {
        val c = g.center(cell).offset()
        drawCircle(DaraColors.Danger, r, c, style = Stroke(g.cell * THIN * 2))
        for (i in 0 until TICKS) {
            val a = i * PI.toFloat() / 2
            val dir = Offset(cos(a), sin(a))
            drawLine(DaraColors.Danger, c + dir * (r * TICK_IN), c + dir * (r * TICK_OUT), g.cell * THIN * 2, StrokeCap.Round)
        }
    }
}

/** Dans chaque réserve : les pions encore à poser (à gauche) et les pions pris à l'autre (à droite). */
private fun DrawScope.drawReserves(
    g: BoardGeometry,
    state: GameUiState,
    scene: BoardScene,
    t: Long,
) {
    val p = state.position
    val flying = scene.ghosts(t)
    for (camp in 0..1) {
        for (i in 0 until p.hand(camp)) drawPiece(camp, g.handSlot(camp, i).offset(), g.trayRadius)
        val taken = state.taken.getOrElse(camp) { 0 }
        for (i in 0 until taken) {
            if (flying.any { 1 - it.player == camp && it.slot == i }) continue
            drawPiece(1 - camp, g.prizeSlot(camp, i).offset(), g.trayRadius)
        }
    }
}

/** Les pions pris qui rétrécissent puis s'envolent vers la réserve de celui qui les a pris. */
private fun DrawScope.drawGhosts(
    g: BoardGeometry,
    scene: BoardScene,
    t: Long,
) {
    for (ghost in scene.ghosts(t)) {
        val at = g.ghost(ghost)
        drawPiece(ghost.player, Offset(at.x, at.y), g.radius * at.scale, at.alpha)
    }
}

private const val THIN = 0.035f
private const val TRAY_ALPHA = 0.55f
private const val TRAY_LINE = 0.6f
private const val THICK = 0.07f
private const val HALF = 0.5f
private const val GLOW = 0.5f
private const val GLOW_ALPHA = 0.8f
private const val LAST_RING = 1.22f
private const val DOT = 0.07f
private const val CROSS = 0.1f
private const val TARGET = 0.15f
private const val TARGET_BEAT = 0.04f
private const val HINT = 1.2f
private const val HINT_BEAT = 0.12f
private const val SELECT = 1.18f
private const val SELECT_BEAT = 0.08f
private const val PREY = 1.25f
private const val PREY_BEAT = 0.1f
private const val TICKS = 4
private const val TICK_IN = 0.75f
private const val TICK_OUT = 1.3f
