# Apple-Headphone-Dongle-Volume-Control-Fixer

A tiny Android app (no root) that makes the inline volume buttons work properly on headphones plugged into Apple's **USB-C to 3.5 mm Headphone Jack Adapter**. Without it, one press on volume up or down runs the volume all the way to max or zero.

## The problem

The adapter (USB `05ac:110a`) reports a volume button as **pressed**, but only reports it **released** when the next button is pressed. Raw events from `getevent` on a Moto G Power (2026, Android 16):

```
[3906.871992] EV_KEY  KEY_VOLUMEUP    DOWN     <- press volume up
[3908.350948] EV_KEY  KEY_VOLUMEUP    UP       <- 1.5 s later, released only because...
[3908.352981] EV_KEY  KEY_VOLUMEDOWN  DOWN     <- ...volume down was pressed (2 ms later)
```

Play/pause gets a normal release about 130 ms after the press. Only the volume keys stick.

Android sees a key held for seconds and auto-repeats it, so the volume keeps stepping. With the screen off, Android routes volume keys straight to the media session and doesn't auto-repeat, so the bug doesn't show there. It does happen when the phone is unlocked and on the lock screen.

## The fix

`DongleVolumeService` is an accessibility service that filters key events. For volume key events from this adapter only:

- each fresh press (`ACTION_DOWN`, repeat count 0) is consumed and turned into exactly one volume step via `AudioManager.adjustSuggestedStreamVolume` (the same call the phone's own rocker ends up making);
- the late releases are consumed and ignored.

Because the press never reaches the input dispatcher, Android never starts auto-repeating it. All other keys and devices are left alone, including the phone's own buttons, Bluetooth headsets and play/pause. The service reads no screen content.

## Install

1. Download `DongleVolumeFix.apk` from [Releases](../../releases) and install it.
2. Open **Dongle Volume Fix** and tap **Open accessibility settings**. Then turn on **Dongle Volume Fix**, which may be listed under "Installed apps" or "Downloaded apps".
   - If Android says the setting is restricted, go to the app's info page (Settings → Apps → Dongle Volume Fix), open the ⋮ menu, choose **Allow restricted settings**, and try again.
   - Or use adb: `adb shell settings put secure enabled_accessibility_services app.donglevolumefix/app.donglevolumefix.DongleVolumeService`. This replaces any other enabled services, so append with `:` if you have some.

The app's main screen shows whether the fix is on and whether the adapter is connected.

## Known limitations

- Only the Apple USB-C adapter (`05ac:110a`) is handled. Other adapters with the same bug could be added in `DongleVolumeService.isAppleAdapter`.
- The lowest volume step can be too loud with sensitive headphones. That's the adapter's output level plus Android's volume curve, not this app, which doesn't change how loud each step is.

## Build

```
./build.sh   # -> build/DongleVolumeFix.apk
adb install -r build/DongleVolumeFix.apk
```

`build.sh` uses the plain SDK tools (aapt2, javac, d8, apksigner), not Gradle. It needs a JDK and `ANDROID_HOME` with `platforms;android-36` and `build-tools;36.0.0`. It signs with the standard debug key in `~/.android/debug.keystore` and creates the key if it's missing.

## Development

Run `claude-container` from this directory ([claude-container](https://github.com/jedmijares/claude-container)). `.claude-container/Containerfile` adds adb, a JDK and the Android SDK. Phones plugged into the host show up inside the container; run `adb kill-server` on the host first if a host adb server is holding the phone.

The adapter takes the phone's only USB-C port, so debug over Wi-Fi: Developer options → Wireless debugging → **Pair device with pairing code**, then `adb pair <ip>:<pair-port> <code>` and `adb connect <ip>:<port>`. QR pairing doesn't work from the container because mDNS doesn't reach it.
