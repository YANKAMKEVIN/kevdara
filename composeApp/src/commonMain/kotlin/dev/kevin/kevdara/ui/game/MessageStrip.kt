package dev.kevin.kevdara.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import dev.kevin.kevdara.ui.text.campName
import dev.kevin.kevdara.ui.text.label
import dev.kevin.kevdara.ui.text.text
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.DaraTheme
import dev.kevin.kevdara.ui.theme.Dimens
import dev.kevin.kevdara.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private enum class Tone(
    val border: Color,
) {
    INFO(DaraColors.SandLine),
    ADVICE(DaraColors.Sun),
    WARNING(DaraColors.Danger),
}

private class Message(
    val text: String,
    val tone: Tone,
    val icon: ImageVector?,
)

/**
 * Bandeau de conseil, de hauteur fixe : une seule phrase à la fois, la plus utile sur le moment
 * (pourquoi le coup est refusé, la prise à choisir, l'indice demandé, la consigne de la leçon, qui
 * réfléchit, ce qu'il faut faire, la nouveauté qui arrive). Le ton se lit aussi à l'icône, jamais à la seule couleur du cadre.
 */
@Composable
fun MessageStrip(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val message = messageFor(state)
    Box(
        modifier.fillMaxWidth().height(Dimens.messageStrip).padding(horizontal = Spacing.m, vertical = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        if (message != null) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(Dimens.cardRadius))
                    .background(DaraColors.Paper)
                    .border(Dimens.border, message.tone.border, RoundedCornerShape(Dimens.cardRadius))
                    .padding(horizontal = Spacing.m, vertical = Spacing.xxs)
                    .testTag("conseil")
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.icon != null) {
                    Icon(message.icon, contentDescription = null, tint = DaraColors.Ink, modifier = Modifier.size(Dimens.star))
                }
                Text(message.text, style = DaraTheme.type.bodyStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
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
