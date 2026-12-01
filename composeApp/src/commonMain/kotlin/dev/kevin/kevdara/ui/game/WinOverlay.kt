package dev.kevin.kevdara.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import dev.kevin.kevdara.domain.campaign.Campaign
import dev.kevin.kevdara.game.GameEvent
import dev.kevin.kevdara.game.GameMode
import dev.kevin.kevdara.game.GameUiState
import dev.kevin.kevdara.game.Overlay
import dev.kevin.kevdara.resources.Res
import dev.kevin.kevdara.resources.chest_in
import dev.kevin.kevdara.resources.game_challenge
import dev.kevin.kevdara.resources.pause_home
import dev.kevin.kevdara.resources.stars
import dev.kevin.kevdara.resources.streak
import dev.kevin.kevdara.resources.win_chest_open
import dev.kevin.kevdara.resources.win_continue
import dev.kevin.kevdara.resources.win_duo
import dev.kevin.kevdara.resources.win_new_game
import dev.kevin.kevdara.resources.win_praise_help
import dev.kevin.kevdara.resources.win_praise_match
import dev.kevin.kevdara.resources.win_praise_puzzle
import dev.kevin.kevdara.resources.win_praise_puzzle_one
import dev.kevin.kevdara.resources.win_unlock
import dev.kevin.kevdara.ui.components.AppButton
import dev.kevin.kevdara.ui.components.ButtonStyle
import dev.kevin.kevdara.ui.components.DaraIcons
import dev.kevin.kevdara.ui.components.LocalAnimated
import dev.kevin.kevdara.ui.components.MAX_STARS
import dev.kevin.kevdara.ui.components.Mascot
import dev.kevin.kevdara.ui.components.Mood
import dev.kevin.kevdara.ui.components.OutlinedText
import dev.kevin.kevdara.ui.components.Panel
import dev.kevin.kevdara.ui.components.ProgressPill
import dev.kevin.kevdara.ui.text.label
import dev.kevin.kevdara.ui.text.stageName
import dev.kevin.kevdara.ui.text.victoryTitle
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.DaraTheme
import dev.kevin.kevdara.ui.theme.Dimens
import dev.kevin.kevdara.ui.theme.Spacing
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Victoire. Le bouton « défi suivant » est là tout de suite, sous le pouce : la fête (titre, Kalo qui
 * ouvre les ailes ou sourit selon la partie, étoiles qui tombent une à une toutes les 300 ms,
 * confettis) se joue autour sans faire attendre.
 */
@Composable
fun WinOverlay(
    overlay: Overlay.Won,
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
    onStar: (Int) -> Unit,
    onChest: () -> Unit,
) {
    val mode = state.mode
    val duo = mode is GameMode.Table && mode.setup.duo
    val animated = LocalAnimated.current
    var shown by remember { mutableIntStateOf(if (animated) 0 else overlay.stars) }
    LaunchedEffect(Unit) {
        if (animated) {
            repeat(overlay.stars) { i ->
                delay(STAGGER_MS)
                shown = i + 1
                onStar(i)
            }
            delay(STAGGER_MS)
        }
        if (overlay.chest >= 0) onChest()
    }
    Scrim(Modifier.testTag("victoire")) {
        if (animated) Confetti(Modifier.fillMaxSize())
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screen = maxHeight
            val buttonTop = screen * BUTTON_AT
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(buttonTop)
                    .padding(horizontal = Spacing.l)
                    .padding(top = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
            ) {
                OutlinedText(
                    stringResource(victoryTitle(overlay.title)),
                    DaraTheme.type.display,
                    DaraColors.Ink,
                    Modifier.semantics { heading() },
                    fill = Brush.verticalGradient(listOf(DaraColors.White, DaraColors.Sun)),
                    outlineWidth = Dimens.titleOutline,
                )
                val mood = if (overlay.stars == MAX_STARS || overlay.title % 2 == 0) Mood.CHEER else Mood.HAPPY
                Mascot(mood, Modifier.size(min(Dimens.mascot, screen * MASCOT_SHARE)))
                if (!duo) Stars(overlay.stars, shown)
                Panel(Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth()) {
                    if (duo) {
                        Text(
                            stringResource(Res.string.win_duo, overlay.camp + 1, overlay.piecesLeft),
                            style = DaraTheme.type.bodyStrong,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Rewards(overlay)
                    }
                    SeedLine(overlay.seed)
                }
            }
            WinButtons(mode, onEvent, Modifier.align(Alignment.TopCenter).offset(y = buttonTop))
        }
    }
}

