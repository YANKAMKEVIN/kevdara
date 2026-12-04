package dev.kevin.kevdara.ui.pieces

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import dev.kevin.kevdara.ui.sable.drawDimple
import dev.kevin.kevdara.ui.sable.drawGroove
import dev.kevin.kevdara.ui.sable.smoothPath
import dev.kevin.kevdara.ui.sable.tracePoints
import dev.kevin.kevdara.ui.theme.BOARDS
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.campColor
import dev.kevin.kevdara.ui.theme.campLight

/**
 * Un pion du camp [camp], de rayon [r], centré en [c]. La couleur n'est jamais seule : notre pion est
 * un galet rond et sombre cerclé de blanc, celui d'en face une bûchette carrée de bois brun marquée
 * d'une croix.
 */
fun DrawScope.drawPiece(
    camp: Int,
    c: Offset,
    r: Float,
    alpha: Float = 1f,
) {
    val fill = campColor(camp)
    val light = campLight(camp)
    val line = r * LINE
    if (camp == 0) {
        drawCircle(DaraColors.Shadow, r, c + Offset(0f, r * SHADOW), alpha = alpha)
        drawCircle(fill, r, c, alpha = alpha)
        drawCircle(STONE_LIT, r * LIT, c - Offset(r * LIT_SHIFT, r * LIT_SHIFT), alpha = alpha)
        drawCircle(light, r * RING, c, alpha = alpha, style = Stroke(line))
    } else {
        val side = r * SQUARE
        val topLeft = c - Offset(side / 2, side / 2)
        val corner = CornerRadius(side * CORNER)
        drawRoundRect(DaraColors.Shadow, topLeft + Offset(0f, r * SHADOW), Size(side, side), corner, alpha = alpha)
        drawRoundRect(fill, topLeft, Size(side, side), corner, alpha = alpha)
        drawLine(
            WOOD_LIT,
            topLeft + Offset(side * CORNER, line / 2),
            topLeft + Offset(side * (1 - CORNER), line / 2),
            line / 2,
            StrokeCap.Round,
            alpha = alpha,
        )
        val k = r * CROSS
        drawLine(light, c + Offset(-k, -k), c + Offset(k, k), line, StrokeCap.Round, alpha = alpha)
        drawLine(light, c + Offset(-k, k), c + Offset(k, -k), line, StrokeCap.Round, alpha = alpha)
    }
}

/**
 * Le plateau [index] dans la boîte [topLeft] / [size] de [cols] × [rows] cases de côté [cell] : une
 * plage de sable lissée, cernée d'un seul trait de doigt, le motif propre à chaque plateau tracé
 * entre les trous, puis les trous creusés du bout du doigt.
 */
@Suppress("LongParameterList")
fun DrawScope.drawBoard(
    index: Int,
    topLeft: Offset,
    size: Size,
    cell: Float,
    cols: Int,
    rows: Int,
) {
    val skin = BOARDS[index.mod(BOARDS.size)]
    val rim = cell * RIM
    val corner = CornerRadius(cell * BOARD_CORNER)
    val bed = Size(size.width + 2 * rim, size.height + 2 * rim)
    drawRoundRect(DaraColors.Shadow, topLeft + Offset(-rim, -rim + cell * BED_DROP), bed, corner)
    drawRoundRect(skin.base, topLeft - Offset(rim, rim), bed, corner)
    val frame = BoardFrames.of(index, bed, cell)
    translate(topLeft.x - rim, topLeft.y - rim) { drawGroove(frame, cell * FRAME_LINE) }
    val line = cell * MOTIF_LINE
    for (row in 0..rows) {
        for (col in 0..cols) {
            val p = topLeft + Offset(col * cell, row * cell)
            val inside = row in 1 until rows && col in 1 until cols
            if (inside) motif(index.mod(BOARDS.size), p, cell, skin.motif, line)
        }
    }
    for (row in 0 until rows) {
        for (col in 0 until cols) {
            val c = topLeft + Offset((col + 0.5f) * cell, (row + 0.5f) * cell)
            drawDimple(c, cell * HOLE, skin.hole)
        }
    }
}

/**
 * Les cadres de plateau déjà tracés, gardés d'une image à l'autre : le trait de doigt n'est calculé
 * qu'une fois par plateau et par taille (le plateau, sa vignette de l'accueil, celles du carnet).
 */
