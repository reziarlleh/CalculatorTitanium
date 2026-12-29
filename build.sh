#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
tools="$sdk/build-tools/35.0.0"
jar="$sdk/platforms/android-35/android.jar"
if [[ ! -f "$jar" || ! -x "$tools/aapt2" ]]; then
  echo "Set ANDROID_HOME and install platforms;android-35 and build-tools;35.0.0" >&2
  exit 1
fi
rm -rf build
mkdir -p build/{gen,classes} out
"$tools/aapt2" compile --dir res -o build/resources.zip
"$tools/aapt2" link -o build/base.apk -I "$jar" --manifest AndroidManifest.xml --java build/gen build/resources.zip
find src build/gen -name '*.java' > build/sources
javac -encoding UTF-8 --release 11 -cp "$jar" -d build/classes @build/sources
jar cf build/code.jar -C build/classes .
"$tools/d8" --lib "$jar" --min-api 31 --output build build/code.jar
(cd build && zip -q base.apk classes.dex)
"$tools/zipalign" -f 4 build/base.apk build/aligned.apk
if [[ -z "${KEYSTORE:-}" ]]; then
  KEYSTORE=out/debug.p12
  export STORE_PASS=android
  if [[ ! -f "$KEYSTORE" ]]; then
    keytool -genkeypair -alias debug -keyalg RSA -keysize 2048 -keystore "$KEYSTORE" \
      -storepass:env STORE_PASS -validity 10000 -dname "CN=Android Debug"
  fi
fi
apk=out/CalculatorTitanium.apk
"$tools/apksigner" sign --ks "$KEYSTORE" --ks-pass env:STORE_PASS --out "$apk" build/aligned.apk
"$tools/apksigner" verify --verbose "$apk"
echo "$apk"
