package dev.kevin.kevdara.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : sable, sillons bruns, galets ; Material 3 ne sert plus qu'aux composants système. */
@Composable
fun DaraTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = DaraColors.Ink,
            onPrimary = DaraColors.White,
            secondary = DaraColors.Groove,
            onSecondary = DaraColors.White,
            background = DaraColors.Sand,
            onBackground = DaraColors.Ink,
            surface = DaraColors.SandLight,
            onSurface = DaraColors.Ink,
            surfaceVariant = DaraColors.SandDamp,
            onSurfaceVariant = DaraColors.InkSoft,
            outline = DaraColors.Groove,
            error = DaraColors.Danger,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalDaraTypography provides daraTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `DaraTheme.type.title`. */
object DaraTheme {
    val type: DaraTypography
        @Composable @ReadOnlyComposable
        get() = LocalDaraTypography.current
}
