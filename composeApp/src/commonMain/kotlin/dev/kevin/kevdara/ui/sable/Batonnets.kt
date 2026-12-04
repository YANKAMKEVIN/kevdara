package dev.kevin.kevdara.ui.sable

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.Dimens

/**
 * Le compte en bâtonnets, à la place d'une jauge : [done] brindilles posées sur [of], par paquets de
 * cinq (la cinquième barre les quatre autres). Celles qui restent à gagner ne sont que leur place
 * tracée dans le sable. [centered] : au milieu de sa largeur, sinon calé au début. Décoratif : le
 * texte voisin dit toujours le compte.
 */
@Composable
fun Tally(
    done: Int,
    of: Int,
    modifier: Modifier = Modifier,
    centered: Boolean = true,
) {
    Canvas(modifier.height(Dimens.tally).clearAndSetSemantics {}) {
        val tall = size.height * STICK_HEIGHT
        val gap = tall * STICK_GAP
        val bundle = gap * (BUNDLE - 2)
        val bundles = (of + BUNDLE - 1) / BUNDLE
        val total = bundles * bundle + (bundles - 1) * gap * BUNDLE_GAP
        val left = if (centered) (size.width - total) / 2 else gap * CROSS_REACH
        val top = (size.height - tall) / 2
        val width = tall * STICK_WIDTH
        for (i in 0 until of) {
            val x0 = left + (i / BUNDLE) * (bundle + gap * BUNDLE_GAP)
            val k = i % BUNDLE
            val lean = (grain(i, of) - 0.5f) * gap * STICK_LEAN
            val from = if (k < BUNDLE - 1) Offset(x0 + k * gap + lean, top) else Offset(x0 - gap * CROSS_REACH, top + tall * CROSS_TOP)
            val to =
                if (k <
                    BUNDLE - 1
                ) {
                    Offset(x0 + k * gap - lean, top + tall)
                } else {
                    Offset(x0 + bundle + gap * CROSS_REACH, top + tall * CROSS_BOTTOM)
                }
            if (i < done) {
                drawStick(from, to, width, DaraColors.Ink)
            } else {
                drawLine(DaraColors.Groove, from, to, width * PLACE_WIDTH, alpha = PLACE_ALPHA)
            }
        }
    }
}

private const val BUNDLE = 5
private const val STICK_HEIGHT = 0.8f
private const val STICK_GAP = 0.42f
private const val STICK_WIDTH = 0.15f
private const val STICK_LEAN = 0.3f
private const val BUNDLE_GAP = 2.2f
private const val CROSS_REACH = 0.5f
private const val CROSS_TOP = 0.72f
private const val CROSS_BOTTOM = 0.24f
private const val PLACE_WIDTH = 0.7f
private const val PLACE_ALPHA = 0.35f
