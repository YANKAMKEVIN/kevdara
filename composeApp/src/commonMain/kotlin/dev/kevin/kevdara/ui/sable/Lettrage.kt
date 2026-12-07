package dev.kevin.kevdara.ui.sable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevdara.ui.theme.DaraColors

/**
 * Le lettrage du jeu : un texte tracé dans le sable. Sous les lettres, leur double clair décalé vers
 * le bas à droite fait la crête du sillon ; sur le voile sombre ([crest] foncé), il fait leur ombre.
 * [thicken] : aux tailles de titre d'écran, un cerne de la même encre épaissit les lettres hachurées.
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
    thicken: Boolean = false,
) {
    Box(modifier) {
        Text(
            text,
            style = style.copy(color = crest),
            textAlign = textAlign,
            maxLines = maxLines,
            modifier = Modifier.offset(depth, depth).clearAndSetSemantics {},
        )
        if (thicken) {
            Text(
                text,
                style = style.cerne(),
                textAlign = textAlign,
                maxLines = maxLines,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        Text(text, style = style, textAlign = textAlign, maxLines = maxLines)
    }
}

/**
 * Les petits titres (étape, partie, outils, rubriques) : les lettres hachurées de Cabin Sketch,
 * épaissies d'un cerne de la même encre pour rester franches à 22 sp, sans crête (elle les brouille).
 */
@Composable
fun SketchText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Box(modifier) {
        Text(text, style = style.cerne(), textAlign = textAlign, maxLines = maxLines, modifier = Modifier.clearAndSetSemantics {})
        Text(text, style = style, textAlign = textAlign, maxLines = maxLines)
    }
}

/** Le même style, dessiné au trait : posé sous le texte plein, il en épaissit les lettres. */
@Composable
fun TextStyle.cerne(): TextStyle {
    val width = with(LocalDensity.current) { CERNE.toPx() }
    return copy(drawStyle = Stroke(width, join = StrokeJoin.Round))
}

private val DEPTH = 1.5.dp
private val CERNE = 1.dp
