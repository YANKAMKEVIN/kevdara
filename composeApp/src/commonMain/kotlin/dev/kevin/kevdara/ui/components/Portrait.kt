package dev.kevin.kevdara.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Seat
import dev.kevin.kevdara.ui.theme.DaraColors

/** Portrait d'un adversaire (ou de Kalo le calao pour un joueur humain, si [opponent] est nul). */
@Composable
fun Portrait(
    opponent: Opponent?,
    modifier: Modifier = Modifier,
    mood: Mood = Mood.HAPPY,
) {
    Canvas(modifier.clearAndSetSemantics {}) {
        drawPortrait(opponent, Offset(size.width / 2, size.height / 2), size.minDimension / 2, mood)
    }
}

/** Portrait de la personne assise à une place : un adversaire, ou Kalo pour un joueur humain. */
@Composable
fun Portrait(
    seat: Seat,
    modifier: Modifier = Modifier,
    mood: Mood = Mood.HAPPY,
) = Portrait((seat as? Seat.Bot)?.opponent, modifier, mood)

/** Couleur de fond du médaillon de chaque adversaire (jamais seule : le visage et le nom suivent). */
val Opponent.tone: Color
    get() =
        when (this) {
            Opponent.ISSA -> Color(0xFFFFD873)
            Opponent.AWA -> Color(0xFFF6B7A6)
            Opponent.SEYDOU -> Color(0xFFA9D8C0)
            Opponent.MARIAMA -> Color(0xFFC9C0EC)
        }

/**
 * Médaillon rond de rayon [r] centré en [c] : Issa, ses cheveux ras et son maillot de foot, Awa et
 * ses deux macarons de tresses, Tonton Seydou le tailleur, sa calotte brodée, sa barbe et son mètre
 * ruban autour du cou, Mama Mariama, son grand foulard noué et ses créoles dorées.
 */
@Suppress("LongMethod", "CyclomaticComplexMethod")
fun DrawScope.drawPortrait(
    opponent: Opponent?,
    c: Offset,
    r: Float,
    mood: Mood = Mood.HAPPY,
) {
    drawCircle(DaraColors.Paper, r, c)
    if (opponent == null) {
        drawCircle(Color(0xFFFFE2B8), r * INNER, c)
        drawMascot(mood, c, 2 * r * INNER * MASCOT_FIT)
        drawCircle(DaraColors.SandLine, r, c, style = Stroke(r * RING))
        return
    }
    drawCircle(opponent.tone, r * INNER, c)
    val u = r / UNITS

    fun at(
        x: Float,
        y: Float,
    ) = Offset(c.x + x * u, c.y + y * u)
    val skin =
        when (opponent) {
            Opponent.ISSA -> Color(0xFF7A4A2C)
            Opponent.AWA -> Color(0xFF8A5A3B)
            Opponent.SEYDOU -> Color(0xFF5A3420)
            Opponent.MARIAMA -> Color(0xFF6B4026)
        }
    // Épaules et habit.
    val cloth =
        when (opponent) {
            Opponent.ISSA -> Color(0xFF2E7D4F)
            Opponent.AWA -> Color(0xFFE0482B)
            Opponent.SEYDOU -> Color(0xFFF4EEE2)
            Opponent.MARIAMA -> Color(0xFF6A3FA0)
        }
    drawOval(cloth, at(-56f, 48f), Size(112 * u, 70 * u))
    // Coiffures derrière la tête.
    when (opponent) {
        Opponent.AWA -> {
            drawCircle(Color(0xFF2B1C12), 17 * u, at(-30f, -44f))
            drawCircle(Color(0xFF2B1C12), 17 * u, at(30f, -44f))
        }
        Opponent.MARIAMA -> drawOval(Color(0xFF0F7173), at(-46f, -80f), Size(92 * u, 62 * u))
        else -> Unit
    }
    // Visage.
    drawOval(skin, at(-32f, -42f), Size(64 * u, 80 * u))
    drawCircle(skin, 8 * u, at(-32f, 0f))
    drawCircle(skin, 8 * u, at(32f, 0f))
    when (opponent) {
        Opponent.ISSA -> {
            drawOval(Color(0xFF2B1C12), at(-31f, -45f), Size(62 * u, 18 * u))
            drawRect(Color(0xFFFFC53D), at(-56f, 58f), Size(112 * u, 7 * u))
        }
        Opponent.AWA -> {
            drawOval(Color(0xFF2B1C12), at(-31f, -46f), Size(62 * u, 24 * u))
            drawCircle(Color(0xFFFFC53D), 4 * u, at(-33f, 8f))
            drawCircle(Color(0xFFFFC53D), 4 * u, at(33f, 8f))
        }
        Opponent.SEYDOU -> {
            drawRoundRect(Color(0xFF7A4B28), at(-28f, -58f), Size(56 * u, 22 * u), CornerRadius(6 * u))
            drawLine(Color(0xFFFFC53D), at(-24f, -46f), at(24f, -46f), 3 * u, StrokeCap.Round)
            val beard = Path()
            beard.moveTo(c.x - 24 * u, c.y + 22 * u)
            beard.quadraticTo(c.x, c.y + 56 * u, c.x + 24 * u, c.y + 22 * u)
            beard.close()
            drawPath(beard, Color(0xFF9A9088))
            drawLine(Color(0xFFFFC53D), at(-20f, 46f), at(-12f, 70f), 5 * u, StrokeCap.Round)
            drawLine(Color(0xFFFFC53D), at(20f, 46f), at(12f, 70f), 5 * u, StrokeCap.Round)
        }
        Opponent.MARIAMA -> {
            drawOval(Color(0xFF0F7173), at(-36f, -60f), Size(72 * u, 34 * u))
            drawCircle(Color(0xFFFFC53D), 5 * u, at(-14f, -50f))
            drawCircle(Color(0xFFFFC53D), 5 * u, at(10f, -54f))
            drawCircle(Color(0xFFD98A0B), 7 * u, at(-33f, 12f), style = Stroke(2.4f * u))
            drawCircle(Color(0xFFD98A0B), 7 * u, at(33f, 12f), style = Stroke(2.4f * u))
        }
    }
    // Yeux, sourire.
    val eyeY = -6f
    val sad = mood == Mood.SAD
    for (x in listOf(-12f, 12f)) {
        drawCircle(DaraColors.Ink, 4.2f * u, at(x, eyeY))
        drawCircle(DaraColors.White, 1.3f * u, at(x - 1.2f, eyeY - 1.4f))
    }
    if (opponent == Opponent.MARIAMA) {
        for (x in listOf(-12f, 12f)) drawLine(DaraColors.Ink, at(x - 6f, eyeY - 9f), at(x + 5f, eyeY - 10f), 2.2f * u, StrokeCap.Round)
    }
    val mouth = Path()
    val mouthY = if (opponent == Opponent.SEYDOU) 14f else 18f
    mouth.moveTo(c.x - 10 * u, c.y + mouthY * u)
    mouth.quadraticTo(c.x, c.y + (mouthY + if (sad) -6f else 9f) * u, c.x + 10 * u, c.y + mouthY * u)
    drawPath(mouth, DaraColors.Ink, style = Stroke(3f * u, cap = StrokeCap.Round))
    drawCircle(DaraColors.SandLine, r, c, style = Stroke(r * RING))
}

private const val UNITS = 70f
private const val INNER = 0.9f
private const val RING = 0.08f
private const val MASCOT_FIT = 0.9f
