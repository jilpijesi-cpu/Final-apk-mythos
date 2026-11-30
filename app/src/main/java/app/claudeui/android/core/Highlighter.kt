package app.claudeui.android.core

enum class Tok { PLAIN, COMMENT, STRING, NUMBER, KEYWORD, FUNCTION }

data class Token(val text: String, val kind: Tok)

object Highlighter {
    private val hashLangs = setOf(
        "python", "py", "bash", "sh", "shell", "zsh", "yaml", "yml", "ruby", "rb", "toml", "dockerfile", "r", "makefile",
    )

    private val keywords: Set<String> = (
        "abstract as async await break case catch class const constructor continue def default defer del delete do elif else enum except export extends " +
            "false final finally fn for from fun func function go if impl implements import in interface is lambda let match mod module new nil none null of override package pass private " +
            "protected pub public raise readonly return self static struct super switch this throw trait true try type typeof undefined use val var void when where while with yield " +
            "int string bool boolean float double char long number any"
        ).split(" ").toSet()

    private const val STRING_SRC =
        "\"(?:\\\\.|[^\"\\\\\\n])*\"?|'(?:\\\\.|[^'\\\\\\n])*'?|`(?:\\\\.|[^`\\\\])*`?"
    private const val NUM_SRC = "\\b\\d+(?:\\.\\d+)?\\b"
    private const val WORD_SRC = "\\b([A-Za-z_][A-Za-z0-9_]*)\\b(\\()?"

    private val hashRegex = Regex("(#.*)|($STRING_SRC)|($NUM_SRC)|$WORD_SRC")
    private val slashRegex = Regex("(//.*|/\\*[\\s\\S]*?(?:\\*/|$))|($STRING_SRC)|($NUM_SRC)|$WORD_SRC")

    fun tokens(code: String, lang: String): List<Token> {
        val re = if (lang in hashLangs) hashRegex else slashRegex
        val out = mutableListOf<Token>()
        var last = 0
        for (m in re.findAll(code)) {
            if (m.value.isEmpty()) continue
            if (m.range.first > last) out.add(Token(code.substring(last, m.range.first), Tok.PLAIN))
            val g = m.groups
            when {
                g[1] != null -> out.add(Token(m.value, Tok.COMMENT))
                g[2] != null -> out.add(Token(m.value, Tok.STRING))
                g[3] != null -> out.add(Token(m.value, Tok.NUMBER))
                else -> {
                    val word = g[4]?.value ?: m.value
                    val call = g[5] != null
                    when {
                        word in keywords -> out.add(Token(word, Tok.KEYWORD))
                        call -> out.add(Token(word, Tok.FUNCTION))
                        else -> out.add(Token(word, Tok.PLAIN))
                    }
                    if (call) out.add(Token("(", Tok.PLAIN))
                }
            }
            last = m.range.last + 1
        }
        if (last < code.length) out.add(Token(code.substring(last), Tok.PLAIN))
        return out
    }
}
