# 校园墙 · LQX App

一个**原生 Android 客户端**（不是网页套壳）：Java + 系统控件手写界面，通过 JSON API 和 `pic.lqxhome.xyz` 通信。
没有 WebView，没有 AndroidX / Compose / 第三方网络库 / 图片库，整包 50 KB 左右。

## 功能

- **登录 / 注册**：注册时选身份牌（一中 / 郑高 / 滨河 / 清风路 / 涟州 / 金城）
- **首页**：瀑布式信息流，图片帖与文字帖，点赞数、评论数、身份牌、公告标记；滑到底自动加载下一页
- **帖子详情**：完整正文、大图、评论区、发评论、点赞、复制链接、系统分享
- **发帖**：文字或图片（最多 9 张，SAF 选图，不申请存储权限）、匿名开关、身份牌必选
- **找人**：按用户名 / 昵称搜索，列表里直接关注 / 取关，点进主页
- **我的**：资料、关注 / 粉丝数、改身份牌、我的帖子、官方通知群（QQ 1139043203）、切换服务器、退出登录

## 界面

深色主题（`#0B0D11` 底 + `#7FB2FF` 主色），底部四栏：首页 / 找人 / 发布 / 我的。

## 技术栈

| 层 | 选型 |
|---|---|
| 语言 | Java 8（`javac -source 8 -target 8`） |
| UI | 纯系统控件（LinearLayout / ListView / TextView / ImageView），代码内构建 |
| 网络 | `HttpURLConnection` + `org.json`，自写 multipart 上传 |
| 图片 | 自写 `ImageLoader`（LruCache + 线程池 + 圆形裁剪） |
| 鉴权 | `Authorization: Bearer <token>`，Token 存 SharedPreferences |
| 构建 | `aapt2 → javac → d8 → zipalign → apksigner`，**不用 Gradle** |

## 构建

需要 JDK 17 和 Android SDK（platforms;android-34、build-tools;34.0.0）：

```bash
export ANDROID_HOME=/opt/android-sdk   # 改成你的 SDK 路径
./build.sh
# 产物：dist/lqx-app-1.0.apk
```

脚本会把签名文件放在 `.keystore/lqx.keystore`（已 gitignore，密码 `lqxhome`），
**不要删**——删了下次构建签名就变了，老用户没法覆盖安装。仅用于自己安装测试；
要发布请换成自己的 keystore。

arm64 机器上 `aapt2` / `zipalign` 是 x86_64 二进制，脚本会自动套 `qemu-x86_64-static`（装了才需要）。

## 服务器

App 默认连 `https://pic.lqxhome.xyz`。运行时可在 **我的 → 服务器** 里改（局域网调试填 `http://<局域网IP>:8081`），
或在登录页长按左上角品牌进入设置。

## API

服务端在 `lqx-gallery` 仓库的 `server/app.py`，前缀 `/api/app`：

```
POST /api/app/register        {username,nickname,password,badge}
POST /api/app/login           {username,password}
POST /api/app/logout
GET  /api/app/feed?page=&per=
GET  /api/app/post/<id>
POST /api/app/like/<id>
POST /api/app/comment/<id>    {body}
POST /api/app/upload          multipart: mode/caption/badge/anon/images[]
GET  /api/app/me
GET  /api/app/user/<username>
POST /api/app/follow/<uid>
GET  /api/app/search?q=
POST /api/app/badge           {badge}
```

除 feed / search / post 详情 / 用户主页外都需要 Bearer Token。

## 版本说明

- **1.2.0**：应用内更新 —— 打开 App 自动向服务端查版本，有新版本弹窗提示，点「立即更新」自己下载 APK 并调系统安装器装上（`PackageInstaller`，不需要 FileProvider）；「我的 → 检查更新」可手动查。发帖页「身份牌」改名为「发布标签」。
- **1.1.0**：把网页功能搬齐 —— 首页两列瀑布流、顶栏（搜索/私信/赞赏/主题/发布）、私信会话与聊天（未互关每天 50 字）、关注/粉丝列表、换头像、删帖、举报、改昵称/密码/用户名、意见反馈、赞赏页、深/浅/跟随系统主题。布局按网页的信息层级对齐。

- **1.0.1**：网络失败自动重试（5xx / 断网 / 超时，退避 400ms → 1200ms）；错误提示改成「服务器正在重启，稍等一下再试」这类能看懂的话；首页空态可点「重试」。签名换成了固定 keystore，1.0 装的设备和 1.0.1 签名不同，**先卸载旧版再装**。
- **1.0**：首个原生版。

## 发布到下载页（以后都这样）

构建完跑一条命令，就把新包挂到站点下载位（覆盖固定名 + 版本化留档 + 写 release.json）：

```bash
GALLERY_DIR=/srv/lqxhome/gallery ./scripts/publish-app.sh \
  dist/lqx-app-1.0.1.apk "网络失败自动重试、固定签名"
```

脚本会：校验签名 → 读包里的真实版本号 → 拷贝成 `lqx-app-<ver>.apk` / `lqx-app.apk` / 覆盖老链接 `lqx-gallery.apk` → 更新 `release.json`（保留最近 20 条历史）→ 自检四个地址。

发布后可用地址：

| 用途 | 地址 |
|---|---|
| 下载页（永远最新） | `https://pic.lqxhome.xyz/app` |
| 固定直链 | `https://pic.lqxhome.xyz/static/app/lqx-app.apk` |
| 版本直链 | `https://pic.lqxhome.xyz/static/app/lqx-app-1.0.1.apk` |
| 老链接（兼容二维码） | `https://pic.lqxhome.xyz/static/app/lqx-gallery.apk` |
| 版本信息 JSON | `https://pic.lqxhome.xyz/version.json` |

`lqxhome.xyz` 落地页的下载按钮和版本号会自动跟着 `version.json` 变，不用再改页面。

## 许可

MIT
