package dev.kevin.kevdara.ui.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevdara.domain.campaign.Campaign
import dev.kevin.kevdara.game.GameEvent
import dev.kevin.kevdara.game.GameMode
import dev.kevin.kevdara.game.GameUiState
import dev.kevin.kevdara.game.Overlay
import dev.kevin.kevdara.resources.Res
import dev.kevin.kevdara.resources.game_beyond
import dev.kevin.kevdara.resources.game_challenge
import dev.kevin.kevdara.resources.game_daily
import dev.kevin.kevdara.resources.game_duo
import dev.kevin.kevdara.resources.game_free
import dev.kevin.kevdara.resources.game_hard
import dev.kevin.kevdara.resources.game_pause
import dev.kevin.kevdara.resources.game_vs
import dev.kevin.kevdara.resources.tool_hint
import dev.kevin.kevdara.resources.tool_restart
import dev.kevin.kevdara.resources.tool_undo
import dev.kevin.kevdara.ui.components.DaraIcons
import dev.kevin.kevdara.ui.components.LocalUiFeedback
import dev.kevin.kevdara.ui.components.StoneIconButton
import dev.kevin.kevdara.ui.sable.FLAT
import dev.kevin.kevdara.ui.sable.SketchText
import dev.kevin.kevdara.ui.sable.StoneTone
import dev.kevin.kevdara.ui.sable.fingerFrame
import dev.kevin.kevdara.ui.sable.stone
import dev.kevin.kevdara.ui.text.goalText
import dev.kevin.kevdara.ui.text.label
import dev.kevin.kevdara.ui.text.stageName
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.DaraTheme
import dev.kevin.kevdara.ui.theme.Dimens
import dev.kevin.kevdara.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Barre du haut : le caillou de pause à gauche, la partie et son but tracés à côté, recommencer à droite. */
@Composable
fun GameTopBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        StoneIconButton(
            DaraIcons.Pause,
            stringResource(Res.string.game_pause),
            { onEvent(GameEvent.PauseClicked) },
            Modifier.testTag("pause"),
        )
        Column(Modifier.weight(1f)) {
            val (title, subtitle) = titles(state)
            SketchText(title, DaraTheme.type.heading, Modifier.semantics { heading() }, maxLines = 1)
            Text(subtitle, style = DaraTheme.type.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        StoneIconButton(
            DaraIcons.Restart,
            stringResource(Res.string.tool_restart),
            { onEvent(GameEvent.RestartClicked) },
            Modifier.testTag("recommencer"),
            enabled = state.overlay == Overlay.None,
        )
    }
}

/**
 * Titre de la partie selon le mode, et en dessous ce qu'il faut faire : le but du problème avec les
 * coups qui restent, ou contre qui l'on joue.
 */
@Composable
private fun titles(state: GameUiState): Pair<String, String> {
    val goal = state.goal
    val left = state.movesLeft
    val rival = state.rival
    val subtitle =
        when {
            goal != null -> goalText(if (left != null) goal.copy(moves = maxOf(left, 1)) else goal)
            rival != null -> stringResource(Res.string.game_vs, stringResource(rival.label))
            else -> ""
        }
    return when (val mode = state.mode) {
        is GameMode.Challenge -> {
            val n = mode.number
            val title = stringResource(Res.string.game_challenge, n)
            title to
                when {
                    goal != null -> subtitle
                    n > Campaign.LEVELS -> stringResource(Res.string.game_beyond) + " · " + subtitle
                    Campaign.isHard(n) -> stringResource(Res.string.game_hard) + " · " + subtitle
                    else -> stringResource(stageName(Campaign.stage(n)))
                }
        }
        is GameMode.Daily -> stringResource(Res.string.game_daily) to subtitle
        is GameMode.Table -> stringResource(if (mode.setup.duo) Res.string.game_duo else Res.string.game_free) to subtitle
    }
}

/**
 * Les outils sous le pouce, deux mots dans deux cases tracées : revenir sur son dernier coup (le coup
 * de l'adversaire est repris avec lui) et l'indice (gratuit, sans limite : il montre un trou et dit
 * pourquoi, sans jouer).
 */
@Composable
fun GameToolBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val free = state.overlay == Overlay.None
    Row(
        Modifier.fillMaxWidth().height(Dimens.toolBar).padding(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tool(DaraIcons.Undo, stringResource(Res.string.tool_undo), "annuler", enabled = free && state.canUndo) {
            onEvent(GameEvent.UndoClicked)
        }
        Tool(
            DaraIcons.Hint,
            stringResource(Res.string.tool_hint),
            "indice",
            enabled = free && state.myTurn && state.pending == null,
            selected = state.hint != null,
        ) { onEvent(GameEvent.HintClicked) }
    }
}

/** Un outil : son icône et son mot dans une case tracée au doigt. [selected] en fait un galet sombre. */
@Composable
private fun Tool(
    icon: ImageVector,
    label: String,
    tag: String,
    enabled: Boolean,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val ink = if (selected) StoneTone.DARK.content else DaraColors.Ink
    Row(
        Modifier
            .widthIn(min = Dimens.toolWidth)
            .height(Dimens.toolHeight)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .testTag(tag)
            .semantics { this.selected = selected }
            .clickable(enabled = enabled, role = Role.Button) {
                feedback()
                onClick()
            }.then(if (selected) Modifier.stone(StoneTone.DARK, tag.length, FLAT) else Modifier.fingerFrame(tag.length))
            .padding(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(Dimens.icon))
        SketchText(label, DaraTheme.type.heading.copy(color = ink), maxLines = 1)
    }
}

private const val DISABLED_ALPHA = 0.45f
