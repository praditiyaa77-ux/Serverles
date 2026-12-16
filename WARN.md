# WARN.md (persistent memory)
## Done
- Base project: Room, SecretStore, dashboard, bot CRUD (not compiled)
- WhatsApp Web pairing per bot: wabridge/ (Go), whatsapp/WaManager.kt, WaScreen.kt, CI builds AAR
- Foreground Service (WaService), session restore, retry max 5x (not tested)
## Pending
- Boot restore, per-bot auto restart settings, Telegram, Cloud API, message handling, terminal, files, monitoring, backup
## Next
1. Run CI, fix errors. 2. Test pairing on device. 3. Pin Go deps. 4. Message receive/send.
## Secrets
- KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS=emybot, KEY_PASSWORD (same as store)
