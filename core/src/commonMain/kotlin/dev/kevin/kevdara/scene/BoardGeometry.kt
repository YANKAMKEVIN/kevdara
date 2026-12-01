package dev.kevin.kevdara.scene

import dev.kevin.kevdara.domain.model.Board
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

data class Pt(
    val x: Float,
    val y: Float,
)

/** Où et comment dessiner un pion : centre, échelle (1 = taille normale), opacité. */
data class Placement(
    val x: Float,
    val y: Float,
    val scale: Float,
    val alpha: Float,
)

/**
 * Géométrie du plateau pour une surface de [width] x [height] pixels, toujours au même endroit :
 * la réserve du camp du haut (pions à poser à gauche, pions pris à droite), le plateau de 6 × 5
 * trous, puis la réserve du camp du bas.
 */
class BoardGeometry(
    val width: Float,
    val height: Float,
) {
    /** Taille d'une case. */
    val cell: Float = min(width * WIDTH_SHARE / Board.COLS, height / (Board.ROWS + 2 * TRAY + GAPS))
    val boardWidth: Float = cell * Board.COLS
    val boardHeight: Float = cell * Board.ROWS
    val left: Float = (width - boardWidth) / 2
    val top: Float = (height - boardHeight) / 2
    val right: Float get() = left + boardWidth
    val bottom: Float get() = top + boardHeight

    /** Rayon d'un pion posé. */
    val radius: Float = cell * PIECE

    /** Rayon d'un pion en réserve. */
    val trayRadius: Float = cell * TRAY_PIECE

    /** Hauteur d'une réserve. */
    val tray: Float = cell * TRAY

    private val trayPitch: Float = min(trayRadius * PITCH, (boardWidth / 2 - trayRadius * 2) / (Board.PIECES - 1))

    fun center(c: Int): Pt = Pt(left + (Board.col(c) + 0.5f) * cell, top + (Board.row(c) + 0.5f) * cell)

    /** La case sous le doigt, ou -1 (un peu de marge autour du plateau). */
    fun cellAt(
        x: Float,
        y: Float,
    ): Int {
        val col = floor((x - left) / cell).toInt()
        val row = floor((y - top) / cell).toInt()
        return if (row in 0 until Board.ROWS && col in 0 until Board.COLS) Board.cell(row, col) else -1
    }

    /** Ligne médiane de la réserve d'un camp (0 en bas, 1 en haut). */
    fun trayY(camp: Int): Float = if (camp == 0) bottom + tray / 2 + cell * GAP else top - tray / 2 - cell * GAP

    /** Le [index]-ième pion encore à poser du camp [camp], rangés depuis la gauche. */
    fun handSlot(
        camp: Int,
        index: Int,
    ): Pt = Pt(left + trayRadius + index * trayPitch, trayY(camp))

    /** Le [index]-ième pion pris par le camp [camp], rangés depuis la droite. */
    fun prizeSlot(
        camp: Int,
        index: Int,
    ): Pt = Pt(right - trayRadius - index * trayPitch, trayY(camp))

    /** Où dessiner le pion de [c] selon sa pose : en route depuis sa case de départ ou la réserve [hand], avec un rebond à l'arrivée. */
    fun piece(
        c: Int,
        pose: PiecePose,
        hand: Pt,
    ): Placement {
        val end = center(c)
        val start = if (pose.fromHand) hand else center(pose.fromCell)
        val t = ease(pose.travel)
        var x = start.x + (end.x - start.x) * t
        val y = start.y + (end.y - start.y) * t
        if (pose.shake >= 0f) x += sin(pose.shake * PI.toFloat() * SHAKES) * cell * SHAKE * (1f - pose.shake)
        val lift = if (pose.travel < 1f) sin(pose.travel * PI.toFloat()) * LIFT else 0f
        val bounce = if (pose.travel >= LAND && pose.travel < 1f) sin((pose.travel - LAND) / (1f - LAND) * PI.toFloat()) * BOUNCE else 0f
        return Placement(x, y - lift * cell, 1f + lift - bounce, 1f)
    }

    /** Un pion pris : il rétrécit un instant sur place, puis vole jusqu'à la réserve de celui qui l'a pris. */
    fun ghost(g: Ghost): Placement {
        val from = center(g.cell)
        val to = prizeSlot(1 - g.player, g.slot)
        val scaleTo = trayRadius / radius
        if (g.progress < SHRINK) {
            val k = g.progress / SHRINK
            return Placement(from.x, from.y, 1f - k * (1f - SHRUNK), 1f)
        }
        val k = ease((g.progress - SHRINK) / (1f - SHRINK))
        return Placement(from.x + (to.x - from.x) * k, from.y + (to.y - from.y) * k, SHRUNK + (scaleTo - SHRUNK) * k, 1f)
    }

    private fun ease(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return 1f - (1f - c) * (1f - c)
    }

    private companion object {
        const val WIDTH_SHARE = 0.94f
        const val TRAY = 0.9f
        const val GAP = 0.12f
        const val GAPS = 0.4f
        const val PIECE = 0.36f
        const val TRAY_PIECE = 0.2f
        const val PITCH = 2.3f
        const val SHAKES = 6f
        const val SHAKE = 0.08f
        const val LIFT = 0.18f
        const val LAND = 0.7f
        const val BOUNCE = 0.12f
        const val SHRINK = 0.3f
        const val SHRUNK = 0.7f
    }
}
