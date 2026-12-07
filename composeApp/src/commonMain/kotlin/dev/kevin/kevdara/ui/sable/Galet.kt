package dev.kevin.kevdara.ui.sable

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import dev.kevin.kevdara.ui.theme.DaraColors

/** Les deux pierres de l'interface : le galet sombre (on agit) et le caillou blanc (on range, on règle). */
enum class StoneTone(
    internal val lit: Color,
    internal val body: Color,
    internal val shade: Color,
    internal val speck: Color,
    /** Couleur de ce qu'on écrit ou dessine dessus. */
    val content: Color,
) {
    DARK(Color(0xFF5C5955), DaraColors.Ink, Color(0xFF2B2A29), DaraColors.White, DaraColors.White),
    WHITE(DaraColors.White, Color(0xFFF3EEE5), Color(0xFFD6CDBD), DaraColors.Ink, DaraColors.Ink),
}

/**
 * La forme de bouton du jeu : un galet posé sur le sable. Contour bosselé propre à [seed], lumière
 * venue d'en haut à gauche, mouchetures de la pierre et ombre portée. [power] : 2,6 pour un galet
 * rond, davantage pour un grand galet plat qui porte un mot.
 */
fun Modifier.stone(
    tone: StoneTone,
    seed: Int = 0,
    power: Float = ROUND,
): Modifier =
    drawWithCache {
        val path = stonePath(size, seed, power)
        val light =
            Brush.linearGradient(
                listOf(tone.lit, tone.body, tone.shade),
                start = Offset(size.width * LIGHT_FROM, 0f),
                end = Offset(size.width * LIGHT_TO, size.height),
            )
        val specks = grains(size, (size.width * size.height / (density * density) / SPECK_AREA).toInt(), seed + 5)
        val drop = DROP.toPx()
        val fine = SPECK.toPx()
        onDrawBehind {
            translate(top = drop) { drawPath(path, DaraColors.Shadow) }
            drawPath(path, light)
            clipPath(path) { drawPoints(specks, PointMode.Points, tone.speck, fine, StrokeCap.Round, alpha = SPECK_ALPHA) }
            drawPath(path, tone.shade, alpha = RIM_ALPHA, style = Stroke(fine))
        }
    }

/** Un petit caillou dessiné à la main dans un Canvas : puce de liste, marque d'un choix, bout du doigt. */
fun DrawScope.drawPebble(
    center: Offset,
    radius: Float,
    tone: StoneTone,
    alpha: Float = 1f,
) {
    drawCircle(DaraColors.Shadow, radius, center + Offset(0f, radius * PEBBLE_DROP), alpha = alpha)
    drawCircle(tone.body, radius, center, alpha = alpha)
    drawCircle(tone.lit, radius * PEBBLE_LIT, center - Offset(radius * PEBBLE_SHIFT, radius * PEBBLE_SHIFT), alpha = alpha)
    drawCircle(tone.shade, radius, center, alpha = alpha * RIM_ALPHA, style = Stroke(radius * PEBBLE_RIM))
}

/** Un trou creusé du bout du doigt : le creux, son ombre en haut et la crête claire en bas. */
fun DrawScope.drawDimple(
    center: Offset,
    radius: Float,
    color: Color,
) {
    drawCircle(DaraColors.SandLight, radius, center + Offset(0f, radius * DIMPLE_LIP), alpha = DIMPLE_LIP_ALPHA)
    drawCircle(color, radius, center)
    drawArc(
        DaraColors.Shadow,
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = center - Offset(radius * DIMPLE_ARC, radius * DIMPLE_ARC),
        size = Size(radius * DIMPLE_ARC * 2, radius * DIMPLE_ARC * 2),
        style = Stroke(radius * DIMPLE_STROKE, cap = StrokeCap.Round),
    )
}

/** Galet rond (boutons à icône) et grand galet plat (boutons à mot). */
const val ROUND = 2.6f
const val FLAT = 3.4f

private val DROP = 3.dp
private val SPECK = 1.dp
private const val LIGHT_FROM = 0.2f
private const val LIGHT_TO = 0.8f
private const val SPECK_AREA = 70f
private const val SPECK_ALPHA = 0.16f
private const val RIM_ALPHA = 0.7f
private const val PEBBLE_DROP = 0.22f
private const val PEBBLE_LIT = 0.45f
private const val PEBBLE_SHIFT = 0.28f
private const val PEBBLE_RIM = 0.14f
private const val DIMPLE_LIP = 0.16f
private const val DIMPLE_LIP_ALPHA = 0.9f
private const val DIMPLE_ARC = 0.86f
private const val DIMPLE_STROKE = 0.18f