/** Sous le pouce : la suite (défi suivant, nouvelle partie ou retour du défi du jour), et l'accueil. */
@Composable
private fun WinButtons(
    mode: GameMode,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        AppButton(
            when (mode) {
                is GameMode.Challenge -> stringResource(Res.string.game_challenge, mode.number + 1)
                is GameMode.Daily -> stringResource(Res.string.win_continue)
                is GameMode.Table -> stringResource(Res.string.win_new_game)
            },
            { onEvent(GameEvent.NextClicked) },
            Modifier.widthIn(min = Dimens.buttonMinWidth).testTag("suivant"),
            ButtonStyle.PRIMARY,
        )
        if (mode !is GameMode.Daily) {
            AppButton(
                stringResource(Res.string.pause_home),
                { onEvent(GameEvent.HomeClicked) },
                Modifier.testTag("victoire-accueil"),
                ButtonStyle.GHOST,
                small = true,
            )
        }
    }
}

/** Les étoiles gagnées tombent une à une, avec un rebond ; les autres restent creuses. */
@Composable
private fun Stars(
    earned: Int,
    shown: Int,
) {
    val label = pluralStringResource(Res.plurals.stars, earned, earned)
    Row(Modifier.semantics { contentDescription = label }, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        repeat(MAX_STARS) { i ->
            val lit = i < shown
            val scale = remember { Animatable(1f) }
            LaunchedEffect(lit) {
                if (lit) {
                    scale.snapTo(POP_FROM)
                    scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                }
            }
            Icon(
                DaraIcons.Star,
                contentDescription = null,
                tint = if (lit) DaraColors.Sun else DaraColors.White.copy(alpha = EMPTY_STAR),
                modifier =
                    Modifier.size(starSize(i)).graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    },
            )
        }
    }
}

private fun starSize(index: Int): Dp = if (index == 1) Dimens.starBig else Dimens.starBig * SIDE_STAR

/** Ce que la victoire rapporte : la phrase sur la performance, puis la prochaine récompense, toujours visible. */
@Composable
private fun Rewards(overlay: Overlay.Won) {
    val helped = overlay.hints > 0 || overlay.undos > 0
    Text(
        when {
            !overlay.puzzle -> stringResource(Res.string.win_praise_match, overlay.piecesLeft, overlay.captures)
            helped -> stringResource(Res.string.win_praise_help, overlay.moves)
            overlay.moves <= 1 -> stringResource(Res.string.win_praise_puzzle_one)
            else -> stringResource(Res.string.win_praise_puzzle, overlay.moves)
        },
        style = DaraTheme.type.bodyStrong,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    when {
        overlay.chest >= 0 ->
            Text(
                stringResource(Res.string.win_chest_open, stringResource(stageName(overlay.chest))),
                style = DaraTheme.type.body,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().testTag("coffre"),
            )
        overlay.toChest > 0 -> {
            ProgressPill((Campaign.STAGE - overlay.toChest) / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth())
            Text(
                pluralStringResource(Res.plurals.chest_in, overlay.toChest, overlay.toChest),
                style = DaraTheme.type.label,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    overlay.unlocks?.let {
        Text(
            stringResource(Res.string.win_unlock, stringResource(it.label)),
            style = DaraTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (overlay.streak > 0) {
        Text(
            pluralStringResource(Res.plurals.streak, overlay.streak, overlay.streak),
            style = DaraTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private const val STAGGER_MS = 300L
private const val BUTTON_AT = 0.73f
private const val MASCOT_SHARE = 0.2f
private const val POP_FROM = 0.2f
private const val EMPTY_STAR = 0.35f
private const val SIDE_STAR = 0.8f
