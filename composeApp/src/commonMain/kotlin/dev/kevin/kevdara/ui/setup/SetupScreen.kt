package dev.kevin.kevdara.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Starter
import dev.kevin.kevdara.presentation.setup.SetupEvent
import dev.kevin.kevdara.presentation.setup.SetupUiState
import dev.kevin.kevdara.presentation.setup.SetupViewModel
import dev.kevin.kevdara.resources.Res
import dev.kevin.kevdara.resources.back
import dev.kevin.kevdara.resources.game_duo
import dev.kevin.kevdara.resources.game_free
import dev.kevin.kevdara.resources.setup_beaten
import dev.kevin.kevdara.resources.setup_duo_text
import dev.kevin.kevdara.resources.setup_opponent
import dev.kevin.kevdara.resources.setup_play
import dev.kevin.kevdara.resources.setup_resume
import dev.kevin.kevdara.resources.setup_score
import dev.kevin.kevdara.resources.setup_starter
import dev.kevin.kevdara.resources.setup_starter_draw
import dev.kevin.kevdara.resources.setup_starter_duo_me
import dev.kevin.kevdara.resources.setup_starter_duo_them
import dev.kevin.kevdara.resources.setup_starter_me
import dev.kevin.kevdara.resources.setup_starter_them
import dev.kevin.kevdara.ui.components.AppButton
import dev.kevin.kevdara.ui.components.ButtonStyle
import dev.kevin.kevdara.ui.components.DaraIcons
import dev.kevin.kevdara.ui.components.MenuScaffold
import dev.kevin.kevdara.ui.components.Panel
import dev.kevin.kevdara.ui.components.Portrait
import dev.kevin.kevdara.ui.text.blurb
import dev.kevin.kevdara.ui.text.label
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.DaraTheme
import dev.kevin.kevdara.ui.theme.Dimens
import dev.kevin.kevdara.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun SetupScreen(
    duo: Boolean,
    viewModel: SetupViewModel = koinViewModel { parametersOf(duo) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SetupScreenContent(state, viewModel::onEvent)
}

/**
 * La partie libre : seul, l'adversaire (de la plus tendre à la plus redoutable) et qui commence ; à
 * deux sur le même téléphone, seulement qui commence. « Jouer » lance une nouvelle partie numérotée.
 */
@Composable
fun SetupScreenContent(
    state: SetupUiState,
    onEvent: (SetupEvent) -> Unit,
) {
    val setup = state.setup
    val title = stringResource(if (setup.duo) Res.string.game_duo else Res.string.game_free)
    MenuScaffold(title, stringResource(Res.string.back), { onEvent(SetupEvent.BackClicked) }, "ecran-table") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            if (setup.duo) {
                Text(stringResource(Res.string.setup_duo_text), style = DaraTheme.type.body)
            } else {
                Panel(Modifier.fillMaxWidth()) {
                    Heading(stringResource(Res.string.setup_opponent))
                    Opponent.entries.forEach { opponent ->
                        OpponentRow(opponent, opponent == setup.opponent, state.beaten.getOrElse(opponent.ordinal) { 0 }) {
                            onEvent(SetupEvent.OpponentChosen(opponent))
                        }
                    }
                }
            }
            Panel(Modifier.fillMaxWidth()) {
                Heading(stringResource(Res.string.setup_starter))
                Starter.entries.forEach { starter ->
                    Choice(starterName(starter, setup.duo), null, setup.starter == starter, "commence-${starter.name.lowercase()}") {
                        onEvent(SetupEvent.StarterChosen(starter))
                    }
                }
            }
            if (!setup.duo && state.played > 0) {
                Text(
                    stringResource(Res.string.setup_score, state.wins, state.played),
                    style = DaraTheme.type.label,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AppButton(
                stringResource(Res.string.setup_play),
                { onEvent(SetupEvent.PlayClicked) },
                Modifier.fillMaxWidth().testTag("lancer"),
                ButtonStyle.PRIMARY,
            )
            if (state.canResume) {
                AppButton(
                    stringResource(Res.string.setup_resume),
                    { onEvent(SetupEvent.ResumeClicked) },
                    Modifier.fillMaxWidth().testTag("reprendre-table"),
                    small = true,
                )
            }
        }
    }
}

/** « Moi », « L'autre » ou « Tirage » (à deux : « Joueur 1 », « Joueur 2 », « Tirage »). */
@Composable
private fun starterName(
    starter: Starter,
    duo: Boolean,
): String =
    stringResource(
        when (starter) {
            Starter.ME -> if (duo) Res.string.setup_starter_duo_me else Res.string.setup_starter_me
            Starter.THEM -> if (duo) Res.string.setup_starter_duo_them else Res.string.setup_starter_them
            Starter.DRAW -> Res.string.setup_starter_draw
        },
    )

@Composable
private fun Heading(text: String) {
    Text(text, style = DaraTheme.type.heading, modifier = Modifier.semantics { heading() })
}

/** Un choix parmi d'autres (bouton radio) : son nom, une phrase, et la coche quand il est pris. */
@Composable
private fun Choice(
    title: String,
    text: String?,
    chosen: Boolean,
    tag: String,
    onChoose: () -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.iconButton)
            .clip(shape)
            .background(if (chosen) DaraColors.SandDeep else DaraColors.Paper)
            .border(Dimens.border, if (chosen) DaraColors.Action else DaraColors.SandLine, shape)
            .selectable(chosen, role = Role.RadioButton, onClick = onChoose)
            .padding(Spacing.s)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = DaraTheme.type.bodyStrong)
            if (text != null) Text(text, style = DaraTheme.type.label)
        }
        if (chosen) {
            Icon(
                DaraIcons.Check,
                contentDescription = null,
                tint = DaraColors.Action,
                modifier = Modifier.size(Dimens.icon),
            )
        }
    }
}

/** Un adversaire : portrait, nom, façon de jouer, victoires contre lui ; choisi ou non (coche, pas seulement couleur). */
@Composable
private fun OpponentRow(
    opponent: Opponent,
    chosen: Boolean,
    beaten: Int,
    onChoose: () -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (chosen) DaraColors.SandDeep else DaraColors.Paper)
            .border(Dimens.border, if (chosen) DaraColors.Action else DaraColors.SandLine, shape)
            .selectable(chosen, role = Role.RadioButton, onClick = onChoose)
            .padding(Spacing.s)
            .testTag("adversaire-${opponent.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Portrait(opponent, Modifier.size(Dimens.portraitSmall))
        Column(Modifier.weight(1f)) {
            Text(stringResource(opponent.label), style = DaraTheme.type.bodyStrong)
            Text(stringResource(opponent.blurb), style = DaraTheme.type.label)
            if (beaten > 0) Text(stringResource(Res.string.setup_beaten, beaten), style = DaraTheme.type.label)
        }
        if (chosen) {
            Icon(
                DaraIcons.Check,
                contentDescription = null,
                tint = DaraColors.Action,
                modifier = Modifier.size(Dimens.icon),
            )
        }
    }
}
