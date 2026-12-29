# Feature status

## Implemented in the Android source
- Persian RTL-friendly purple/white Compose interface with four bottom tabs matching the supplied reference layout.
- Live cellular network type and carrier name from Android TelephonyManager.
- Runtime-permission-gated cellular signal in dBm, LTE RSRP/RSRQ where the modem exposes them, roaming and service state.
- Live signal history graph; no fabricated sample values are shown.
- SIM readiness and device/Android information without collecting phone number, IMEI or IMSI.
- Measured ping, download and upload test using HTTPS endpoints; results are real measurements and depend on network/server conditions.
- Shortcuts to Android network selection, radio information (when OEM exposes it), VoLTE-related operator settings, Wi-Fi, battery, usage access, notification history and app information.
- Remote notices, active ads with optional HTTPS destination, and minimum-version / forced-update policy from the PHP API.

## Backend included
- PHP 7.4+ / MySQL admin login and session-based panel.
- Create notices and ads; configure latest/minimum app version, update URL and forced-update flag.
- Public read-only API endpoints for notices, ads and app configuration.
- MySQL schema and deployment guide.

## Device and platform limitations
- A normal third-party app cannot silently force LTE/5G, change preferred radio mode or enable VoLTE. Android, firmware and carrier control these actions; the app opens supported system settings instead.
- Signal metrics and cell details vary by Android version, permissions, chipset and manufacturer. A device may withhold RSRP/RSRQ or report no cell data.
- IMEI, IMSI and phone number are not collected or displayed by this app.
- Notification history, radio information and VoLTE setting shortcuts are OEM/Android-version dependent.
- Speed test requires internet access to Cloudflare's public speed test endpoints; corporate networks, VPNs or regional filtering can block them.
- Admin panel is not live until server files and MySQL are deployed on the hosting account.
- Remote notices and ads are fetched when the app opens or the user refreshes; Firebase push notifications are not configured in this build.

## Build and release
- GitHub Actions creates a debug APK artifact.
- A signed release APK/AAB still requires a private signing key and GitHub Actions secrets. Never commit keystores or passwords.
