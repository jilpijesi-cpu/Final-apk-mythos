# Claude (Android native, Gradle)

Aplikasi chat bergaya Claude: Kotlin + Jetpack Compose, tanpa Expo/Metro.

Fitur: tempel key API dari penyedia mana pun (14 penyedia: OpenAI, Anthropic, Gemini, OpenRouter,
Groq, DeepSeek, xAI, Mistral, NVIDIA, Cohere, Perplexity, Cerebras, Fireworks, Together) dan penyedia
terdeteksi otomatis; streaming jawaban; Markdown + pewarnaan kode; kotak "berpikir"; tombol Stop;
riwayat obrolan; key tersimpan terenkripsi.

Build: GitHub Actions -> Actions -> Build APK -> Run workflow -> unduh artifact "Claude-APK".
Lokal: buka di Android Studio (JDK 17, compileSdk 35) lalu Run, atau `gradle :app:assembleDebug`.
