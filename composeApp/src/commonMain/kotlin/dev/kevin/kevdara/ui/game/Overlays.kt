package dev.kevin.kevdara.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevdara.game.GameEvent
import dev.kevin.kevdara.game.GameUiState
import dev.kevin.kevdara.game.Overlay
import dev.kevin.kevdara.resources.Res
import dev.kevin.kevdara.resources.draw_title
import dev.kevin.kevdara.resources.lost_puzzle
import dev.kevin.kevdara.resources.lost_replay
import dev.kevin.kevdara.resources.lost_title
import dev.kevin.kevdara.resources.pause_home
import dev.kevin.kevdara.resources.pause_restart
import dev.kevin.kevdara.resources.pause_resume
import dev.kevin.kevdara.resources.pause_rules
import dev.kevin.kevdara.resources.pause_saved
import dev.kevin.kevdara.resources.pause_title
import dev.kevin.kevdara.resources.player_name
import dev.kevin.kevdara.resources.rule_capture
import dev.kevin.kevdara.resources.rule_end
import dev.kevin.kevdara.resources.rule_goal
import dev.kevin.kevdara.resources.rule_move
import dev.kevin.kevdara.resources.rule_place
import dev.kevin.kevdara.resources.seed_line
import dev.kevin.kevdara.ui.components.AppButton
import dev.kevin.kevdara.ui.components.ButtonStyle
import dev.kevin.kevdara.ui.components.Mascot
import dev.kevin.kevdara.ui.components.Mood
import dev.kevin.kevdara.ui.components.Panel
import dev.kevin.kevdara.ui.components.Portrait
import dev.kevin.kevdara.ui.sable.SandText
import dev.kevin.kevdara.ui.sable.StoneTone
import dev.kevin.kevdara.ui.sable.drawPebble
import dev.kevin.kevdara.ui.text.goalText
import dev.kevin.kevdara.ui.text.label
import dev.kevin.kevdara.ui.text.text
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.DaraTheme
import dev.kevin.kevdara.ui.theme.Dimens
import dev.kevin.kevdara.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Voile sombre qui arrête les touchers : la table reste visible dessous, à sa place. */
@Composable
fun Scrim(
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(DaraColors.Scrim)
            .pointerInput(onDismiss) { detectTapGestures { onDismiss?.invoke() } },
        content = content,
    )
}

/** Fenêtre centrée sur le voile, de largeur bornée. */
@Composable
private fun CenterPanel(
    tag: String,
    onDismiss: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scrim(Modifier.testTag(tag), onDismiss = onDismiss) {
        Panel(
            Modifier
                .align(Alignment.Center)
                .padding(Spacing.xl)
                .widthIn(max = Dimens.menuMaxWidth)
                .fillMaxWidth(),
        ) { content() }
    }
}

@Composable
private fun Title(text: String) {
    SandText(text, DaraTheme.type.title, Modifier.fillMaxWidth().semantics { heading() }, textAlign = TextAlign.Start)
}

@Composable
private fun Body(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, style = DaraTheme.type.body, modifier = modifier.fillMaxWidth())
}

/** Pause : reprendre est le geste évident (toucher à côté reprend aussi) ; les règles du dara sont rappelées. */
@Composable
fun PauseSheet(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    CenterPanel("pause-fenetre", onDismiss = { onEvent(GameEvent.ResumeClicked) }) {
        Title(stringResource(Res.string.pause_title))
        Body(stringResource(Res.string.pause_saved))
        Text(stringResource(Res.string.pause_rules), style = DaraTheme.type.bodyStrong)
        val goal = state.goal
        val rules =
            listOfNotNull(
                goal?.let { stringResource(Res.string.rule_goal, goalText(it)) },
                stringResource(Res.string.rule_place),
                stringResource(Res.string.rule_move),
                stringResource(Res.string.rule_capture),
                stringResource(Res.string.rule_end),
            )
        rules.forEach { Rule(it) }
        AppButton(
            stringResource(Res.string.pause_resume),
            { onEvent(GameEvent.ResumeClicked) },
            Modifier.fillMaxWidth().testTag("reprendre"),
            ButtonStyle.PRIMARY,
        )
        AppButton(stringResource(Res.string.pause_restart), { onEvent(GameEvent.RestartClicked) }, Modifier.fillMaxWidth(), small = true)
        AppButton(
            stringResource(Res.string.pause_home),
            { onEvent(GameEvent.HomeClicked) },
            Modifier.fillMaxWidth().testTag("accueil"),
            small = true,
        )
    }
}

/** Une règle du rappel : un petit caillou blanc pour puce, la phrase à côté. */
@Composable
private fun Rule(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Canvas(Modifier.padding(top = Spacing.xs).size(Dimens.bullet).clearAndSetSemantics {}) {
            drawPebble(center, size.minDimension / 2 * BULLET, StoneTone.WHITE)
        }
        Text(text, style = DaraTheme.type.label, modifier = Modifier.weight(1f))
    }
}

/**
 * Échec (ou partie nulle) : court, expliqué, sans punition. Qui a gagné, la règle à retenir, et la
 * même partie se rejoue en un toucher (son numéro est affiché : on peut aussi le noter).
 */
@Composable
fun LostOverlay(
    overlay: Overlay.Lost,
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    Scrim(Modifier.testTag("echec")) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(Spacing.l)
                .padding(bottom = Spacing.xxl)
                .widthIn(max = Dimens.contentMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val rival = overlay.rival
            if (rival != null && !overlay.draw) {
                Portrait(rival, Modifier.size(Dimens.portrait))
            } else {
                Mascot(if (overlay.draw) Mood.THINK else Mood.SAD, Modifier.size(Dimens.portrait))
            }
            Panel(Modifier.fillMaxWidth()) {
                val title =
                    when {
                        overlay.draw -> stringResource(Res.string.draw_title)
                        state.goal != null -> stringResource(Res.string.lost_puzzle)
                        rival != null -> stringResource(Res.string.lost_title, stringResource(rival.label))
                        else -> stringResource(Res.string.lost_title, stringResource(Res.string.player_name, 2))
                    }
                Title(title)
                Body(stringResource(overlay.tip.text), Modifier.padding(bottom = Spacing.s))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    AppButton(
                        stringResource(Res.string.lost_replay),
                        { onEvent(GameEvent.RestartClicked) },
                        Modifier.fillMaxWidth().testTag("rejouer"),
                        ButtonStyle.PRIMARY,
                    )
                    AppButton(
                        stringResource(Res.string.pause_home),
                        { onEvent(GameEvent.HomeClicked) },
                        Modifier.fillMaxWidth().testTag("echec-accueil"),
                        ButtonStyle.GHOST,
                        small = true,
                    )
                }
                SeedLine(overlay.seed)
            }
        }
    }
}

/** Le numéro de la partie : de quoi la rejouer à l'identique (même tirage, mêmes réponses). */
@Composable
fun SeedLine(seed: Long) {
    Text(
        stringResource(Res.string.seed_line, seed.toString()),
        style = DaraTheme.type.caption,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().testTag("graine"),
    )
}

private const val BULLET = 0.8f
