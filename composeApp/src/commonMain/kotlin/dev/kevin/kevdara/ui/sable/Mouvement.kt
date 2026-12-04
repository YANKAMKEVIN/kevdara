package dev.kevin.kevdara.ui.sable

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import dev.kevin.kevdara.ui.components.LocalAnimated
import dev.kevin.kevdara.ui.theme.Dimens

/**
 * Le mouvement du jeu au repos : sous le nom du jeu, un trait se trace dans le sable derrière un
 * caillou blanc, reste là, puis le vent l'efface et le geste reprend. Une seule valeur animée, lue au
 * dessin seulement (ni recomposition ni allocation par image) ; sans animation ([LocalAnimated] faux,
 * ou animations coupées dans les réglages du téléphone), le trait est simplement là, entier.
 */
@Composable
fun FingerStroke(
    modifier: Modifier = Modifier,
    seed: Int = 3,
) {
    val phase =
        if (LocalAnimated.current) {
            rememberInfiniteTransition(label = "trait").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(CYCLE_MS, easing = LinearEasing), RepeatMode.Restart),
                label = "trait",
            )
        } else {
            null
        }
    val measure = remember { PathMeasure() }
    val drawn = remember { Path() }
    Spacer(
        modifier.clearAndSetSemantics {}.drawWithCache {
            val full = strokePath(size, seed)
            measure.setPath(full, false)
            val length = measure.length
            val width = Dimens.groove.toPx() * STROKE_WEIGHT
            val pebble = PEBBLE.toPx()
            onDrawBehind {
                val t = phase?.value ?: REST
                val reach = traced(t)
                drawn.reset()
                measure.getSegment(0f, length * reach, drawn, true)
                drawGroove(drawn, width, alpha = presence(t))
                drawPebble(measure.getPosition(length * reach), pebble, StoneTone.WHITE)
            }
        },
    )
}

/** Part du trait déjà tracée à l'instant [t] du cycle (0..1) : le geste ralentit en arrivant. */
internal fun traced(t: Float): Float {
    val x = (t / DRAW_PART).coerceIn(0f, 1f)
    return 1f - (1f - x) * (1f - x)
}

/** Présence du trait à l'instant [t] du cycle : entier, puis effacé par le vent sur la fin. */
internal fun presence(t: Float): Float = if (t <= FADE_FROM) 1f else (1f - (t - FADE_FROM) / (1f - FADE_FROM)).coerceIn(0f, 1f)

/** Un trait de doigt de gauche à droite dans [size], à peine ondulé. */
private fun strokePath(
    size: Size,
    seed: Int,
): Path {
    val margin = size.height / 2
    val span = size.width - 2 * margin
    val points =
        List(STROKE_POINTS) { i ->
            val x = margin + span * i / (STROKE_POINTS - 1)
            Offset(x, size.height / 2 + (grain(i, seed) - 0.5f) * size.height * STROKE_WAVE)
        }
    return smoothPath(points, closed = false)
}

private val PEBBLE = 7.dp
private const val CYCLE_MS = 9_000
private const val DRAW_PART = 0.2f
private const val FADE_FROM = 0.82f
private const val REST = 0.5f
private const val STROKE_WEIGHT = 1.6f
private const val STROKE_POINTS = 7
private const val STROKE_WAVE = 0.5f
