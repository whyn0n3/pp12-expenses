#!/bin/bash
set -eu
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
export PATH="$JAVA_HOME/bin:$sdk/build-tools/36.0.0:$PATH"
jarfile="$sdk/platforms/android-35/android.jar"
mkdir -p build
tmp=$(mktemp -d "$PWD/build/temp.XXXXXX")
mkdir "$tmp/classes"
sed 's/<manifest /<manifest package="ru.goncharov.expenses" /' app/src/main/AndroidManifest.xml > "$tmp/AndroidManifest.xml"
aapt2 compile --dir app/src/main/res -o "$tmp/res.zip"
aapt2 link -I "$jarfile" --manifest "$tmp/AndroidManifest.xml" --min-sdk-version 26 --target-sdk-version 35 --version-code 1 --version-name 1.0 -o "$tmp/base.apk" "$tmp/res.zip"
javac --release 11 -encoding UTF-8 -cp "$jarfile" -d "$tmp/classes" app/src/main/java/ru/goncharov/expenses/*.java
d8 --min-api 26 --lib "$jarfile" --output "$tmp" "$tmp"/classes/ru/goncharov/expenses/*.class
(cd "$tmp" && zip -q base.apk classes.dex)
zipalign -f 4 "$tmp/base.apk" "$tmp/aligned.apk"
key="$HOME/.android/debug.keystore"
if [ ! -f "$key" ]; then
 key=build/debug.keystore
 if [ ! -f "$key" ]; then
 keytool -genkeypair -keystore "$key" -alias androiddebugkey -keyalg RSA -validity 10000 -dname "CN=Android Debug" -storepass android -keypass android
 fi
fi
apksigner sign --ks "$key" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out build/Expenses.apk "$tmp/aligned.apk"
apksigner verify --verbose build/Expenses.apk
