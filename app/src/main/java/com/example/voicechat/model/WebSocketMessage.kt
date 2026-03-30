package com.example.voicechat.model

import com.google.gson.annotations.SerializedName

/**
 * WebSocket消息头
 */
data class MessageHeader(
    @SerializedName("message_id")
    val messageId: String,
    
    @SerializedName("message_type")
    val messageType: String,
    
    @SerializedName("version")
    val version: String = "1.0"
)

/**
 * StartSession消息
 */
data class StartSessionMessage(
    val header: MessageHeader,
    val payload: StartSessionPayload
)

data class StartSessionPayload(
    val message: String = "StartSession",
    
    @SerializedName("session_config")
    val sessionConfig: SessionConfig
)

data class SessionConfig(
    val model: String = "1.2.1.1",  // O2.0版本
    
    val tts: TtsConfig? = null,
    
    val asr: AsrConfig? = null,
    
    @SerializedName("dialog_id")
    val dialogId: String? = null,
    
    @SerializedName("bot_name")
    val botName: String? = null,
    
    @SerializedName("system_role")
    val systemRole: String? = null,
    
    @SerializedName("speaking_style")
    val speakingStyle: String? = null
)

data class TtsConfig(
    val speaker: String = "zh_female_vv_jupiter_bigtts",
    
    @SerializedName("audio_config")
    val audioConfig: AudioConfig? = null
)

data class AsrConfig(
    @SerializedName("audio_info")
    val audioInfo: AudioInfo? = null
)

data class AudioConfig(
    val format: String = "pcm",
    
    @SerializedName("sample_rate")
    val sampleRate: Int = 24000,
    
    val channel: Int = 1,
    
    @SerializedName("speech_rate")
    val speechRate: Int? = null,
    
    @SerializedName("loudness_rate")
    val loudnessRate: Int? = null
)

data class AudioInfo(
    val format: String = "pcm",
    
    @SerializedName("sample_rate")
    val sampleRate: Int = 16000,
    
    val channel: Int = 1
)

/**
 * 音频数据消息
 */
data class AudioDataMessage(
    val header: MessageHeader,
    val payload: AudioDataPayload
)

data class AudioDataPayload(
    val audio: String  // Base64编码的音频数据
)

/**
 * 服务端响应消息
 */
data class ServerResponse(
    val header: ResponseHeader? = null,
    val payload: ResponsePayload? = null
)

data class ResponseHeader(
    @SerializedName("message_id")
    val messageId: String? = null,
    
    @SerializedName("message_type")
    val messageType: String? = null,
    
    val code: Int? = null,
    
    val reason: String? = null
)

data class ResponsePayload(
    val message: String? = null,
    
    val audio: String? = null,  // Base64编码
    
    val text: String? = null,
    
    @SerializedName("is_final")
    val isFinal: Boolean? = null
)
