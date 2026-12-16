# Emy Bot Server

Aplikasi Android native (Kotlin, Compose Material 3, Room) untuk mengelola bot Telegram dan WhatsApp.

## Status per tahap
| Tahap | Isi | Status |
|---|---|---|
| 1-3 | Struktur, Room, SecretStore (Keystore), tema, navigasi, Dashboard (metrik nyata), CRUD bot | Selesai (belum dikompilasi) |
| 4 | Foreground Service + process manager + auto restart | Belum |
| 5 | Telegram (getMe, long polling) | Belum |
| 6 | WhatsApp Cloud API + adapter WhatsApp Web | Belum |
| 6b | WhatsApp Web: QR dan pairing code per bot (whatsmeow, tidak resmi) | Ditulis, belum diuji |
| 7 | Runtime Node.js, Terminal, File Manager | Ditulis, belum diuji |
| 7b | Linux (proot + Alpine), PTY, terminal Linux | Ditulis, belum dikompilasi |
| 8 | Monitoring grafik, Backup/Restore, ZIP | Belum |

## Build
Tanpa Gradle wrapper: workflow memakai `gradle/actions/setup-gradle` (Gradle 8.10.2). Push ke `main`, ambil APK di tab Actions > Artifacts.

Release signed butuh GitHub Secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Tanpa itu, hanya Debug APK yang dibuat.

## Catatan teknis
- Satu modul Gradle `app`; pemisahan tanggung jawab lewat package (core, database, security, monitoring, process, ui). Dipecah jadi modul Gradle bila build time/ukuran menuntut.
- CPU = CPU proses aplikasi (CPU sistem tidak bisa dibaca aplikasi biasa sejak Android 8).
- Token tidak pernah masuk Room atau log; disimpan AES-256-GCM dengan kunci Android Keystore.
