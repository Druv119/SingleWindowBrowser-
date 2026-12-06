# Single Window Browser (Android)

A minimal Android browser built with Kotlin and Android WebView.

## Version 1 behaviour
- User can enter or edit a website address.
- Pages load in one WebView.
- Normal same-window navigation, redirects and refreshes are allowed.
- New-window / new-tab requests are rejected.
- JavaScript is enabled for modern websites.
- Browser remembers the last entered address.
- Back, reload and home controls are included.
- Only HTTP and HTTPS navigation is allowed; external app schemes such as `mailto:` and `tel:` are blocked.
- SSL certificate errors are rejected.

## Popup blocking implementation
The WebView enables multiple-window support so popup attempts are delivered to
`WebChromeClient.onCreateWindow()`. That callback always returns `false`, which
rejects the request. `javaScriptCanOpenWindowsAutomatically` is also disabled.

## Build with Android Studio
1. Install Android Studio and an Android SDK (API 35).
2. Extract this project ZIP.
3. In Android Studio choose **Open** and select the extracted `SingleWindowBrowser` folder.
4. Allow Gradle sync to complete. Use JDK 17.
5. Connect an Android device with USB debugging enabled, or start an emulator.
6. Select **Run** to install the app.

To create an APK: **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
The debug APK will normally be at `app/build/outputs/apk/debug/app-debug.apk`.

## Requirements
- Android Studio with Android Gradle Plugin 8.7.3 support
- JDK 17
- Android SDK Platform 35
- Minimum Android version: Android 6.0 (API 23)

## Notes
This project is source code, not a prebuilt APK. The APK must be built using
Android Studio or Gradle with the Android SDK installed.
