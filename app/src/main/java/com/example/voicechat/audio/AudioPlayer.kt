package com.example.voicechat.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import java.util.concurrent.LinkedBlockingQueue

/**
 * 音频播放器
 * 采样率：24000Hz
 * 声道：单声道
 * 格式：PCM 16bit
 */
class AudioPlayer {
    
    companion object {
        private const val TAG = "AudioPlayer"
        private const val SAMPLE_RATE = 24000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_OUT_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }
    
    private var audioTrack: AudioTrack? = null
    private var isPlaying = false
    private val audioQueue = LinkedBlockingQueue<ByteArray>()
    private var playThread: Thread? = null
    
    // 缓冲区大小
    private val bufferSize = maxOf(
        AudioTrack.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT),
        SAMPLE_RATE / 10 * 2  // 至少100ms
    )
    
    /**
     * 开始播放
     */
    fun start(): Boolean {
        if (isPlaying) {
            Log.w(TAG, "Already playing")
            return true
        }
        
        try {
            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AUDIO_FORMAT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(CHANNEL_CONFIG)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize * 2)  // 双倍缓冲
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            
            audioTrack?.play()
            isPlaying = true
            
            // 启动播放线程
            playThread = Thread {
                while (isPlaying || audioQueue.isNotEmpty()) {
                    try {
                        val data = audioQueue.poll(100, java.util.concurrent.TimeUnit.MILLISECONDS)
                        if (data != null && isPlaying) {
                            audioTrack?.write(data, 0, data.size)
                        }
                    } catch (e: InterruptedException) {
                        Thread.currentThread().interrupt()
                        break
                    } catch (e: Exception) {
                        Log.e(TAG, "Error writing audio data", e)
                    }
                }
            }.apply { start() }
            
            Log.i(TAG, "Playback started")
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start playback", e)
            return false
        }
    }
    
    /**
     * 写入音频数据
     */
    fun write(audioData: ByteArray) {
        if (!isPlaying) return
        audioQueue.offer(audioData)
    }
    
    /**
     * 停止播放
     */
    fun stop() {
        if (!isPlaying) return
        
        isPlaying = false
        audioQueue.clear()
        
        try {
            playThread?.interrupt()
            playThread?.join(100)
            playThread = null
            
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping playback", e)
        } finally {
            audioTrack = null
        }
        
        Log.i(TAG, "Playback stopped")
    }
    
    /**
     * 清空缓冲区
     */
    fun clearBuffer() {
        audioQueue.clear()
    }
    
    /**
     * 检查是否正在播放
     */
    fun isPlaying(): Boolean = isPlaying
}
