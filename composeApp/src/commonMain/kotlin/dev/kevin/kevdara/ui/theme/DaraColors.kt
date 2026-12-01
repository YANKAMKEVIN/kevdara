package dev.kevin.kevdara.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palette du dara : fond crème de sable, encre brune, trous creusés dans un plateau de terre claire.
 * Une seule couleur d'action, le bleu-vert des teintures du marché, qu'aucun camp ni plateau
 * n'utilise. Les deux camps (terre cuite et indigo) restent distincts pour les trois daltonismes
 * (vérifié par les tests) et portent chacun leur forme : galet rond cerclé pour nous, pion carré
 * marqué d'une croix pour l'autre.
 */
object DaraColors {
    val Sand = Color(0xFFFAF0DC)
    val SandDeep = Color(0xFFF1E0C0)
    val SandLine = Color(0xFFDCC498)
    val Paper = Color(0xFFFFFBF2)
    val Ink = Color(0xFF3B2414)
    val InkSoft = Color(0xFF654834)
    val InkFaint = Color(0x66654834)
    val Action = Color(0xFF0F7173)
    val ActionLight = Color(0xFF3A9A9C)
    val ActionDeep = Color(0xFF0A5254)
    val Sun = Color(0xFFFFC53D)
    val SunDeep = Color(0xFFD98A0B)
    val Danger = Color(0xFFA8281C)
    val White = Color(0xFFFFFFFF)
    val Shadow = Color(0x33301808)
    val Scrim = Color(0xB82A1608)

    /** Le bois sombre du rebord du plateau. */
    val Wood = Color(0xFF7A4B28)

    /** Les deux camps : terre cuite (moi, en bas) et indigo (l'autre, en haut). */
    val Us = Color(0xFFA63E17)
    val UsLight = Color(0xFFE08A5E)
    val Them = Color(0xFF2E3C8C)
    val ThemLight = Color(0xFF8C9AE0)
}

/** Un plateau : le fond de terre, le creux des trous et la couleur des motifs gravés. */
data class BoardSkin(
    val base: Color,
    val hole: Color,
    val motif: Color,
)

/**
 * Les sept plateaux : le premier est offert, chaque étape de la campagne en ouvre un autre. Tous
 * clairs, pour que l'encre reste lisible dessus et que les deux camps s'en détachent (vérifié par les
 * tests).
 */
val BOARDS: List<BoardSkin> =
    listOf(
        BoardSkin(Color(0xFFF0DCAE), Color(0xFFDEC48E), Color(0xFFD2B47A)),
        BoardSkin(Color(0xFFE3E8C6), Color(0xFFC9D2A3), Color(0xFFBCC795)),
        BoardSkin(Color(0xFFF5D6BE), Color(0xFFE5BD9F), Color(0xFFDBAE8D)),
        BoardSkin(Color(0xFFD8E7E6), Color(0xFFBAD3D1), Color(0xFFABC8C6)),
        BoardSkin(Color(0xFFEDD9E6), Color(0xFFDBBFD2), Color(0xFFD0AFC5)),
        BoardSkin(Color(0xFFF6E6A8), Color(0xFFE6CD80), Color(0xFFDDC06C)),
        BoardSkin(Color(0xFFE6DED0), Color(0xFFCEC3AD), Color(0xFFC2B59B)),
    )

/** Couleur d'un camp (jamais seule : la forme du pion la double). */
fun campColor(camp: Int): Color = if (camp == 0) DaraColors.Us else DaraColors.Them

/** Teinte claire d'un camp, pour les motifs gravés sur les pions. */
fun campLight(camp: Int): Color = if (camp == 0) DaraColors.UsLight else DaraColors.ThemLight
