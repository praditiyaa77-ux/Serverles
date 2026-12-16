# PROGRESS.md: EmyBotServer

## Tujuan
Aplikasi Android ala Termux: Linux (proot + Alpine) untuk menjalankan bot Telegram, WhatsApp, dll.

## Keputusan
- Arah B dipilih Kitsune: proot + rootfs Alpine.
- Agar tidak lambat: bot tetap jalan di Node native (nodejs-mobile, tanpa proot). Proot dipakai untuk shell Linux dan tooling.

## Baru diimplementasikan (Fase 1, belum dikompilasi)
- `cpp/pty.cpp`: forkpty, resize, waitpid, kill (JNI `terminal/Pty.kt`). Sintaks C++ sudah dicek.
- `linux/LinuxRuntime.kt`: unduh Alpine minirootfs 3.21.3, cek SHA-256, ekstrak aman (tolak `..`, path absolut, hardlink keluar), resolv.conf, perintah proot.
- `terminal/PtySession.kt` + `TermBuffer.kt`: sesi shell PTY dan emulator minimal (tanpa warna, tanpa layar penuh).
- `ui/screens/LinuxScreen.kt`: pemasangan Linux, konsol, tombol Ctrl+C/D, Tab, Esc, panah. `TerminalScreen` punya pilihan Linux / Android sh.
- `scripts/fetch-proot.sh` + langkah CI: ambil proot, loader, libtalloc dari repo Termux, ganti nama ke `lib*.so`, patchelf soname talloc.
- Dependensi baru: commons-compress 1.27.1 (+ aturan R8).

## Kondisi arsitektur saat ini
- Kotlin + Compose + Room, satu modul `app`, arm64, minSdk 26, targetSdk 35.
- Biner hanya dieksekusi dari `nativeLibraryDir` (proot, loader, talloc, nodeexec). Rootfs di `filesDir/linux/rootfs`.
- Bot Node: `ScriptRunner` (native). WhatsApp: bridge Go whatsmeow (`wabridge/`). Foreground service `WaService`.

## Bug / risiko tertunda
- Belum pernah dikompilasi dan diuji di perangkat; CI belum dijalankan.
- Belum terverifikasi (tanpa jaringan saat penulisan): nama paket dan layout `.deb` Termux, NEEDED `libproot.so`, rilis `digidem/nodejs-mobile v24.20.0-0`, URL Alpine 3.21.3.
- Proot dari Termux memakai seccomp; bila gagal di perangkat tertentu, perlu opsi `PROOT_NO_SECCOMP=1`.
- Emulator terminal minimal: nano/vim/htop belum tampil benar.
- Belum ada: wake lock, pengecualian baterai, boot receiver, sesi Linux di dalam foreground service.
- CI Go masih `@latest` tanpa pin.
- WARN.md memuat petunjuk password keystore; hapus dari repo.

## Langkah berikutnya (tunggu konfirmasi Kitsune)
1. Jalankan CI, kirim log error; perbaiki sampai APK jadi.
2. Uji di perangkat: pasang Linux, `apk add nodejs npm`, jalankan bot di dalam Linux.
3. Fase 2: emulator terminal penuh (warna, layar alternatif), baterai/wake lock/boot, pin dependensi CI.
