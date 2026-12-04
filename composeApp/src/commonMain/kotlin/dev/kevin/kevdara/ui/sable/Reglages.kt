package dev.kevin.kevdara.ui.sable

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.Dimens

/**
 * Réglage d'un volume : un galet sombre que l'on pousse le long d'un sillon. On le fait glisser ou
 * l'on touche l'endroit voulu ; un lecteur d'écran le règle par son action « définir la valeur ».
 * Cible de 48 dp de haut sur toute la largeur.
 */
@Composable
fun GrooveSlider(
    value: Float,
    onChange: (Float) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val change by rememberUpdatedState(onChange)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Spacer(
        modifier
            .fillMaxWidth()
            .height(Dimens.sliderHeight)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
                setProgress { target ->
                    change(target.coerceIn(0f, 1f))
                    true
                }
            }.pointerInput(rtl) {
                detectTapGestures { change(fraction(it.x, size.width.toFloat(), Dimens.sliderHeight.toPx() / 2, rtl)) }
            }.pointerInput(rtl) {
                detectHorizontalDragGestures { touch, _ ->
                    change(fraction(touch.position.x, size.width.toFloat(), Dimens.sliderHeight.toPx() / 2, rtl))
                }
            }.drawWithCache {
                val pad = size.height / 2
                val span = size.width - 2 * pad
                val width = Dimens.groove.toPx() * SLIDER_WEIGHT
                val path = wavyLine(Offset(pad, size.height / 2), span, Dimens.groove.toPx(), SLIDER_SEED)
                val at = if (rtl) 1f - value else value
                onDrawBehind {
                    drawGroove(path, width)
                    drawPebble(Offset(pad + span * at.coerceIn(0f, 1f), size.height / 2), pad * SLIDER_PEBBLE, StoneTone.DARK)
                }
            },
    )
}

/** Part (0..1) du sillon que désigne un toucher en [x], sur une largeur [width] aux marges [pad]. */
internal fun fraction(
    x: Float,
    width: Float,
    pad: Float,
    rtl: Boolean,
): Float {
    val span = (width - 2 * pad).coerceAtLeast(1f)
    val f = ((x - pad) / span).coerceIn(0f, 1f)
    return if (rtl) 1f - f else f
}

/**
 * Interrupteur : une rigole courte, un caillou dedans. Coupé, le caillou blanc dort au début ; en
 * marche, c'est un galet sombre poussé au bout (la place et la pierre le disent, pas la seule
 * couleur). Dessin seul : la ligne qui le porte est la cible et dit l'état au lecteur d'écran.
 */
@Composable
fun PebbleToggle(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.size(Dimens.toggleWidth, Dimens.toggleHeight).clearAndSetSemantics {}) {
        val r = size.height / 2
        val line = Dimens.grooveThin.toPx()
        val corner = CornerRadius(r)
        drawRoundRect(DaraColors.SandLight, Offset(line, line), size, corner, style = Stroke(line))
        drawRoundRect(DaraColors.SandDamp, Offset.Zero, size, corner)
        drawRoundRect(DaraColors.Groove, Offset.Zero, size, corner, style = Stroke(line))
        val atEnd = checked != rtl
        val x = if (atEnd) size.width - r else r
        drawPebble(Offset(x, r), r * TOGGLE_PEBBLE, if (checked) StoneTone.DARK else StoneTone.WHITE)
    }
}

/** La marque d'un choix dans une liste : un trou dans le sable, et le galet sombre posé dans celui qu'on a choisi. */
@Composable
fun ChoiceMark(
    chosen: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.size(Dimens.icon).clearAndSetSemantics {}) {
        val r = size.minDimension / 2
        drawDimple(center, r * MARK_HOLE, DaraColors.SandDamp)
        if (chosen) drawPebble(center, r * MARK_PEBBLE, StoneTone.DARK)
    }
}

private const val SLIDER_WEIGHT = 1.6f
private const val SLIDER_SEED = 5
private const val SLIDER_PEBBLE = 0.6f
private const val TOGGLE_PEBBLE = 0.72f
private const val MARK_HOLE = 0.9f
private const val MARK_PEBBLE = 0.62f
