package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalKchatPalette

internal sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class BulletItem(val marker: String, val text: String) : MarkdownBlock
    data class Blockquote(val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
}

internal object KchatMarkdownParser {
    private val headingRegex = Regex("^(#{1,4})\\s+(.+)$")
    private val bulletRegex = Regex("^\\s*[-*•]\\s+(.+)$")
    private val orderedRegex = Regex("^\\s*(\\d+\\.)\\s+(.+)$")
    private val blockquoteRegex = Regex("^\\s*>\\s?(.*)$")
    private val linkRegex = Regex("\\[([^\\]]+)]\\((https?://[^)\\s]+)\\)")
    private val bareUrlRegex = Regex("https?://[^\\s)\\]>\"']+")

    fun parseBlocks(markdown: String): List<MarkdownBlock> {
        if (markdown.isBlank()) return emptyList()
        val lines = markdown.replace("\r\n", "\n").split('\n')
        val blocks = mutableListOf<MarkdownBlock>()
        val paragraphLines = mutableListOf<String>()
        val quoteLines = mutableListOf<String>()
        var inCodeBlock = false
        var codeLang = ""
        val codeLines = mutableListOf<String>()

        fun flushParagraph() {
            if (paragraphLines.isNotEmpty()) {
                blocks += MarkdownBlock.Paragraph(paragraphLines.joinToString("\n"))
                paragraphLines.clear()
            }
        }

        fun flushQuote() {
            if (quoteLines.isNotEmpty()) {
                blocks += MarkdownBlock.Blockquote(quoteLines.joinToString("\n"))
                quoteLines.clear()
            }
        }

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.startsWith("```")) {
                flushParagraph()
                flushQuote()
                if (!inCodeBlock) {
                    inCodeBlock = true
                    codeLang = trimmed.removePrefix("```").trim()
                    codeLines.clear()
                } else {
                    blocks += MarkdownBlock.CodeBlock(codeLang, codeLines.joinToString("\n"))
                    inCodeBlock = false
                    codeLang = ""
                    codeLines.clear()
                }
                continue
            }
            if (inCodeBlock) {
                codeLines += rawLine
                continue
            }
            if (trimmed.isEmpty()) {
                flushParagraph()
                flushQuote()
                continue
            }
            val quoteMatch = blockquoteRegex.matchEntire(rawLine)
            if (quoteMatch != null) {
                flushParagraph()
                quoteLines += quoteMatch.groupValues[1]
                continue
            } else {
                flushQuote()
            }

            val headingMatch = headingRegex.matchEntire(trimmed)
            if (headingMatch != null) {
                flushParagraph()
                blocks += MarkdownBlock.Heading(
                    level = headingMatch.groupValues[1].length,
                    text = headingMatch.groupValues[2].trim()
                )
                continue
            }

            val bulletMatch = bulletRegex.matchEntire(rawLine)
            if (bulletMatch != null) {
                flushParagraph()
                blocks += MarkdownBlock.BulletItem("•", bulletMatch.groupValues[1].trim())
                continue
            }

            val orderedMatch = orderedRegex.matchEntire(rawLine)
            if (orderedMatch != null) {
                flushParagraph()
                blocks += MarkdownBlock.BulletItem(orderedMatch.groupValues[1], orderedMatch.groupValues[2].trim())
                continue
            }

