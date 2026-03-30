package com.example.voicechat.utils

import android.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object SignatureUtil {
    
    /**
     * 生成豆包API鉴权签名
     * @param method HTTP方法 (GET)
     * @param path 请求路径
     * @param query 查询参数
     * @param timestamp 时间戳（秒级）
     * @param nonce 随机字符串
     * @param apiKeySecret API密钥
     */
    fun generateSignature(
        method: String,
        path: String,
        query: String,
        timestamp: String,
        nonce: String,
        apiKeySecret: String
    ): String {
        // 构造签名字符串
        val stringToSign = buildString {
            append(method).append("\n")
            append(path).append("\n")
            append(query).append("\n")
            append(timestamp).append("\n")
            append(nonce)
        }
        
        // HMAC-SHA256签名
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(apiKeySecret.toByteArray(), "HmacSHA256"))
        val signatureBytes = mac.doFinal(stringToSign.toByteArray())
        
        // Base64编码
        return Base64.encodeToString(signatureBytes, Base64.NO_WRAP)
    }
    
    /**
     * 生成随机Nonce
     */
    fun generateNonce(): String {
        return java.util.UUID.randomUUID().toString().replace("-", "")
    }
}
