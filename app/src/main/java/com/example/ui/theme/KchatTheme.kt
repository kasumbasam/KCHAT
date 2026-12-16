package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

enum class KchatFontOption(
    val key: String,
    val displayName: String,
    val fontFamily: FontFamily
) {
    SANS("sans", "Plus Jakarta (Default)", FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))),
    CAVEAT("caveat", "Caveat Handwriting", FontFamily(Font(R.font.caveat, FontWeight.Normal))),
    KALAM("kalam", "Kalam", FontFamily(Font(R.font.kalam, FontWeight.Normal))),
    PATRICK("patrick", "Patrick Hand", FontFamily(Font(R.font.patrick_hand, FontWeight.Normal))),
    LORA("lora", "Lora", FontFamily(Font(R.font.lora, FontWeight.Normal))),
    PLAYFAIR("playfair", "Playfair Display", FontFamily(Font(R.font.playfair_display, FontWeight.Normal))),
    PACIFICO("pacifico", "Pacifico", FontFamily(Font(R.font.pacifico, FontWeight.Normal)));

    companion object {
        fun fromKey(key: String?): KchatFontOption =
            entries.firstOrNull { it.key == key } ?: SANS
    }
}

enum class KchatThemeMode(val key: String, val label: String) {
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    SYSTEM("system", "System Default");

    companion object {
        fun fromKey(key: String?): KchatThemeMode = when (key) {
            "light" -> LIGHT
            "system" -> SYSTEM
            else -> DARK
        }
    }
}

enum class ChatFontSize(
    val key: String,
    val label: String,
    val messageSp: Int,
    val lineHeightSp: Int
) {
    SMALL("small", "Small", 13, 18),
    MEDIUM("medium", "Medium", 15, 21),
    LARGE("large", "Large", 19, 26);

    companion object {
        fun fromKey(key: String?): ChatFontSize =
            entries.firstOrNull { it.key == key } ?: MEDIUM
    }
}

@Immutable
data class ChatBubbleTheme(
    val key: String,
    val label: String,
    val incomingBg: Color,
    val incomingText: Color,
    val outgoingBg: Color,
    val outgoingText: Color
)

object KchatBubbleThemes {
    val Obsidian = ChatBubbleTheme(
        key = "default",
        label = "Midnight Blue",
        incomingBg = Color(0xFF1C2536),
        incomingText = Color(0xFFFFFFFF),
        outgoingBg = Color(0xFF0B6CF5),
        outgoingText = Color(0xFFFFFFFF)
    )
    val Mint = ChatBubbleTheme("mint", "Mint", Color(0xFFD9F5DC), Color(0xFF132A1C), Color(0xFF277B62), Color(0xFFFFFFFF))
    val Sand = ChatBubbleTheme("sand", "Sand", Color(0xFFF0E4D2), Color(0xFF2C2218), Color(0xFF806348), Color(0xFFFFFFFF))
    val Coral = ChatBubbleTheme("coral", "Coral", Color(0xFFFFD5CA), Color(0xFF33151B), Color(0xFF9C4051), Color(0xFFFFFFFF))
    val Sunset = ChatBubbleTheme("sunset", "Sunset", Color(0xFFF8D29A), Color(0xFF301A24), Color(0xFF8C4162), Color(0xFFFFFFFF))
    val Ocean = ChatBubbleTheme("ocean", "Ocean", Color(0xFFB7E7F4), Color(0xFF0E2936), Color(0xFF176D91), Color(0xFFFFFFFF))
    val Lavender = ChatBubbleTheme("lavender", "Lavender", Color(0xFFE8DCFF), Color(0xFF241B35), Color(0xFF674D91), Color(0xFFFFFFFF))
    val Neon = ChatBubbleTheme("obsidian", "Electric Cyan", Color(0xFF162235), Color(0xFFFFFFFF), Color(0xFF00B8E6), Color(0xFF041422))

    val all = listOf(Obsidian, Mint, Sand, Coral, Sunset, Ocean, Lavender, Neon)

    fun resolve(key: String?, isLightMode: Boolean): ChatBubbleTheme {
        val found = all.firstOrNull { it.key == key }
        if (found != null && found != Obsidian) return found
        return if (isLightMode) {
            ChatBubbleTheme("default", "Crisp Blue", Color(0xFFFFFFFF), Color(0xFF111827), Color(0xFF0B6CF5), Color(0xFFFFFFFF))
        } else {
            Obsidian
        }
    }
}

@Immutable
data class KchatPalette(
    val bg: Color,
    val panel: Color,
    val panel2: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val primaryBlue: Color,
    val danger: Color,
    val border: Color,
    val bubble: Color,
    val onlineGreen: Color,
    val readBlue: Color,
    val isLight: Boolean
)

val DarkKchatPalette = KchatPalette(
    bg = Color(0xFF070B14),
    panel = Color(0xFF0C1322),
    panel2 = Color(0xFF131E33),
    text = Color(0xFFF8FAFC),
    muted = Color(0xFF8A99B5),
    accent = Color(0xFF00D2FF),
    primaryBlue = Color(0xFF0B6CF5),
    danger = Color(0xFFFF4D5A),
    border = Color(0xFF1B2945),
    bubble = Color(0xFF1C2536),
    onlineGreen = Color(0xFF22C55E),
    readBlue = Color(0xFF38BDF8),
    isLight = false
)

val LightKchatPalette = KchatPalette(
    bg = Color(0xFFF1F5F9),
    panel = Color(0xFFFFFFFF),
    panel2 = Color(0xFFE6ECF5),
    text = Color(0xFF0F172A),
    muted = Color(0xFF64748B),
    accent = Color(0xFF0284C7),
    primaryBlue = Color(0xFF0B6CF5),
    danger = Color(0xFFDC2626),
    border = Color(0xFFD5DFED),
    bubble = Color(0xFFE8EEF7),
    onlineGreen = Color(0xFF16A34A),
    readBlue = Color(0xFF0EA5E9),
    isLight = true
)

val LocalKchatPalette = staticCompositionLocalOf { DarkKchatPalette }

private fun buildTypography(fontFamily: FontFamily): Typography = Typography(
    displaySmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    headlineSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 27.sp),
    titleLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

@Composable
fun KchatTheme(
    themeMode: KchatThemeMode = KchatThemeMode.DARK,
    fontOption: KchatFontOption = KchatFontOption.SANS,
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val useLight = when (themeMode) {
        KchatThemeMode.LIGHT -> true
        KchatThemeMode.DARK -> false
        KchatThemeMode.SYSTEM -> !isSystemDark
    }
    val palette = if (useLight) LightKchatPalette else DarkKchatPalette
    val colorScheme = if (useLight) {
        lightColorScheme(
            primary = palette.primaryBlue,
            onPrimary = Color.White,
            secondary = palette.accent,
            onSecondary = Color(0xFF041422),
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.panel,
            onSurface = palette.text,
            surfaceVariant = palette.panel2,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            error = palette.danger,
            onError = Color.White
        )
    } else {
        darkColorScheme(
            primary = palette.primaryBlue,
            onPrimary = Color.White,
            secondary = palette.accent,
            onSecondary = Color(0xFF041422),
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.panel,
            onSurface = palette.text,
            surfaceVariant = palette.panel2,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            error = palette.danger,
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalKchatPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildTypography(fontOption.fontFamily),
            content = content
        )
    }
}
