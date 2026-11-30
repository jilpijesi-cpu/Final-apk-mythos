package app.claudeui.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.claudeui.android.core.Block
import app.claudeui.android.core.Highlighter
import app.claudeui.android.core.SpanStyleKind
import app.claudeui.android.core.Tok
import app.claudeui.android.core.parseBlocks
import app.claudeui.android.core.parseInline
import app.claudeui.android.core.splitThink

private val SynComment = Color(0xFF8A857B)
private val SynString = Color(0xFF4C7A3C)
private val SynNumber = Color(0xFFB26A00)
private val SynKeyword = Color(0xFFA8442A)
private val SynFunction = Color(0xFF2F5FA8)

/** Jawaban asisten: memisahkan blok <think>…</think> dari jawaban dan merender Markdown. */
@Composable
fun AssistantContent(text: String, streaming: Boolean) {
    val split = remember(text) { splitThink(text) }
    Column {
        if (split.think != null) {
            ThinkBox(split.think, thinking = streaming && !split.closed)
            Spacer(Modifier.height(8.dp))
        }
        if (split.answer.isNotBlank()) Markdown(split.answer)
    }
}

@Composable
fun Markdown(text: String) {
    val blocks = remember(text) { parseBlocks(text) }
    Column {
        blocks.forEach { b ->
            when (b) {
                is Block.Code -> CodeBlock(b.text, b.lang)
                is Block.Heading -> InlineText(
                    b.text,
                    fontSize = if (b.level <= 2) 19.sp else 17.sp,
                    weight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp),
                )
                is Block.Item -> Row(Modifier.padding(start = 2.dp)) {
                    Text(b.marker, color = C.secondary, fontSize = 16.sp, lineHeight = 24.sp, modifier = Modifier.width(22.dp))
                    InlineText(b.text, modifier = Modifier.weight(1f))
                }
                is Block.Quote -> InlineText(
                    b.text,
                    modifier = Modifier
                        .drawBehind { drawRect(C.line, size = Size(3.dp.toPx(), this.size.height)) }
                        .padding(start = 12.dp),
                )
                is Block.Para -> InlineText(b.text)
                Block.Gap -> Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun InlineText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 16.sp,
    weight: FontWeight? = null,
) {
    val annotated = remember(text) {
        buildAnnotatedString {
            parseInline(text).forEach { s ->
                when (s.style) {
                    SpanStyleKind.PLAIN -> append(s.text)
                    SpanStyleKind.BOLD -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(s.text) }
                    SpanStyleKind.ITALIC -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(s.text) }
                    SpanStyleKind.CODE -> withStyle(
                        SpanStyle(fontFamily = FontFamily.Monospace, background = C.codeBg, fontSize = 14.sp),
                    ) { append(s.text) }
                }
            }
        }
    }
    Text(
        text = annotated,
        modifier = modifier,
        color = C.ink,
        fontSize = fontSize,
        lineHeight = fontSize * 1.5f,
        fontWeight = weight,
    )
}

@Composable
private fun CodeBlock(code: String, lang: String) {
    val tokens = remember(code, lang) { Highlighter.tokens(code, lang) }
    val annotated = remember(tokens) {
        buildAnnotatedString {
            tokens.forEach { t ->
                val style = when (t.kind) {
                    Tok.COMMENT -> SpanStyle(color = SynComment, fontStyle = FontStyle.Italic)
                    Tok.STRING -> SpanStyle(color = SynString)
                    Tok.NUMBER -> SpanStyle(color = SynNumber)
                    Tok.KEYWORD -> SpanStyle(color = SynKeyword)
                    Tok.FUNCTION -> SpanStyle(color = SynFunction)
                    Tok.PLAIN -> SpanStyle(color = C.ink)
                }
                withStyle(style) { append(t.text) }
            }
        }
    }
    Column(
        Modifier
            .padding(vertical = 6.dp)
            .fillMaxWidth()
            .background(C.codeBg, RoundedCornerShape(10.dp))
            .border(1.dp, C.line, RoundedCornerShape(10.dp))
            .padding(11.dp),
    ) {
        if (lang.isNotEmpty()) {
            Text(lang.uppercase(), color = C.muted, fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp))
        }
        Text(
            text = annotated,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            softWrap = false,
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        )
    }
}

@Composable
private fun ThinkBox(text: String, thinking: Boolean) {
    var open by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFF6F3EC), RoundedCornerShape(12.dp))
            .border(1.dp, C.line, RoundedCornerShape(12.dp))
            .clickable { open = !open }
            .padding(horizontal = 11.dp, vertical = 9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (thinking) {
                CircularProgressIndicator(Modifier.size(16.dp), color = C.terracotta, strokeWidth = 2.dp)
            }
            Text(
                if (thinking) "Berpikir…" else "Proses berpikir",
                color = C.secondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Icon(
                if (open) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = C.muted,
                modifier = Modifier.size(18.dp),
            )
        }
        if (open) {
            Text(
                text.trim(),
                color = C.secondary,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontStyle = FontStyle.Italic,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
