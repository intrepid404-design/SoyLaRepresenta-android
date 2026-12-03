# The `app/` module

This folder holds the Android app itself. Everything outside it is just build setup.

| File | What it does |
|---|---|
| `build.gradle.kts` | App settings: the package name `app.soylarepresenta`, supported Android versions (7.0 to 16, API 24–36), the app version (1.0), and `app_url`, read from `app.url` in `local.properties`. |
| `src/main/AndroidManifest.xml` | Tells Android the app's name, icon and theme, the permissions it needs (internet, microphone) and which screen opens first. |
| `src/main/java/app/soylarepresenta/MainActivity.kt` | The only screen. It creates a full-screen WebView, loads the website, and handles the mic, file uploads, downloads, the offline page and the Back button. |
| `src/main/res/values/strings.xml` | The app name ("Soy la Representa"). |
| `src/main/res/values/themes.xml` | The dark purple (`#1b1027`) background and status/navigation bar colour. |
| `src/main/res/mipmap-*/ic_launcher.png` | The app icon in five sizes, so it looks sharp on every screen. |

## How `MainActivity.kt` works

1. **Startup:** it creates a WebView with JavaScript and local storage turned on, then opens `app_url`.
2. **Microphone:** when the page asks for the mic (`getUserMedia`), it asks Android for
   `RECORD_AUDIO` the first time, then grants or denies the page's request.
3. **File upload:** an `<input type="file">` on the page opens Android's file picker,
   and the chosen file goes back to the page.
4. **Downloads:** a WebView ignores `blob:` download links. A small script (`DOWNLOAD_HOOK`)
   catches them and sends the file to `DownloadBridge`, which opens Android's "Save as" screen.
5. **No connection:** if the page fails to load, it shows a "No connection / Retry" page.
   Once the site loads again, it clears that page from history.
6. **Back button:** Back goes back a page while there is history, and leaves the app otherwise.
   It uses the new back API on Android 13+ and `onBackPressed` on older versions.
7. **Screen edges:** on Android 15+ it pads the page so it isn't hidden behind the
   status bar, notch or keyboard.
