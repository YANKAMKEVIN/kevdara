package dev.kevin.kevdara.ui.sable

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * Hasard figé (0..1) : le même grain de sable, le même tremblé du doigt à chaque image et à chaque
 * lancement, sans état ni allocation. Sert à tout ce que l'habillage dessine « à la main ».
 */
internal fun grain(
    i: Int,
    seed: Int,
): Float {
    var x = i * 374_761_393 + seed * 668_265_263
    x = (x xor (x ushr 13)) * 1_274_126_177
    x = x xor (x ushr 16)
    return (x and 0xFFFF) / 65_535f
}

/** Courbe souple qui suit [points] : fermée en boucle, ou ouverte d'un bout à l'autre. */
internal fun smoothPath(
    points: List<Offset>,
    closed: Boolean,
): Path {
    val path = Path()
    val n = points.size
    if (n < 3) {
        points.forEachIndexed { i, p -> if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
        return path
    }
    if (closed) {
        val start = (points[n - 1] + points[0]) / 2f
        path.moveTo(start.x, start.y)
        for (i in 0 until n) {
            val a = points[i]
            val mid = (a + points[(i + 1) % n]) / 2f
            path.quadraticTo(a.x, a.y, mid.x, mid.y)
        }
        path.close()
    } else {
        path.moveTo(points[0].x, points[0].y)
        for (i in 1 until n - 1) {
            val a = points[i]
            val mid = (a + points[i + 1]) / 2f
            path.quadraticTo(a.x, a.y, mid.x, mid.y)
        }
        path.lineTo(points[n - 1].x, points[n - 1].y)
    }
    return path
}

/** Un trait de doigt horizontal de [length] pixels à partir de [from], ondulé de [wave] au plus. */
internal fun wavyLine(
    from: Offset,
    length: Float,
    wave: Float,
    seed: Int,
): Path =
    smoothPath(
        List(LINE_POINTS) { i -> Offset(from.x + length * i / (LINE_POINTS - 1), from.y + (grain(i, seed) - 0.5f) * wave) },
        closed = false,
    )

/**
 * Le tour d'un cadre aux coins ronds comme le doigt le trace : [STEPS] points le long du bord, chacun
 * poussé de [wobble] au plus vers le dedans ou le dehors. Avec [overlap] > 0, le trait dépasse son
 * point de départ sans le rejoindre tout à fait, comme une boucle faite d'un seul geste.
 */
internal fun tracePoints(
    size: Size,
    inset: Float,
    radius: Float,
    wobble: Float,
    seed: Int,
    overlap: Float = 0f,
): List<Offset> {
    val w = (size.width - 2 * inset).coerceAtLeast(1f)
    val h = (size.height - 2 * inset).coerceAtLeast(1f)
    val r = min(radius, min(w, h) / 2).coerceAtLeast(MIN_RADIUS)
    val arc = (PI / 2).toFloat() * r
    val lengths = floatArrayOf(w - 2 * r, arc, h - 2 * r, arc, w - 2 * r, arc, h - 2 * r, arc)
    val total = lengths.sum()
    val step = total / STEPS
    val start = lengths[0] * (START_FROM + START_SPAN * grain(0, seed))
    val count = if (overlap > 0f) ((1f + overlap) * STEPS).toInt() + 1 else STEPS
    return List(count) { i ->
        var d = (start + i * step) % total
        var side = 0
        while (side < lengths.size - 1 && d > lengths[side]) {
            d -= lengths[side]
            side++
        }
        val push = wobble * (grain(i + 1, seed) - 0.5f) * 2f
        edgePoint(side, d, w, h, r, push) + Offset(inset, inset)
    }
}

/** Le point à la distance [d] du début du côté [side] (0 : haut, puis coin, droite, coin…), poussé de [push] vers le dehors. */
private fun edgePoint(
    side: Int,
    d: Float,
    w: Float,
    h: Float,
    r: Float,
    push: Float,
): Offset =
    when (side) {
        0 -> Offset(r + d, -push)
        2 -> Offset(w + push, r + d)
        4 -> Offset(w - r - d, h + push)
        6 -> Offset(-push, h - r - d)
        else -> {
            val quarter = (side - 1) / 2
            val angle = (PI / 2).toFloat() * (quarter - 1) + d / r
            val cx = if (quarter == 0 || quarter == 1) w - r else r
            val cy = if (quarter == 1 || quarter == 2) h - r else r
            Offset(cx + (r + push) * cos(angle), cy + (r + push) * sin(angle))
        }
    }

/**
 * Le contour d'un galet posé dans [size] : une forme pleine, ni ronde ni carrée ([power] : 2 pour un
 * ovale, plus pour un pavé), bosselée par trois ondes lentes propres à [seed].
 */
internal fun stonePath(
    size: Size,
    seed: Int,
    power: Float,
): Path {
    val a = size.width / 2 / STONE_REACH
    val b = size.height / 2 / STONE_REACH
    val exponent = 2f / power
    val p1 = grain(1, seed) * TURN
    val p2 = grain(2, seed) * TURN
    val p3 = grain(3, seed) * TURN
    val points =
        List(STONE_POINTS) { i ->
            val t = TURN * i / STONE_POINTS
            val bump = 1f + LOBE_1 * sin(t + p1) + LOBE_2 * sin(2 * t + p2) + LOBE_3 * sin(3 * t + p3)
            Offset(
                size.width / 2 + a * bump * sign(cos(t)) * abs(cos(t)).pow(exponent),
                size.height / 2 + b * bump * sign(sin(t)) * abs(sin(t)).pow(exponent),
            )
        }
    return smoothPath(points, closed = true)
}

private const val LINE_POINTS = 6
private const val STEPS = 44
private const val MIN_RADIUS = 0.5f
private const val START_FROM = 0.2f
private const val START_SPAN = 0.5f
private const val TURN = (2 * PI).toFloat()
private const val STONE_POINTS = 28
private const val STONE_REACH = 1.07f
private const val LOBE_1 = 0.03f
private const val LOBE_2 = 0.022f
private const val LOBE_3 = 0.012f
