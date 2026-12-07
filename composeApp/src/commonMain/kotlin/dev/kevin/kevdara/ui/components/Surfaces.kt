package dev.kevin.kevdara.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import dev.kevin.kevdara.ui.sable.SandText
import dev.kevin.kevdara.ui.sable.sandGround
import dev.kevin.kevdara.ui.sable.sandPatch
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.DaraTheme
import dev.kevin.kevdara.ui.theme.Dimens
import dev.kevin.kevdara.ui.theme.Spacing

/** Fond de tous les écrans : le sol de sable, contenu dans la zone sûre. */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .sandGround()
            .safeDrawingPadding(),
        content = content,
    )
}

/** Plage de sable lissée et cernée d'un sillon : le support des textes hors du plateau. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    seed: Int = 0,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .sandPatch(seed)
            .padding(horizontal = Spacing.l, vertical = Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
        content = content,
    )
}

/** Écran secondaire (réglages, carnet) : caillou de retour, titre tracé, contenu centré de largeur bornée. */
@Composable
fun MenuScaffold(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    tag: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    ScreenBackground(Modifier.testTag(tag)) {
        Column(Modifier.fillMaxSize().padding(horizontal = Spacing.l)) {
            Row(Modifier.fillMaxWidth().height(Dimens.topBar), verticalAlignment = Alignment.CenterVertically) {
                StoneIconButton(DaraIcons.Back, backLabel, onBack, Modifier.testTag("retour"))
                SandText(
                    title,
                    DaraTheme.type.title,
                    Modifier.padding(start = Spacing.m).semantics { heading() },
                    maxLines = 1,
                    thicken = true,
                )
            }
            Column(
                Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth().align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
                content = content,
            )
        }
    }
}

/** Une étoile gagnée, blanche et cernée de brun pour se lire sur le sable ; creuse sinon. */
@Composable
fun SandStar(
    lit: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = Dimens.star,
) {
    Box(modifier.size(size).clearAndSetSemantics {}) {
        Icon(
            DaraIcons.StarLine,
            contentDescription = null,
            tint = if (lit) DaraColors.Groove else DaraColors.InkFaint,
            modifier = Modifier.size(size),
        )
        if (lit) Icon(DaraIcons.Star, contentDescription = null, tint = DaraColors.White, modifier = Modifier.size(size))
    }
}

const val MAX_STARS = 3
