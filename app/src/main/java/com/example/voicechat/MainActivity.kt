package com.example.voicechat

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 直接跳转到语音对话页面
        startActivity(Intent(this, VoiceChatActivity::class.java))
        finish()
    }
}
