# Claude UI Demo — source Expo

Rekonstruksi antarmuka mobile berdasarkan inspeksi statis APK Claude Android, paket `com.anthropic.claude`, versi `1.261120.19`. Proyek menggunakan Expo Router, React Native, dan TypeScript.

## Menjalankan

Gunakan Node.js dan pnpm yang kompatibel dengan toolchain Expo proyek ini. Jalankan `pnpm install`, kemudian `pnpm dev:metro` untuk memulai Expo/Metro dan buka tautan lokal atau Expo Go. Starter API dapat dijalankan terpisah dengan `pnpm dev:server`, tetapi tidak dipakai oleh UI demo. Pemeriksaan sumber: `pnpm check` dan `pnpm lint`.

## Isi demo

Layar chat baru, input dan balasan lokal, riwayat/pencarian, pemilih model, composer/alat/lampiran, proyek, pratinjau artefak, Claude Code, Cowork, tugas terjadwal, penelitian mendalam, pengaturan, memori, suara, konektor, penggunaan, berbagi, izin alat, Health Connect, dan keuangan. Riwayat percakapan dan proyek demo (termasuk instruksi khusus) disimpan secara lokal melalui AsyncStorage.

Balasan chat bersifat simulasi dan tidak memakai model AI. Login, langganan, integrasi Anthropic, unggah file, kamera, audio, web search, sinkronisasi akun, dan tautan berbagi tidak diaktifkan. Label “Claude” dipakai untuk mendekati tampilan acuan; proyek ini bukan aplikasi resmi Anthropic dan tidak mengakses layanan Claude.

## Batas rekonstruksi

APK yang diberikan tidak menyertakan source code asli atau bukti visual alur setelah login. Dekomplikasi DEX penuh tidak berhasil di lingkungan ini, sehingga inventaris statis tidak dapat dianggap sebagai reverse engineering tanpa pengecualian. Susunan dan status halaman yang tidak dapat dibuktikan dari manifest/resource/string APK merupakan pendekatan. Font privat APK tidak disalin; demo memakai font sistem. Sumber ini tidak menyertakan dan tidak menghasilkan APK/AAB.
