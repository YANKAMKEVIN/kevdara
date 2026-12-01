package dev.kevin.kevdara.ui.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevdara.domain.campaign.Campaign
import dev.kevin.kevdara.presentation.home.HomeEvent
import dev.kevin.kevdara.presentation.home.HomeUiState
import dev.kevin.kevdara.presentation.home.HomeViewModel
import dev.kevin.kevdara.resources.Res
import dev.kevin.kevdara.resources.album_title
import dev.kevin.kevdara.resources.app_title
import dev.kevin.kevdara.resources.chest_in
import dev.kevin.kevdara.resources.game_beyond
import dev.kevin.kevdara.resources.game_challenge
import dev.kevin.kevdara.resources.game_daily
import dev.kevin.kevdara.resources.game_duo
import dev.kevin.kevdara.resources.game_free
import dev.kevin.kevdara.resources.home_daily_done
import dev.kevin.kevdara.resources.home_daily_locked
import dev.kevin.kevdara.resources.home_resume
import dev.kevin.kevdara.resources.settings_title
import dev.kevin.kevdara.resources.stars
import dev.kevin.kevdara.resources.streak
import dev.kevin.kevdara.resources.upcoming
import dev.kevin.kevdara.ui.components.AppButton
import dev.kevin.kevdara.ui.components.ButtonStyle
import dev.kevin.kevdara.ui.components.DaraIcons
import dev.kevin.kevdara.ui.components.Mascot
import dev.kevin.kevdara.ui.components.Mood
import dev.kevin.kevdara.ui.components.OutlinedText
import dev.kevin.kevdara.ui.components.ProgressPill
import dev.kevin.kevdara.ui.components.RoundIconButton
import dev.kevin.kevdara.ui.components.ScreenBackground
import dev.kevin.kevdara.ui.components.pulse
import dev.kevin.kevdara.ui.text.label
import dev.kevin.kevdara.ui.text.stageName
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.DaraTheme
import dev.kevin.kevdara.ui.theme.Dimens
import dev.kevin.kevdara.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreenContent(state, viewModel::onEvent)
}

/**
 * L'accueil : un seul gros bouton, sous le pouce, qui lance le prochain défi. Autour : le titre, Kalo,
 * l'étape en cours, le prochain coffre et la nouveauté qui arrive. Les autres façons de jouer (défi du jour,
 * partie libre, à deux) sont de petites icônes sous le bouton.
 */
@Composable
fun HomeScreenContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    ScreenBackground(Modifier.testTag("ecran-accueil")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screen = maxHeight
            val buttonTop = screen * BUTTON_AT
            Column(Modifier.fillMaxWidth().height(buttonTop), horizontalAlignment = Alignment.CenterHorizontally) {
                TopRow(state, onEvent)
                Column(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.l),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
                ) {
                    OutlinedText(
                        stringResource(Res.string.app_title),
                        DaraTheme.type.display,
                        DaraColors.Ink,
                        Modifier.semantics { heading() },
                        fill = Brush.verticalGradient(listOf(DaraColors.White, DaraColors.Sun)),
                        outlineWidth = Dimens.logoOutline,
                    )
                    Mascot(Mood.HAPPY, Modifier.size(min(Dimens.mascotBig, screen * MASCOT_SHARE)))
                    Journey(state)
                }
            }
            Column(
                Modifier.align(Alignment.TopCenter).offset(y = buttonTop).padding(horizontal = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                val beat by pulse(active = state.level == 1 && !state.inProgress)
                AppButton(
                    stringResource(if (state.inProgress) Res.string.home_resume else Res.string.game_challenge, state.level),
                    { onEvent(HomeEvent.PlayClicked) },
                    Modifier
                        .widthIn(min = Dimens.buttonMinWidth)
                        .testTag("jouer")
                        .graphicsLayer {
                            scaleX = 1f + beat * PLAY_GROW
                            scaleY = 1f + beat * PLAY_GROW
                        },
                    ButtonStyle.PRIMARY,
                )
                Modes(state, onEvent)
            }
        }
    }
}

