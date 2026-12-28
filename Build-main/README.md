# NG Nonton Android
Native Java Android WebView wrapper with bundled original web assets. This is not a Flutter project.
Requires Android SDK 35, JDK 17 and Gradle 8.9. Minimum Android 8.0.
## Build via GitHub
Upload the contents of this ZIP (including .github) to the repository root.
Actions > Build NG Nonton APK > Run workflow. Download NG-Nonton-APK artifact.
The artifact contains a debug-signed APK for testing, not a release store build.
Local: gradle :app:assembleDebug
## Notes
The app loads bundled assets, with internet required for TMDB and external players.
Native WebView blocks known ad hostnames when the toggle is on; pop-up windows are always disabled.
The native wrapper removes iframe sandbox to avoid sandbox incompatibility. Third-party players may still refuse WebView playback, require other permissions, or show ads served from the same host. No guarantee of ad-free playback.
The web version retains its sandbox behavior. Only use content and streams you are authorized to access.
Original project attribution retained in web assets.
