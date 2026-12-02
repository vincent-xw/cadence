# Cadence · 跑步节拍助手

一个个人用的 Android 跑步伴随工具：在不打断网易云音乐播放的前提下，把稳定的跑步节拍叠加到正在播放的音频上，并提供间隔提醒和 App 内的音乐控制。

## 已实现

- **节拍叠加**：`AudioTrack` 静态循环，按 140 / 160 / 180（可微调 120–220）输出节拍；不申请音频焦点，因此不会暂停网易云。
- **节拍音色**：滴（中高频电子音）/ 哒（木质敲击音），可调节节拍音量、重拍强调。
- **间隔提醒**：10 / 20 / 30 / 45 / 60 分钟可选；优先使用本地合成的中文语音，TTS 不可用时回退为提示音；可选震动。
- **音乐控制**：通过通知使用权读取网易云的媒体会话，支持 App 内暂停/播放、上一首、下一首和系统媒体音量调节。
- **前台服务**：屏幕关闭后节拍和计时继续运行；常驻通知可结束本次跑步。
- **界面**：按 `CADENCE-design-kit` 的 Neon Teal 视觉规范用 Jetpack Compose 实现，包含待机、跑步中、音乐授权引导和设置抽屉。

## 构建

环境要求：JDK 17、Android SDK Platform 36、Android Build Tools。

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

调试签名使用仓库根目录的 `debug.keystore`（仅本地使用，不提交）。

## 目录

- `app/src/main/java/com/xuewen/cadence/audio/`：节拍引擎、提醒语音
- `app/src/main/java/com/xuewen/cadence/service/`：前台服务与运行状态
- `app/src/main/java/com/xuewen/cadence/media/`：网易云媒体会话控制
- `app/src/main/java/com/xuewen/cadence/ui/`：Compose 界面
- `CADENCE-design-kit/`：视觉设计资源和参考图（设计输入，不是运行时依赖）

## 已知限制

- 音频节奏分析（识别当前歌曲 BPM）尚未实现，后续单独验证 `AudioPlaybackCapture` 的可行性。
- 音乐控制依赖系统「通知使用权」，首次使用需要在系统设置中授权。
- 本项目目前只针对 Android；iOS 不支持读取和遥控其他 App 的媒体会话。
