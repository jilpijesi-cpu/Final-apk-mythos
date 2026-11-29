// Build gradle configuration
import java.util.Properties
import java.util.zip.ZipFile

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlinx.kover")
}

// Penandatanganan rilis: data kunci dibaca dari file eksternal.
// Pengecualian sadar (mis. CI tanpa rahasia): tambahkan -PallowUnsigned=true.
val hasReleaseKey = false
val appId = "com.build.mythos"
// Client ID OAuth Google harus bertipe Android dan terikat ke package com.build.mythos
// serta SHA-1 keystore penandatangan aplikasi ini. Nilai dibaca dari gradle.properties.
val googleClientId: String = (project.findProperty("mythosGoogleClientId") as String?)?.trim().orEmpty()
logger.lifecycle("MYTHOS applicationId = $appId")

android {
    namespace = "com.build.mythos"
    compileSdk = 35

    defaultConfig {
        // applicationId menentukan apakah APK ini MEMPERBARUI instalasi lama atau dipasang sebagai aplikasi terpisah (F-07).
        // Package/versionCode/sertifikat divalidasi lagi oleh ApkVerify saat pasang.
        applicationId = appId
        minSdk = 26
        targetSdk = 35
        versionCode = 79
        versionName = "2.64"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        val escapedGoogleClientId = googleClientId.replace("\\", "\\\\").replace("\"", "\\\"")
        buildConfigField("String", "GOOGLE_OAUTH_CLIENT_ID", "\"$escapedGoogleClientId\"")
    }
    buildFeatures { buildConfig = true }

    signingConfigs {
    }

    buildTypes {
        debug {
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

// APK membawa SOURCE dirinya sendiri (assets/mythos-source.zip), dibuat tiap build dari berkas proyek ini.
// Saat aplikasi pertama kali jalan di versi baru, source itu diekstrak ke ~/MYTHOS/projects/aktif/mythos-<versi>
// di Termux, jadi agen selalu punya source yang SAMA dengan aplikasi terpasang (tanpa impor manual).
val packSource by tasks.registering(Zip::class) {
    archiveFileName.set("mythos-source.zip")
    // Folder keluaran (destinationDirectory) DIATUR OLEH AGP lewat addGeneratedSourceDirectory di bawah; jangan diisi di sini.
    // SEMUA berkas proyek, kecuali hasil build dan rahasia. Pengecualian memakai jalur persis dari akar proyek
    // (jangan pakai pola "**/build/**": itu juga membuang paket com/build/mythos di dalam source).
    from(rootProject.projectDir) {
        exclude(
            "build/**", "app/build/**", ".gradle/**", ".git/**", ".idea/**", "**/.DS_Store",
            "keystore.properties", "local.properties", "**/*.jks", "**/*.keystore", "**/*.p12", "**/*.apk", "**/*.aab",
            // Rahasia lain (F-03): kunci, token, dan kredensial TIDAK boleh ikut ke APK yang dibagikan ke semua pengguna.
            "**/*.pfx", "**/*.pem", "**/*.key", "**/*.ppk", "**/*.gpg",
            "**/.env", "**/.env.*", "**/*.env",
            "**/.ssh/**", "**/.aws/**", "**/.gnupg/**", "**/.kita-secrets/**", "**/.config/gh/**", "**/keystore/**",
            "**/id_rsa*", "**/id_dsa*", "**/id_ecdsa*", "**/id_ed25519*",
            "**/.netrc", "**/_netrc", "**/.npmrc", "**/.pypirc", "**/.git-credentials",
            "**/credentials", "**/credentials.json", "**/*-credentials.json", "**/*_credentials.json",
            "**/service-account*.json", "**/service_account*.json", "**/oauth_creds.json", "**/auth.json", "**/.kita-*", "**/.kita-*/**", "**/.kita-upgrade/**"
        )
    }
    doLast {
        // Penjaga rahasia: pindai isi arsip untuk pola PRIVATE KEY dan token.
        val zipFile = archiveFile.get().asFile
        val beginMarker = "-----BEGIN "
        val endMarker = "PRIVATE KEY-----"
        val secretRe = Regex(beginMarker + "([A-Z0-9]+ )*" + endMarker + "|gh[pousr]_[A-Za-z0-9]{36}|AKIA[0-9A-Z]{16}")
        ZipFile(zipFile).use { z ->
            for (entry in z.entries()) {
                if (!entry.isDirectory && !entry.name.startsWith("app/src/test/") && entry.name != "tools/build-github.sh") {
                    val content = z.getInputStream(entry).bufferedReader(Charsets.ISO_8859_1).readText()
                    if (secretRe.containsMatchIn(content)) {
                        throw GradleException("Penjaga rahasia: pola rahasia terdeteksi di ${entry.name}")
                    }
                }
            }
        }
    }
}
// Salin arsip sebagai satu file ke direktori asset generated agar nama assets/mythos-source.zip tetap tepat.
val sourceAssetsDir = layout.buildDirectory.dir("generated/sourceAssets")
val packSourceAssets by tasks.registering(Sync::class) {
    dependsOn(packSource)
    from(packSource.map { it.archiveFile })
    into(sourceAssetsDir)
}
android.sourceSets["main"].assets.srcDir(sourceAssetsDir)
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(packSourceAssets) }

// Penjaga di Gradle (berlaku di build lokal, Termux, Manus, maupun CI): assembleDebug/assembleRelease GAGAL bila APK hasilnya
// tidak membawa assets/mythos-source.zip. Tanpa ini APK bisa jadi tanpa source dan agen mengaudit source lama.
for ((taskName, variantDir) in listOf("assembleDebug" to "debug", "assembleRelease" to "release")) {
    tasks.matching { it.name == taskName }.configureEach {
        doLast {
            val apkDir = layout.buildDirectory.dir("outputs/apk/$variantDir").get().asFile
            val apks = apkDir.walkTopDown().filter { it.isFile && it.extension == "apk" }.toList()
            if (apks.isEmpty()) throw GradleException("Penjaga source: tidak ada APK di $apkDir untuk diperiksa.")
            for (apk in apks) {
                val ada = ZipFile(apk).use { z: ZipFile -> z.getEntry("assets/mythos-source.zip") != null }
                if (!ada) {
                    throw GradleException(
                        "Penjaga source: ${apk.name} TIDAK membawa assets/mythos-source.zip. " +
                            "Periksa tugas packSource dan androidComponents di app/build.gradle.kts."
                    )
                }
                logger.lifecycle("Penjaga source OK: ${apk.name} membawa assets/mythos-source.zip")
            }
        }
    }
}

// F-17: aktifkan dependency locking untuk seluruh konfigurasi; jalankan tools/update-gradle-locks.sh
// untuk menulis & meng-commit gradle.lockfile serta gradle/verification-metadata.xml pada mesin build ber-SDK.
dependencyLocking {
    lockAllConfigurations()
}

// Coverage gate (Kover): unit test JVM harus mencapai ambang minimum agar regresi cakupan terdeteksi di CI.
// Ambang awal sengaja konservatif (20% line) karena baseline belum diukur penuh; naikkan bertahap.
kover {
    reports {
        filters {
            excludes {
                classes(
                    "*.BuildConfig",
                    "*.R",
                    "*.R$*",
                    "*Activity",
                    "*Activity$*",
                    "*Service",
                    "*Service$*",
                    "*Dialog*",
                    "*Panel*",
                    "*View*"
                )
            }
        }
        total {
            verify {
                rule("Minimal line coverage unit test") {
                    minBound(20)
                }
            }
        }
    }
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    // AuthorizationClient resmi Android; tidak memakai redirect_uri manual.
    implementation("com.google.android.gms:play-services-auth:21.3.0")
    testImplementation("junit:junit:4.13.2")
    // org.json asli untuk tes JVM: stub android.jar melempar "not mocked" pada JSONObject.
    testImplementation("org.json:json:20231013")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    // F-22: dependensi tes instrumentasi UI & persetujuan pada perangkat/emulator.
    androidTestImplementation("androidx.test:runner:1.5.2")
    androidTestImplementation("androidx.test:rules:1.5.0")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}

// Hentikan build APK tanpa keystore yang valid. APK debug tanpa kunci ini akan memakai debug.keystore mesin lokal
// dan Android menolak memasangnya di atas versi lama.
gradle.taskGraph.whenReady {
    val apkTask = Regex("^(assemble|bundle|install)(Debug|Release)?$")
    val buildsApk = allTasks.any { it.path.startsWith(project.path + ":") && apkTask.matches(it.name) }
    if (buildsApk && !project.hasProperty("allowUnsigned")) {
        throw GradleException(
            "Build APK memerlukan -PallowUnsigned=true."
        )
    }
}