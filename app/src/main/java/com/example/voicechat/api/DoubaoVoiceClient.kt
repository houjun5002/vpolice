package com.example.voicechat.api

import android.util.Base64
import android.util.Log
import com.example.voicechat.model.*
import com.example.voicechat.utils.SignatureUtil
import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.*
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * 豆包实时语音大模型客户端
 */
class DoubaoVoiceClient(
    private val appId: String,
    private val apiKey: String,
    private val apiSecret: String
) {
    
    companion object {
        private const val TAG = "DoubaoVoiceClient"
        private const val BASE_URL = "wss://openspeech.bytedance.com/api/v1/realtime"
    }
    
    private val gson = Gson()
    private val okHttpClient = OkHttpClient.Builder()
        .pingInterval(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    
    private var webSocket: WebSocket? = null
    
    // 连接状态
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState
    
    // 接收的音频流
    private val _receivedAudio = MutableSharedFlow<ByteArray>(extraBufferCapacity = 128)
    val receivedAudio: SharedFlow<ByteArray> = _receivedAudio
    
    // 接收的文本（实时转写）
    private val _transcriptText = MutableStateFlow("")
    val transcriptText: StateFlow<String> = _transcriptText
    
    // 回复文本
    private val _responseText = MutableStateFlow("")
    val responseText: StateFlow<String> = _responseText
    
    // 错误信息
    val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage
    
    /**
     * 连接WebSocket
     */
    fun connect() {
        if (_connectionState.value == ConnectionState.Connected ||
            _connectionState.value == ConnectionState.Connecting) {
            Log.w(TAG, "Already connected or connecting")
            return
        }
        
        _connectionState.value = ConnectionState.Connecting
        
        // 生成鉴权参数
        val timestamp = (System.currentTimeMillis() / 1000).toString()
        val nonce = SignatureUtil.generateNonce()
        val signature = SignatureUtil.generateSignature(
            method = "GET",
            path = "/v1/realtime",
            query = "$appId&$timestamp&$nonce",
            timestamp = timestamp,
            nonce = nonce,
            apiKeySecret = apiSecret
        )
        
        // 构建WebSocket URL
        val url = HttpUrl.Builder()
            .scheme("wss")
            .host("openspeech.bytedance.com")
            .addPathSegment("api")
            .addPathSegment("v1")
            .addPathSegment("realtime")
            .addQueryParameter("appid", appId)
            .addQueryParameter("timestamp", timestamp)
            .addQueryParameter("nonce", nonce)
            .addQueryParameter("signature", signature)
            .build()
        
        val request = Request.Builder()
            .url(url)
            .build()
        
        webSocket = okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.i(TAG, "WebSocket connected")
                _connectionState.value = ConnectionState.Connected
                sendStartSession()
            }
            
            override fun onMessage(webSocket: WebSocket, text: String) {
                handleMessage(text)
            }
            
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e(TAG, "WebSocket failure: ${t.message}", t)
                _connectionState.value = ConnectionState.Error(t.message ?: "Unknown error")
                _errorMessage.value = t.message
            }
            
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                Log.i(TAG, "WebSocket closing: code=$code, reason=$reason")
                webSocket.close(1000, null)
            }
            
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Log.i(TAG, "WebSocket closed: code=$code, reason=$reason")
                _connectionState.value = ConnectionState.Disconnected
            }
        })
    }
    
    /**
     * 发送StartSession事件
     */
    private fun sendStartSession() {
        val message = StartSessionMessage(
            header = MessageHeader(
                messageId = UUID.randomUUID().toString(),
                messageType = "system_event"
            ),
            payload = StartSessionPayload(
                sessionConfig = SessionConfig(
                    model = "1.2.1.1",  // O2.0版本
                    tts = TtsConfig(
                        speaker = "zh_female_vv_jupiter_bigtts",  // vv音色
                        audioConfig = AudioConfig(
                            format = "pcm",
                            sampleRate = 24000,
                            channel = 1
                        )
                    ),
                    asr = AsrConfig(
                        audioInfo = AudioInfo(
                            format = "pcm",
                            sampleRate = 16000,
                            channel = 1
                        )
                    ),
                    botName = "豆包",
                    systemRole = "你是一个友好的AI助手，名字叫豆包。请用简洁自然的语言回答用户的问题。",
                    speakingStyle = "活泼、热情、有亲和力"
                )
            )
        )
        
        val json = gson.toJson(message)
        Log.d(TAG, "Sending StartSession: $json")
        webSocket?.send(json)
    }
    
    /**
     * 发送音频数据
     */
    fun sendAudio(audioData: ByteArray) {
        if (_connectionState.value != ConnectionState.Connected) {
            Log.w(TAG, "Not connected, cannot send audio")
            return
        }
        
        val message = AudioDataMessage(
            header = MessageHeader(
                messageId = UUID.randomUUID().toString(),
                messageType = "audio_data"
            ),
            payload = AudioDataPayload(
                audio = Base64.encodeToString(audioData, Base64.NO_WRAP)
            )
        )
        
        val json = gson.toJson(message)
        webSocket?.send(json)
    }
    
    /**
     * 处理服务端消息
     */
    private fun handleMessage(text: String) {
        try {
            val json = JsonParser.parseString(text).asJsonObject
            val header = json.getAsJsonObject("header")
            val messageType = header?.get("message_type")?.asString
            
            Log.d(TAG, "Received message type: $messageType")
            
            when (messageType) {
                "audio_response" -> {
                    // 接收音频数据
                    val payload = json.getAsJsonObject("payload")
                    val audioBase64 = payload?.get("audio")?.asString
                    audioBase64?.let {
                        val audioData = Base64.decode(it, Base64.NO_WRAP)
                        _receivedAudio.tryEmit(audioData)
                    }
                }
                "text_transcript" -> {
                    // 实时转写文本
                    val payload = json.getAsJsonObject("payload")
                    val text = payload?.get("text")?.asString ?: ""
                    _transcriptText.value = text
                }
                "text_response" -> {
                    // 回复文本
                    val payload = json.getAsJsonObject("payload")
                    val text = payload?.get("text")?.asString ?: ""
                    val isFinal = payload?.get("is_final")?.asBoolean ?: false
                    if (isFinal) {
                        _responseText.value = text
                    }
                }
                "error" -> {
                    val payload = json.getAsJsonObject("payload")
                    val errorMsg = payload?.get("message")?.asString ?: "Unknown error"
                    Log.e(TAG, "Server error: $errorMsg")
                    _errorMessage.value = errorMsg
                }
                "session_started" -> {
                    Log.i(TAG, "Session started")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing message: ${e.message}", e)
        }
    }
    
    /**
     * 断开连接
     */
    fun disconnect() {
        webSocket?.close(1000, "User disconnect")
        webSocket = null
        _connectionState.value = ConnectionState.Disconnected
        _transcriptText.value = ""
        _responseText.value = ""
    }
}
