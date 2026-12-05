#!/bin/bash
# 校园墙 · 原生 Android 客户端构建脚本
# 不用 Gradle：aapt2 -> javac -> d8 -> 塞 dex -> zipalign -> apksigner
set -e

SDK="${ANDROID_HOME:-/opt/android-sdk}"
BT="$SDK/build-tools/34.0.0"
AJAR="$SDK/platforms/android-34/android.jar"
OUT=build
DIST=dist
NAME=lqx-app
VER=1.0.1

# arm64 机器上 aapt2 / zipalign 是 x86_64 的，走 qemu
if [ "$(uname -m)" = "aarch64" ] && command -v qemu-x86_64-static >/dev/null 2>&1; then
  run_x() { qemu-x86_64-static "$@"; }
else
  run_x() { "$@"; }
fi

rm -rf "$OUT" "$DIST"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex" "$DIST"

echo "[1/7] 编译资源"
run_x "$BT/aapt2" compile --dir res -o "$OUT/res.zip"

echo "[2/7] 链接资源 + 生成 R.java"
run_x "$BT/aapt2" link -o "$OUT/base.apk" \
  -I "$AJAR" --manifest AndroidManifest.xml \
  --java "$OUT/gen" \
  --min-sdk-version 24 --target-sdk-version 34 \
  --version-code 2 --version-name "$VER" \
  "$OUT/res.zip"

echo "[3/7] 编译 Java（$(( $(ls src/xyz/lqxhome/app/*.java | wc -l) )) 个源文件）"
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options \
  -classpath "$AJAR" -d "$OUT/classes" \
  src/xyz/lqxhome/app/*.java \
  "$OUT/gen/xyz/lqxhome/app/R.java"

echo "[4/7] d8 生成 dex"
"$BT/d8" --min-api 24 --lib "$AJAR" --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class')

echo "[5/7] 把 dex 塞进 apk"
python3 - "$OUT/base.apk" "$OUT/dex/classes.dex" "$OUT/unsigned.apk" <<'PY'
import sys, zipfile, shutil
apk, dex, out = sys.argv[1], sys.argv[2], sys.argv[3]
shutil.copyfile(apk, out)
with zipfile.ZipFile(out, 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(dex, 'classes.dex')
print("  classes.dex 已加入")
PY

echo "[6/7] 对齐 + 签名"
run_x "$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
KS=".keystore/lqx.keystore"
mkdir -p .keystore
if [ ! -f "$KS" ]; then
  keytool -genkeypair -v -keystore "$KS" -alias lqx -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass lqxhome -keypass lqxhome \
    -dname "CN=LQX Home, OU=App, O=LQX, L=Lianyungang, ST=Jiangsu, C=CN" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:lqxhome --key-pass pass:lqxhome \
  --out "$DIST/$NAME-$VER.apk" "$OUT/aligned.apk"

echo "[7/7] 校验"
"$BT/apksigner" verify --print-certs "$DIST/$NAME-$VER.apk" | head -3
run_x "$BT/aapt2" dump badging "$DIST/$NAME-$VER.apk" | grep -E "^(package|application-label|launchable-activity|sdkVersion|targetSdkVersion)" | head -6

echo
echo "完成：$DIST/$NAME-$VER.apk  ($(du -h "$DIST/$NAME-$VER.apk" | cut -f1))"
