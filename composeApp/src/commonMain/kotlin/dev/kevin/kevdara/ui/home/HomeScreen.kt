package dev.kevin.kevdara.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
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
import dev.kevin.kevdara.resources.pause_resume
import dev.kevin.kevdara.resources.settings_title
import dev.kevin.kevdara.resources.stars
import dev.kevin.kevdara.resources.streak
import dev.kevin.kevdara.resources.upcoming
import dev.kevin.kevdara.resources.verb_play
import dev.kevin.kevdara.ui.components.AppButton
import dev.kevin.kevdara.ui.components.ButtonStyle
import dev.kevin.kevdara.ui.components.DaraIcons
import dev.kevin.kevdara.ui.components.LocalUiFeedback
import dev.kevin.kevdara.ui.components.Mascot
import dev.kevin.kevdara.ui.components.Mood
import dev.kevin.kevdara.ui.components.SandStar
import dev.kevin.kevdara.ui.components.ScreenBackground
import dev.kevin.kevdara.ui.components.StoneIconButton
import dev.kevin.kevdara.ui.components.pulse
import dev.kevin.kevdara.ui.pieces.drawBoard
import dev.kevin.kevdara.ui.pieces.drawPiece
import dev.kevin.kevdara.ui.sable.FingerStroke
import dev.kevin.kevdara.ui.sable.SandText
import dev.kevin.kevdara.ui.sable.SketchText
import dev.kevin.kevdara.ui.sable.Tally
import dev.kevin.kevdara.ui.sable.drawBirdTracks
import dev.kevin.kevdara.ui.sable.fingerFrame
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
 * L'accueil, tracé dans le sable : le nom du jeu écrit en grand et de travers, en haut à gauche, un
 * trait qui se retrace dessous ; Kalo près d'un coin de plateau où trois galets sont alignés ; puis
 * l'étape en cours, comptée en bâtonnets. Un seul gros galet, sous le pouce, pose le prochain défi ;
 * les autres façons de jouer sont trois cases tracées au doigt sous lui.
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
            Column(Modifier.fillMaxWidth().height(buttonTop)) {
                TopRow(state, onEvent)
                Signature()
                Scene(Modifier.weight(1f).fillMaxWidth(), min(Dimens.mascotBig, screen * MASCOT_SHARE))
                Journey(state)
            }
            Column(
                Modifier.align(Alignment.TopCenter).offset(y = buttonTop).padding(horizontal = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                val beat by pulse(active = state.level == 1 && !state.inProgress)
                AppButton(
                    stringResource(if (state.inProgress) Res.string.pause_resume else Res.string.verb_play),
                    { onEvent(HomeEvent.PlayClicked) },
                    Modifier
                        .widthIn(min = Dimens.buttonMinWidth)
                        .testTag("jouer")
                        .graphicsLayer {
                            scaleX = 1f + beat * PLAY_GROW
                            scaleY = 1f + beat * PLAY_GROW
                        },
                    ButtonStyle.PRIMARY,
                    caption = stringResource(Res.string.game_challenge, state.level),
                )
                Modes(state, onEvent)
            }
        }
    }
}

/** Étoiles à gauche, dans un rond tracé ; carnet de route et réglages à droite, sur deux cailloux. */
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
                .fingerFrame(seed = 2)
                .padding(horizontal = Spacing.m, vertical = Spacing.s)
                .clearAndSetSemantics { contentDescription = starsLabel },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            SandStar(lit = true)
            SketchText("${state.stars}", DaraTheme.type.number)
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End)) {
            StoneIconButton(
                DaraIcons.Album,
                stringResource(Res.string.album_title),
                { onEvent(HomeEvent.AlbumClicked) },
                Modifier.testTag("carnet"),
            )
            StoneIconButton(
                DaraIcons.Settings,
                stringResource(Res.string.settings_title),
                { onEvent(HomeEvent.SettingsClicked) },
                Modifier.testTag("reglages"),
            )
        }
    }
}

/** La signature : le nom du jeu griffé en grand, de travers, et le trait que le doigt retrace dessous. */
@Composable
private fun Signature() {
    Column(
        Modifier.padding(start = Spacing.xl, top = Spacing.m).graphicsLayer {
            rotationZ = Dimens.logoTilt
            transformOrigin = TransformOrigin(0f, 1f)
        },
    ) {
        SandText(
            stringResource(Res.string.app_title),
            DaraTheme.type.logo,
            Modifier.semantics { heading() },
            maxLines = 1,
            depth = Spacing.xxs,
        )
        FingerStroke(Modifier.width(Dimens.logoStrokeWidth).height(Dimens.logoStroke))
    }
}

/**
 * Kalo, à droite, regarde un coin de plateau creusé dans le sable : trois galets alignés, la règle du
 * jeu en une image. Derrière lui, ses traces de pattes descendent du nom du jeu.
 */