private object BoardFrames {
    private val indexes = IntArray(SLOTS) { -1 }
    private val widths = FloatArray(SLOTS)
    private val heights = FloatArray(SLOTS)
    private val paths = arrayOfNulls<Path>(SLOTS)
    private var next = 0

    fun of(
        index: Int,
        bed: Size,
        cell: Float,
    ): Path {
        for (i in 0 until SLOTS) {
            val path = paths[i]
            if (path != null && indexes[i] == index && widths[i] == bed.width && heights[i] == bed.height) return path
        }
        val inset = cell * FRAME_INSET
        val points = tracePoints(bed, inset, cell * BOARD_CORNER - inset, cell * FRAME_WOBBLE, index + 1, FRAME_OVERLAP)
        val path = smoothPath(points, closed = false)
        indexes[next] = index
        widths[next] = bed.width
        heights[next] = bed.height
        paths[next] = path
        next = (next + 1) % SLOTS
        return path
    }
}

/** Le motif tracé au croisement [p] des cases. */
private fun DrawScope.motif(
    index: Int,
    p: Offset,
    cell: Float,
    color: Color,
    line: Float,
) {
    val s = cell * MOTIF
    when (index) {
        SABLE -> drawCircle(color, s * 0.35f, p)
        SAVANE -> {
            drawLine(color, p + Offset(-s, s / 2), p + Offset(0f, -s / 2), line, StrokeCap.Round)
            drawLine(color, p + Offset(0f, s / 2), p + Offset(s, -s / 2), line, StrokeCap.Round)
        }
        LATERITE -> triangle(p, s, color, line)
        FLEUVE -> {
            val w = Path()
            w.moveTo(p.x - s, p.y)
            w.quadraticTo(p.x - s / 2, p.y - s / 2, p.x, p.y)
            w.quadraticTo(p.x + s / 2, p.y + s / 2, p.x + s, p.y)
            drawPath(w, color, style = Stroke(line, cap = StrokeCap.Round))
        }
        BOGOLAN -> diamond(p, s * 0.8f, color, line)
        SOLEIL -> {
            drawCircle(color, s * 0.3f, p)
            for (k in 0 until RAYS) {
                val a = Offset(if (k % 2 == 0) s * 0.7f else 0f, if (k % 2 == 0) 0f else s * 0.7f)
                val sign = if (k < 2) 1f else -1f
                drawLine(color, p + a * (sign * 0.6f), p + a * sign, line, StrokeCap.Round)
            }
        }
        else -> drawCircle(color, s * 0.55f, p, style = Stroke(line))
    }
}

private fun DrawScope.triangle(
    c: Offset,
    r: Float,
    color: Color,
    line: Float,
) {
    val p = Path()
    p.moveTo(c.x, c.y - r * 0.7f)
    p.lineTo(c.x + r * 0.7f, c.y + r * 0.5f)
    p.lineTo(c.x - r * 0.7f, c.y + r * 0.5f)
    p.close()
    drawPath(p, color, style = Stroke(line))
}

private fun DrawScope.diamond(
    c: Offset,
    r: Float,
    color: Color,
    line: Float,
) {
    val p = Path()
    p.moveTo(c.x, c.y - r)
    p.lineTo(c.x + r, c.y)
    p.lineTo(c.x, c.y + r)
    p.lineTo(c.x - r, c.y)
    p.close()
    drawPath(p, color, style = Stroke(line))
}

private val STONE_LIT = Color(0xFF5C5955)
private val WOOD_LIT = Color(0xFFA06A38)
private const val LINE = 0.16f
private const val SHADOW = 0.16f
private const val RING = 0.56f
private const val LIT = 0.3f
private const val LIT_SHIFT = 0.42f
private const val SQUARE = 1.72f
private const val CORNER = 0.24f
private const val CROSS = 0.34f
private const val RIM = 0.16f
private const val BOARD_CORNER = 0.42f
private const val BED_DROP = 0.04f
private const val FRAME_LINE = 0.06f
private const val FRAME_INSET = 0.09f
private const val FRAME_WOBBLE = 0.025f
private const val FRAME_OVERLAP = 0.04f
private const val SLOTS = 12
private const val HOLE = 0.4f
private const val MOTIF = 0.13f
private const val MOTIF_LINE = 0.03f
private const val RAYS = 4
private const val SABLE = 0
private const val SAVANE = 1
private const val LATERITE = 2
private const val FLEUVE = 3
private const val BOGOLAN = 4
private const val SOLEIL = 5
