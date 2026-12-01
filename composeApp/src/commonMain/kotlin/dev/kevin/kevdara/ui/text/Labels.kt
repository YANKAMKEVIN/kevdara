package dev.kevin.kevdara.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevdara.domain.campaign.Feature
import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.game.GameUiState
import dev.kevin.kevdara.resources.Res
import dev.kevin.kevdara.resources.camp_me
import dev.kevin.kevdara.resources.cell_empty
import dev.kevin.kevdara.resources.cell_forbidden
import dev.kevin.kevdara.resources.cell_label
import dev.kevin.kevdara.resources.cell_mine
import dev.kevin.kevdara.resources.cell_prey
import dev.kevin.kevdara.resources.cell_selected
import dev.kevin.kevdara.resources.cell_target
import dev.kevin.kevdara.resources.cell_theirs
import dev.kevin.kevdara.resources.feature_awa
import dev.kevin.kevdara.resources.feature_awa_text
import dev.kevin.kevdara.resources.feature_finish
import dev.kevin.kevdara.resources.feature_finish_text
import dev.kevin.kevdara.resources.feature_mariama
import dev.kevin.kevdara.resources.feature_mariama_text
import dev.kevin.kevdara.resources.feature_seydou
import dev.kevin.kevdara.resources.feature_seydou_text
import dev.kevin.kevdara.resources.feature_three_moves
import dev.kevin.kevdara.resources.feature_three_moves_text
import dev.kevin.kevdara.resources.feature_two_moves
import dev.kevin.kevdara.resources.feature_two_moves_text
import dev.kevin.kevdara.resources.opponent_awa
import dev.kevin.kevdara.resources.opponent_awa_text
import dev.kevin.kevdara.resources.opponent_issa
import dev.kevin.kevdara.resources.opponent_issa_text
import dev.kevin.kevdara.resources.opponent_mariama
import dev.kevin.kevdara.resources.opponent_mariama_text
import dev.kevin.kevdara.resources.opponent_seydou
import dev.kevin.kevdara.resources.opponent_seydou_text
import dev.kevin.kevdara.resources.player_name
import dev.kevin.kevdara.resources.stage_0
import dev.kevin.kevdara.resources.stage_1
import dev.kevin.kevdara.resources.stage_2
import dev.kevin.kevdara.resources.stage_3
import dev.kevin.kevdara.resources.stage_4
import dev.kevin.kevdara.resources.stage_5
import dev.kevin.kevdara.resources.win_title_0
import dev.kevin.kevdara.resources.win_title_1
import dev.kevin.kevdara.resources.win_title_2
import dev.kevin.kevdara.resources.win_title_3
import dev.kevin.kevdara.resources.win_title_4
import dev.kevin.kevdara.resources.win_title_5
import dev.kevin.kevdara.resources.win_title_6
import dev.kevin.kevdara.resources.win_title_7
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

val Opponent.label: StringResource
    get() =
        when (this) {
            Opponent.ISSA -> Res.string.opponent_issa
            Opponent.AWA -> Res.string.opponent_awa
            Opponent.SEYDOU -> Res.string.opponent_seydou
            Opponent.MARIAMA -> Res.string.opponent_mariama
        }

/** Sa façon de jouer, en une phrase. */
val Opponent.blurb: StringResource
    get() =
        when (this) {
            Opponent.ISSA -> Res.string.opponent_issa_text
            Opponent.AWA -> Res.string.opponent_awa_text
            Opponent.SEYDOU -> Res.string.opponent_seydou_text
            Opponent.MARIAMA -> Res.string.opponent_mariama_text
        }

/**
 * Nom d'un camp : « Toi » en bas et l'adversaire en haut ; à deux sur le même écran, « Joueur 1 »
 * (en bas) et « Joueur 2 » (en haut).
 */
@Composable
fun campName(
    camp: Int,
    state: GameUiState,
): String {
    val rival = state.rival
    return when {
        rival == null -> stringResource(Res.string.player_name, camp + 1)
        camp == 0 -> stringResource(Res.string.camp_me)
        else -> stringResource(rival.label)
    }
}

/** Un trou dit au lecteur d'écran : sa place, ce qu'il contient, et ce qu'on peut y faire. */
@Composable
fun cellLabel(
    state: GameUiState,
    cell: Int,
): String {
    val p = state.position
    val content =
        when (p.owner(cell)) {
            0 -> stringResource(Res.string.cell_mine, campName(0, state))
            1 -> stringResource(Res.string.cell_theirs, campName(1, state))
            else -> stringResource(Res.string.cell_empty)
        }
    val extra =
        when {
            cell == state.selected -> stringResource(Res.string.cell_selected)
            state.pending?.prey?.contains(cell) == true -> stringResource(Res.string.cell_prey)
            cell in state.targets -> stringResource(Res.string.cell_target)
            cell in state.forbidden -> stringResource(Res.string.cell_forbidden)
            else -> null
        }
    val what = if (extra == null) content else "$content, $extra"
    return stringResource(Res.string.cell_label, Board.row(cell) + 1, Board.col(cell) + 1, what)
}

val Feature.label: StringResource
    get() =
        when (this) {
            Feature.TWO_MOVES -> Res.string.feature_two_moves
            Feature.AWA -> Res.string.feature_awa
            Feature.FINISH -> Res.string.feature_finish
            Feature.SEYDOU -> Res.string.feature_seydou
            Feature.THREE_MOVES -> Res.string.feature_three_moves
            Feature.MARIAMA -> Res.string.feature_mariama
        }

/** La nouveauté expliquée en une phrase. */
val Feature.text: StringResource
    get() =
        when (this) {
            Feature.TWO_MOVES -> Res.string.feature_two_moves_text
            Feature.AWA -> Res.string.feature_awa_text
            Feature.FINISH -> Res.string.feature_finish_text
            Feature.SEYDOU -> Res.string.feature_seydou_text
            Feature.THREE_MOVES -> Res.string.feature_three_moves_text
            Feature.MARIAMA -> Res.string.feature_mariama_text
        }

/** Nom d'une étape de la campagne. */
fun stageName(stage: Int): StringResource =
    when (stage) {
        0 -> Res.string.stage_0
        1 -> Res.string.stage_1
        2 -> Res.string.stage_2
        3 -> Res.string.stage_3
        4 -> Res.string.stage_4
        else -> Res.string.stage_5
    }

/** Titres de victoire : ils tournent d'une partie à l'autre. */
fun victoryTitle(index: Int): StringResource =
    when (index) {
        0 -> Res.string.win_title_0
        1 -> Res.string.win_title_1
        2 -> Res.string.win_title_2
        3 -> Res.string.win_title_3
        4 -> Res.string.win_title_4
        5 -> Res.string.win_title_5
        6 -> Res.string.win_title_6
        else -> Res.string.win_title_7
    }
