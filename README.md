# Daing AI

Daing AI is an AI-powered graphic design studio for Android, built with Kotlin and Jetpack Compose.

## Features
- Canvas editor with text, images, shapes, layers, undo/redo and zoom/pan
- AI image generation, magic copywriting and prompt-to-template Magic Design
- On-device AI background removal with ML Kit Subject Segmentation
- Export to PNG/JPG/PDF with gallery save and Android share sheet
- English and Arabic (RTL) localization

## Build
```bash
export JAVA_HOME=/data/data/com.termux/files/usr/lib/jvm/java-21-openjdk
export ANDROID_HOME=/data/data/com.termux/files/home/android-sdk
./gradlew assembleDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`

## Release
Create `keystore.properties` from your keystore, then run `./gradlew assembleRelease`.
