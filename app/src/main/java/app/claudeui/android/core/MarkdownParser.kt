package app.claudeui.android.core

sealed class Block {
    data class Code(val text: String, val lang: String) : Block()
    data class Heading(val level: Int, val text: String) : Block()
    data class Item(val marker: String, val text: String) : Block()
    data class Quote(val text: String) : Block()
    data class Para(val text: String) : Block()
    data object Gap : Block()
}

private val headingRe = Regex("^(#{1,4})\\s+(.*)$")
private val bulletRe = Regex("^\\s*[-*+]\\s+(.*)$")
private val numberedRe = Regex("^\\s*(\\d+)[.)]\\s+(.*)$")

fun parseBlocks(src: String): List<Block> {
    val blocks = mutableListOf<Block>()
    val lines = src.split("\n")
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        if (line.trimStart().startsWith("```")) {
            val lang = line.trimStart().removePrefix("```").trim().lowercase().split(" ").first()
            val code = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trimStart().startsWith("```")) {
                code.add(lines[i])
                i++
            }
            i++ // lewati penutup (atau akhir teks bila streaming belum menutup)
            blocks.add(Block.Code(code.joinToString("\n"), lang))
            continue
        }
        val h = headingRe.find(line)
        val ul = bulletRe.find(line)
        val ol = numberedRe.find(line)
        when {
            h != null -> blocks.add(Block.Heading(h.groupValues[1].length, h.groupValues[2]))
            ul != null -> blocks.add(Block.Item("•", ul.groupValues[1]))
            ol != null -> blocks.add(Block.Item(ol.groupValues[1] + ".", ol.groupValues[2]))
            line.startsWith(">") -> blocks.add(Block.Quote(line.removePrefix(">").trimStart()))
            line.isBlank() -> blocks.add(Block.Gap)
            else -> blocks.add(Block.Para(line))
        }
        i++
    }
    return blocks
}

enum class SpanStyleKind { PLAIN, BOLD, ITALIC, CODE }

data class Span(val text: String, val style: SpanStyleKind)

private val inlineRe = Regex("`[^`]+`|\\*\\*[^*]+\\*\\*|\\*[^*\\s][^*]*\\*")

fun parseInline(text: String): List<Span> {
    val spans = mutableListOf<Span>()
    var last = 0
    for (m in inlineRe.findAll(text)) {
        if (m.range.first > last) spans.add(Span(text.substring(last, m.range.first), SpanStyleKind.PLAIN))
        val v = m.value
        when {
            v.startsWith("`") -> spans.add(Span(v.substring(1, v.length - 1), SpanStyleKind.CODE))
            v.startsWith("**") -> spans.add(Span(v.substring(2, v.length - 2), SpanStyleKind.BOLD))
            else -> spans.add(Span(v.substring(1, v.length - 1), SpanStyleKind.ITALIC))
        }
        last = m.range.last + 1
    }
    if (last < text.length) spans.add(Span(text.substring(last), SpanStyleKind.PLAIN))
    return spans
}
