# Smart Gaming Saver Beta 0.1

Early Android beta for testing Shizuku connectivity, refresh-rate setting requests, restoring saved refresh-rate values, and manually force-stopping explicitly entered third-party packages.

## Important limitations
- This app does not turn on or control Xiaomi Ultra Battery Saver.
- HyperOS may override the requested 120 Hz setting while Ultra Battery Saver is active.
- `peak_refresh_rate`, `min_refresh_rate`, and `user_refresh_rate` are vendor/OS dependent. A successful shell command does not prove the panel is currently running at 120 Hz.
- Force-stop is manual and package-by-package. System, Google, Xiaomi and Android packages are blocked in this beta. Stopped apps may miss notifications or background sync until opened again.
- No automatic game detection or automatic restore is implemented yet.

## Build
GitHub Actions builds a debug APK on push to `main` or via Actions > Build Smart Gaming Saver Beta APK > Run workflow.
