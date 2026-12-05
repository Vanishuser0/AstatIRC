# AstatIRC

A modern, physics-driven native Android IRC & IRCv3 client built with **Kotlin**, **Jetpack Compose**, **Material 3 Expressive**, and progressive **GPU blur / AGSL** effects.

---

## Highlights (English)

- **Material 3 Expressive & Physics Motion**
  - Unified interruptible spring physics (`AstatMotion`) across navigation, gesture velocity inheritance, and micro-interactions.
  - **Shared Element Transitions** (`SharedTransitionLayout`) smoothly morphing channel avatars & titles from the home list into the chat top bar, paired with Android **Predictive Back** support.
  - **120Hz Keyboard Following** (`imePadding()` + Edge-to-Edge) keeping the floating frosted composer anchored frame-by-frame to the rising IME.
- **Progressive Visual Craft (`minSdk 27` → `API 36`)**
  - **Android 12+ / 13+**: Real-time GPU frosted glass (`Haze` / `RenderEffect`) on floating docks, top bars, and composers, plus subtle **AGSL (`RuntimeShader`)** status aurora highlights and Material You dynamic color.
  - **Android 8.1–11**: Automatic graceful degradation to high-contrast translucent tonal layers with `1dp` specular rim borders—zero dropped frames on backup devices.
- **Dual-Mode Chat & Gesture Ergonomics**
  - **Modern Bubbles** (default, automatic corner morphing for consecutive messages) and **Community Stream** (Discord-style high-density layout), switchable anytime with a live preview.
  - **Rubber-Band Swipe-to-Reply** with logarithmic damping, threshold haptic feedback, and animated reply banner.
  - **Backdrop Blur Context Menu** on long-press with quick Emoji reactions (`TAGMSG +draft/react`), copy, and raw IRCv3 frame inspection.
  - **Pinch-to-Zoom Media Viewer** with pull-to-dismiss gesture.
- **Native IRCv3 Engine & Privacy**
  - Pure Kotlin coroutine TLS (`SNI` + `TLS 1.3`) engine supporting `CAP LS 302`, `SASL` (`PLAIN`, `EXTERNAL`, `NickServ`), `message-tags`, `server-time`, `batch`, `echo-message`, `draft/chathistory`, `away-notify`, `account-notify`, and `multi-prefix`.
  - Built-in **Astat Playground** offline interactive sandbox for testing motion and chat features out of the box.
  - **Smart Dual Keep-Alive**: IRCv3 `chathistory` backfill by default, optional `ForegroundService` persistent connection for traditional servers, and a `PushEndpointProvider` hook for UnifiedPush.
  - **IP-Safe Media Privacy**: Auto-loads trusted HTTPS image hosts by default while gating unknown external URLs behind click-to-load prompts.

---

## 简介与核心特性（简体中文）

**AstatIRC**（包名：`app.astat.irc`）是一款原生 Android 现代化 IRC / IRCv3 客户端，旨在将传统 IRC 协议转化为媲美 Telegram / Discord 的即时通讯与流畅物理交互体验：

- **融合导航与共享元素转场**：首页采用「服务器过滤胶囊 + 会话列表 + **底部悬浮毛玻璃胶囊栏（会话 / @提及 / 探索 / 设置）**」，点击频道通过 `SharedTransitionLayout` 无缝飞入聊天页顶栏，完整适配系统边缘**预测性返回手势**。
- **渐进式毛玻璃与微光美学（兼容 `minSdk 27`）**：Android 12+ 自动开启实时 GPU 毛玻璃透射与 Material You 动态取色，Android 13+ 为连接握手和 `@提及` 点缀轻量 **AGSL 着色器微光**；Android 8.1–11 自动回退为高对比半透明叠层材质 + 1dp 高光描边。
- **双模排版与跟手微交互**：支持**现代分组气泡**（连续消息自动融合圆角）与**全宽社区流**一键切换；支持非线性橡皮筋**左滑引用回复**（配振动反馈）、长按**景深虚化快捷表情回应**、软键盘逐帧跟随、双指缩放看图与 mIRC / Markdown 代码块高亮。
- **纯 Kotlin IRCv3 引擎与隐私保护**：原生支持 TLS 1.3、SASL、CAP 302、`chathistory` 历史补齐与正在输入状态广播；内置**离线交互演示沙盒**；支持智能双模后台保活（IRCv3 省电回溯 / 可选前台常驻服务 / UnifiedPush 预留）与防 IP 探针外链拦截。

---

## Architecture / 多模块架构

```mermaid
flowchart TD
    APP[":app (MainActivity, AstatNavHost, SharedTransitionLayout)"]
    HOME[":feature:home (Chats, @Mentions, Explore, AddServerSheet)"]
    CHAT[":feature:chat (Dual-Mode Stream, SwipeReply, MediaViewer, Members)"]
    SET[":feature:settings (Theme, Live Layout Preview, Privacy, KeepAlive)"]
    DS[":core:designsystem (M3 Expressive, GlassSurface, AstatMotion, AGSL)"]
    DATA[":core:data (AstatRepository, BubbleGrouper, ForegroundService)"]
    DB[":core:database (Room SQLite, DataStore Preferences)"]
    IRC[":core:irc (IRCv3 Parser, TlsIrcSession, DemoSandbox)"]
    MODEL[":core:model (Immutable Domain Models)"]

    APP --> HOME & CHAT & SET & DS & DATA
    HOME & CHAT & SET --> DS & DATA
    DATA --> DB & IRC
    DB & IRC & DS --> MODEL
```

---

## Build & Release Signing / 构建与正式签名说明

### 1. Debug Build & Unit Tests / 本地调试与单元测试

```bash
./gradlew :core:irc:test :core:data:testDebugUnitTest
./gradlew lintDebug
./gradlew :app:assembleDebug
```

### 2. Local Release Signing / 本地正式包签名

Generate an Android release keystore (never commit `.jks` or `keystore.properties` to Git):

```bash
keytool -genkeypair -v \
  -keystore astatirc-release.jks \
  -alias astatirc \
  -keyalg RSA -keysize 4096 -validity 10000
```

Copy `keystore.properties.example` to `keystore.properties` and fill in your credentials, then run:

```bash
./gradlew :app:assembleRelease
```

### 3. GitHub Actions CI Signed Release / GitHub Actions 云端签名配置

Configure the following repository **Secrets** in `Settings → Secrets and variables → Actions`:

| Secret Name | Description |
| :--- | :--- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded `.jks` file (`base64 -w 0 astatirc-release.jks`) |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore store password |
| `ANDROID_KEY_ALIAS` | Key alias inside the keystore |
| `ANDROID_KEY_PASSWORD` | Key password |

When these secrets are present, GitHub Actions automatically produces and uploads signed `app-release.apk` and `app-release.aab` artifacts alongside debug builds.

---

## Localization / 多语言国际化

All UI strings are strictly externalized without hardcoded text, using English (`res/values/strings.xml`) as the source locale and Simplified Chinese (`res/values-zh-rCN/strings.xml`), ready for **Weblate** integration.
