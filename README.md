# 豆包端到端实时语音大模型 Android 客户端

基于豆包端到端实时语音大模型API的Android原生语音对话应用。

## 功能特性

- ✅ WebSocket实时连接
- ✅ PCM音频录制（16kHz，单声道）
- ✅ PCM音频流式播放（24kHz，单声道）
- ✅ 实时语音识别转写
- ✅ AI智能对话
- ✅ 流式语音合成
- ✅ 多种音色支持

## 技术栈

- **语言**: Kotlin
- **最低SDK**: API 26 (Android 8.0)
- **WebSocket**: OkHttp 4.12.0
- **异步处理**: Kotlin Coroutines + Flow
- **音频采集**: AudioRecord
- **音频播放**: AudioTrack

## 项目结构

```
app/src/main/java/com/example/voicechat/
├── MainActivity.kt              # 启动页
├── VoiceChatActivity.kt         # 语音对话主页面
├── api/
│   └── DoubaoVoiceClient.kt     # WebSocket客户端
├── audio/
│   ├── AudioRecorder.kt         # 录音模块
│   └── AudioPlayer.kt           # 播放模块
├── model/
│   ├── ConnectionState.kt       # 连接状态
│   └── WebSocketMessage.kt      # 消息模型
└── utils/
    └── SignatureUtil.kt         # 签名工具
```

## 快速开始

### 1. 克隆项目

```bash
git clone https://github.com/vpolice/voice-chat-android.git
cd voice-chat-android
```

### 2. 配置API密钥

在 `VoiceChatActivity.kt` 中替换你的API密钥：

```kotlin
private const val APP_ID = "your_app_id"
private const val API_KEY = "your_api_key"
private const val API_SECRET = "your_api_secret"
```

### 3. 在Android Studio中打开

1. 打开 Android Studio
2. 选择 "Open an existing project"
3. 选择项目目录
4. 等待Gradle同步完成

### 4. 运行应用

1. 连接Android设备或启动模拟器
2. 点击Run按钮或按Shift+F10

## API密钥获取

1. 访问 [火山引擎控制台](https://console.volcengine.com/)
2. 开通「豆包端到端实时语音大模型」服务
3. 获取 App ID、API Key、API Secret

## 音频格式

### 上传音频
- 格式：PCM
- 采样率：16000Hz
- 声道：单声道
- 位深：16bit
- 字节序：小端序

### 接收音频
- 格式：PCM
- 采样率：24000Hz
- 声道：单声道
- 位深：16bit
- 字节序：小端序

## 支持的音色

### 精品音色（O2.0版本）
- `zh_female_vv_jupiter_bigtts` - vv音色（活泼灵动）
- `zh_female_xiaohe_jupiter_bigtts` - xiaohe音色（甜美活泼）
- `zh_male_yunzhou_jupiter_bigtts` - yunzhou音色（清爽沉稳）
- `zh_male_xiaotian_jupiter_bigtts` - xiaotian音色（清爽磁性）

### 克隆音色
支持自定义音色训练，详见官方文档。

## 权限说明

```xml
<uses-permission android:name="android.permission.RECORD_AUDIO" />
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
<uses-permission android:name="android.permission.BLUETOOTH" />
<uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />
<uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />
```

## 注意事项

1. **API密钥安全**: 生产环境应从服务端获取签名，避免在客户端暴露密钥
2. **权限处理**: Android 6.0+ 需动态申请录音权限
3. **蓝牙耳机**: 需额外申请 `BLUETOOTH_CONNECT` 权限
4. **后台录音**: Android 10+ 需申请 `FOREGROUND_SERVICE` 并显示通知

## 依赖库

```kotlin
// AndroidX
implementation("androidx.core:core-ktx:1.12.0")
implementation("androidx.appcompat:appcompat:1.6.1")
implementation("com.google.android.material:material:1.11.0")
implementation("androidx.constraintlayout:constraintlayout:2.1.4")
implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")

// OkHttp
implementation("com.squareup.okhttp3:okhttp:4.12.0")

// Coroutines
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

// Gson
implementation("com.google.code.gson:gson:2.10.1")
```

## 官方文档

- [豆包端到端实时语音大模型API文档](https://www.volcengine.com/docs/6561/1594356)

## License

MIT License
