# Feature status

## Included in this source baseline
- Compose navigation styled after the supplied purple/white reference screens.
- Shortcuts to Android network, Wi-Fi, battery and usage settings.
- PHP admin login, notices, ads, version and forced-update settings.
- Token-protected read APIs and MySQL schema.
- GitHub Actions debug APK workflow.

## Device and implementation limitations
- A normal third-party app cannot silently force LTE/5G or enable VoLTE. Android, device firmware and carrier control those features.
- Live signal/SIM/telephony readings require Android runtime permissions and OEM-specific testing.
- The speed-test screen intentionally does not invent results. A measured speed-test engine and test endpoint are still required.
- The admin panel is not live until deployed and configured on the hosting account.
- Current notices are pull-based; Firebase Cloud Messaging push delivery requires Firebase project credentials and device-token registration.