/** Étoiles à gauche ; carnet de route et réglages à droite. */
@Composable
private fun TopRow(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val starsLabel = pluralStringResource(Res.plurals.stars, state.stars, state.stars)
    Row(
        Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Row(
            Modifier
                .clip(CircleShape)
                .background(DaraColors.Paper)
                .padding(horizontal = Spacing.m, vertical = Spacing.xs)
                .clearAndSetSemantics { contentDescription = starsLabel },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(DaraIcons.Star, contentDescription = null, tint = DaraColors.SunDeep, modifier = Modifier.size(Dimens.star))
            Text("${state.stars}", style = DaraTheme.type.number)
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End)) {
            RoundIconButton(
                DaraIcons.Album,
                stringResource(Res.string.album_title),
                { onEvent(HomeEvent.AlbumClicked) },
                Modifier.testTag("carnet"),
            )
            RoundIconButton(
                DaraIcons.Settings,
                stringResource(Res.string.settings_title),
                { onEvent(HomeEvent.SettingsClicked) },
                Modifier.testTag("reglages"),
            )
        }
    }
}

/** Où en est la campagne : l'étape en cours, le chemin jusqu'au prochain coffre, la règle qui arrive. */
@Composable
private fun Journey(state: HomeUiState) {
    Column(
        Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        val beyond = state.level > Campaign.LEVELS
        Text(
            stringResource(if (beyond) Res.string.game_beyond else stageName(state.stage)),
            style = DaraTheme.type.heading,
            textAlign = TextAlign.Center,
        )
        if (!beyond) {
            ProgressPill((Campaign.STAGE - state.toChest) / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth(PILL_WIDTH))
            Text(pluralStringResource(Res.plurals.chest_in, state.toChest, state.toChest), style = DaraTheme.type.label)
        }
        state.nextFeature?.let {
            Text(
                stringResource(Res.string.upcoming, stringResource(it.label), it.at),
                style = DaraTheme.type.label,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Les autres façons de jouer, en petites icônes : le défi du jour (fermé au début), la partie libre, à deux. */
@Composable
private fun Modes(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
        val daily =
            when {
                !state.dailyOpen -> stringResource(Res.string.home_daily_locked, HomeViewModel.DAILY_FROM)
                state.dailyDone -> stringResource(Res.string.home_daily_done)
                state.streak > 0 -> pluralStringResource(Res.plurals.streak, state.streak, state.streak)
                else -> stringResource(Res.string.game_daily)
            }
        ModeIcon(
            if (state.dailyOpen) DaraIcons.Calendar else DaraIcons.Lock,
            daily,
            "jour",
            enabled = state.dailyOpen && !state.dailyDone,
        ) { onEvent(HomeEvent.DailyClicked) }
        ModeIcon(DaraIcons.Board, stringResource(Res.string.game_free), "libre") { onEvent(HomeEvent.FreeClicked) }
        ModeIcon(DaraIcons.Duo, stringResource(Res.string.game_duo), "deux") { onEvent(HomeEvent.DuoClicked) }
    }
}

/** Une petite icône de mode, son nom dessous (jamais l'icône seule). */
@Composable
private fun ModeIcon(
    icon: ImageVector,
    label: String,
    tag: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Column(
        Modifier.widthIn(min = Dimens.toolWidth, max = Dimens.toolWidth * 1.4f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        RoundIconButton(icon, label, onClick, Modifier.testTag(tag), enabled = enabled, size = Dimens.modeIcon)
        Text(
            label,
            style = DaraTheme.type.label,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

private const val BUTTON_AT = 0.73f
private const val MASCOT_SHARE = 0.24f
private const val PILL_WIDTH = 0.7f
private const val PLAY_GROW = 0.05f
