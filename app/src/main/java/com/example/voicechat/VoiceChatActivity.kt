package com.example.voicechat

import android.Manifest
import android.content.pm.PackageManager
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.voicechat.api.DoubaoVoiceClient
import com.example.voicechat.audio.AudioPlayer
import com.example.voicechat.audio.AudioRecorder
import com.example.voicechat.databinding.ActivityVoiceChatBinding
import com.example.voicechat.model.ConnectionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VoiceChatActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "VoiceChatActivity"
        private const val REQUEST_AUDIO_PERMISSION = 1001
        
        // TODO: 替换为你的API密钥
        private const val APP_ID = "your_app_id"
        private const val API_KEY = "your_api_key"
        private const val API_SECRET = "your_api_secret"
    }

    private lateinit var binding: ActivityVoiceChatBinding
    private lateinit var audioRecorder: AudioRecorder
    private lateinit var audioPlayer: AudioPlayer
    private lateinit var voiceClient: DoubaoVoiceClient
    
    private var recordJob: Job? = null
    private var isRecording = false

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVoiceChatBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        initComponents()
        setupListeners()
        checkPermissions()
    }
    
    private fun initComponents() {
        audioRecorder = AudioRecorder()
        audioPlayer = AudioPlayer()
        voiceClient = DoubaoVoiceClient(APP_ID, API_KEY, API_SECRET)
        
        // 观察连接状态
        lifecycleScope.launch {
            voiceClient.connectionState.collect { state ->
                withContext(Dispatchers.Main) {
                    updateConnectionUI(state)
                }
            }
        }
        
        // 观察实时转写文本
        lifecycleScope.launch {
            voiceClient.transcriptText.collect { text ->
                withContext(Dispatchers.Main) {
                    if (text.isNotEmpty()) {
                        binding.tvTranscript.text = text
                        binding.tvTranscript.visibility = View.VISIBLE
                        binding.tvUserLabel.visibility = View.VISIBLE
                    }
                }
            }
        }
        
        // 观察AI回复文本
        lifecycleScope.launch {
            voiceClient.responseText.collect { text ->
                withContext(Dispatchers.Main) {
                    if (text.isNotEmpty()) {
                        binding.tvResponse.text = text
                        binding.tvResponse.visibility = View.VISIBLE
                        binding.tvResponseLabel.visibility = View.VISIBLE
                    }
                }
            }
        }
        
        // 观察接收的音频
        lifecycleScope.launch {
            voiceClient.receivedAudio.collect { audioData ->
                audioPlayer.write(audioData)
            }
        }
        
        // 观察错误信息
        lifecycleScope.launch {
            voiceClient.errorMessage.collect { error ->
                withContext(Dispatchers.Main) {
                    error?.let {
                        Toast.makeText(this@VoiceChatActivity, "错误: $it", Toast.LENGTH_SHORT).show()
                        voiceClient._errorMessage.value = null
                    }
                }
            }
        }
    }
    
    private fun setupListeners() {
        // 录音按钮（按住说话）
        binding.btnRecord.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startRecording()
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    stopRecording()
                    true
                }
                else -> false
            }
        }
    }
    
    private fun checkPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQUEST_AUDIO_PERMISSION
            )
        } else {
            // 已有权限，开始连接
            connectWebSocket()
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_AUDIO_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                connectWebSocket()
            } else {
                Toast.makeText(this, "需要录音权限才能使用语音功能", Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun connectWebSocket() {
        binding.progressBar.visibility = View.VISIBLE
        voiceClient.connect()
    }
    
    private fun updateConnectionUI(state: ConnectionState) {
        binding.progressBar.visibility = View.GONE
        
        when (state) {
            is ConnectionState.Disconnected -> {
                binding.tvConnectionStatus.text = "未连接"
                binding.statusIndicator.background = ContextCompat.getDrawable(
                    this, R.drawable.status_indicator_offline
                )
            }
            is ConnectionState.Connecting -> {
                binding.tvConnectionStatus.text = "连接中..."
                binding.statusIndicator.background = ContextCompat.getDrawable(
                    this, R.drawable.status_indicator_offline
                )
            }
            is ConnectionState.Connected -> {
                binding.tvConnectionStatus.text = "已连接"
                binding.statusIndicator.background = ContextCompat.getDrawable(
                    this, R.drawable.status_indicator_online
                )
                audioPlayer.start()  // 准备播放
            }
            is ConnectionState.Error -> {
                binding.tvConnectionStatus.text = "连接失败"
                binding.statusIndicator.background = ContextCompat.getDrawable(
                    this, R.drawable.status_indicator_offline
                )
                Toast.makeText(this, "连接错误: ${state.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun startRecording() {
        if (voiceClient.connectionState.value != ConnectionState.Connected) {
            Toast.makeText(this, "未连接到服务器", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (isRecording) return
        isRecording = true
        
        // 更新UI
        binding.tvRecordHint.text = "正在录音..."
        binding.audioVisualizer.visibility = View.VISIBLE
        
        // 清空之前的文本
        binding.tvTranscript.text = ""
        binding.tvTranscript.visibility = View.GONE
        binding.tvUserLabel.visibility = View.GONE
        binding.tvResponse.text = ""
        binding.tvResponse.visibility = View.GONE
        binding.tvResponseLabel.visibility = View.GONE
        
        // 停止播放
        audioPlayer.clearBuffer()
        
        // 开始录音并发送音频数据
        audioRecorder.startRecording()
        
        recordJob = lifecycleScope.launch {
            audioRecorder.audioFlow.collect { audioData ->
                voiceClient.sendAudio(audioData)
            }
        }
        
        android.util.Log.i(TAG, "Recording started")
    }
    
    private fun stopRecording() {
        if (!isRecording) return
        isRecording = false
        
        // 更新UI
        binding.tvRecordHint.text = "按住说话"
        binding.audioVisualizer.visibility = View.GONE
        
        // 停止录音
        audioRecorder.stopRecording()
        recordJob?.cancel()
        recordJob = null
        
        android.util.Log.i(TAG, "Recording stopped")
    }
    
    override fun onDestroy() {
        super.onDestroy()
        audioRecorder.stopRecording()
        audioPlayer.stop()
        voiceClient.disconnect()
        recordJob?.cancel()
    }
}
