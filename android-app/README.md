# Dynamic Island Pro (Native Android)

Aplikasi Android Native (Kotlin) dengan **System Window Overlay** dan **Exact Hitbox Collision Engine** untuk menghadirkan pengalaman Dynamic Island iOS 100% nyata di atas seluruh sistem Android.

---

## Fitur Utama

1. **System Overlay WindowManager (`TYPE_APPLICATION_OVERLAY`)**:
   - Melayang di atas semua aplikasi Android (WhatsApp, Chrome, YouTube, Game, Home screen).
2. **Full Custom Status Bar + Hitbox Collision Engine**:
   - Status bar kustom (Jam, Wi-Fi, Sinyal Seluler, Persentase & Ikon Baterai).
   - Saat Dynamic Island melebar, ikon yang tertabrak otomatis **fade-out** / **mengecil** (*collision detection* per frame).
3. **iOS Fluid Spring Physics (120 FPS)**:
   - Gerakan kenyal/membal khas Apple saat mengecil, melebar, atau meletup (*pop*).
4. **Skenario Interaktif**:
   - **Idle**: Kapsul kecil pas di sekitar kamera punch-hole.
   - **Music Player**: Compact visualizer animasi & expanded full card (cover, seekbar, tombol prev/play/next).
   - **Panggilan Masuk**: Indikator telepon hijau dan timer durasi.
   - **Timer Countdown**: Timer berjalan di sudut kanan island.
   - **MagSafe Charging**: Animasi kilat saat kabel charger dicolokkan.
   - **Split Island**: Dual bubble (pulau utama + lingkaran kedua di kanan).
5. **Kalibrasi Posisi Kamera**:
   - Slider untuk mengatur posisi $Y$ (jarak dari atas), lebar, dan tinggi agar pas di kamera HP Anda.

---

## Cara Membuka & Build di Android Studio

1. **Buka Android Studio**:
   - Pilih menu **File** > **Open...**
   - Arahkan ke direktori: `c:\xampp\htdocs\dynamic\android-app`
2. **Sync Project with Gradle Files**:
   - Tunggu Android Studio selesai mendownload dependensi Gradle (hanya perlu sekali di awal).
3. **Hubungkan HP Android**:
   - Hubungkan HP via kabel USB dengan mode **USB Debugging** aktif, ATAU gunakan Emulator Android.
4. **Jalankan / Build APK**:
   - Tekan tombol **Run (Play hijau)** di toolbar atas, atau
   - Pilih menu **Build** > **Build Bundle(s) / APK(s)** > **Build APK(s)**.

---

## Langkah Aktivasi di HP Android

Saat aplikasi pertama kali dibuka di HP:
1. Klik tombol **"Aktifkan Izin"** pada bagian **Izin Tampil di Atas Aplikasi** -> aktifkan toggle untuk Dynamic Island Pro.
2. Klik tombol **"Aktifkan Izin"** pada bagian **Izin Akses Notifikasi** -> centang izin Dynamic Island Pro.
3. Geser tombol **"Aktifkan Dynamic Island"** ke posisi ON.
4. Gunakan slider kalibrasi jika posisi punch-hole kamera HP Anda sedikit lebih tinggi atau lebih rendah.
