package dev.kevin.kevdara.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevdara.game.GameUiState
import dev.kevin.kevdara.resources.Res
import dev.kevin.kevdara.resources.status_capture
import dev.kevin.kevdara.resources.status_move
import dev.kevin.kevdara.resources.status_place
import dev.kevin.kevdara.resources.status_targets
import dev.kevin.kevdara.resources.status_thinking
import dev.kevin.kevdara.resources.status_turn_of
import dev.kevin.kevdara.resources.upcoming
import dev.kevin.kevdara.ui.components.DaraIcons
import dev.kevin.kevdara.ui.sable.StoneTone
import dev.kevin.kevdara.ui.sable.drawGroove
import dev.kevin.kevdara.ui.sable.drawPebble
import dev.kevin.kevdara.ui.sable.drawStick
import dev.kevin.kevdara.ui.sable.wavyLine
import dev.kevin.kevdara.ui.text.campName
import dev.kevin.kevdara.ui.text.label
import dev.kevin.kevdara.ui.text.text
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.DaraTheme
import dev.kevin.kevdara.ui.theme.Dimens
import dev.kevin.kevdara.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Le ton d'une consigne : il se lit à sa marque (caillou, bâtonnets croisés) et au trait qui la souligne. */
private enum class Tone(
    val line: Color,
) {
    INFO(DaraColors.Groove),
    ADVICE(DaraColors.Ink),
    WARNING(DaraColors.Danger),
}

private class Message(
    val text: String,
    val tone: Tone,
    val icon: ImageVector?,
)

/**
 * La consigne, écrite à même le sable : une seule phrase à la fois, la plus utile sur le moment
 * (pourquoi le coup est refusé, la prise à choisir, l'indice demandé, la consigne de la leçon, qui
 * réfléchit, ce qu'il faut faire, la nouveauté qui arrive), soulignée d'un trait de doigt. Hauteur
 * fixe : le plateau ne bouge jamais. Le ton se lit à la marque devant la phrase (caillou blanc,
 * icône, bâtonnets croisés du refus), jamais à la seule couleur du trait.
 */
@Composable
fun MessageStrip(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val message = messageFor(state)
    Box(
        modifier.fillMaxWidth().height(Dimens.messageStrip).padding(horizontal = Spacing.l),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (message != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .underlined(message.tone.line, seed = message.text.length)
                    .padding(bottom = Spacing.s)
                    .testTag("conseil")
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Mark(message)
                Text(message.text, style = DaraTheme.type.bodyStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** La marque devant la phrase : l'icône du conseil, deux bâtonnets croisés pour un refus, sinon un caillou blanc. */
@Composable
private fun Mark(message: Message) {
    val icon = message.icon
    if (icon != null && message.tone != Tone.WARNING) {
        Icon(icon, contentDescription = null, tint = DaraColors.Ink, modifier = Modifier.size(Dimens.star))
        return
    }
    Canvas(Modifier.size(Dimens.star)) {
        val r = size.minDimension / 2
        if (message.tone == Tone.WARNING) {
            val k = r * CROSS
            val width = r * TWIG
            drawStick(center + Offset(-k, -k), center + Offset(k, k), width, DaraColors.Danger)
            drawStick(center + Offset(-k, k), center + Offset(k, -k), width, DaraColors.Danger)
        } else {
            drawPebble(center, r * PEBBLE, StoneTone.WHITE)
        }
    }
}

/** Un trait de doigt sous la phrase, d'un bord à l'autre. */
private fun Modifier.underlined(
    color: Color,
    seed: Int,
): Modifier =
    drawWithCache {
        val wave = Dimens.groove.toPx()
        val path = wavyLine(Offset(0f, size.height - wave), size.width, wave, seed)
        val width = Dimens.grooveThin.toPx()
        onDrawBehind { drawGroove(path, width, color = color) }
    }

@Composable
private fun messageFor(state: GameUiState): Message? {
    val refused = state.refused
    val hint = state.hint
    val lesson = state.lesson
    val upcoming = state.upcoming
    val p = state.position
    return when {
        refused != null -> Message(stringResource(refused.reason.text), Tone.WARNING, DaraIcons.Lock)
        state.pending != null -> Message(stringResource(Res.string.status_capture), Tone.ADVICE, DaraIcons.Star)
        hint != null -> Message(stringResource(hint.reason.text), Tone.ADVICE, DaraIcons.Hint)
        lesson != null -> Message(stringResource(lesson.text), Tone.ADVICE, DaraIcons.Hand)
        state.thinking -> Message(stringResource(Res.string.status_thinking, campName(p.turn, state)), Tone.INFO, null)
        state.myTurn && state.selected >= 0 -> Message(stringResource(Res.string.status_targets), Tone.INFO, DaraIcons.Board)
        state.myTurn && state.rival == null ->
            Message(stringResource(Res.string.status_turn_of, campName(p.turn, state)), Tone.INFO, DaraIcons.Duo)
        state.myTurn && p.placing -> Message(stringResource(Res.string.status_place), Tone.INFO, DaraIcons.Board)
        state.myTurn -> Message(stringResource(Res.string.status_move), Tone.INFO, DaraIcons.Board)
        upcoming != null ->
            Message(
                stringResource(Res.string.upcoming, stringResource(upcoming.label), upcoming.at),
                Tone.INFO,
                DaraIcons.Lock,
            )
        else -> null
    }
}

private const val CROSS = 0.62f
private const val TWIG = 0.3f
private const val PEBBLE = 0.6f
