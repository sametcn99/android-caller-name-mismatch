#!/usr/bin/env bash
set -euo pipefail
umask 077
cd "$(dirname "$0")"
mode=${1:-audit}
case "$mode" in audit|repair) ;; *) echo "Usage: $0 [audit|repair]" >&2; exit 2;; esac
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK root}"
tools="$ANDROID_HOME/build-tools/${BUILD_TOOLS:-36.0.0}"
jar="$ANDROID_HOME/platforms/${PLATFORM:-android-37.2}/android.jar"
export JAVA_TOOL_OPTIONS="-XX:ActiveProcessorCount=1 -Xmx384m"
mkdir -p build
out="$(mktemp -d "$PWD/build/$mode.XXXXXX")"
cp AndroidManifest.xml "$out/"
if [[ $mode == repair ]]; then
    sed -i 's/org.example.callerstudy/org.example.callerstudy.repair/g
      s/android:name=".Probe"/android:name="org.example.callerstudy.Probe"/
      s/<!-- REPAIR_PERMISSION -->/<uses-permission android:name="android.permission.WRITE_CONTACTS"\/>/
      s/<!-- REPAIR_PROVIDER -->/<provider android:name="org.example.callerstudy.Probe$Backup" android:exported="true" android:permission="android.permission.DUMP" android:authorities="org.example.callerstudy.repair.backup"\/>/' "$out/AndroidManifest.xml"
fi
javac -encoding UTF-8 --release 8 -cp "$jar" -d "$out" Probe.java
cd "$out"
"$tools/aapt2" link -I "$jar" --manifest AndroidManifest.xml -o raw.apk
"$tools/d8" --thread-count 1 --min-api 30 --lib "$jar" org/example/callerstudy/*.class
zip -q raw.apk classes.dex
"$tools/zipalign" -f 4 raw.apk aligned.apk
openssl rand -hex 18 > pass
keytool -genkeypair -keystore key.p12 -storepass:file pass -alias local -keyalg RSA \
    -keysize 2048 -validity 60 -dname CN=LocalStudy
"$tools/apksigner" sign --ks key.p12 --ks-pass file:pass --out "$mode.apk" aligned.apk
"$tools/apksigner" verify "$mode.apk"
"$tools/aapt2" dump permissions "$mode.apk"
echo "$out/$mode.apk"
