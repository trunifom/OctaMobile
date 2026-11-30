package app.octamobile.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = OctaBlue,
    onPrimary = TextOnPrimary,
    primaryContainer = OctaBlueContainer,
    secondary = OctaTeal,
    surface = OctaSurface,
    background = OctaBackground,
)

private val DarkColors = darkColorScheme(
    primary = OctaBlueDark,
    onPrimary = TextOnPrimaryDark,
    primaryContainer = OctaBlueContainerDark,
    secondary = OctaTealDark,
)

@Composable
fun OctaMobileTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colors = when {
        dynamicColor && darkTheme -> dynamicDarkColorScheme(context)
        dynamicColor && !darkTheme -> dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colors,
        typography = OctaTypography,
        content = content,
    )
}
