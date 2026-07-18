#!/bin/bash
# Build script for DisplayToggle Extreme APK
# Uses SDK command-line tools: aidl, aapt2, javac, d8, apksigner

set -e

# Configuration
SDK=/mnt/e/data/android-sdk
BUILD_TOOLS=$SDK/build-tools/36.1.0
PLATFORM=$SDK/platforms/android-34
JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export PATH=$JAVA_HOME/bin:$PATH

PROJECT_DIR=$(cd "$(dirname "$0")" && pwd)
APP_DIR=$PROJECT_DIR/app
SRC_DIR=$APP_DIR/src/main
BUILD_DIR=$PROJECT_DIR/build
GEN_DIR=$BUILD_DIR/gen
AIDL_DIR=$BUILD_DIR/aidl-gen
CLASSES_DIR=$BUILD_DIR/classes
DEX_DIR=$BUILD_DIR/dex
APK_DIR=$BUILD_DIR/apk
LIBS_DIR=$PROJECT_DIR/libs

ALL_JARS="$PLATFORM/android.jar:$LIBS_DIR/rikka_shizuku_api.jar:$LIBS_DIR/rikka_shizuku_shared.jar:$LIBS_DIR/rikka_shizuku_provider.jar"

echo "=== DisplayToggle Extreme Builder ==="

# Clean
rm -rf "$BUILD_DIR"
mkdir -p "$GEN_DIR" "$AIDL_DIR" "$CLASSES_DIR" "$DEX_DIR" "$APK_DIR"

# Step 1: Compile AIDL interface
echo ""
echo "[1/7] Compiling AIDL..."
$BUILD_TOOLS/aidl -I"$SRC_DIR/aidl" -p"$PLATFORM/framework.aidl" -o"$AIDL_DIR" \
    "$SRC_DIR/aidl/com/displaytoggle/extreme/IDisplayToggleService.aidl" 2>&1

# Step 2: Compile resources with aapt2
echo ""
echo "[2/7] Compiling resources with aapt2..."
$BUILD_TOOLS/aapt2 compile \
    --dir "$SRC_DIR/res" \
    -o "$BUILD_DIR/resources.zip" 2>&1

# Step 3: Link resources into APK
echo ""
echo "[3/7] Linking resources..."
$BUILD_TOOLS/aapt2 link \
    --auto-add-overlay \
    --manifest "$SRC_DIR/AndroidManifest.xml" \
    -I "$PLATFORM/android.jar" \
    --java "$GEN_DIR" \
    --min-sdk-version 24 \
    --target-sdk-version 34 \
    -o "$APK_DIR/unaligned.apk" \
    "$BUILD_DIR/resources.zip" 2>&1

# Step 4: Compile Java sources (including AIDL-generated)
echo ""
echo "[4/7] Compiling Java sources..."
javac -Xlint:none \
    -source 1.8 -target 1.8 \
    -cp "$ALL_JARS" \
    -d "$CLASSES_DIR" \
    "$GEN_DIR/com/displaytoggle/extreme/R.java" \
    "$AIDL_DIR/com/displaytoggle/extreme/IDisplayToggleService.java" \
    "$SRC_DIR/java/com/displaytoggle/extreme/DisplayToggleService.java" \
    "$SRC_DIR/java/com/displaytoggle/extreme/MainActivity.java" \
    "$SRC_DIR/java/com/displaytoggle/extreme/EditActivity.java" \
    "$SRC_DIR/java/com/displaytoggle/extreme/TaskerPluginReceiver.java" 2>&1

# Step 5: Convert to DEX
echo ""
echo "[5/7] Converting to DEX..."
# Package classes into a jar first
cd "$CLASSES_DIR"
jar cf "$BUILD_DIR/classes.jar" .
cd "$PROJECT_DIR"

$BUILD_TOOLS/d8 \
    --lib "$PLATFORM/android.jar" \
    --output "$DEX_DIR" \
    "$BUILD_DIR/classes.jar" \
    "$LIBS_DIR/rikka_shizuku_api.jar" \
    "$LIBS_DIR/rikka_shizuku_shared.jar" \
    "$LIBS_DIR/rikka_shizuku_provider.jar" 2>&1

# Step 6: Add DEX to APK
echo ""
echo "[6/7] Adding DEX to APK..."
zip -j "$APK_DIR/unaligned.apk" "$DEX_DIR/classes.dex" 2>&1

# Step 7: Align and sign
echo ""
echo "[7/7] Aligning and signing..."
$BUILD_TOOLS/zipalign -f 4 "$APK_DIR/unaligned.apk" "$APK_DIR/DisplayToggleExtreme.apk"

# Sign with release keystore
KEYSTORE="$PROJECT_DIR/xe5700.keystore"
$BUILD_TOOLS/apksigner sign \
    --ks "$KEYSTORE" \
    --ks-pass pass:android \
    --ks-key-alias xe5700 \
    --key-pass pass:android \
    "$APK_DIR/DisplayToggleExtreme.apk"

echo ""
echo "=== BUILD COMPLETE ==="
echo "APK: $APK_DIR/DisplayToggleExtreme.apk"
ls -lh "$APK_DIR/DisplayToggleExtreme.apk"
