# Joyride MultiTouch

Fork eksperimental [fundotinc/joyride](https://github.com/fundotinc/joyride) untuk ponsel ARM Android 13 atau lebih baru. Fork ini mempertahankan login ChatGPT dan jalur Skydive milik Joyride. Tidak memerlukan kunci API tambahan. Akses Skydive bergantung pada akun dan layanan OpenAI. Proyek pihak ketiga ini tidak berafiliasi dengan OpenAI.

## Uji tanpa login

1. Buka **Uji MultiTouch** dari layar pembuka atau dari menu **•••** di beranda saat sesi berhenti.
2. Coba sentuhkan jari langsung di bidang biru. Untuk menjalankan gestur otomatis, aktifkan **Joyride MultiTouch Controls** di pengaturan aksesibilitas. Izinkan hanya jika kamu memercayai build ini.
3. Pilih **2 jari** atau **5 jari**, lalu pilih salah satu gerakan. Pastikan seluruh bidang biru terlihat. Layar menampilkan jumlah ID sentuhan berbeda yang terdeteksi saat bergerak. Skala dan rotasi dihitung dari dua titik pertama. Pengujian lokal tidak membuka sesi Skydive, merekam layar, atau memakai mikrofon.

## Gunakan bersama Skydive

1. Login dengan ChatGPT, aktifkan layanan aksesibilitas dan mulai sesi lewat **Start**. Sesi suara mengirim gambar layar dan suara mikrofon ke OpenAI. Hindari data sensitif. Hentikan sesi melalui **Stop** atau notifikasi Joyride.
2. Buka aplikasi target terlebih dahulu. Ketuk tombol mengambang **2 jari**. Pilih **Pakai 5 jari** untuk beralih. Tekan lama tombol saat menu tertutup untuk memindahkannya ke sisi lain.
3. Pilih **Perbesar 2×**, **Perkecil ½×**, **Putar −45°**, **Putar +45°**, atau **2× dan +45°**. Lalu minta Skydive, “Klik sekali di tengah peta.” Klik kiri Skydive berikutnya menjadi pusat gestur. Ketukan tangan pada aplikasi target tetap diproses aplikasi tersebut.
4. Untuk tarikan bebas, pilih **Seret cermin** (2) atau **Seret radial** (5). Minta Skydive mengeklik titik pusat sekali. Sesudah tombol menampilkan **Seret**, minta Skydive menyeret dari titik lain yang cukup jauh dari pusat. Contoh perintah “Seret dari sedikit di kanan pusat ke arah kanan bawah.” Satu titik mengikuti tarikan. Titik lain mengitari pusat dengan jarak sudut tetap.
5. Tekan **×** untuk membatalkan pilihan. Pilihan berlaku sekali, habis setelah 30 detik, dan dihapus ketika jendela target berubah. **Sembunyikan** menyembunyikan tombol hingga sesi berikutnya.

Skydive tetap mengirim klik atau tarikan desktop. Lapisan lokal mengubah perintah itu menjadi dua atau lima lintasan Android dengan waktu mulai yang sama. Kelima titik bergerak terkoordinasi. Model tidak memilih lima tugas terpisah. Gestur di luar jendela atau terlalu dekat dengan tombol mengambang bisa ditolak. Sebagian aplikasi mengabaikan lebih dari dua jari, dan hasil zoom bisa berbeda dari rasio gerakan. Jangan menyentuh layar saat gestur otomatis sedang berlangsung.

## Build dan pengujian

Gunakan JDK 21, Android SDK 37, Build Tools 37.0.0 atau 36.0.0, dan Node 24+. Atur JAVA_HOME dan ANDROID_HOME.

```sh
./gradlew assembleDebug testDebugUnitTest assembleDebugAndroidTest
node --test tests/*.test.mjs
```

APK uji berada di `app/build/outputs/apk/debug/app-debug.apk` dengan ID `inc.fun.joyride.multitouch.debug`. APK debug ditujukan untuk pengujian pribadi. Instalasi asli Joyride tetap terpisah. Gunakan hanya satu layanan Joyride pada satu waktu.

Uji instrumentasi MultiTouchTest memeriksa jumlah lintasan dan waktu mulai. Untuk uji input, jalankan kelas itu dengan argumen instrumentation `touchLab=true` pada emulator khusus dan aktifkan layanan build ini setelah proses pengujian berjalan. Test runner dapat memutus layanan saat memulai ulang proses. Pengujian tidak memerlukan kredensial.

## Proyek asal

Dokumentasi berikut menjelaskan Joyride asli. Tautan instalasi upstream menyediakan versi asli tanpa perubahan MultiTouch.

An experimental port of OpenAI's Skydive to Android. **[Install Here](https://github.com/fundotinc/joyride/releases/latest)**

Joyride requires access to OpenAI’s Skydive, which is currently available to **ChatGPT Pro** users in supported regions outside the EU, Switzerland and the UK. See the [OpenAI announcement](https://openai.com/index/meet-skydive/) for full eligibility criteria.

The same APK works on 32-bit and 64-bit ARM phones running **Android 13 or later**.

[![Discord](https://img.shields.io/discord/1544483755685585028?label=Discord&logo=discord&logoColor=white&color=5865F2)](https://discord.gg/qYBbGmwBhr)

https://github.com/user-attachments/assets/b813320c-8d24-4f45-96f4-c1636f3f0c61

[Install the latest APK](https://github.com/fundotinc/joyride/releases/latest)

## How to use

1. Unpack the Joyride package.
2. Sign in with ChatGPT.
3. Tap **Enable app access**, then turn on [**Joyride Controls**](docs/controls.jpg) in Android’s Accessibility settings.
4. Tap **Start**.

On Samsung Galaxy, go to **Accessibility → Installed apps → Joyride Controls** and turn on the top switch.

To launch from Quick Settings, open the **•••** menu, choose **Add to Quick Settings**, and confirm. Tap the Joyride tile to start a session. When it shows **Active**, tap it again to stop sharing.

To add a home screen widget, open the **•••** menu and choose [**Add Widget to Home**](docs/widget.png). Tap Joy in the widget to start a session. The widget stays empty until the session ends and Joy returns.

During a session, Joyride shares your screen and microphone audio with OpenAI. Return to Joyride and tap **Stop** to end sharing. Sessions end automatically after 10 minutes.

Choose **••• → Mute microphone** in Joyride while connecting or during a call. Screen sharing and remote control continue. Choose **Unmute microphone** in the same menu to speak again.

## Develop

Use JDK 21, Android SDK 37, Build Tools 37.0.0 or 36.0.0, and Node 24+. Set `JAVA_HOME` and `ANDROID_HOME`.

For a debug build, run `./gradlew assembleDebug` and install `app/build/outputs/apk/debug/app-debug.apk`.
Look for **Joyride Dev** and **Joyride Controls (Dev)** when testing alongside the release app.

```sh
./gradlew testDebugUnitTest lintRelease
node --test tests/*.test.mjs
./gradlew connectedDebugAndroidTest  # Set ANDROID_SERIAL first
```

The [device benchmark](docs/benchmark.md) runs locally without a ChatGPT account.

## Release

Bump `versionCode` and `versionName` in `app/build.gradle.kts`. Point `SKYDROID_KEY_DIR` (default `~/.local/share/skydroid`) at the original `release.p12` (alias `skydroid`) and its one-line `password` file.

Run `./scripts/release.sh` to test, sign, and verify. Attach `joyride.apk` and `joyride.apk.sha256` from `app/build/outputs/apk/release/` to a private GitHub Release.

---

[MIT License](LICENSE). Made by [fun.inc](https://fun.inc/). Not affiliated with OpenAI.
