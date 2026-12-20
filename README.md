# Joyride MultiTouch V2

Fork eksperimental [fundotinc/joyride](https://github.com/fundotinc/joyride) untuk ponsel ARM Android 13 atau lebih baru. Fork ini mempertahankan login ChatGPT dan jalur Skydive milik Joyride. Tidak memerlukan kunci API tambahan. Akses Skydive bergantung pada akun dan layanan OpenAI. Proyek pihak ketiga ini tidak berafiliasi dengan OpenAI.

## Menggunakan V2

V2 menghapus menu gestur mengambang. Setiap jari punya koordinat, lintasan, waktu mulai, dan durasi sendiri. Versi ini mendukung 2 sampai 5 kontak dalam satu gestur berdurasi paling lama 3 detik. Model merencanakan gerakan sebelum Android menjalankannya. Belum ada kendali adaptif per jari di tengah gerakan.

1. Pasang APK uji V2 sebagai pembaruan V1. Masuk dengan ChatGPT dan aktifkan **Joyride MultiTouch Controls**. Beri izin aksesibilitas hanya pada build yang kamu percayai.
2. Untuk suara, ketuk **Start**. Tunggu sampai Joyride siap mendengar. Untuk teks, ketuk **Tulis perintah** dan kirim tugas tanpa menyalakan mikrofon. Sesi Skydive membagikan layar dan instruksi kepada OpenAI. Sesi suara juga membagikan audio mikrofon.
3. Sebutkan aplikasi dan hasil yang diinginkan. Contohnya, “Buka Maps dan perbesar bagian tengah peta dengan dua jari.” Untuk lima kontak, gunakan aplikasi penguji multi-touch terpisah yang mendukung lima titik, lalu minta, “Tahan satu titik di kiri, geser titik kedua ke atas, titik ketiga ke kanan, titik keempat membentuk huruf V, dan titik kelima ke bawah. Lakukan bersama selama dua detik.”
4. Perhatikan penanda A sampai E dan hasil di aplikasi. Hentikan sesi melalui **Stop** atau notifikasi Joyride. Hindari layar sensitif dan jangan menyentuh layar bersamaan dengan gestur otomatis.

## Uji tanpa login

Buka **Uji MultiTouch** di halaman awal, atau dari menu **•••** di beranda saat sesi berhenti. Aktifkan layanan aksesibilitas lalu tekan **Uji 5 jari independen** saat seluruh bidang biru terlihat. Tes ini mengirim contoh tetap dengan lima waktu mulai dan durasi berbeda. Bidang biru menggambar jejak dari MotionEvent Android, lalu membandingkan posisi awal, posisi akhir, waktu, dan jumlah kontak yang aktif bersamaan. Pengujian lokal tidak membuka sesi Skydive. Pilihan zoom dan rotasi di bawah bidang biru hanya untuk uji lokal.

## Cara kerja dan batas pengujian

Saat memulai sesi, Joyride menyertakan petunjuk singkat untuk Skydive melalui saluran teks yang sudah ada. Perintah khusus dikirim dalam satu computer.text berawalan JR2- dan kode sesi. Joyride memisahkannya dari input teks biasa sebelum dikirim ke editor. Satu baris per jari dipisahkan dengan titik koma. Kolom pertama adalah waktu mulai dalam milidetik, diikuti durasi dan satu hingga delapan pasangan koordinat per seribu ukuran layar penuh. Satu titik berarti tahan, beberapa titik berarti seret. Durasi minimal 45 ms, setidaknya satu kontak dimulai pada 0 ms dan tidak boleh ada jeda tanpa kontak.

Joyride memvalidasi sesi, frame, jendela aktif, jumlah kontak, batas koordinat dan waktu sebelum mengirim satu GestureDescription. Rencana tidak dijalankan saat ada editor aktif atau keyboard, pada layar Joyride sendiri, dan di luar area aplikasi yang diizinkan. Gesture yang sudah dikirim ke Android bisa selesai meski sesi dihentikan. Aplikasi target bisa mengabaikan sebagian sentuhan.

Ini konvensi eksperimental pada klien. Pengujian memakai respons Skydive simulasi melalui QuickJS dan dua aplikasi di emulator Android 13. Layanan Skydive asli bisa menolak instruksi awal atau memilih tindakan lain. Jika sesi suara tidak dimulai, coba **Tulis perintah**. Belum diuji dengan akun Skydive aktif di ponsel fisik.

## Build dan pengujian

Gunakan JDK 21, Android SDK 37, Build Tools 37.0.0 atau 36.0.0, dan Node 24+. Atur JAVA_HOME dan ANDROID_HOME.

```sh
./gradlew assembleDebug testDebugUnitTest assembleDebugAndroidTest
node --test tests/*.test.mjs
```

APK uji berada di `app/build/outputs/apk/debug/app-debug.apk` dengan ID `inc.fun.joyride.multitouch.debug`. APK debug ditujukan untuk pengujian pribadi. Instalasi asli Joyride tetap terpisah. Gunakan hanya satu layanan Joyride pada satu waktu.

MultiTouchTest memeriksa lintasan lokal. AutoBridgeTest memakai APK pengujian sebagai aplikasi penerima terpisah. Jalankan kedua kelas dengan argumen instrumentation `touchLab=true` pada emulator khusus dan aktifkan layanan build ini setelah proses pengujian berjalan. Test runner dapat memutus layanan saat memulai ulang proses. Pengujian tidak memerlukan kredensial.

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