            paragraphLines += rawLine
        }

        if (inCodeBlock && codeLines.isNotEmpty()) {
            blocks += MarkdownBlock.CodeBlock(codeLang, codeLines.joinToString("\n"))
        }
        flushQuote()
        flushParagraph()
        return blocks
    }

    fun buildInlineAnnotatedString(
        input: String,
        linkColor: Color,
        codeBackground: Color,
        onOpenUrl: ((String) -> Unit)? = null
    ): AnnotatedString = buildAnnotatedString {
        appendInlineMarkdown(
            builder = this,
            input = input,
            linkColor = linkColor,
            codeBackground = codeBackground,
            onOpenUrl = onOpenUrl
        )
    }

    private fun appendInlineMarkdown(
        builder: AnnotatedString.Builder,
        input: String,
        linkColor: Color,
        codeBackground: Color,
        onOpenUrl: ((String) -> Unit)?
    ) {
        var i = 0
        val n = input.length
        while (i < n) {
            // 1. Markdown link: [label](https://...)
            if (input[i] == '[') {
                val match = linkRegex.matchAt(input, i)
                if (match != null) {
                    val label = match.groupValues[1]
                    val url = match.groupValues[2]
                    val linkStyle = TextLinkStyles(
                        style = SpanStyle(
                            color = linkColor,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline
                        )
                    )
                    val annotation = LinkAnnotation.Url(
                        url = url,
                        styles = linkStyle,
                        linkInteractionListener = if (onOpenUrl != null) {
                            { onOpenUrl(url) }
                        } else null
                    )
                    builder.withLink(annotation) {
                        appendInlineMarkdown(this, label, linkColor, codeBackground, null)
                    }
                    i = match.range.last + 1
                    continue
                }
            }

            // 2. Bare URL: https://...
            if ((input.startsWith("https://", i) || input.startsWith("http://", i))) {
                val match = bareUrlRegex.matchAt(input, i)
                if (match != null) {
                    val url = match.value.trimEnd('.', ',', ';', ':')
                    val linkStyle = TextLinkStyles(
                        style = SpanStyle(
                            color = linkColor,
                            textDecoration = TextDecoration.Underline
                        )
                    )
                    val annotation = LinkAnnotation.Url(
                        url = url,
                        styles = linkStyle,
                        linkInteractionListener = if (onOpenUrl != null) {
                            { onOpenUrl(url) }
                        } else null
                    )
                    builder.withLink(annotation) {
                        append(url)
                    }
                    i += url.length
                    continue
                }
            }

            // 3. Inline code: `code`
            if (input[i] == '`') {
                val end = input.indexOf('`', i + 1)
                if (end > i + 1) {
                    builder.withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = codeBackground,
                            fontSize = 13.sp
                        )
                    ) {
                        append(input.substring(i + 1, end))
                    }
                    i = end + 1
                    continue
                }
            }

            // 4. Bold: **text** or __text__
            if (i + 1 < n && ((input[i] == '*' && input[i + 1] == '*') || (input[i] == '_' && input[i + 1] == '_'))) {
                val marker = input.substring(i, i + 2)
                val end = input.indexOf(marker, i + 2)
                if (end > i + 2) {
                    builder.withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        appendInlineMarkdown(this, input.substring(i + 2, end), linkColor, codeBackground, onOpenUrl)
                    }
                    i = end + 2
                    continue
                }
            }

            // 5. Italic: *text* or _text_ (avoid splitting snake_case words on '_')
            if (input[i] == '*' || (input[i] == '_' && (i == 0 || input[i - 1].isWhitespace()))) {
                val marker = input[i]
                val end = input.indexOf(marker, i + 1)
                if (end > i + 1 && (marker == '*' || end + 1 == n || !input[end + 1].isLetterOrDigit())) {
                    builder.withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        appendInlineMarkdown(this, input.substring(i + 1, end), linkColor, codeBackground, onOpenUrl)
                    }
                    i = end + 1
                    continue
                }
            }

            builder.append(input[i])
            i++
        }
    }
}

@Composable
fun KchatMarkdownText(
    markdown: String,
    textColor: Color,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    onOpenUrl: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalKchatPalette.current
    val blocks = remember(markdown) { KchatMarkdownParser.parseBlocks(markdown) }
    val codeBg = palette.panel.copy(alpha = 0.72f)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val headingStyle = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        2 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        else -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    }
                    val annotated = remember(block.text, palette.accent, codeBg) {
                        KchatMarkdownParser.buildInlineAnnotatedString(block.text, palette.accent, codeBg, onOpenUrl)
                    }
                    Text(
                        text = annotated,
                        style = headingStyle,
                        color = if (block.level >= 3) palette.accent else textColor
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    val annotated = remember(block.text, palette.accent, codeBg) {
                        KchatMarkdownParser.buildInlineAnnotatedString(block.text, palette.accent, codeBg, onOpenUrl)
                    }
                    Text(
                        text = annotated,
                        style = style,
                        color = textColor
                    )
                }

                is MarkdownBlock.BulletItem -> {
                    val annotated = remember(block.text, palette.accent, codeBg) {
                        KchatMarkdownParser.buildInlineAnnotatedString(block.text, palette.accent, codeBg, onOpenUrl)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = block.marker,
                            style = style.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent
                        )
                        Text(
                            text = annotated,
                            style = style,
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.Blockquote -> {
                    val annotated = remember(block.text, palette.accent, codeBg) {
                        KchatMarkdownParser.buildInlineAnnotatedString(block.text, palette.accent, codeBg, onOpenUrl)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.panel.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .background(palette.accent, RoundedCornerShape(2.dp))
                                .padding(vertical = 8.dp)
                        )
                        Text(
                            text = annotated,
                            style = style.copy(fontSize = (style.fontSize.value - 1f).coerceAtLeast(12f).sp),
                            color = palette.muted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.CodeBlock -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.panel)
                            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (block.language.isNotBlank()) {
                            Text(
                                text = block.language,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent
                            )
                        }
                        Text(
                            text = block.code,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = textColor
                        )
                    }
                }
            }
        }
    }
}
