#!/usr/bin/env bash
# Compila o KORVIL Fone Casa sem Gradle: aapt2 + javac + d8 + zipalign + apksigner.
# Requer JDK 17 e Android SDK com build-tools 34.0.0 e platform android-34.
# Uso: JAVA_HOME=/caminho/jdk ANDROID_SDK=/caminho/sdk ./build.sh
set -euo pipefail

cd "$(dirname "$0")"
JAVA_HOME="${JAVA_HOME:-$HOME/workspace/.korvil-build-tools/jdk}"
ANDROID_SDK="${ANDROID_SDK:-$HOME/workspace/.korvil-build-tools/sdk}"
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"
BT="$ANDROID_SDK/build-tools/34.0.0"
ANDROID_JAR="$ANDROID_SDK/platforms/android-34/android.jar"
OUT="build"
KEYSTORE="${KEYSTORE:-$HOME/workspace/.korvil-build-tools/korvil-debug.keystore}"
APK_OUT="${APK_OUT:-$HOME/workspace/your_files/KORVIL-Fone-Casa.apk}"

mkdir -p "$OUT/classes" "$OUT/dex" "$(dirname "$APK_OUT")"

# 1) Recursos
"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$ANDROID_JAR" \
  --manifest app/src/main/AndroidManifest.xml \
  --min-sdk-version 26 --target-sdk-version 33 \
  --version-code 2 --version-name 1.1 \
  "$OUT/res.zip"

# 2) Java -> classes (Java 8 bytecode para o d8)
find app/src/main/java -name '*.java' > "$OUT/sources.txt"
"$JAVA_HOME/bin/javac" -encoding UTF-8 -source 8 -target 8 -cp "$ANDROID_JAR" \
  -d "$OUT/classes" @"$OUT/sources.txt"

# 3) classes -> dex
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class')

# 4) Junta dex no APK, alinha e assina (chave debug local)
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

if [ ! -f "$KEYSTORE" ]; then
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KEYSTORE" \
    -alias korvil -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass korvil123 -keypass korvil123 \
    -dname "CN=KORVIL, OU=KORVIL, O=KORVIL, L=Brasil, C=BR"
fi

"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:korvil123 \
  --key-pass pass:korvil123 --out "$APK_OUT" "$OUT/aligned.apk"

"$BT/apksigner" verify --verbose "$APK_OUT"
"$BT/aapt" dump badging "$APK_OUT" | head -5
ls -lh "$APK_OUT"
echo "OK: $APK_OUT"
