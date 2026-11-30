#!/usr/bin/env bash
# Builds build/DongleVolumeFix.apk with the plain SDK tools (no Gradle).
# Needs ANDROID_HOME with platforms;android-36 and build-tools;36.0.0, and a JDK.
set -euo pipefail
cd "$(dirname "$0")"

SDK=${ANDROID_HOME:-/opt/android-sdk}
BT=$SDK/build-tools/36.0.0
JAR=$SDK/platforms/android-36/android.jar
OUT=build
KS=${KEYSTORE:-$HOME/.android/debug.keystore}

rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/gen"

"$BT/aapt2" compile --dir app/res -o "$OUT/res.zip"
"$BT/aapt2" link -I "$JAR" --manifest app/AndroidManifest.xml --java "$OUT/gen" \
    --min-sdk-version 29 --target-sdk-version 36 --version-code 1 --version-name 1.0 \
    -o "$OUT/unsigned.apk" "$OUT/res.zip"

javac --release 11 -Xlint:-options -classpath "$JAR" -d "$OUT/classes" \
    $(find app/src "$OUT/gen" -name '*.java')
"$BT/d8" --min-api 29 --lib "$JAR" --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
(cd "$OUT/dex" && zip -q ../unsigned.apk classes.dex)

"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

# Standard Android debug key, kept in ~/.android so reinstalls keep the same signature.
if [ ! -f "$KS" ]; then
    mkdir -p "$(dirname "$KS")"
    keytool -genkeypair -keystore "$KS" -storepass android -keypass android \
        -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
    --out "$OUT/DongleVolumeFix.apk" "$OUT/aligned.apk"

echo "Built $OUT/DongleVolumeFix.apk"
