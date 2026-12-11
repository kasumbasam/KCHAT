package com.example.ui.theme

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
    CAVEAT("caveat", "Handwriting (Default)", FontFamily(Font(R.font.caveat, FontWeight.Normal))),
    KALAM("kalam", "Kalam", FontFamily(Font(R.font.kalam, FontWeight.Normal))),
    PATRICK("patrick", "Patrick Hand", FontFamily(Font(R.font.patrick_hand, FontWeight.Normal))),
    LORA("lora", "Lora", FontFamily(Font(R.font.lora, FontWeight.Normal))),
    PLAYFAIR("playfair", "Playfair Display", FontFamily(Font(R.font.playfair_display, FontWeight.Normal))),
    PACIFICO("pacifico", "Pacifico", FontFamily(Font(R.font.pacifico, FontWeight.Normal)));

    companion object {
        fun fromKey(key: String?): KchatFontOption =
            entries.firstOrNull { it.key == key } ?: CAVEAT
    }
}

enum class KchatThemeMode(val key: String) {
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromKey(key: String?): KchatThemeMode =
            if (key == "light") LIGHT else DARK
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
    val Obsidian = ChatBubbleTheme("default", "Obsidian", Color(0xFF1A1A1A), Color(0xFFFFFFFF), Color(0xFF063B46), Color(0xFFFFFFFF))
    val Mint = ChatBubbleTheme("mint", "Mint", Color(0xFFD9F5DC), Color(0xFF132A1C), Color(0xFF277B62), Color(0xFFFFFFFF))
    val Sand = ChatBubbleTheme("sand", "Sand", Color(0xFFF0E4D2), Color(0xFF2C2218), Color(0xFF806348), Color(0xFFFFFFFF))
    val Coral = ChatBubbleTheme("coral", "Coral", Color(0xFFFFD5CA), Color(0xFF33151B), Color(0xFF9C4051), Color(0xFFFFFFFF))
    val Sunset = ChatBubbleTheme("sunset", "Sunset", Color(0xFFF8D29A), Color(0xFF301A24), Color(0xFF8C4162), Color(0xFFFFFFFF))
    val Ocean = ChatBubbleTheme("ocean", "Ocean", Color(0xFFB7E7F4), Color(0xFF0E2936), Color(0xFF176D91), Color(0xFFFFFFFF))
    val Lavender = ChatBubbleTheme("lavender", "Lavender", Color(0xFFE8DCFF), Color(0xFF241B35), Color(0xFF674D91), Color(0xFFFFFFFF))
    val Neon = ChatBubbleTheme("obsidian", "Neon", Color(0xFF242D37), Color(0xFFFFFFFF), Color(0xFF00A9B8), Color(0xFF001419))

    val all = listOf(Obsidian, Mint, Sand, Coral, Sunset, Ocean, Lavender, Neon)

    fun resolve(key: String?, isLightMode: Boolean): ChatBubbleTheme {
        val found = all.firstOrNull { it.key == key }
        if (found != null && found != Obsidian) return found
        return if (isLightMode) {
            ChatBubbleTheme("default", "Obsidian", Color(0xFFFFFFFF), Color(0xFF17212B), Color(0xFFCFFAFE), Color(0xFF17212B))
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
    val danger: Color,
    val border: Color,
    val bubble: Color,
    val onlineGreen: Color,
    val readBlue: Color,
    val isLight: Boolean
)

val DarkKchatPalette = KchatPalette(
    bg = Color(0xFF000000),
    panel = Color(0xFF111111),
    panel2 = Color(0xFF1A1A1A),
    text = Color(0xFFFFFFFF),
    muted = Color(0xFFAAAAAA),
    accent = Color(0xFF00E5FF),
    danger = Color(0xFFFF5364),
    border = Color(0xFF2C2C2C),
    bubble = Color(0xFF1A1A1A),
    onlineGreen = Color(0xFF22C55E),
    readBlue = Color(0xFF3B82F6),
    isLight = false
)

val LightKchatPalette = KchatPalette(
    bg = Color(0xFFF0F2F5),
    panel = Color(0xFFFFFFFF),
    panel2 = Color(0xFFE8EDF2),
    text = Color(0xFF17212B),
    muted = Color(0xFF64748B),
    accent = Color(0xFF00B8D9),
    danger = Color(0xFFD93649),
    border = Color(0xFFD7DEE6),
    bubble = Color(0xFFE7EDF2),
    onlineGreen = Color(0xFF16A34A),
    readBlue = Color(0xFF2563EB),
    isLight = true
)

val LocalKchatPalette = staticCompositionLocalOf { DarkKchatPalette }

private fun buildTypography(fontFamily: FontFamily): Typography = Typography(
    displaySmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 18.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

@Composable
fun KchatTheme(
    themeMode: KchatThemeMode = KchatThemeMode.DARK,
    fontOption: KchatFontOption = KchatFontOption.CAVEAT,
    content: @Composable () -> Unit
) {
    val palette = if (themeMode == KchatThemeMode.LIGHT) LightKchatPalette else DarkKchatPalette
    val colorScheme = if (themeMode == KchatThemeMode.LIGHT) {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color(0xFF001419),
            secondary = Color(0xFF063B46),
            onSecondary = Color.White,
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
            primary = palette.accent,
            onPrimary = Color(0xFF001419),
            secondary = Color(0xFF063B46),
            onSecondary = Color.White,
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
