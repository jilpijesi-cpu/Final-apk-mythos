# Rekonstruksi antarmuka Claude Android — local PWA

Paket ini adalah rekonstruksi antarmuka berbasis web responsif dari APK `Claude.apk` yang disediakan. Ini **bukan** aplikasi resmi Anthropic, bukan hasil dekompilasi source Kotlin yang lengkap, dan tidak terhubung ke layanan produksi Claude.

## Menjalankan aplikasi

### Desktop

Jalankan server lokal dari folder ini:

```bash
python -m http.server 8000
```

Buka `http://localhost:8000` di browser modern.

### Android

Host seluruh folder ini pada hosting HTTPS, buka URL-nya di Chrome Android, lalu pilih **Install app** atau **Add to Home screen**. Manifest PWA dan service worker disertakan untuk pemasangan serta cache shell offline.

## Yang sudah direkonstruksi

- Navigasi Chat, Search, Projects, Artifacts, Code, Cowork, dan Settings.
- Sidebar desktop, drawer mobile, header, pemilih model, tema terang/gelap, dan komposer pesan.
- Percakapan dan riwayat lokal; data disimpan di `localStorage` browser.
- Simulasi balasan lokal yang diberi label sebagai simulasi, bukan respons model Anthropic.
- Pilihan pencarian web dan extended thinking sebagai kontrol UI lokal.
- Pembuatan project, detail project, instruksi project, dan project chat.
- Galeri artifact, filter jenis, pencarian, pembuatan, inspeksi, dan penghapusan.
- Layar Code dan Cowork dengan penjelasan ketika backend/remote worker diperlukan.
- Pengaturan akun demo, capabilities, connectors, notifications, appearance, privacy, Claude Code, dan help.
- Pemilihan file (nama/metadata saja), serta affordance voice bila browser mendukung API speech.

## Struktur file

| File | Fungsi |
|---|---|
| `index.html` | Shell halaman aplikasi |
| `styles.css` | Sistem tampilan responsif dan tema |
| `app.js` | Navigasi, state, interaksi, dan penyimpanan lokal |
| `manifest.webmanifest` | Metadata instalasi PWA |
| `icon-192.png` / `icon-512.png` | Ikon instalasi PWA |
| `sw.js` | Cache shell untuk penggunaan offline |
| `REVERSE_ENGINEERING_NOTES.md` | Metode inspeksi, temuan teknis, fitur, dan batas bukti |
| `APK_MANIFEST_INVENTORY.md` | Deklarasi activities, aliases, services, receivers, providers, dan permissions |
| `APK_BINARY_INVENTORY.md` | Ringkasan verifikasi APK, entry count, dan inventaris DEX |
| `APK_FILE_INVENTORY.csv` | Seluruh 1.228 path dalam APK beserta ukuran dan metode kompresi |
| `ANTHROPIC_CLASS_INDEX.txt` | 1.388 class descriptor pada namespace aplikasi Anthropic |
| `preview.png` / `preview-mobile.png` | Screenshot referensi desktop dan mobile |
| `QA_CHECKLIST.md` | Ringkasan pengujian interaksi yang dijalankan |

## Batasan yang harus diketahui

1. ZIP sumber hanya berisi satu APK. Source repository asli, project Gradle, source Kotlin/Compose, dan layanan backend tidak disertakan.
2. Hasil ini adalah **web/PWA**, bukan APK Android native. Android SDK/Gradle build toolchain tidak tersedia di lingkungan pembuatan ini, sehingga tidak ada APK native hasil build.
3. Chat menggunakan balasan simulasi lokal. Tidak ada koneksi ke Anthropic API, autentikasi akun, billing, model inference, web search, konektor, GitHub, Code remote session, Cowork worker, ataupun backend voice.
4. File yang dipilih hanya dicatat sebagai metadata nama/ukuran; isi file tidak diparse atau diunggah.
5. Kesamaan pixel 1:1 tidak dapat dibuktikan dari APK saja. Tidak ada screenshot runtime asli, video interaksi, ukuran perangkat target, akun uji, atau akses backend yang disediakan. Tampilan dibuat sebagai pendekatan responsif terhadap struktur aplikasi dan petunjuk resource yang ditemukan.
6. Font proprietary dalam APK tidak disalin. UI ini memakai system font stack dan ikon vektor buatan ulang.

Dengan kondisi tersebut, rekonstruksi ini mencakup semaksimal mungkin bagian yang bisa diamati dan dijalankan secara lokal. Klaim “identik 1:1” atau setara fungsi backend tidak dibuat karena tidak didukung oleh artefak sumber.
