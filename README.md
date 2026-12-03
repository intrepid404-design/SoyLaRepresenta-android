# Soy la Representa (Android app)

**Soy la Representa** is an Android app that puts the Soy la Representa web app on
your phone as a normal app with its own icon. You don't need to open a browser.

The app is a lightweight "wrapper". It opens the website inside a full-screen
**WebView** (Android's built-in browser view) and adds the phone features the site
needs: the microphone, file uploads, downloads and the Back button.

## Features

- **Full-screen web app** in the app's dark purple theme (`#1b1027`), with no browser bars.
- **Microphone for "Go live".** When the site asks for the mic, Android shows its
  normal permission prompt, and the app passes your answer on to the site.
- **Audio file upload.** Upload buttons on the site open Android's file picker.
- **Downloads.** Files the site creates open Android's "Save as" screen, so you choose
  where they go. The app needs no storage permission for this.
- **Offline screen.** With no internet, you see a simple "No connection" page with a
  **Retry** button instead of a browser error.
- **Back button.** Back goes to the previous page inside the app. On the first page, it
  leaves the app.
- **Modern Android support.** Works with Android 13+ predictive back gestures, and
  Android 15+ edge-to-edge screens (content stays clear of the status bar, notch and
  keyboard).

## Install it on a phone

1. Build the APK (see below) or get `app-debug.apk` from whoever built it.
2. Copy it to your phone and open it.
3. If Android asks, allow installing apps from this source.

Requires **Android 7.0 or newer**.

### Permissions it asks for

| Permission | Why |
|---|---|
| Internet | To load the Soy la Representa website |
| Record audio | Only when you use a feature that needs the microphone. You can say no. |
| Modify audio settings | To route the mic audio correctly while recording |

## Build it yourself

You need [Android Studio](https://developer.android.com/studio).

1. Download this repository (green **Code** button → **Download ZIP**) and unzip it.
2. In Android Studio: **File → Open** and choose the folder.
3. Wait for "Gradle sync" to finish.
4. **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
5. Click **locate** in the popup to find `app-debug.apk`.

There are more detailed steps in [BUILD-APK.md](BUILD-APK.md).

**Set the website address before building.** The address is not stored in this
repository. Add this line to the `local.properties` file in the project folder
(Android Studio creates the file; Git never uploads it):

```
app.url=https://your-site.example
```

## What's in this repository

```
SoyLaRepresenta-android/
├── app/                                  The app itself
│   ├── build.gradle.kts                  App settings: package name, Android versions, app version
│   └── src/main/
│       ├── AndroidManifest.xml           App "ID card": name, icon, permissions, start screen
│       ├── java/app/soylarepresenta/
│       │   └── MainActivity.kt           All the app's code (the single screen with the WebView)
│       └── res/                          Resources (non-code files)
│           ├── mipmap-*/ic_launcher.png  App icon, one size per screen density
│           └── values/
│               ├── strings.xml           App name
│               └── themes.xml            Colours of the background and system bars
├── gradle/wrapper/                       Lets anyone build with the right Gradle version
├── gradlew, gradlew.bat                  Build scripts (Mac/Linux and Windows)
├── build.gradle.kts                      Project-wide build settings (Android plugin version)
├── settings.gradle.kts                   Project name and which modules to include
├── gradle.properties                     Build options (memory, AndroidX)
├── BUILD-APK.md                          Step-by-step APK build guide
└── .gitignore                            Files Git never uploads (build output, keys, local settings)
```

## Technical details

- Language: Kotlin (built into the Android Gradle Plugin 9)
- Package / application ID: `app.soylarepresenta`
- Min SDK 24 (Android 7.0), target and compile SDK 36
- Java 17
- No third-party libraries
