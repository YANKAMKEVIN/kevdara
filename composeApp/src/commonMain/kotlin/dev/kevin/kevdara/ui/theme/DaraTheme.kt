package dev.kevin.kevdara.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : sable clair, encre brune, violet bissap pour agir ; Material 3 pour les composants système. */
@Composable
fun DaraTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = DaraColors.Action,
            onPrimary = DaraColors.White,
            secondary = DaraColors.Sun,
            onSecondary = DaraColors.Ink,
            background = DaraColors.Sand,
            onBackground = DaraColors.Ink,
            surface = DaraColors.Paper,
            onSurface = DaraColors.Ink,
            surfaceVariant = DaraColors.SandDeep,
            onSurfaceVariant = DaraColors.InkSoft,
            outline = DaraColors.SandLine,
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
