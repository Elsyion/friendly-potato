#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SDK="${ANDROID_HOME:-/opt/android-sdk}"
BUILD_TOOLS="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"

SRC_DIR="$SCRIPT_DIR/src/main"
BUILD_DIR="$SCRIPT_DIR/build"
DIST_DIR="$SCRIPT_DIR/dist"
APK_OUT="$DIST_DIR/Widget-Glass-HSK5.apk"
KEYSTORE="${KEYSTORE_PATH:-$HOME/.android/widget-hsk5.keystore}"

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex" "$DIST_DIR" "$(dirname "$KEYSTORE")"

echo "[1/6] Compiling resources with aapt2..."
"$BUILD_TOOLS/aapt2" compile --dir "$SRC_DIR/res" -o "$BUILD_DIR/res.zip"

echo "[2/6] Linking APK and generating R.java..."
"$BUILD_TOOLS/aapt2" link \
  -I "$PLATFORM" \
  --manifest "$SRC_DIR/AndroidManifest.xml" \
  -A "$SRC_DIR/assets" \
  --java "$BUILD_DIR/gen" \
  -o "$BUILD_DIR/base.apk" \
  --auto-add-overlay \
  "$BUILD_DIR/res.zip"

echo "[3/6] Compiling Java sources..."
mapfile -t JAVA_FILES < <(find "$SRC_DIR/java" "$BUILD_DIR/gen" -name "*.java")
javac --release 11 -encoding UTF-8 -cp "$PLATFORM" -d "$BUILD_DIR/classes" "${JAVA_FILES[@]}"

echo "[4/6] Converting bytecode to DEX with d8..."
mapfile -t CLASS_FILES < <(find "$BUILD_DIR/classes" -name "*.class")
"$BUILD_TOOLS/d8" --lib "$PLATFORM" --min-api 26 --output "$BUILD_DIR/dex" "${CLASS_FILES[@]}"

echo "[5/6] Packaging and aligning APK..."
cp "$BUILD_DIR/base.apk" "$BUILD_DIR/unsigned.apk"
(cd "$BUILD_DIR/dex" && zip -q -u "$BUILD_DIR/unsigned.apk" classes.dex)
"$BUILD_TOOLS/zipalign" -f -p 4 "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/aligned.apk"

if [ ! -f "$KEYSTORE" ]; then
  echo "Generating local signing keystore..."
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storepass hsk5widget \
    -alias widgethsk5 \
    -keypass hsk5widget \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Widget HSK 5, O=Elsyion, C=ID" >/dev/null 2>&1
fi

echo "[6/6] Signing and verifying APK..."
"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-pass pass:hsk5widget \
  --key-pass pass:hsk5widget \
  --ks-key-alias widgethsk5 \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out "$APK_OUT" \
  "$BUILD_DIR/aligned.apk"

"$BUILD_TOOLS/apksigner" verify --print-certs "$APK_OUT"
ls -lh "$APK_OUT"
echo "SUCCESS: $APK_OUT"
