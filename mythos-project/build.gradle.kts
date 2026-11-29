// AGP 8.6.1: minimum yang diuji Google untuk compileSdk/targetSdk 35.
// Gradle 8.9 (wrapper) kompatibel dengan AGP 8.6.x.
plugins {
    id("com.android.application") version "8.6.1" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
    id("org.jetbrains.kotlinx.kover") version "0.9.1" apply false
}
