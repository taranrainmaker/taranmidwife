# TaranMidwife (Android — Kotlin & Jetpack Compose)

Aplikasi Android native untuk platform pencarian dan pemesanan layanan kunjungan rumah bidan **TaranMidwife**, dibangun ulang menggunakan **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, dan **OkHttp**.

## Fitur Utama

### Alur Pasien (`role: patient`)
- **Autentikasi & Privasi:** Masuk, daftar (dengan persetujuan Kebijakan Privasi), lupa & atur ulang kata sandi, serta hapus/anonimisasi akun dengan konfirmasi kata sandi.
- **Keselamatan:** Peringatan darurat selalu tampil di pintu masuk dan detail pesanan (menjelaskan bahwa platform bukan layanan gawat darurat).
- **Cek Jangkauan Lokasi:** Pemeriksaan lokasi *foreground* atas permintaan pengguna untuk mengecek area uji coba Kabupaten Batu Bara dan jumlah mitra aktif terdekat tanpa membuka identitas bidan.
- **Katalog & Pemesanan:** Daftar layanan kebidanan, pemilihan wilayah, tanggal, slot waktu WIB (`08:00`–`16:00`), `Idempotency-Key` anti-ganda, dan disclaimer jadwal belum final sampai dikonfirmasi.
- **Pesanan & Pengaduan:** Pemantauan status pesanan beserta riwayat transisi, pembatalan pesanan, dan pengajuan pengaduan (dengan arahan darurat otomatis pada kategori `SAFETY`).

### Alur Mitra Bidan (`role: partner`)
- **Beranda & Status Verifikasi:** Menampilkan seluruh status verifikasi (`DRAFT`, `SUBMITTED`, `IN_REVIEW`, `NEEDS_CORRECTION`, `APPROVED`, `ACTIVE`, `REJECTED`, `EXPIRED`, `SUSPENDED`) dengan penegasan hanya `ACTIVE` yang dapat menerima tugas.
- **Pendaftaran & Unggah Dokumen:** Formulir NIK 16 digit (disamarkan setelah disimpan), SIP, penerbit, masa berlaku, wilayah praktik, serta unggah 4 dokumen (`SIP`, `STR`, `IDENTITY`, `FACE_PHOTO`) melalui System File Picker / kamera dengan batas 5 MB dan perlindungan `FLAG_SECURE`.
- **Layanan, Wilayah, Jadwal & Titik Layanan:** Pengaturan layanan, wilayah, slot mingguan, dan perkiraan titik layanan/radius.
- **Tugas & Tawaran:** Daftar tawaran dengan hitung mundur batas waktu, terima/tolak/mulai/selesaikan kunjungan, serta proteksi privasi alamat & kontak pasien (hanya terbuka saat `CONFIRMED` atau `IN_PROGRESS`).
- **Pendapatan:** Menampilkan informasi jujur bahwa modul pembayaran belum diaktifkan.

## Mode Operasi
- **Mode Demo Lokal (bawaan):** Menggunakan database **Room** lokal dengan data sintetis (`patient.demo@example.test`, `partner.demo@example.test`, `partner.draft@example.test`) sehingga seluruh alur dapat diuji langsung di emulator.
- **Server API HTTPS:** Dapat dialihkan dari pengaturan koneksi pada halaman masuk untuk terhubung ke API REST Laravel (`/api/v1`) melalui HTTPS.

## Build & Uji Lokal
```bash
./gradlew assembleDebug
./gradlew :app:testDebugUnitTest
```
