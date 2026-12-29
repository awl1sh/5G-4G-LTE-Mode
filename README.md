# 5G/4G LTE Mode

Android app ID: `com.ltenetwork.mode.app`  
Android: Kotlin + Jetpack Compose  
Backend: PHP 7.4+ + MySQL  
Production API base: `https://hajirobot.ir/v1/ltenetwork/api/v1/`

## Repository
- `android/`: Android app source; open this folder as the Gradle project in Google AI Studio or Android Studio.
- `server/`: PHP API and admin panel intended for `https://hajirobot.ir/v1/ltenetwork/`.
- `.github/workflows/android.yml`: CI debug APK build.
- `docs/`: setup, limitations, and Google AI Studio instructions.

## Android / carrier limitations
The app can open Android network and diagnostic settings where the device firmware allows it. A normal third-party app cannot silently force LTE/5G, turn on VoLTE, bypass carrier restrictions, or guarantee access to hidden menus. Those controls are owned by Android, the manufacturer and carrier. Samsung and other OEM compatibility must be verified per model and firmware.

The signal and speed screens must display measured values only. Never present sample values as live measurements. Android may restrict SIM identifiers, phone state and cell information by OS version and permission state.

## Build
Open `android/` in Google AI Studio or Android Studio. GitHub Actions builds a debug APK on pushes and manual dispatch. A release APK/AAB requires a private signing key and GitHub Actions secrets; never commit keystores or passwords.

## Backend deployment
1. Upload the contents of `server/` into the hosting directory mapped to `https://hajirobot.ir/v1/ltenetwork/`.
2. Create a MySQL database and import `server/database/schema.sql`.
3. Copy `server/config.example.php` to `server/config.php`; enter DB credentials and a long random API token.
4. Create an admin using the SQL/hash instructions in `server/INSTALL.md`.
5. Open `/admin/login.php`. API routes are under `/api/v1/`.

Never commit real DB credentials, API tokens, signing keys or admin password hashes.
