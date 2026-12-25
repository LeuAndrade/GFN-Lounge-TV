#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
if [ ! -f ../sdk/compiler/kotlin-compiler-embeddable.jar ];then bash fetch.sh;fi
SDK="$(cd ../sdk && pwd)"
TOOLS="$SDK/android-15"
JAR="$SDK/android-35/android.jar"
mkdir -p out
if [ "${1:-}" != "assets" ];then
 bash compile.sh src -d out/prisma.jar
 java -Xmx1800m -cp "$SDK/compiler/r8.jar" com.android.tools.r8.D8 --min-api 26 --lib "$JAR" --output out out/prisma.jar "$SDK"/deps/*.jar "$SDK/classes.jar"
fi
"$TOOLS/aapt2" compile --dir res -o out/assets.zip
manifest=AndroidManifest.xml
if [ "${PREVIEW:-0}" = 1 ]; then
  manifest=out/preview.xml
  sed -e 's/cloud\.lounge"/cloud.regional.preview"/' -e 's/android:label="GFN Lounge TV"/android:label="GFN Lounge TV Preview"/g' AndroidManifest.xml > "$manifest"
fi
"$TOOLS/aapt2" link -o out/app.apk --manifest "$manifest" -I "$JAR" -A assets out/assets.zip
cd out
APK=../../GFN_Lounge_TV_0.5.0.apk
if [ "${PREVIEW:-0}" = 1 ]; then APK=../../GFN_Lounge_TV_Preview_0.5.0.apk; fi
mkdir -p lib
cp -r "$SDK"/jni/* lib/
unzip -oq "$SDK/deps/kotlinx-coroutines-android.jar" "META-INF/services/*"
unzip -oq "$SDK/deps/okhttp.jar" "okhttp3/internal/publicsuffix/*gz"
zip -q -r app.apk classes*.dex lib META-INF/services okhttp3
"$TOOLS/zipalign" -f -P 16 4 app.apk aligned.apk
if [ "${UNSIGNED:-0}" = 1 ]; then
  "$TOOLS/aapt" dump badging aligned.apk | grep -E 'package:|sdkVersion|targetSdk|native-code|launchable-activity|leanback'
  exit 0
fi
KS="${PRISMA_KEYSTORE:-../../prisma-dev.p12}"
if [ ! -e "$KS" ];then
  export PRISMA_PASS="$(openssl rand -hex 20)"
  (umask 077; echo "$PRISMA_PASS" > "$KS.pass")
  keytool -genkeypair -alias prisma -keystore "$KS" -storetype PKCS12 -storepass:env PRISMA_PASS -keyalg RSA -keysize 3072 -validity 9500 -dname "CN=Prisma TV Development"
fi
export PRISMA_PASS="${PRISMA_PASS:-$(cat "$KS.pass")}"
"$TOOLS/apksigner" sign --ks "$KS" --ks-pass env:PRISMA_PASS --out "$APK" aligned.apk
"$TOOLS/apksigner" verify --verbose "$APK"
"$TOOLS/aapt" dump badging "$APK" | grep -E 'package:|sdkVersion|targetSdk|native-code|launchable-activity|leanback'
