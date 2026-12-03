# Build the SOY LA REPRESENTA APK

1. Publish the app in Lovable and copy its web address.
2. Open `local.properties` in the project folder (create it if it's missing) and add
   a line `app.url=` followed by that address. This file stays on your computer.
3. Install Android Studio (https://developer.android.com/studio).
4. Unzip this folder, then in Android Studio: File → Open → choose the folder.
5. Wait until setup ("Gradle sync") finishes. Accept any download it offers.
6. Build → Build App Bundle(s)/APK(s) → Build APK(s).
7. Click "locate" in the popup: the file is `app-debug.apk`.
8. Copy it to your phone, open it, and allow installs from unknown sources.

The app supports the microphone ("Go live"), audio file uploads and downloads.
The first time you use the mic, Android asks for permission: tap Allow.
