package dev.kevin.kevdara.ui.sable

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import dev.kevin.kevdara.ui.theme.DaraColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Les traces de pattes d'un oiseau qui a marché de [from] à [to] : [count] empreintes à trois doigts
 * (longs de [toe]) et un ergot, un pas à gauche, un pas à droite, le long d'un chemin qui flâne.
 * Creusées comme les sillons (trait sombre, crête claire), sans rien allouer au dessin.
 */
fun DrawScope.drawBirdTracks(
    from: Offset,
    to: Offset,
    count: Int,
    toe: Float,
) {
    val along = to - from
    val length = along.getDistance()
    if (length <= 0f || count <= 0) return
    val dir = along / length
    val side = Offset(-dir.y, dir.x)
    val heading = atan2(dir.y, dir.x)
    val width = toe * TRACK_WIDTH
    for (i in 0 until count) {
        val t = (i + 0.5f) / count
        val sway = sin(t * TURN) * length * TRACK_SWAY
        val foot = if (i % 2 == 0) 1f else -1f
        val at = from + along * t + side * (sway + foot * toe * TRACK_GAP)
        for (k in -1..1) {
            val angle = heading + k * TOE_SPREAD
            dent(at, at + Offset(cos(angle), sin(angle)) * toe, width)
        }
        dent(at, at - dir * (toe * HEEL), width)
    }
}

/** Un petit creux droit dans le sable : le trait sombre et sa crête claire. */
private fun DrawScope.dent(
    from: Offset,
    to: Offset,
    width: Float,
) {
    val crest = Offset(width * CREST, width * CREST)
    drawLine(DaraColors.SandLight, from + crest, to + crest, width, StrokeCap.Round)
    drawLine(DaraColors.Groove, from, to, width, StrokeCap.Round, alpha = TRACK_ALPHA)
}

private const val TURN = (2 * PI).toFloat()
private const val TRACK_WIDTH = 0.26f
private const val TRACK_SWAY = 0.06f
private const val TRACK_GAP = 0.9f
private const val TOE_SPREAD = 0.55f
private const val HEEL = 0.45f
private const val CREST = 0.5f
private const val TRACK_ALPHA = 0.75f
