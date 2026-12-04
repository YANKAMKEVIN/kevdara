package dev.kevin.kevdara.ui.sable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevdara.ui.theme.DaraColors

/**
 * Le lettrage du jeu : un texte tracé dans le sable. Sous les lettres, leur double clair décalé vers
 * le bas à droite fait la crête du sillon ; sur le voile sombre ([crest] foncé), il fait leur ombre.
 */
@Composable
fun SandText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
    crest: Color = DaraColors.SandLight,
    depth: Dp = DEPTH,
) {
    Box(modifier) {
        Text(
            text,
            style = style.copy(color = crest),
            textAlign = textAlign,
            maxLines = maxLines,
            modifier = Modifier.offset(depth, depth).clearAndSetSemantics {},
        )
        Text(text, style = style, textAlign = textAlign, maxLines = maxLines)
    }
}

private val DEPTH = 1.5.dp
