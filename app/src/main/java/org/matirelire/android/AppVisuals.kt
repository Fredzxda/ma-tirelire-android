package org.matirelire.android

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal object AppPalette {
    val Teal = Color(0xFF206859)
    val Ink = Color(0xFF142D36)
    val Ivory = Color(0xFFF7F7F0)
    val Sage = Color(0xFFDAEBDF)
}

@Composable
internal fun AppTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = AppPalette.Teal, onPrimary = Color.White,
        primaryContainer = AppPalette.Sage, onPrimaryContainer = AppPalette.Ink,
        secondary = Color(0xFF42665C), onSecondary = Color.White,
        secondaryContainer = Color(0xFFE0ECE5), onSecondaryContainer = AppPalette.Ink,
        tertiary = Color(0xFF94572F), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF4E4D6), onTertiaryContainer = Color(0xFF38200F),
        background = AppPalette.Ivory, onBackground = AppPalette.Ink,
        surface = Color(0xFFFCFCF7), onSurface = AppPalette.Ink,
        surfaceVariant = Color(0xFFE7EDE5), onSurfaceVariant = Color(0xFF42534D),
        surfaceTint = AppPalette.Teal, inverseSurface = AppPalette.Ink,
        inverseOnSurface = AppPalette.Ivory, inversePrimary = Color(0xFFA8D6C1),
        error = Color(0xFF9B3025), onError = Color.White,
        errorContainer = Color(0xFFF8E3DD), onErrorContainer = Color(0xFF4A160D),
        outline = Color(0xFF83938B), outlineVariant = Color(0xFFCBD4CC),
        scrim = Color.Black,
        surfaceBright = Color(0xFFFCFCF7), surfaceDim = Color(0xFFE0E4DC),
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF3F5EE),
        surfaceContainer = Color(0xFFEDF1E8), surfaceContainerHigh = Color(0xFFE7EDE5),
        surfaceContainerHighest = Color(0xFFE1E8DF)
    )
    fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)
    MaterialTheme(colorScheme = colors, shapes = Shapes(
        extraSmall = AppControlShape, small = AppControlShape,
        medium = RoundedCornerShape(8.dp), large = RoundedCornerShape(10.dp), extraLarge = RoundedCornerShape(12.dp)),
        typography = Typography(
        displayLarge = style(28, 36), displayMedium = style(26, 34), displaySmall = style(24, 32),
        headlineLarge = style(24, 32, FontWeight.SemiBold),
        headlineMedium = style(22, 28, FontWeight.SemiBold), headlineSmall = style(20, 26, FontWeight.SemiBold),
        titleLarge = style(20, 26, FontWeight.SemiBold), titleMedium = style(16, 22, FontWeight.SemiBold),
        titleSmall = style(14, 20, FontWeight.SemiBold), bodyLarge = style(16, 24),
        bodyMedium = style(14, 20), bodySmall = style(12, 18),
        labelLarge = style(14, 20, FontWeight.Medium), labelMedium = style(12, 16, FontWeight.Medium),
        labelSmall = style(11, 16, FontWeight.Medium)), content = content)
}

@Composable
internal fun AppNavigationIcon(destination: Int, modifier: Modifier = Modifier) {
    Icon(painterResource(when (destination) {
        0 -> R.drawable.ic_ui_bank
        1 -> R.drawable.ic_ui_transfer
        2 -> R.drawable.ic_ui_chart
        else -> R.drawable.ic_ui_gear
    }), contentDescription = null, modifier = modifier.size(24.dp).testTag("app-navigation-icon-$destination"))
}

@Composable
internal fun AppAccountIcon(modifier: Modifier = Modifier) {
    Icon(painterResource(R.drawable.ic_ui_bank), null, modifier.size(28.dp).testTag("app-account-icon"))
}

@Composable
internal fun AppSectionIcon(section: SettingsSection, modifier: Modifier = Modifier) {
    Icon(painterResource(when (section) {
        SettingsSection.REFERENCES -> R.drawable.ic_ui_tag
        SettingsSection.PLANNING, SettingsSection.VALUE_DATES -> R.drawable.ic_ui_calendar
        SettingsSection.DISPLAY -> R.drawable.ic_ui_sliders
        SettingsSection.SECURITY -> R.drawable.ic_ui_shield
        SettingsSection.BACKUPS -> R.drawable.ic_ui_archive
        SettingsSection.MAINTENANCE -> R.drawable.ic_ui_wrench
        SettingsSection.ABOUT -> R.drawable.ic_ui_info
    }), null, modifier.size(24.dp), tint = AppPalette.Teal)
}

@Composable
internal fun AppScreenHeader(title: String, modifier: Modifier = Modifier,
    onInfo: (() -> Unit)? = null, onBack: (() -> Unit)? = null, onAdd: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}) {
    Surface(modifier.fillMaxWidth(), color = AppPalette.Teal, contentColor = Color.White) {
        Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_ui_back), stringResource(R.string.visual_back))
            }
            Text(title, Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 10.dp),
                style = MaterialTheme.typography.titleLarge)
            actions()
            if (onInfo != null) IconButton(onClick = onInfo) {
                Icon(painterResource(R.drawable.ic_ui_info), stringResource(R.string.balance_info))
            }
            if (onAdd != null) IconButton(onClick = onAdd) {
                Icon(painterResource(R.drawable.ic_ui_plus), stringResource(R.string.visual_add))
            }
        }
    }
}
