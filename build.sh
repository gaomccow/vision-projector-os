#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

export JAVA_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
export PATH="$JAVA_HOME/bin:/opt/homebrew/share/android-commandlinetools/cmdline-tools/latest/bin:/opt/homebrew/bin:$PATH"

SDK_ROOT="$HOME/Library/Android/sdk"
mkdir -p "$SDK_ROOT"

if [ ! -f "$SDK_ROOT/platforms/android-30/android.jar" ] || [ ! -d "$SDK_ROOT/build-tools/34.0.0" ]; then
  echo "Installing Android 11 SDK (API 30) and build-tools 34.0.0..."
  yes | sdkmanager --sdk_root="$SDK_ROOT" --licenses >/dev/null 2>&1 || true
  sdkmanager --sdk_root="$SDK_ROOT" "platforms;android-30" "build-tools;34.0.0"
fi

BUILD_TOOLS="$SDK_ROOT/build-tools/34.0.0"
ANDROID_JAR="$SDK_ROOT/platforms/android-30/android.jar"

rm -rf build
mkdir -p build/gen build/classes build/dex

echo "1. Compiling resources..."
"$BUILD_TOOLS/aapt2" compile --dir res -o build/res.zip

echo "2. Linking resources & manifest..."
"$BUILD_TOOLS/aapt2" link \
  -o build/unaligned.apk \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --java build/gen \
  build/res.zip

echo "3. Compiling Java sources..."
javac -source 1.8 -target 1.8 -cp "$ANDROID_JAR" -d build/classes $(find src build/gen -name '*.java')

echo "4. Dexing classes..."
"$BUILD_TOOLS/d8" --min-api 26 --lib "$ANDROID_JAR" --output build/dex $(find build/classes -name '*.class')

echo "5. Packaging classes.dex..."
zip -qj build/unaligned.apk build/dex/classes.dex

echo "6. Zipaligning..."
"$BUILD_TOOLS/zipalign" -f 4 build/unaligned.apk build/aligned.apk

echo "7. Signing APK..."
KEYSTORE="$SCRIPT_DIR/visionos.keystore"
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -alias visionos \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass visionos123 -keypass visionos123 \
    -dname "CN=VisionOS, OU=Projector, O=Local, L=Home, S=Home, C=US"
fi

mkdir -p ../apks
"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-key-alias visionos \
  --ks-pass pass:visionos123 \
  --key-pass pass:visionos123 \
  --out ../apks/VisionOS.apk \
  build/aligned.apk

"$BUILD_TOOLS/apksigner" verify ../apks/VisionOS.apk
echo "SUCCESS! Built ../apks/VisionOS.apk"
ls -lh ../apks/VisionOS.apk
