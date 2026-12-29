<p align="center">
  <img src="assets/logo-h.svg" width="140" alt="Hihu logo" />
</p>

<h1 align="center">Hihu</h1>

<p align="center">
  <b>All-in-one Android app</b> — Browser, Music, Terminal, File Manager, Settings.
</p>

<p align="center">
  <code>com.hihu.x</code> • Kotlin • Jetpack Compose • Material 3
</p>

---

## Deskripsi

**Hihu** adalah aplikasi Android all-in-one dengan tampilan modern (Neo-Tokyo HUD / glass style) yang menggabungkan beberapa tools harian dalam satu APK:

- **Browser** — WebView modern dengan navigasi, pencarian URL, dan dukungan download file besar (Download Manager).
- **Musik** — Pemutar musik berbasis YouTube/NewPipe (pencarian lagu, putar stream, playlist via URL/ID), kontrol media, lirik (LRCLIB), dan playback background dengan notifikasi media.
- **Terminal** — Terminal shell sederhana (`sh`) dengan output yang bisa di-copy, quick keys, dan dukungan `su` (jika device memiliki root).
- **File Manager** — Jelajah file dengan akses storage, shortcut storage/USB (jika tersedia), operasi copy/move/rename/delete, serta ZIP/Unzip.
- **Settings / Theme Studio** — Kustomisasi tema (preset, warna aksen, wallpaper, dim/blur, glass, corner radius, icon shape, grid), login Google (WebView session), export/import tema JSON, dan log/error viewer.

## Fitur Utama

- Single APK (debug build)
- UI Jetpack Compose + Material 3
- Dark/AMOLED/Light/Glass mode
- Wallpaper custom + kontrol dim/blur/opacity
- Homescreen style launcher internal dengan recent apps
- Background music playback (MediaSession/notification)
- Playlist loader (paste URL/ID playlist YouTube/YouTube Music)
- Export/Import konfigurasi tema (JSON)

## Build

```bash
cd android-app
./gradlew assembleDebug
```

> Catatan: project ini memakai Android Gradle setup lokal (`compileSdk 34`, minSdk 24).

## Credits

- **Arsya** — ide, arah produk, testing
- **OpenCode / AI assistant** — implementasi & iterasi kode
- [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) — ekstraksi stream YouTube/NewPipe
- [Jetpack Media3](https://developer.android.com/media/media3) — playback & media session
- [OkHttp](https://square.github.io/okhttp/) — networking
- [Coil](https://coil-kt.github.io/coil/) — image loading
- [LRCLIB](https://lrclib.net/) — sumber lirik lagu

## Disclaimer

Project ini untuk pembelajaran/eksperimen pribadi. Gunakan dengan bijak dan patuhi ToS layanan pihak ketiga yang dipakai.
