package dev.kevin.kevdara.ui.theme

import androidx.compose.ui.unit.dp

/** Espacements (jetons) : jamais de valeur en dur dans les écrans. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Tailles des éléments récurrents. */
object Dimens {
    /** Bouton principal : un grand galet d'au moins 240 x 52 dp, sous le pouce. */
    val buttonHeight = 64.dp
    val buttonHeightSmall = 50.dp
    val buttonMinWidth = 240.dp
    val iconButton = 48.dp
    val toolHeight = 54.dp
    val icon = 24.dp
    val border = 2.dp
    val contentMaxWidth = 520.dp
    val menuMaxWidth = 320.dp
    val cardRadius = 22.dp

    /** Largeur du sillon tracé au doigt, et de son jumeau fin. */
    val groove = 3.dp
    val grooveThin = 2.dp
    val topBar = 56.dp
    val toolBar = 80.dp
    val star = 22.dp
    val starBig = 54.dp
    val mascot = 150.dp
    val mascotBig = 190.dp
    val stamp = 64.dp
    val tally = 26.dp
    val logoStroke = 22.dp
    val logoStrokeWidth = 250.dp
    val logoTilt = -4f
    val tallyWidth = 132.dp
    val trackToe = 9.dp
    val hand = 54.dp
    val messageStrip = 56.dp
    val toolWidth = 132.dp
    val modeHeight = 64.dp
    val mascotSmall = 96.dp
    val chip = 36.dp
    val bullet = 12.dp
    val toggleWidth = 56.dp
    val toggleHeight = 30.dp
    val sliderHeight = 48.dp

    /** Cible tactile minimale. */
    val minTarget = 48.dp
    val portrait = 64.dp
    val portraitSmall = 52.dp
    val backSwatch = 54.dp
    val modeIcon = 60.dp
}
