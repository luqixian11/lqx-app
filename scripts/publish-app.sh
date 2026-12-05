#!/bin/bash
# 发布新版 App 到站点下载位（幂等，可重复跑）
# 用法：./publish-app.sh <apk> ["更新说明"] [--github]
set -e

APK="${1:?用法: publish-app.sh <apk> [\"更新说明\"] [--github]}"
NOTES="${2:-}"
PUSH_GITHUB=0
[ "${3:-}" = "--github" ] || [ "${2:-}" = "--github" ] && PUSH_GITHUB=1

# 服务端图床目录（默认 /srv/lqxhome/gallery），可用 GALLERY_DIR 覆盖
DIR="${GALLERY_DIR:-/srv/lqxhome/gallery}"
APP_DIR="$DIR/static/app"
BASE="${BASE_URL:-https://pic.lqxhome.xyz}"
SDK="${ANDROID_HOME:-/opt/android-sdk}"
BT="$SDK/build-tools/34.0.0"

mkdir -p "$APP_DIR"
[ -f "$APK" ] || { echo "找不到 $APK"; exit 1; }

# 校验签名
"$BT/apksigner" verify "$APK" >/dev/null || { echo "签名校验失败"; exit 1; }

# 从包里读真实版本号
if [ "$(uname -m)" = "aarch64" ] && command -v qemu-x86_64-static >/dev/null 2>&1; then
  BADGING=$(qemu-x86_64-static "$BT/aapt2" dump badging "$APK" 2>/dev/null)
else
  BADGING=$("$BT/aapt2" dump badging "$APK" 2>/dev/null)
fi
VER=$(echo "$BADGING" | sed -n "s/.*versionName='\([^']*\)'.*/\1/p" | head -1)
CODE=$(echo "$BADGING" | sed -n "s/.*versionCode='\([^']*\)'.*/\1/p" | head -1)
VER=${VER:-0.0}
CODE=${CODE:-1}

# 旧壳留档（只留一次）
if [ -f "$APP_DIR/lqx-gallery.apk" ] && [ ! -f "$APP_DIR/lqx-gallery-webview-1.2.apk" ]; then
  cp -a "$APP_DIR/lqx-gallery.apk" "$APP_DIR/lqx-gallery-webview-1.2.apk"
fi

cp -a "$APK" "$APP_DIR/lqx-app-$VER.apk"
cp -a "$APK" "$APP_DIR/lqx-app.apk"
cp -a "$APK" "$APP_DIR/lqx-gallery.apk"     # 兼容老链接 / 老二维码

python3 - "$APP_DIR" "$VER" "$CODE" "$NOTES" <<'PY'
import json, os, sys, time
app_dir, ver, code, notes = sys.argv[1], sys.argv[2], int(sys.argv[3]), sys.argv[4]
path = os.path.join(app_dir, "release.json")
data = {}
if os.path.exists(path):
    try: data = json.load(open(path, encoding="utf-8"))
    except Exception: data = {}
size = os.path.getsize(os.path.join(app_dir, "lqx-app.apk"))
hist = [h for h in data.get("history", []) if h.get("versionName") != ver]
hist.insert(0, {"versionName": ver, "versionCode": code, "size": size,
                "file": f"lqx-app-{ver}.apk",
                "publishedAt": time.strftime("%Y-%m-%d %H:%M")})
data.update({
    "versionName": ver, "versionCode": code, "size": size,
    "notes": notes or data.get("notes", ""),
    "publishedAt": time.strftime("%Y-%m-%d %H:%M"),
    "apk": "/static/app/lqx-app.apk",
    "history": hist[:20],
})
json.dump(data, open(path, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
print("release.json 已更新")
PY

echo
echo "== 自检 =="
for u in "/version.json" "/app" "/static/app/lqx-app.apk" "/static/app/lqx-gallery.apk"; do
  printf "%-34s %s\n" "$u" "$(curl -s -o /dev/null -w '%{http_code} %{size_download}B' -L --max-time 15 "$BASE$u")"
done
curl -s "$BASE/version.json" | python3 -c "import json,sys;d=json.load(sys.stdin);print('版本:',d['versionName'],'| 大小:',d['size'],'B |',d.get('publishedAt',''));print('直链:',d['url'])"

echo
echo "下载页： $BASE/app"
echo "版本直链：$BASE/static/app/lqx-app-$VER.apk"
echo "旧链接兼容：$BASE/static/app/lqx-gallery.apk"
