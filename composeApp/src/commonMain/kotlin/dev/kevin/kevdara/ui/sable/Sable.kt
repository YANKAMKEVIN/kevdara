package dev.kevin.kevdara.ui.sable

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.Dimens

/**
 * La matière du jeu : le sol de sable de tous les écrans. Un dégradé du sable sec au sable humide,
 * quelques rides de vent et un semis de grains sombres et clairs, calculés une fois par taille
 * d'écran puis seulement redessinés (aucune allocation par image).
 */
fun Modifier.sandGround(seed: Int = 1): Modifier =
    drawWithCache {
        val wash = Brush.verticalGradient(listOf(DaraColors.SandLight, DaraColors.Sand, DaraColors.SandDamp))
        val count = (size.width * size.height / (density * density) / GRAIN_AREA).toInt()
        val dark = grains(size, count, seed)
        val light = grains(size, count / 2, seed + 1)
        val ripples = ripples(size, RIPPLE_GAP.toPx(), seed)
        val fine = GRAIN.toPx()
        onDrawBehind {
            drawRect(wash)
            drawPath(ripples, DaraColors.Groove, alpha = RIPPLE_ALPHA, style = Stroke(fine, cap = StrokeCap.Round))
            drawPoints(dark, PointMode.Points, DaraColors.Groove, fine, StrokeCap.Round, alpha = DARK_ALPHA)
            drawPoints(light, PointMode.Points, DaraColors.White, fine, StrokeCap.Round, alpha = LIGHT_ALPHA)
        }
    }

/**
 * Une plage de sable lissée de la paume puis cernée d'un sillon tracé au doigt : le support des
 * textes hors du plateau, à la place des cartes arrondies. Opaque, elle tient aussi sur le voile sombre.
 */
fun Modifier.sandPatch(seed: Int = 0): Modifier =
    drawWithCache {
        val edge = smoothPath(tracePoints(size, EDGE_INSET.toPx(), Dimens.cardRadius.toPx(), EDGE_WOBBLE.toPx(), seed), closed = true)
        val inner = Dimens.cardRadius.toPx() - TRACE_INSET.toPx()
        val trace = smoothPath(tracePoints(size, TRACE_INSET.toPx(), inner, TRACE_WOBBLE.toPx(), seed + 7, OVERLAP), closed = false)
        val fill = Brush.verticalGradient(listOf(DaraColors.SandLight, DaraColors.Sand))
        val specks = grains(size, (size.width * size.height / (density * density) / GRAIN_AREA / 2).toInt(), seed + 3)
        val width = Dimens.groove.toPx()
        val drop = DROP.toPx()
        val fine = GRAIN.toPx()
        onDrawBehind {
            translate(top = drop) { drawPath(edge, DaraColors.Shadow) }
            drawPath(edge, fill)
            drawPoints(specks, PointMode.Points, DaraColors.Groove, fine, StrokeCap.Round, alpha = DARK_ALPHA)
            drawGroove(trace, width)
        }
    }

/**
 * Un cadre tracé d'un seul geste du doigt autour du contenu : choix d'une liste, bouton secondaire,
 * outil. [chosen] le marque d'un sillon plus appuyé sur un fond lissé (jamais la seule couleur : une
 * coche ou un galet le dit aussi).
 */
fun Modifier.fingerFrame(
    seed: Int = 0,
    chosen: Boolean = false,
    radius: Dp = FRAME_RADIUS,
): Modifier =
    drawWithCache {
        val inset = FRAME_INSET.toPx()
        val edge = smoothPath(tracePoints(size, inset, radius.toPx(), TRACE_WOBBLE.toPx(), seed, OVERLAP), closed = false)
        val bed = smoothPath(tracePoints(size, inset, radius.toPx(), 0f, seed), closed = true)
        val width = if (chosen) Dimens.groove.toPx() else Dimens.grooveThin.toPx()
        onDrawBehind {
            if (chosen) drawPath(bed, DaraColors.SandDamp)
            drawGroove(edge, width, color = if (chosen) DaraColors.Ink else DaraColors.Groove)
        }
    }

/**
 * Un sillon : le trait sombre que laisse le doigt et, juste en dessous à droite, la crête claire du
 * sable repoussé. C'est ce relief qui fait lire le trait comme creusé, et non comme imprimé.
 */
fun DrawScope.drawGroove(
    path: Path,
    width: Float,
    alpha: Float = 1f,
    color: Color = DaraColors.Groove,
) {
    val round = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    translate(width * CREST, width * CREST) { drawPath(path, DaraColors.SandLight, alpha, round) }
    drawPath(path, color, alpha * GROOVE_ALPHA, round)
}

/** Un bâtonnet posé de [from] à [to] : une brindille brune, un reflet clair sur le dessus. */
fun DrawScope.drawStick(
    from: Offset,
    to: Offset,
    width: Float,
    color: Color = DaraColors.Them,
    alpha: Float = 1f,
) {
    drawLine(
        DaraColors.Shadow,
        from + Offset(0f, width * STICK_DROP),
        to + Offset(0f, width * STICK_DROP),
        width,
        StrokeCap.Round,
        alpha = alpha,
    )
    drawLine(color, from, to, width, StrokeCap.Round, alpha = alpha)
    val lift = Offset(-width * STICK_SHINE, -width * STICK_SHINE)
    drawLine(DaraColors.SandLight, from + lift, to + lift, width * STICK_SHINE, StrokeCap.Round, alpha = alpha * SHINE_ALPHA)
}

/** [count] grains semés dans [size], toujours aux mêmes places pour une même [seed]. */
internal fun grains(
    size: Size,
    count: Int,
    seed: Int,
): List<Offset> = List(count.coerceAtLeast(0)) { i -> Offset(grain(2 * i, seed) * size.width, grain(2 * i + 1, seed) * size.height) }

/** Des rides de vent : de longues lignes à peine ondulées, tous les [gap] pixels. */
private fun ripples(
    size: Size,
    gap: Float,
    seed: Int,
): Path {
    val path = Path()
    val rows = (size.height / gap).toInt()
    for (row in 0..rows) {
        val y = row * gap + gap * grain(row, seed + 11)
        val from = size.width * RIPPLE_SPAN * grain(row, seed + 12)
        val to = from + size.width * (RIPPLE_SPAN + RIPPLE_SPAN * grain(row, seed + 13))
        val bend = gap * RIPPLE_BEND * (grain(row, seed + 14) - 0.5f)
        path.moveTo(from, y)
        path.quadraticTo((from + to) / 2, y + bend, to, y)
    }
    return path
}

private val GRAIN = 1.2.dp
private val RIPPLE_GAP = 46.dp
private val EDGE_INSET = 1.dp
private val EDGE_WOBBLE = 1.dp
private val TRACE_INSET = 7.dp
private val TRACE_WOBBLE = 1.4.dp
private val FRAME_INSET = 3.dp
private val FRAME_RADIUS = 16.dp
private val DROP = 3.dp
private const val GRAIN_AREA = 380f
private const val DARK_ALPHA = 0.3f
private const val LIGHT_ALPHA = 0.55f
private const val RIPPLE_ALPHA = 0.14f
private const val RIPPLE_SPAN = 0.4f
private const val RIPPLE_BEND = 0.5f
private const val OVERLAP = 0.05f
private const val CREST = 0.45f
private const val GROOVE_ALPHA = 0.9f
private const val STICK_DROP = 0.35f
private const val STICK_SHINE = 0.28f
private const val SHINE_ALPHA = 0.5f
