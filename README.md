# HALO — Your Music. Your Style. Made by VISHRANTH

HALO is an ad-free music player for Android. It is built on Muzza (a YouTube Music client).

## Download the app

1. Open the [Releases page](https://github.com/vish002-beep/Halo/releases/latest).
2. Download `halo.apk`.
3. Open the file on your phone and allow install from this source.

`halo.apk` on the latest release is the newest build of `main`. It is a debug build, so it installs beside the store version with the id suffix `.debug`.

## Build it yourself

You need JDK 21 and the Android SDK.

```bash
git clone https://github.com/vish002-beep/Halo.git
cd Halo
./gradlew assembleFossDebug
```

The APK is at `app/build/outputs/apk/foss/debug/app-foss-debug.apk`.

GitHub Actions builds the same APK on every push to `main`, and puts it on the [latest release](https://github.com/vish002-beep/Halo/releases/latest). The run is on the [Actions page](https://github.com/vish002-beep/Halo/actions).
