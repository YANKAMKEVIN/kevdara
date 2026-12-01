package dev.kevin.kevdara.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevdara.ui.pieces.drawPiece
import dev.kevin.kevdara.ui.theme.DaraColors

/** Humeurs de Kalo, le calao mascotte. */
enum class Mood { HAPPY, CHEER, SAD, THINK }

/**
 * Kalo, le petit calao de la cour : plumage noir, ventre blanc, œil cerclé de bleu et grand bec
 * jaune surmonté de son casque orange. Il serre un pion en terre cuite sous l'aile et suit l'humeur
 * du moment : ailes grandes ouvertes et pion levé pour la fête, bec baissé quand on perd, aile au
 * bec quand il réfléchit. Dessiné en code.
 */
@Composable
fun Mascot(
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.clearAndSetSemantics {}) { drawMascot(mood) }
}

/** Dessine Kalo dans tout l'espace disponible. */
fun DrawScope.drawMascot(mood: Mood) = drawMascot(mood, center, size.minDimension)

/** Dessine Kalo dans le carré de côté [side] centré en [middle] (sert aussi aux portraits). */
@Suppress("LongMethod")
fun DrawScope.drawMascot(
    mood: Mood,
    middle: Offset,
    side: Float,
) {
    val u = side / UNITS
    val left = middle.x - side / 2
    val top = middle.y - side / 2

    fun at(
        x: Float,
        y: Float,
    ) = Offset(left + x * u, top + y * u)

    fun oval(
        color: Color,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
    ) = drawOval(color, at(x, y), Size(w * u, h * u))

    val bow = if (mood == Mood.SAD) 6f else 0f
    // Ombre et pattes.
    oval(DaraColors.Shadow, 22f, 90f, 56f, 8f)
    for (x in listOf(42f, 56f)) {
        drawLine(MascotColors.Leg, at(x, 80f), at(x, 92f), 3.5f * u, StrokeCap.Round)
        drawLine(MascotColors.Leg, at(x, 92f), at(x - 4f, 94f), 3f * u, StrokeCap.Round)
        drawLine(MascotColors.Leg, at(x, 92f), at(x + 4f, 94f), 3f * u, StrokeCap.Round)
    }
    // La longue queue noire bordée de blanc, puis le corps et le ventre blanc.
    val tail = Path()
    tail.moveTo(left + 30 * u, top + 70 * u)
    tail.lineTo(left + 12 * u, top + 92 * u)
    tail.lineTo(left + 22 * u, top + 94 * u)
    tail.lineTo(left + 38 * u, top + 76 * u)
    tail.close()
    drawPath(tail, MascotColors.Feather)
    drawLine(MascotColors.Belly, at(12f, 92f), at(22f, 94f), 2.5f * u, StrokeCap.Round)
    oval(MascotColors.Feather, 24f, 40f, 54f, 46f)
    oval(MascotColors.Belly, 38f, 52f, 30f, 32f)
    // Les ailes : repliées (le pion serré dessous), ou grandes ouvertes, le pion levé.
    if (mood == Mood.CHEER) {
        wing(at(28f, 56f), at(4f, 30f), at(12f, 64f), u)
        wing(at(74f, 56f), at(98f, 30f), at(90f, 64f), u)
        drawPiece(0, at(92f, 26f), 7f * u)
    } else {
        drawPiece(0, at(30f, 72f), 7f * u)
        oval(MascotColors.FeatherDark, 22f, 48f, 18f, 28f)
        drawLine(MascotColors.Belly, at(25f, 70f), at(36f, 73f), 2.4f * u, StrokeCap.Round)
        if (mood == Mood.THINK) {
            wing(at(72f, 56f), at(70f, 36f + bow), at(80f, 60f), u)
        } else {
            oval(MascotColors.FeatherDark, 64f, 48f, 16f, 28f)
        }
    }
    // La tête, l'œil cerclé de bleu, puis le grand bec et son casque.
    oval(MascotColors.Feather, 34f, 12f + bow, 34f, 32f)
    head(mood, left, top + bow * u, u)
    eye(mood, at(46f, 25f + bow), u)
}

