package app.claudeui.android.core

enum class Protocol { OPENAI, ANTHROPIC }

data class Provider(
    val id: String,
    val name: String,
    val protocol: Protocol,
    val baseUrl: String,
    val defaultModel: String,
    val prefer: List<Regex> = emptyList(),
    /** Penyedia tanpa endpoint /models: key diverifikasi lewat chat kecil. */
    val verifyByChat: Boolean = false,
)

object Catalog {
    val all: List<Provider> = listOf(
        Provider("openai", "OpenAI", Protocol.OPENAI, "https://api.openai.com/v1", "gpt-4o",
            listOf(Regex("^gpt-5(\\.\\d+)?$"), Regex("^gpt-4o$"), Regex("^gpt-4\\.1$"), Regex("^gpt-4o-mini$"))),
        Provider("anthropic", "Anthropic (Claude)", Protocol.ANTHROPIC, "https://api.anthropic.com/v1", "claude-sonnet-4-5",
            listOf(Regex("sonnet"), Regex("haiku"), Regex("opus"))),
        Provider("gemini", "Google Gemini", Protocol.OPENAI, "https://generativelanguage.googleapis.com/v1beta/openai", "gemini-2.5-flash",
            listOf(Regex("^gemini-2\\.5-flash$"), Regex("^gemini-[\\d.]+-flash$"), Regex("^gemini-"))),
        Provider("openrouter", "OpenRouter", Protocol.OPENAI, "https://openrouter.ai/api/v1", "openrouter/auto",
            listOf(Regex("^openrouter/auto$"))),
        Provider("groq", "Groq", Protocol.OPENAI, "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile",
            listOf(Regex("llama-3\\.3-70b"), Regex("llama"))),
        Provider("deepseek", "DeepSeek", Protocol.OPENAI, "https://api.deepseek.com/v1", "deepseek-chat",
            listOf(Regex("^deepseek-chat$"))),
        Provider("xai", "xAI (Grok)", Protocol.OPENAI, "https://api.x.ai/v1", "grok-4",
            listOf(Regex("^grok-4$"), Regex("^grok-"))),
        Provider("mistral", "Mistral", Protocol.OPENAI, "https://api.mistral.ai/v1", "mistral-large-latest",
            listOf(Regex("^mistral-large-latest$"), Regex("^mistral-medium"))),
        Provider("nvidia", "NVIDIA NIM", Protocol.OPENAI, "https://integrate.api.nvidia.com/v1", "meta/llama-3.3-70b-instruct",
            listOf(Regex("llama-3\\.3-70b-instruct"), Regex("instruct"))),
        Provider("cohere", "Cohere", Protocol.OPENAI, "https://api.cohere.ai/compatibility/v1", "command-a-03-2025",
            listOf(Regex("^command-a"), Regex("^command-r-plus"))),
        Provider("perplexity", "Perplexity", Protocol.OPENAI, "https://api.perplexity.ai", "sonar",
            listOf(Regex("^sonar$")), verifyByChat = true),
        Provider("cerebras", "Cerebras", Protocol.OPENAI, "https://api.cerebras.ai/v1", "llama-3.3-70b",
            listOf(Regex("llama-3\\.3-70b"), Regex("llama"))),
        Provider("fireworks", "Fireworks AI", Protocol.OPENAI, "https://api.fireworks.ai/inference/v1",
            "accounts/fireworks/models/llama-v3p3-70b-instruct",
            listOf(Regex("llama-v3p3-70b"), Regex("instruct"))),
        Provider("together", "Together AI", Protocol.OPENAI, "https://api.together.xyz/v1",
            "meta-llama/Llama-3.3-70B-Instruct-Turbo",
            listOf(Regex("Llama-3\\.3-70B-Instruct-Turbo$"), Regex("Instruct"))),
    )

    private val byId: Map<String, Provider> = all.associateBy { it.id }

    fun get(id: String): Provider = byId.getValue(id)

    private val nonChat = Regex(
        "embed|whisper|tts|dall-e|image|moderation|rerank|audio|realtime|transcribe|guard|speech|imagen|veo|aqa|vision-preview",
        RegexOption.IGNORE_CASE,
    )

    fun isChatModel(id: String): Boolean = !nonChat.containsMatchIn(id)

    /** Tebak kandidat penyedia dari awalan/format key (belum diverifikasi). */
    fun guess(raw: String): List<String> {
        val k = raw.trim()
        return when {
            k.startsWith("sk-ant-") -> listOf("anthropic")
            k.startsWith("sk-or-") -> listOf("openrouter")
            k.startsWith("AIza") -> listOf("gemini")
            k.startsWith("gsk_") -> listOf("groq")
            k.startsWith("xai-") -> listOf("xai")
            k.startsWith("pplx-") -> listOf("perplexity")
            k.startsWith("nvapi-") -> listOf("nvidia")
            k.startsWith("csk-") -> listOf("cerebras")
            k.startsWith("fw_") -> listOf("fireworks")
            Regex("^sk-[a-f0-9]{32}$").matches(k) -> listOf("deepseek", "openai")
            k.startsWith("sk-") -> listOf("openai")
            Regex("^[a-f0-9]{64}$").matches(k) -> listOf("together")
            Regex("^[A-Za-z0-9]{40}$").matches(k) -> listOf("cohere")
            Regex("^[A-Za-z0-9]{32}$").matches(k) -> listOf("mistral")
            else -> all.map { it.id } // format tidak dikenal: coba semua
        }
    }

    fun pickModel(providerId: String, models: List<String>): String {
        val provider = get(providerId)
        for (re in provider.prefer) {
            val hit = models.firstOrNull { re.containsMatchIn(it) }
            if (hit != null) return hit
        }
        return models.firstOrNull() ?: provider.defaultModel
    }
}