@Composable
private fun Scene(
    modifier: Modifier,
    mascot: Dp,
) {
    Box(modifier.padding(horizontal = Spacing.l)) {
        Canvas(Modifier.fillMaxSize().clearAndSetSemantics {}) {
            val from = Offset(size.width * TRACKS_FROM_X, 0f)
            val to = Offset(size.width * TRACKS_TO_X, size.height * TRACKS_TO_Y)
            drawBirdTracks(from, to, TRACKS, Dimens.trackToe.toPx())
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Canvas(
                Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .padding(Spacing.xs)
                    .clearAndSetSemantics {},
            ) {
                val cell = size.minDimension / SKETCH_CELLS
                val inset = cell * SKETCH_RIM
                drawBoard(0, Offset(inset, inset), Size(cell * SKETCH, cell * SKETCH), cell, SKETCH, SKETCH)

                fun hole(
                    col: Int,
                    row: Int,
                ) = Offset(inset + (col + 0.5f) * cell, inset + (row + 0.5f) * cell)
                for (col in 0 until SKETCH) drawPiece(0, hole(col, 1), cell * SKETCH_PIECE)
                drawPiece(1, hole(1, 0), cell * SKETCH_PIECE)
                drawPiece(1, hole(2, 2), cell * SKETCH_PIECE)
            }
            Mascot(Mood.HAPPY, Modifier.size(mascot))
        }
    }
}

/** Où en est la campagne : l'étape en cours, le chemin jusqu'au prochain coffre compté en bâtonnets, la règle qui arrive. */
@Composable
private fun Journey(state: HomeUiState) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.xl).padding(bottom = Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        val beyond = state.level > Campaign.LEVELS
        SketchText(stringResource(if (beyond) Res.string.game_beyond else stageName(state.stage)), DaraTheme.type.heading, maxLines = 1)
        if (!beyond) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Tally(Campaign.STAGE - state.toChest, Campaign.STAGE, Modifier.width(Dimens.tallyWidth), centered = false)
                Text(pluralStringResource(Res.plurals.chest_in, state.toChest, state.toChest), style = DaraTheme.type.label)
            }
        }
        state.nextFeature?.let {
            Text(stringResource(Res.string.upcoming, stringResource(it.label), it.at), style = DaraTheme.type.label)
        }
    }
}

/** Les autres façons de jouer, en trois cases tracées : le défi du jour (fermé au début), la partie libre, à deux. */
@Composable
private fun Modes(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    Row(Modifier.widthIn(max = Dimens.menuMaxWidth + Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        val daily =
            when {
                !state.dailyOpen -> stringResource(Res.string.home_daily_locked, HomeViewModel.DAILY_FROM)
                state.dailyDone -> stringResource(Res.string.home_daily_done)
                state.streak > 0 -> pluralStringResource(Res.plurals.streak, state.streak, state.streak)
                else -> stringResource(Res.string.game_daily)
            }
        ModeTile(
            if (state.dailyOpen) DaraIcons.Calendar else DaraIcons.Lock,
            daily,
            "jour",
            Modifier.weight(1f),
            enabled = state.dailyOpen && !state.dailyDone,
        ) { onEvent(HomeEvent.DailyClicked) }
        ModeTile(DaraIcons.Board, stringResource(Res.string.game_free), "libre", Modifier.weight(1f)) { onEvent(HomeEvent.FreeClicked) }
        ModeTile(DaraIcons.Duo, stringResource(Res.string.game_duo), "deux", Modifier.weight(1f)) { onEvent(HomeEvent.DuoClicked) }
    }
}

/** Une case de mode : son icône et son nom dedans (jamais l'icône seule), cernés d'un trait de doigt. */
@Composable
private fun ModeTile(
    icon: ImageVector,
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val feedback = LocalUiFeedback.current
    Column(
        modifier
            .heightIn(min = Dimens.modeHeight)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .testTag(tag)
            .clickable(enabled = enabled, role = Role.Button) {
                feedback()
                onClick()
            }.fingerFrame(seed = tag.length + label.length)
            .padding(horizontal = Spacing.s, vertical = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = DaraColors.Ink, modifier = Modifier.size(Dimens.icon))
        Text(label, style = DaraTheme.type.label.copy(color = DaraColors.Ink), textAlign = TextAlign.Center, maxLines = 2)
    }
}

private const val BUTTON_AT = 0.73f
private const val MASCOT_SHARE = 0.24f
private const val PLAY_GROW = 0.05f
private const val DISABLED_ALPHA = 0.5f
private const val SKETCH = 3
private const val TRACKS = 7
private const val TRACKS_FROM_X = 0.8f
private const val TRACKS_TO_X = 0.72f
private const val TRACKS_TO_Y = 0.6f
private const val SKETCH_CELLS = 3.5f
private const val SKETCH_RIM = 0.25f
private const val SKETCH_PIECE = 0.34f
