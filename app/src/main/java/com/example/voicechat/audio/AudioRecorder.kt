package com.example.voicechat.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * 音频录制器
 * 采样率：16000Hz
 * 声道：单声道
 * 格式：PCM 16bit
 */
class AudioRecorder {
    
    companion object {
        private const val TAG = "AudioRecorder"
        private const val SAMPLE_RATE = 16000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }
    
    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    
    // 缓冲区大小（约100ms音频）
    private val bufferSize = maxOf(
        AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT),
        SAMPLE_RATE / 10 * 2  // 至少100ms的数据
    )
    
    // 音频流（发射PCM数据块）
    private val _audioFlow = MutableSharedFlow<ByteArray>(replay = 0, extraBufferCapacity = 64)
    val audioFlow: SharedFlow<ByteArray> = _audioFlow
    
    /**
     * 开始录音
     */
    fun startRecording(): Boolean {
        if (isRecording) {
            Log.w(TAG, "Already recording")
            return true
        }
        
        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,  // 语音识别优化
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize
            )
            
            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Log.e(TAG, "AudioRecord initialization failed")
                return false
            }
            
            audioRecord?.startRecording()
            isRecording = true
            
            Log.i(TAG, "Recording started, bufferSize=$bufferSize")
            
            // 在后台线程读取音频数据
            Thread {
                val buffer = ByteArray(bufferSize)
                while (isRecording) {
                    val bytesRead = audioRecord?.read(buffer, 0, bufferSize) ?: -1
                    if (bytesRead > 0) {
                        // 发送音频数据副本
                        _audioFlow.tryEmit(buffer.copyOf(bytesRead))
                    } else if (bytesRead < 0) {
                        Log.e(TAG, "AudioRecord read error: $bytesRead")
                        break
                    }
                }
            }.start()
            
            return true
        } catch (e: SecurityException) {
            Log.e(TAG, "No RECORD_AUDIO permission", e)
            return false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            return false
        }
    }
    
    /**
     * 停止录音
     */
    fun stopRecording() {
        if (!isRecording) return
        
        isRecording = false
        
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping recording", e)
        } finally {
            audioRecord = null
        }
        
        Log.i(TAG, "Recording stopped")
    }
    
    /**
     * 检查是否正在录音
     */
    fun isRecording(): Boolean = isRecording
}
