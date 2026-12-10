# Waktu Shalat — Claymorphism Android project

Versi 1.4 — proyek Android dengan UI Claymorphism, jadwal salat, GPS, kompas kiblat, kalender ringkas, alarm, dan audio azan MP3 pilihan pengguna.

## Fitur aplikasi
- Jadwal Subuh, Zuhur, Asar, Magrib, dan Isya dari AlAdhan API.
- Hitung mundur ke waktu salat berikutnya.
- Lokasi GPS atau lokasi kota manual.
- Kompas kiblat memakai sensor rotasi perangkat.
- Kalender hari besar Islam (daftar ringkas statis).
- Pengingat per waktu salat: aktif/nonaktif, suara, getar.
- Pilih file MP3 berbeda untuk masing-masing waktu salat dari penyimpanan Android.
- Audio pilihan diputar melalui foreground media playback service ketika alarm berbunyi.
- Alarm dijadwalkan untuk tiga hari ke depan berdasarkan jadwal terakhir yang dimuat, lalu dijadwalkan ulang setelah alarm, reboot, perubahan jam, zona waktu, atau pembaruan aplikasi. Karena jadwal salat berubah dari hari ke hari, buka aplikasi setiap hari agar jadwal terbaru diunduh dan alarm diperbarui.
- Tema pastel 3D Claymorphism.

## Hal yang perlu diketahui
- Jadwal baru memerlukan koneksi internet. Lokasi GPS memerlukan izin lokasi.
- Izinkan notifikasi dan alarm tepat waktu (exact alarms) saat Android memintanya.
- Untuk pemutaran MP3, pilih file pada setiap waktu salat, aktifkan Suara, lalu tekan Simpan pengaturan pengingat.
- Jika tidak memilih MP3, suara notifikasi memakai nada alarm bawaan Android.
- Pengaturan penghemat baterai beberapa merek HP dapat menunda alarm. Izinkan aplikasi berjalan di latar belakang.
- Akurasi kompas bergantung pada sensor HP dan kalibrasi.
- Kalender hari besar saat ini berupa daftar ringkas, bukan perhitungan tanggal tahunan otomatis.

## Membuat APK debug
1. Ekstrak ZIP.
2. Buka Android Studio → Open → pilih folder `WaktuShalat-Android-Project-v1.3` (folder yang berisi `settings.gradle`).
3. Tunggu Gradle Sync dan unduhan komponen selesai.
4. Pilih Build → Build Bundle(s) / APK(s) → Build APK(s).
5. APK debug akan berada di `app/build/outputs/apk/debug/app-debug.apk`.

Min SDK 23 (Android 6.0), target SDK 35, Android Gradle Plugin 8.6.1.


## Alternatif build otomatis lewat GitHub Actions (tanpa Android Studio)
1. Buat repository GitHub baru.
2. Upload seluruh isi folder proyek ini (termasuk folder `.github`) ke repository.
3. Buka tab **Actions** di repository.
4. Jalankan workflow **Build Waktu Shalat APK** dengan tombol **Run workflow** (atau workflow berjalan saat push ke branch `main`).
5. Setelah selesai, buka hasil run dan unduh artifact **Waktu-Shalat-debug-APK**.
6. Ekstrak artifact dan pasang `app-debug.apk` di HP Android.

Workflow memakai Java 17 dan Gradle 8.7 yang sesuai dengan Android Gradle Plugin 8.6.1.


## Pembaruan versi 1.4
- Kalender menampilkan tanggal Masehi hari ini dan konversi tanggal Masehi untuk daftar hari besar Hijriah melalui layanan AlAdhan.
- Pengaturan volume 0–100% per audio MP3 azan.
- Pengingat Tahrim opsional, 10 menit sebelum Subuh, dengan MP3, volume, suara, dan getar tersendiri.
- Kompas menampilkan informasi arah relatif dan ilustrasi Ka'bah sebagai tujuan kiblat.

Catatan: volume individual diterapkan pada audio MP3 yang diputar aplikasi. Jika menggunakan nada alarm bawaan Android, volume mengikuti pengaturan sistem perangkat. Tanggal konversi hari besar memerlukan koneksi internet. Tanggal Hijriah dapat berbeda mengikuti metode/rukyat setempat.
