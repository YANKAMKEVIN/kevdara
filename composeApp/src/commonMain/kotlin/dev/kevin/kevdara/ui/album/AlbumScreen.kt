package dev.kevin.kevdara.ui.album

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevdara.domain.campaign.Campaign
import dev.kevin.kevdara.presentation.album.AlbumUiState
import dev.kevin.kevdara.presentation.album.AlbumViewModel
import dev.kevin.kevdara.presentation.album.StageCard
import dev.kevin.kevdara.resources.Res
import dev.kevin.kevdara.resources.album_best_streak
import dev.kevin.kevdara.resources.album_beyond
import dev.kevin.kevdara.resources.album_board
import dev.kevin.kevdara.resources.album_board_locked
import dev.kevin.kevdara.resources.album_boards
import dev.kevin.kevdara.resources.album_boards_text
import dev.kevin.kevdara.resources.album_locked
import dev.kevin.kevdara.resources.album_progress
import dev.kevin.kevdara.resources.album_stamp_done
import dev.kevin.kevdara.resources.album_stamp_todo
import dev.kevin.kevdara.resources.album_title
import dev.kevin.kevdara.resources.back
import dev.kevin.kevdara.resources.setup_score
import dev.kevin.kevdara.resources.stars
import dev.kevin.kevdara.ui.components.DaraIcons
import dev.kevin.kevdara.ui.components.MenuScaffold
import dev.kevin.kevdara.ui.components.Panel
import dev.kevin.kevdara.ui.components.ProgressPill
import dev.kevin.kevdara.ui.pieces.drawBoard
import dev.kevin.kevdara.ui.pieces.drawPiece
import dev.kevin.kevdara.ui.text.stageName
import dev.kevin.kevdara.ui.theme.BOARDS
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.DaraTheme
import dev.kevin.kevdara.ui.theme.Dimens
import dev.kevin.kevdara.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlbumScreen(viewModel: AlbumViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlbumScreenContent(state, viewModel::onBack, { viewModel.onBoardChosen(it) })
}

/**
 * Le carnet : une page par étape, tamponnée quand ses dix défis sont gagnés ; les plateaux ouverts
 * par les coffres (on choisit le sien) ; la meilleure série de défis du jour et les parties libres.
 */
@Composable
fun AlbumScreenContent(
    state: AlbumUiState,
    onBack: () -> Unit,
    onChooseBoard: (Int) -> Unit = {},
) {
    MenuScaffold(stringResource(Res.string.album_title), stringResource(Res.string.back), onBack, "ecran-carnet") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                pluralStringResource(Res.plurals.stars, state.stars, state.stars) + " · " +
                    pluralStringResource(Res.plurals.album_best_streak, state.bestStreak, state.bestStreak),
                style = DaraTheme.type.bodyStrong,
            )
            state.stages.forEach { Stage(it) }
            if (state.beyond > 0) {
                Text(pluralStringResource(Res.plurals.album_beyond, state.beyond, state.beyond), style = DaraTheme.type.body)
            }
            Boards(state, onChooseBoard)
            if (state.tablePlayed > 0) {
                Text(stringResource(Res.string.setup_score, state.tableWins, state.tablePlayed), style = DaraTheme.type.body)
            }
        }
    }
}

@Composable
private fun Stage(card: StageCard) {
    val reached = card.won > 0 || card.current
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (reached) DaraColors.Paper else DaraColors.SandDeep)
            .border(Dimens.border, if (card.current) DaraColors.Action else DaraColors.SandLine, shape)
            .padding(Spacing.m)
            .testTag("etape-${card.index}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Stamp(card)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(stringResource(stageName(card.index)), style = DaraTheme.type.heading)
            if (reached) {
                ProgressPill(card.won / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth())
                Text(
                    stringResource(Res.string.album_progress, card.won, Campaign.STAGE) + " · " +
                        pluralStringResource(Res.plurals.stars, card.stars, card.stars),
                    style = DaraTheme.type.label,
                )
            } else {
                Text(stringResource(Res.string.album_locked, card.index * Campaign.STAGE + 1), style = DaraTheme.type.label)
            }
        }
    }
}

/** Le tampon de l'étape : trois pions alignés à l'encre une fois gagnée, un cadenas sinon. */
@Composable
private fun Stamp(card: StageCard) {
    val label = stringResource(if (card.stamped) Res.string.album_stamp_done else Res.string.album_stamp_todo)
    Box(Modifier.size(Dimens.stamp).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        if (card.stamped) {
            Canvas(Modifier.size(Dimens.stamp).rotate(STAMP_TILT).clearAndSetSemantics {}) {
                val r = size.minDimension / 2
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(DaraColors.Us, r * OUTER, c, style = Stroke(r * RING))
                drawCircle(DaraColors.Us, r * INNER, c, style = Stroke(r * THIN))
                for (k in -1..1) drawPiece(card.index % 2, c + Offset(k * r * SYMBOL * 2.2f, 0f), r * SYMBOL)
            }
        } else {
            Icon(DaraIcons.Lock, contentDescription = null, tint = DaraColors.InkFaint, modifier = Modifier.size(Dimens.icon))
        }
    }
}

/** Les plateaux : un de départ, un par coffre ouvert ; les autres restent sous cadenas. */
@Composable
private fun Boards(
    state: AlbumUiState,
    onChoose: (Int) -> Unit,
) {
    Panel(Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.album_boards), style = DaraTheme.type.heading)
        Text(stringResource(Res.string.album_boards_text), style = DaraTheme.type.label)
        List(BOARDS.size) { it }.chunked(BOARDS_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                row.forEach { i -> BoardSwatch(i, open = i < state.boardsOpen, chosen = i == state.board) { onChoose(i) } }
            }
        }
    }
}

@Composable
private fun BoardSwatch(
    index: Int,
    open: Boolean,
    chosen: Boolean,
    onClick: () -> Unit,
) {
    val label =
        if (open) stringResource(Res.string.album_board, index + 1) else stringResource(Res.string.album_board_locked, index + 1)
    Box(
        Modifier
            .size(Dimens.backSwatch)
            .clip(RoundedCornerShape(Dimens.chip / 2))
            .border(if (chosen) Dimens.border * 2 else 0.dp, DaraColors.Action, RoundedCornerShape(Dimens.chip / 2))
            .selectable(chosen, enabled = open, role = Role.RadioButton, onClick = onClick)
            .testTag("plateau-$index")
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(Dimens.backSwatch).clearAndSetSemantics {}) {
            val cell = size.minDimension / SWATCH_CELLS
            val inset = cell * SWATCH_RIM
            drawBoard(index, Offset(inset, inset), Size(cell * 2, cell * 2), cell, 2, 2)
            if (!open) drawRect(DaraColors.Ink.copy(alpha = LOCKED_VEIL))
        }
        if (!open) Icon(DaraIcons.Lock, contentDescription = null, tint = DaraColors.White, modifier = Modifier.size(Dimens.icon))
        if (chosen) Icon(DaraIcons.Check, contentDescription = null, tint = DaraColors.Ink, modifier = Modifier.size(Dimens.icon))
    }
}

private const val STAMP_TILT = -12f
private const val OUTER = 0.9f
private const val INNER = 0.72f
private const val RING = 0.1f
private const val THIN = 0.04f
private const val SYMBOL = 0.2f
private const val BOARDS_PER_ROW = 4
private const val SWATCH_CELLS = 2.4f
private const val SWATCH_RIM = 0.2f
private const val LOCKED_VEIL = 0.45f
