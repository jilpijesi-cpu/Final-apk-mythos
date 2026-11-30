# Rencana rekonstruksi aplikasi

## Tujuan dan batasan

Menelaah APK Claude Android yang diberikan—manifest, komponen, izin, resource, font, string dan kelas DEX yang dapat didekompilasi—untuk membangun kembali antarmuka dan alur yang tampak sedekat mungkin. Pengguna mengonfirmasi hasil berupa **kode sumber saja** pada stack Expo/React Native/TypeScript, tanpa artefak APK/AAB; interaksi akan bersifat lokal/demo dan tidak mengaku terhubung ke autentikasi, backend, atau integrasi resmi Claude. Analisis statis tidak dapat membuktikan perilaku layar yang hanya muncul setelah login, hasil panggilan jaringan, atau kondisi runtime; jangan melewati autentikasi/proteksi maupun mengekstrak rahasia.

## Pendekatan implementasi

1. Inventarisasi bukti APK: identitas aplikasi/versi, activity/intent, izin dan komponen, label resource/string serta petunjuk fitur dalam DEX. Catat temuan teramati terpisah dari dugaan dan tandai fitur yang memerlukan layanan/perangkat eksternal.
2. Pertahankan starter Expo yang sudah terpasang. Ganti layar contoh dengan aplikasi percakapan portrait-first menggunakan komponen React Native, aset ikon lokal yang orisinal, dan kontrol yang nyaman disentuh.
3. Buat state demo lokal untuk membuka chat baru, mengetik/mengirim pesan dan mendapat respons simulasi, membuka riwayat/pencarian/proyek, menyimpan proyek beserta instruksi khusus di AsyncStorage, memilih model, melihat lembar alat/lampiran, serta menelusuri setelan dan panel fitur. Jangan mengirim pesan atau kredensial ke layanan eksternal.
4. Dekati bahasa visual yang tampak pada aplikasi Claude: palet resource terverifikasi `#FAF9F5`, `#141413`, `#616161`, dan `#D97757`, komposisi percakapan minimal, tombol bundar dan panel bawah. Gunakan font sistem dan ikon vector yang tersedia; jangan mendistribusikan ulang font privat yang tertanam dalam APK.
5. Susun kode menjadi layar dan komponen kecil di `app/`, `components/claude/`, `lib/`, dan `assets/images/`. Pertahankan konfigurasi Expo, identifier native bawaan, serta server/database starter tanpa memakai integrasi backend untuk prototipe ini.
6. Validasi sumber TypeScript/ESLint dan alur UI pada Preview bila tersedia. Tidak menjalankan atau mengirim build native APK/AAB. Simpan versi sumber di checkpoint proyek Manus.

## Desain

- **Acuan:** gaya aplikasi Claude yang dirujuk oleh APK; versi teridentifikasi 1.261120.19. Resource menunjukkan keluarga Anthropic Sans/Serif, interface, dan JetBrains Mono; aset font tidak disalin ke proyek. Tidak ada tangkapan layar/runtime terautentikasi di arsip, sehingga ukuran, posisi kontrol, dan rincian yang tak tertera pada resource tetap pendekatan, bukan fakta.
- **Prinsip inti:** (1) percakapan menjadi fokus; (2) ruang kosong dan teks mudah dipindai; (3) alat tersedia lewat kontrol sekunder yang ringkas; (4) satu tangan dan orientasi portrait diutamakan.
- **Filosofi warna:** latar `#FAF9F5` mengurangi kesan klinis; tinta `#141413` dan abu `#616161` mempertahankan hierarki baca; terakota `#D97757` memberi aksen yang tenang; garis dan bidang netral membedakan lapisan tanpa dekorasi berlebih.
- **Paradigma tata letak:** header ringkas, ruang percakapan vertikal yang dapat digulir, composer menempel di bawah, navigasi riwayat/fitur melalui drawer atau panel lembar bawah.
- **Elemen khas:** ikon pancaran geometris buatan sendiri; composer berujung bundar dengan tombol aksi melingkar; pemisah tipis dan panel melengkung.
- **Interaksi dan gerak:** feedback sentuh/opacity, panel naik singkat, pengiriman pesan menambah bubble dan respons demo; gerak halus dan tidak menghalangi pengetikan.
- **Tipografi:** font sistem pada Android/iOS, dengan hierarki melalui ukuran, bobot dan jarak; serif sistem terbatas pada headline/wordmark bila tersedia.
- **Esensi dan suara merek untuk demo:** asisten AI yang tenang, membantu, tidak berisik; kepribadian jelas, hangat, fokus. Label demo/unofficial ditempatkan di bagian tentang/setelan, bukan mengganggu layar percakapan.
- **Logo:** simbol pancaran orisinal sebagai ikon demo; tidak menyalin aset logo dari APK.

## Struktur proyek

- `app/(tabs)/index.tsx`: layar percakapan utama, state chat/proyek demo, dan persistensi lokal melalui AsyncStorage.
- `app/(tabs)/_layout.tsx`, `app/_layout.tsx`: shell/navigasi Expo yang disesuaikan seperlunya.
- `components/claude/`: header, composer, bubble, drawer, panel model/alat, kartu/row setelan dan modal reusable.
- `lib/claude-demo.ts`: tipe chat/proyek, seed chat dan balasan simulasi lokal.
- `assets/images/`: ikon aplikasi orisinal serta aset konfigurasi Expo.
- `plan.md`, `TODO.md`: ruang lingkup dan hasil yang dilacak.

## Berkas hasil

Kirim folder sumber proyek Expo beserta berkas konfigurasi dan aset yang diperlukan. Jangan menghasilkan APK/AAB. Sebutkan dengan jelas fitur yang hanya berupa demo dan batasan parity yang tidak dapat ditentukan dari APK statis.
