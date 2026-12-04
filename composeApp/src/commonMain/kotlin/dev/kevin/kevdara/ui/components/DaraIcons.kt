package dev.kevin.kevdara.ui.components

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import dev.kevin.kevdara.ui.theme.DaraColors

/**
 * Icônes du jeu, en traits arrondis (dessinées en code : aucune dépendance d'icônes). Les arcs sont
 * écrits avec leurs deux drapeaux séparés (« 1 0 ») : collés, le lecteur de tracés de Compose les
 * prend pour un seul nombre et l'icône se défait.
 */
object DaraIcons {
    val Back: ImageVector by lazy { stroke("retour", "M15 18l-6 -6 6 -6", mirrored = true) }
    val Pause: ImageVector by lazy { stroke("pause", "M9 6v12", "M15 6v12") }
    val Hint: ImageVector by lazy {
        stroke("indice", "M9 18h6", "M10 21h4", "M12 3a6 6 0 0 0 -4 10.5c.7 .7 1 1.5 1 2.5h6c0 -1 .3 -1.800 1 -2.5A6 6 0 0 0 12 3z")
    }
    val Restart: ImageVector by lazy { stroke("recommencer", "M20 11a8 8 0 1 0 -2.300 6.300", "M20 4v7h-7") }
    val Settings: ImageVector by lazy {
        stroke(
            "reglages",
            "M12 15a3 3 0 1 0 0 -6 3 3 0 0 0 0 6z",
            "M19.400 13a7.600 7.600 0 0 0 0 -2l2 -1.500 -2 -3.500 -2.400 1a7.600 7.600 0 0 0 -1.700 " +
                "-1L15 3.500h-4l-.300 2.500a7.600 7.600 0 0 0 -1.700 1l-2.400 -1 -2 3.500 2 1.500a7.600 " +
                "7.600 0 0 0 0 2l-2 1.500 2 3.500 2.400 -1a7.600 7.600 0 0 0 1.700 1l.300 2.500h4l.300 " +
                "-2.500a7.600 7.600 0 0 0 1.700 -1l2.400 1 2 -3.500z",
        )
    }
    val Album: ImageVector by lazy { stroke("carnet", "M6 3h11a2 2 0 0 1 2 2v16H8a2 2 0 0 1 -2 -2z", "M6 17h13", "M10 7h5", "M10 11h5") }
    val Lock: ImageVector by lazy {
        stroke("cadenas", "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2H7a2 2 0 0 1 -2 -2v-6a2 2 0 0 1 2 -2z", "M8 11V7a4 4 0 0 1 8 0v4")
    }
    val Check: ImageVector by lazy { stroke("fait", "M5 12.500l4.500 4.500L19 7.500") }

    /** Calendrier : le défi du jour. */
    val Calendar: ImageVector by lazy {
        stroke(
            "jour",
            "M5 6h14a1 1 0 0 1 1 1v12a1 1 0 0 1 -1 1H5a1 1 0 0 1 -1 -1V7a1 1 0 0 1 1 -1z",
            "M4 10h16",
            "M8 3v5",
            "M16 3v5",
            "M9 15l2 2 4 -4",
        )
    }

    /** Un plateau de trous, trois pions alignés : la partie libre. */
    val Board: ImageVector by lazy {
        stroke(
            "plateau",
            "M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2H5a2 2 0 0 1 -2 -2V6a2 2 0 0 1 2 -2z",
            "M7 12a1.500 1.500 0 1 0 3 0 1.500 1.500 0 1 0 -3 0z",
            "M10.500 12a1.500 1.500 0 1 0 3 0 1.500 1.500 0 1 0 -3 0z",
            "M14 12a1.500 1.500 0 1 0 3 0 1.500 1.500 0 1 0 -3 0z",
            "M8.500 7.500h.010",
            "M15.500 16.500h.010",
        )
    }

    /** Deux personnes : à deux sur le même écran. */
    val Duo: ImageVector by lazy {
        stroke(
            "a-deux",
            "M8 11a3 3 0 1 0 0 -6 3 3 0 0 0 0 6z",
            "M2.500 20a5.500 5.500 0 0 1 11 0",
            "M16 11a3 3 0 1 0 0 -6",
            "M16.500 14.500a5.500 5.500 0 0 1 5 5.500",
        )
    }

    /** Flèche qui revient : reprendre son dernier coup. */
    val Undo: ImageVector by lazy { stroke("annuler", "M9 14L4 9l5 -5", "M4 9h10.500a5.500 5.500 0 0 1 0 11H11") }
    val Plus: ImageVector by lazy { stroke("plus", "M12 5v14", "M5 12h14") }
    val Minus: ImageVector by lazy { stroke("moins", "M5 12h14") }

    val Star: ImageVector by lazy {
        fill(
            "etoile",
            "M12 2.500l2.900 6.100 6.600 .800 -4.900 4.600 1.300 6.600L12 17.300l-5.900 3.300 1.300 " +
                "-6.600 -4.900 -4.600 6.600 -.800z",
        )
    }

    /** L'étoile au trait : le cerne des étoiles gagnées, le creux des autres. */
    val StarLine: ImageVector by lazy {
        stroke(
            "etoile-trait",
            "M12 2.500l2.900 6.100 6.600 .800 -4.900 4.600 1.300 6.600L12 17.300l-5.900 3.300 1.300 -6.600 -4.900 -4.600 6.600 -.800z",
        )
    }

    /** Main qui montre où toucher (tracé « touch app » des icônes Material, licence Apache 2.0). */
    val Hand: ImageVector by lazy {
        fill(
            "main",
            "M18.840 15.870l-4.540 -2.260c-.170 -.070 -.350 -.110 -.540 -.110H13v-6C13 6.670 12.330 6 " +
                "11.500 6S10 6.670 10 7.500v10.740l-3.430 -.720c-.080 -.010 -.150 -.030 -.240 -.030 -.310 0 " +
                "-.590 .130 -.790 .330l-.790 .800 4.940 4.940c.270 .270 .650 .440 1.060 .440h6.790c.750 0 " +
                "1.330 -.550 1.440 -1.280l.750 -5.270c.010 -.070 .020 -.140 .020 -.200 0 -.620 -.380 -1.160 " +
                "-.910 -1.380z",
        )
    }

    private fun stroke(
        name: String,
        vararg paths: String,
        mirrored: Boolean = false,
    ): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = mirrored)
        paths.forEach {
            b.addPath(
                pathData = addPathNodes(it),
                stroke = SolidColor(DaraColors.Ink),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }

    private fun fill(
        name: String,
        path: String,
    ): ImageVector =
        ImageVector
            .Builder(name, 24.dp, 24.dp, 24f, 24f)
            .addPath(pathData = addPathNodes(path), fill = SolidColor(DaraColors.White))
            .build()
}
