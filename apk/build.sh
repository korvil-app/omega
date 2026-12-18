#!/usr/bin/env bash
# Compila o APK do Ômega sem Gradle: aapt2 + javac + d8 + zipalign + apksigner.
# O ícone é gerado da logo original do repositório (../icon.svg).
# A versão vem de version.json. Requer JDK 17, Android SDK e python3+Pillow.
set -euo pipefail

cd "$(dirname "$0")"
JAVA_HOME="${JAVA_HOME:-$HOME/workspace/.korvil-build-tools/jdk}"
ANDROID_SDK="${ANDROID_SDK:-${ANDROID_HOME:-$HOME/workspace/.korvil-build-tools/sdk}}"
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

# build-tools mais novo disponível
BT="$(ls -d "$ANDROID_SDK"/build-tools/*/ | sort -V | tail -1)"
BT="${BT%/}"
PLATFORM="$(ls -d "$ANDROID_SDK"/platforms/android-*/ | sort -V | tail -1)"
ANDROID_JAR="${PLATFORM}android.jar"

VERSION_CODE="$(python3 -c "import json;print(json.load(open('version.json'))['versionCode'])")"
VERSION_NAME="$(python3 -c "import json;print(json.load(open('version.json'))['versionName'])")"
OUT="build"
APK_OUT="${APK_OUT:-$PWD/Omega.apk}"
mkdir -p "$OUT/classes" "$OUT/dex" "$(dirname "$APK_OUT")"

# 1) Ícone a partir da logo original (../icon.svg, imagem embutida)
python3 - << 'PY'
import base64, io, os, re
from PIL import Image
svg = open('../icon.svg', encoding='utf-8').read()
m = re.search(r'data:image/\w+;base64,([A-Za-z0-9+/=]+)', svg)
img = Image.open(io.BytesIO(base64.b64decode(m.group(1)))).convert('RGB')
for dens, size in [('mdpi',48),('hdpi',72),('xhdpi',96),('xxhdpi',144),('xxxhdpi',192)]:
    d = f'app/src/main/res/mipmap-{dens}'
    os.makedirs(d, exist_ok=True)
    img.resize((size, size), Image.LANCZOS).save(f'{d}/ic_launcher.png')
print('ícone gerado da logo original')
PY

# 2) Recursos
"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$ANDROID_JAR" \
  --manifest app/src/main/AndroidManifest.xml \
  --min-sdk-version 26 --target-sdk-version 33 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
  "$OUT/res.zip"

# 3) Java -> classes -> dex
find app/src/main/java -name '*.java' > "$OUT/sources.txt"
"$JAVA_HOME/bin/javac" -encoding UTF-8 -source 8 -target 8 -cp "$ANDROID_JAR" \
  -d "$OUT/classes" @ "$OUT/sources.txt" 2>/dev/null || \
"$JAVA_HOME/bin/javac" -encoding UTF-8 -source 8 -target 8 -cp "$ANDROID_JAR" \
  -d "$OUT/classes" @"$OUT/sources.txt"
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class')

# 4) Junta, alinha e assina com a chave do Ômega
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
if [ ! -f omega.keystore ]; then
  base64 -d omega.keystore.b64 > omega.keystore
fi
"$BT/apksigner" sign --ks omega.keystore --ks-pass pass:omega-korvil-2026 \
  --key-pass pass:omega-korvil-2026 --out "$APK_OUT" "$OUT/aligned.apk"
"$BT/apksigner" verify "$APK_OUT"
echo "OK: $APK_OUT (versão $VERSION_NAME, código $VERSION_CODE)"