/** Le grand bec jaune, courbé vers le bas (plus bas encore quand Kalo est triste), et le casque orange dessus. */
private fun DrawScope.head(
    mood: Mood,
    left: Float,
    top: Float,
    u: Float,
) {
    val droop = if (mood == Mood.SAD) 10f else 0f
    val beak = Path()
    beak.moveTo(left + 58 * u, top + 22 * u)
    beak.quadraticTo(left + 82 * u, top + 22 * u, left + 92 * u, top + (38 + droop) * u)
    beak.quadraticTo(left + 76 * u, top + 34 * u, left + 60 * u, top + 34 * u)
    beak.close()
    drawPath(beak, MascotColors.Beak)
    val lineFrom = Offset(left + 60 * u, top + 29 * u)
    val lineTo = Offset(left + 84 * u, top + (32 + droop / 2) * u)
    drawLine(MascotColors.BeakLine, lineFrom, lineTo, 1.4f * u, StrokeCap.Round)
    val casque = Path()
    casque.moveTo(left + 56 * u, top + 22 * u)
    casque.quadraticTo(left + 66 * u, top + 8 * u, left + 82 * u, top + 18 * u)
    casque.quadraticTo(left + 70 * u, top + 20 * u, left + 60 * u, top + 24 * u)
    casque.close()
    drawPath(casque, MascotColors.Casque)
}

/** Une aile ouverte : un éventail de [root] vers [tip], qui retombe vers [low], bordé de blanc. */
private fun DrawScope.wing(
    root: Offset,
    tip: Offset,
    low: Offset,
    u: Float,
) {
    val p = Path()
    p.moveTo(root.x, root.y)
    p.quadraticTo(tip.x, tip.y + 4 * u, tip.x, tip.y)
    p.quadraticTo((tip.x + low.x) / 2, (tip.y + low.y) / 2 + 6 * u, low.x, low.y)
    p.close()
    drawPath(p, MascotColors.FeatherDark)
    drawLine(MascotColors.Belly, tip, Offset((tip.x + low.x) / 2, (tip.y + low.y) / 2 + 3 * u), 2.4f * u, StrokeCap.Round)
}

private fun DrawScope.eye(
    mood: Mood,
    c: Offset,
    u: Float,
) {
    drawCircle(MascotColors.EyeRing, 6.5f * u, c)
    drawCircle(DaraColors.White, 4.5f * u, c)
    when (mood) {
        Mood.CHEER -> {
            val arc = Path()
            arc.moveTo(c.x - 3.5f * u, c.y + 1 * u)
            arc.quadraticTo(c.x, c.y - 4 * u, c.x + 3.5f * u, c.y + 1 * u)
            drawPath(arc, DaraColors.Ink, style = Stroke(2.2f * u, cap = StrokeCap.Round))
        }
        Mood.THINK -> drawCircle(DaraColors.Ink, 2.4f * u, c + Offset(1.4f * u, -1.6f * u))
        Mood.SAD -> {
            drawCircle(DaraColors.Ink, 2.4f * u, c + Offset(0f, 1.2f * u))
            drawLine(DaraColors.Ink, c + Offset(-5f * u, -5f * u), c + Offset(4f * u, -6.5f * u), 2f * u, StrokeCap.Round)
        }
        Mood.HAPPY -> {
            drawCircle(DaraColors.Ink, 2.4f * u, c)
            drawCircle(DaraColors.White, 0.9f * u, c + Offset(-0.9f * u, -1f * u))
        }
    }
}

private object MascotColors {
    val Feather = Color(0xFF2B2A30)
    val FeatherDark = Color(0xFF1C1B20)
    val Belly = Color(0xFFF6F1E6)
    val Beak = Color(0xFFF2C230)
    val BeakLine = Color(0xFFB8860B)
    val Casque = Color(0xFFE0632A)
    val EyeRing = Color(0xFF7FB6E0)
    val Leg = Color(0xFF55505A)
}

private const val UNITS = 100f
