# AirSwipe · 挥手翻页

English · [简体中文](README.zh-CN.md)　·　v0.13 · Android 12+ · ARM64

**Turn the page without touching your phone.** Prop your phone upright and move a finger or your whole hand. AirSwipe recognizes motion on the device and asks Android to perform one vertical swipe in an app you selected.

![Swipe up for next, return to the neutral pose, swipe down for previous](docs/workflow.svg)

[Download the signed APK on GitHub](https://github.com/GuLiAnYang/air-swipe/releases/tag/v0.13) · [Gitee mirror](https://gitee.com/guan-zhengxi/air-swipe/releases/tag/v0.13) · [Practice first](#practice-first) · [Build from source](#build-from-source)

## Before installing

| Requirement | What to check |
| --- | --- |
| Phone | Android 12 or later, `arm64-v8a`, front camera |
| Target page | Portrait, full screen, accepts a vertical swipe by hand |
| App selection | Douyin and Hongguo are selected by default. You can choose other visible launcher apps. |
| Connectivity | The model runs offline. The video app may still need internet access. |
| Language | The Android controls are in Chinese. The steps below include their exact labels. |

Choose **AirSwipe-0.13.apk** and its matching **.apk.sha256** file from the release attachments. The GitHub source archive is for building the app. In the download directory on macOS, run the following check.

```sh
shasum -a 256 -c AirSwipe-0.13.apk.sha256
```

Compare the digest with the [v0.13 changelog](CHANGELOG.md) and verify the [signing certificate](docs/RELEASE.md#校验安装包) before installation. The app appears as **挥手翻页**. Updates stop standby, so enable it again after upgrading.

## Practice first

1. Tap **开始练习** and allow camera access. Practice counts gestures without moving the screen. Practice requires no Accessibility access.
2. Hold your hand about 40–60 cm from the camera, fully in view and lit from the front. Bend four fingers slightly so the fingertips point **towards the screen**.
3. Wait for **已就绪 · 整掌或手指**. After a swipe, move about halfway back and point your fingertips toward the screen. You can settle in a new position.

| Goal | Keep the palm still | Move the whole hand |
| --- | --- | --- |
| Next | Lift a fingertip | Move up |
| Previous | Curl a fingertip down | Move down |

Use a lighter motion for up and a more deliberate motion for down. Try a single index, middle, ring or little finger. The thumb is ignored. Readiness takes at least 60 ms and three frames. After recognition, a 0.6-second cooldown helps prevent double swipes.

Tap **结束练习** to finish. Start with **标准**. Try **小幅** for missed gestures or **大幅** for accidental triggers. These settings change the recognition threshold, keeping the screen swipe distance the same.

## Use it in another app

1. With standby stopped, tap **选择应用**, search by app name or package, select the target and tap **保存**. An empty selection prevents standby.
2. Tap **设置无障碍服务** and review the Android permission prompt. Accessibility allows the service to inspect the active window and perform gestures. Limit your selection to the apps you need. Avoid banking, payment and messaging apps.
3. Return to AirSwipe, tap **开启待机** and allow notifications when prompted. Open the target app normally. Try one upward gesture on a page you can swipe manually.
4. Use the stop notification or **停止待机** when finished. Stop before making a video call, taking a photo or changing gesture settings.

### When is the camera active?

The foreground service releases the camera when you leave a selected app or lock the phone. It can resume in an eligible app after unlocking. After reboot or service termination you need to start standby again. The release requests no internet or microphone permission. See [privacy details in Chinese](docs/PRIVACY.md).

## Diagnose a missed swipe

| Observation | Next step |
| --- | --- |
| No count in practice | Check lighting, move the whole hand into frame and wait for the ready label before moving. |
| Practice works, but no swipe | Check the standby notification, app selection, Accessibility service and portrait orientation. |
| Android reports completion but the page stays put | Try a manual swipe from the same screen. An overlay, live preview or comments panel can consume the gesture. |
| The app is missing from the picker | Wait for the list to load and search by package name. Android limits which apps are visible. |

Compare **本轮识别** (recognized), **系统完成滑动** (completed by Android) and **未发出** (not dispatched). Android completion alone cannot confirm the page changed.

**Device evidence:** on a Xiaomi 15 Pro, the v0.13 upgrade and launch were verified. Accessibility and the application picker were checked on v0.11. Actual gesture accuracy, other phones, lock-screen recovery and battery use need device feedback. The [compatibility checklist](docs/COMPATIBILITY.md) lists the remaining cases.

## Build from source

Install JDK 21, Android SDK Platform 36 and Build Tools 36.0.0. Set `ANDROID_HOME`. The first build downloads Gradle and dependencies.

```sh
git clone https://github.com/GuLiAnYang/air-swipe.git
cd air-swipe
./gradlew testReleaseUnitTest lintDebug assembleDebug
```

On Windows use `gradlew.bat`. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. The debug and release signing keys differ.

| Follow the signal | Implementation |
| --- | --- |
| Front camera → hand landmarks | [CameraSession](app/src/main/java/local/airswipe/CameraSession.java) · [HandTracker](app/src/main/java/local/airswipe/HandTracker.java) |
| Stable pose → direction | [Gestures](app/src/main/java/local/airswipe/Gestures.java) · [unit tests](app/src/test/java/local/airswipe) |
| Selected window → Android gesture | [SwipeService](app/src/main/java/local/airswipe/SwipeService.java) · [SwipePath](app/src/main/java/local/airswipe/SwipePath.java) |

When reporting a missed gesture, include the phone model, Android version, target app, practice count and whether a manual swipe worked. Omit private screen content.

## License

Original code is licensed under [Apache-2.0](LICENSE). See [NOTICE](NOTICE) and [third-party terms](THIRD_PARTY.md) for dependencies and the bundled model.
