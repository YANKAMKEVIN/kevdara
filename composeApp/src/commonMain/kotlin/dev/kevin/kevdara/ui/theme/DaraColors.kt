package dev.kevin.kevdara.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palette du dara, tracé dans le sable : le sable sec, le brun du sillon qu'y laisse le doigt, le
 * gris des galets et le blanc des cailloux roulés. Une seule couleur d'action, le bleu-vert des
 * teintures du marché, qu'aucun camp ni plateau n'utilise : elle ne sert qu'aux repères du plateau.
 * Les deux camps (galet sombre et bois brun) restent distincts pour les trois daltonismes (vérifié
 * par les tests) et portent chacun leur forme : galet rond cerclé de blanc pour nous, bûchette
 * carrée marquée d'une croix pour l'autre.
 */
object DaraColors {
    /** Le sable sec, en plein soleil. */
    val Sand = Color(0xFFE3C48F)

    /** La crête claire que le doigt repousse au bord du sillon. */
    val SandLight = Color(0xFFF0DCB4)

    /** Le sable humide, lissé de la paume. */
    val SandDamp = Color(0xFFDBBA82)

    /** Le brun du sillon tracé au doigt. */
    val Groove = Color(0xFF8C5A2B)

    /** Le gris des galets : l'encre de tous les textes. */
    val Ink = Color(0xFF3B3B3B)
    val InkSoft = Color(0xFF5E3A17)
    val InkFaint = Color(0x663B3B3B)
    val White = Color(0xFFFFFFFF)
    val Action = Color(0xFF0F7173)
    val Danger = Color(0xFFA8281C)
    val Shadow = Color(0x3D2B1B0A)
    val Scrim = Color(0xD92B2622)

    /** Les deux camps : galet sombre (moi, en bas) et bois brun (l'autre, en haut). */
    val Us = Ink
    val UsLight = White
    val Them = Color(0xFF7A4A22)
    val ThemLight = SandLight
}

/** Un plateau : le sable lissé, le creux des trous et la couleur des motifs tracés entre eux. */
data class BoardSkin(
    val base: Color,
    val hole: Color,
    val motif: Color,
)

/**
 * Les sept plateaux, sept sables : celui de la cour est offert, chaque étape de la campagne en ouvre
 * un autre (savane, latérite, fleuve…). Tous clairs, pour que l'encre reste lisible dessus et que les
 * deux camps s'en détachent (vérifié par les tests).
 */
val BOARDS: List<BoardSkin> =
    listOf(
        BoardSkin(Color(0xFFE3C48F), Color(0xFFCFAB70), Color(0xFFC49E62)),
        BoardSkin(Color(0xFFE3E8C6), Color(0xFFC9D2A3), Color(0xFFBCC795)),
        BoardSkin(Color(0xFFF5D6BE), Color(0xFFE5BD9F), Color(0xFFDBAE8D)),
        BoardSkin(Color(0xFFD8E7E6), Color(0xFFBAD3D1), Color(0xFFABC8C6)),
        BoardSkin(Color(0xFFEDD9E6), Color(0xFFDBBFD2), Color(0xFFD0AFC5)),
        BoardSkin(Color(0xFFF6E6A8), Color(0xFFE6CD80), Color(0xFFDDC06C)),
        BoardSkin(Color(0xFFE6DED0), Color(0xFFCEC3AD), Color(0xFFC2B59B)),
    )

/** Couleur d'un camp (jamais seule : la forme du pion la double). */
fun campColor(camp: Int): Color = if (camp == 0) DaraColors.Us else DaraColors.Them

/** Teinte claire d'un camp, pour l'anneau ou la croix marqués sur les pions. */
fun campLight(camp: Int): Color = if (camp == 0) DaraColors.UsLight else DaraColors.ThemLight
