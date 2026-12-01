package dev.kevin.kevdara.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevdara.domain.ai.Reason
import dev.kevin.kevdara.domain.campaign.Lesson
import dev.kevin.kevdara.domain.model.Goal
import dev.kevin.kevdara.domain.model.GoalKind
import dev.kevin.kevdara.domain.model.Refusal
import dev.kevin.kevdara.domain.session.Tip
import dev.kevin.kevdara.resources.Res
import dev.kevin.kevdara.resources.goal_capture
import dev.kevin.kevdara.resources.goal_capture_one
import dev.kevin.kevdara.resources.goal_win
import dev.kevin.kevdara.resources.goal_win_one
import dev.kevin.kevdara.resources.hint_block
import dev.kevin.kevdara.resources.hint_capture_now
import dev.kevin.kevdara.resources.hint_fork
import dev.kevin.kevdara.resources.hint_place_build
import dev.kevin.kevdara.resources.hint_place_deny
import dev.kevin.kevdara.resources.hint_prepare
import dev.kevin.kevdara.resources.hint_wait
import dev.kevin.kevdara.resources.lesson_align
import dev.kevin.kevdara.resources.lesson_exactly_three
import dev.kevin.kevdara.resources.lesson_finish
import dev.kevin.kevdara.resources.lesson_full_game
import dev.kevin.kevdara.resources.lesson_placement
import dev.kevin.kevdara.resources.lesson_three_moves
import dev.kevin.kevdara.resources.lesson_two_moves
import dev.kevin.kevdara.resources.refused_bad_capture
import dev.kevin.kevdara.resources.refused_capture_required
import dev.kevin.kevdara.resources.refused_game_over
import dev.kevin.kevdara.resources.refused_must_place
import dev.kevin.kevdara.resources.refused_not_adjacent
import dev.kevin.kevdara.resources.refused_not_your_turn
import dev.kevin.kevdara.resources.refused_not_yours
import dev.kevin.kevdara.resources.refused_occupied
import dev.kevin.kevdara.resources.refused_stuck
import dev.kevin.kevdara.resources.refused_three_at_placement
import dev.kevin.kevdara.resources.tip_blocked
import dev.kevin.kevdara.resources.tip_draw
import dev.kevin.kevdara.resources.tip_four_in_row
import dev.kevin.kevdara.resources.tip_lost_pieces
import dev.kevin.kevdara.resources.tip_missed
import dev.kevin.kevdara.resources.tip_two_threats
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** La consigne d'un tutoriel : un seul geste, une seule règle. */
val Lesson.text: StringResource
    get() =
        when (this) {
            Lesson.ALIGN -> Res.string.lesson_align
            Lesson.EXACTLY_THREE -> Res.string.lesson_exactly_three
            Lesson.PLACEMENT -> Res.string.lesson_placement
            Lesson.FULL_GAME -> Res.string.lesson_full_game
            Lesson.TWO_MOVES -> Res.string.lesson_two_moves
            Lesson.FINISH -> Res.string.lesson_finish
            Lesson.THREE_MOVES -> Res.string.lesson_three_moves
        }

/** Pourquoi un coup est refusé, dit simplement : c'est la règle elle-même. */
val Refusal.text: StringResource
    get() =
        when (this) {
            Refusal.GAME_OVER -> Res.string.refused_game_over
            Refusal.NOT_YOUR_TURN -> Res.string.refused_not_your_turn
            Refusal.MUST_PLACE -> Res.string.refused_must_place
            Refusal.OCCUPIED -> Res.string.refused_occupied
            Refusal.THREE_AT_PLACEMENT -> Res.string.refused_three_at_placement
            Refusal.NOT_YOURS -> Res.string.refused_not_yours
            Refusal.NOT_ADJACENT -> Res.string.refused_not_adjacent
            Refusal.STUCK -> Res.string.refused_stuck
            Refusal.CAPTURE_REQUIRED -> Res.string.refused_capture_required
            Refusal.BAD_CAPTURE -> Res.string.refused_bad_capture
        }

/** L'indice dit POURQUOI ce trou (le trou lui-même brille) : le joueur fait le geste lui-même. */
val Reason.text: StringResource
    get() =
        when (this) {
            Reason.CAPTURE_NOW -> Res.string.hint_capture_now
            Reason.BLOCK -> Res.string.hint_block
            Reason.FORK -> Res.string.hint_fork
            Reason.PREPARE -> Res.string.hint_prepare
            Reason.PLACE_BUILD -> Res.string.hint_place_build
            Reason.PLACE_DENY -> Res.string.hint_place_deny
            Reason.WAIT -> Res.string.hint_wait
        }

/** La règle à retenir après une partie perdue. */
val Tip.text: StringResource
    get() =
        when (this) {
            Tip.FOUR_IN_ROW -> Res.string.tip_four_in_row
            Tip.TWO_THREATS -> Res.string.tip_two_threats
            Tip.MISSED -> Res.string.tip_missed
            Tip.LOST_PIECES -> Res.string.tip_lost_pieces
            Tip.BLOCKED -> Res.string.tip_blocked
            Tip.DRAW -> Res.string.tip_draw
        }

/** Le but d'un problème : « Prends un pion · 2 coups ». */
@Composable
fun goalText(goal: Goal): String =
    when {
        goal.kind == GoalKind.CAPTURE && goal.moves == 1 -> stringResource(Res.string.goal_capture_one)
        goal.kind == GoalKind.CAPTURE -> stringResource(Res.string.goal_capture, goal.moves)
        goal.moves == 1 -> stringResource(Res.string.goal_win_one)
        else -> stringResource(Res.string.goal_win, goal.moves)
    }
