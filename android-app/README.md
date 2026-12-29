# HihuApp (Android)

Aplikasi Android all-in-one (1 APK) dengan 4 modul:

- **Browser** — WebView ringan gaya Via (alamat/search bar, back/forward/refresh/home).
- **Music Player** — Cari & putar lagu (gaya YouTube Music) memakai API InnerTube YouTube Music (basis yang dipakai ArchiveTune) dengan fallback stream via Piped API.
- **Terminal** — Terminal shell lokal (`sh -c`) dengan riwayat output, `cd`, dan `clear`.
- **File Manager** — Manajer file gaya ZArchiver (browse, buka, salin/potong/tempel, rename, hapus, folder baru, ZIP/Extract).

## Struktur
- `app/src/main/java/com/hihu/app/browser` — modul browser
- `app/src/main/java/com/hihu/app/music` — modul musik (API + player)
- `app/src/main/java/com/hihu/app/terminal` — modul terminal
- `app/src/main/java/com/hihu/app/files` — modul file manager

## Build
Buka folder `android-app/` di **Android Studio** (Android SDK + JDK 17 diperlukan), lalu:

```bash
./gradlew assembleDebug
```

APK hasil build: `app/build/outputs/apk/debug/app-debug.apk`

## Catatan
- Pemutar musik butuh koneksi internet. Resolusi stream memakai endpoint InnerTube; jika YouTube mengembalikan `signatureCipher` (tanpa URL langsung), app mencoba fallback ke instance Piped publik.
- File manager meminta izin "All files access" di Android 11+ agar bisa mengelola file seperti ZArchiver.
- Terminal menjalankan perintah lewat shell Android (`sh`), bukan emulator PTY penuh.
