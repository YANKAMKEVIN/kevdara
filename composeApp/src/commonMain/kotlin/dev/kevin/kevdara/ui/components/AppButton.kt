package dev.kevin.kevdara.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import dev.kevin.kevdara.ui.sable.FLAT
import dev.kevin.kevdara.ui.sable.StoneTone
import dev.kevin.kevdara.ui.sable.cerne
import dev.kevin.kevdara.ui.sable.drawStick
import dev.kevin.kevdara.ui.sable.fingerFrame
import dev.kevin.kevdara.ui.sable.stone
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.DaraTheme
import dev.kevin.kevdara.ui.theme.Dimens
import dev.kevin.kevdara.ui.theme.Spacing

/**
 * Les trois rangs de bouton : le galet sombre (l'action, une seule par écran), le cadre tracé au
 * doigt (le secondaire) et le mot souligné d'un bâtonnet (le discret).
 */
enum class ButtonStyle { PRIMARY, SECONDARY, GHOST }

/**
 * Bouton du dara. L'action est un grand galet plat posé sur le sable, son mot griffé en blanc et,
 * dessous, une précision en petit ([caption]) ; il s'enfonce d'un rien sous le doigt, joue le son
 * d'interface et un effleurement haptique. [onDark] : le bouton discret est posé sur le voile sombre.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.SECONDARY,
    enabled: Boolean = true,
    small: Boolean = false,
    caption: String? = null,
    onDark: Boolean = false,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    val seed = text.length
    val ink =
        when {
            style == ButtonStyle.PRIMARY -> StoneTone.DARK.content
            onDark -> DaraColors.SandLight
            style == ButtonStyle.GHOST -> DaraColors.InkSoft
            else -> DaraColors.Ink
        }
    Column(
        modifier =
            modifier
                .graphicsLayer {
                    val scale = 1f - sink * PRESS_SHRINK
                    scaleX = scale
                    scaleY = scale
                    translationY = sink * PRESS_SINK * density
                }.alpha(if (enabled) 1f else DISABLED_ALPHA)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.then(
                    when (style) {
                        ButtonStyle.PRIMARY -> Modifier.stone(StoneTone.DARK, seed, FLAT)
                        ButtonStyle.SECONDARY -> Modifier.fingerFrame(seed)
                        ButtonStyle.GHOST -> Modifier.twigUnderline(ink)
                    },
                ).defaultMinSize(minHeight = if (small) Dimens.buttonHeightSmall else Dimens.buttonHeight)
                .padding(horizontal = Spacing.xl, vertical = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val type = if (small) DaraTheme.type.heading else DaraTheme.type.button
        // Un mot trop long pour son galet (ou sa traduction) rétrécit d'un cran à la fois plutôt que d'être coupé.
        val word = type.copy(color = ink, textAlign = TextAlign.Center)
        val fit = TextAutoSize.StepBased(minFontSize = MIN_TEXT, maxFontSize = type.fontSize, stepSize = TEXT_STEP)
        Box(contentAlignment = Alignment.Center) {
            BasicText(text, Modifier.clearAndSetSemantics {}, word.cerne(), maxLines = 1, autoSize = fit)
            BasicText(text, style = word, maxLines = 1, autoSize = fit)
        }
        if (caption != null) {
            Text(caption, style = DaraTheme.type.label.copy(color = DaraColors.SandLight), textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

/** Le bouton discret : rien qu'un mot, souligné d'un bâtonnet posé de travers. */
private fun Modifier.twigUnderline(color: Color): Modifier =
    drawBehind {
        val y = size.height * TWIG_AT
        val half = size.width * TWIG_SPAN / 2
        val width = Dimens.grooveThin.toPx()
        drawStick(Offset(size.width / 2 - half, y + width), Offset(size.width / 2 + half, y - width), width, color)
    }

private val MIN_TEXT = 13.sp
private val TEXT_STEP = 1.sp
private const val PRESS_SHRINK = 0.04f
private const val PRESS_SINK = 2f
private const val DISABLED_ALPHA = 0.45f
private const val TWIG_AT = 0.82f
private const val TWIG_SPAN = 0.5f
