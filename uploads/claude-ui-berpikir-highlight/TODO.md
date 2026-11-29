# TODO

## Inspeksi APK
- [x] Inspeksi statis APK yang dilampirkan: identifikasi paket, versi, DEX, komponen Android, izin, deep link, fitur, font, dan warna resource. Bukti ringkas ada di README dan `plan.md`.
- [ ] “lakukan reverse engineering secara menyeluruh terhadap aplikasi berikut tanpa pengecualian” — inspeksi statis sudah dilakukan, tetapi dekompilasi penuh DEX berhenti dengan exit code 137 dan alur setelah login tidak dapat diverifikasi dari APK statis. Ini belum memenuhi arti harfiah “tanpa pengecualian”.

## Rekonstruksi aplikasi
- [x] “jadikan kode sumber saja” — proyek Expo/React Native/TypeScript dan arsip sumber disiapkan; tidak membuat atau menyertakan APK/AAB.
- [x] “iya silahkan lanjutkan dan tiru semaksimal mungkin ya” — layar percakapan, navigasi/drawer, riwayat/pencarian, model, composer/alat, proyek, artefak, Claude Code, Cowork, tugas, riset, pengaturan, voice, konektor, memori, penggunaan, Health Connect, dan keuangan dibangun sebagai UI demo lokal.
- [ ] “bangun ulang aplikasi sama persis 1:1 samakan dari segi apapun semaksimal mungkin” — inti UI direkonstruksi, tetapi hasil tidak dapat diklaim 1:1; font privat tidak dipakai, halaman yang tidak terbukti dari resource APK diperkirakan, serta perilaku layanan resmi/akun tidak diimplementasikan.
- [x] Interaksi yang disepakati dibatasi pada demo lokal tanpa koneksi autentikasi, backend, atau integrasi resmi Claude; balasan chat simulasi, riwayat chat, proyek, dan instruksi khusus proyek disimpan lokal melalui AsyncStorage.

## Validasi dan penyerahan
- [x] TypeScript (`pnpm check`) dan lint (`pnpm lint`) berhasil setelah penambahan alur simpan/buka proyek lokal.
- [x] Arsip source-only dibangun tanpa `node_modules`, `.git`, rahasia lingkungan, hasil build, maupun APK/AAB.
- [x] Perubahan disimpan ke `origin/main`; checkpoint pertama tercatat dengan SHA `1c58ab40fc81a58fcc7e54b9ed412dfbdbdb8d6b`.
