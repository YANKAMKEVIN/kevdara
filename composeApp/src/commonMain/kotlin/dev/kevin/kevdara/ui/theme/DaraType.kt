package dev.kevin.kevdara.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.kevin.kevdara.resources.Res
import dev.kevin.kevdara.resources.cabin_sketch_bold
import dev.kevin.kevdara.resources.cabin_sketch_regular
import dev.kevin.kevdara.resources.nunito_bold
import dev.kevin.kevdara.resources.nunito_extrabold
import dev.kevin.kevdara.resources.nunito_regular
import dev.kevin.kit.ui.i18n.scriptAware
import org.jetbrains.compose.resources.Font

/**
 * Typographie : Cabin Sketch, des lettres hachurées comme griffées dans le sable, pour le nom du
 * jeu, les titres, les boutons et les chiffres ; Nunito pour le texte courant. Échelle courte.
 */
@Immutable
data class DaraTypography(
    /** Le nom du jeu, tracé en grand à l'accueil. */
    val logo: TextStyle,
    /** Titres d'émotion (victoire) : tracés avec la crête claire du sillon. */
    val display: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val button: TextStyle,
    val number: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
)

@Suppress("LongMethod")
@Composable
fun daraTypography(): DaraTypography {
    val sketchLatin =
        FontFamily(
            Font(Res.font.cabin_sketch_regular, FontWeight.Normal),
            Font(Res.font.cabin_sketch_bold, FontWeight.Bold),
        )
    val sansLatin =
        FontFamily(
            Font(Res.font.nunito_regular, FontWeight.Normal),
            Font(Res.font.nunito_bold, FontWeight.Bold),
            Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
        )
    val sketch = scriptAware(sketchLatin)
    val sans = scriptAware(sansLatin)
    return DaraTypography(
        logo =
            TextStyle(
                fontFamily = sketch,
                fontWeight = FontWeight.Bold,
                fontSize = 100.sp,
                lineHeight = 104.sp,
                color = DaraColors.Groove,
            ),
        display =
            TextStyle(
                fontFamily = sketch,
                fontWeight = FontWeight.Bold,
                fontSize = 40.sp,
                lineHeight = 44.sp,
                color = DaraColors.White,
            ),
        title =
            TextStyle(
                fontFamily = sketch,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                lineHeight = 34.sp,
                color = DaraColors.Ink,
            ),
        heading =
            TextStyle(
                fontFamily = sketch,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                lineHeight = 26.sp,
                color = DaraColors.Ink,
            ),
        button = TextStyle(fontFamily = sketch, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = DaraColors.White),
        number = TextStyle(fontFamily = sketch, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = DaraColors.Ink),
        body =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = DaraColors.Ink,
            ),
        bodyStrong =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = DaraColors.Ink,
            ),
        label =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = DaraColors.InkSoft,
            ),
        caption =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = DaraColors.InkSoft,
            ),
    )
}

val LocalDaraTypography = staticCompositionLocalOf<DaraTypography> { error("DaraTheme absent") }
