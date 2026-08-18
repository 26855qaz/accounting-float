package com.example.accountingfloat

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsMessage
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "android.provider.Telephony.SMS_RECEIVED") return

        val bundle = intent.extras ?: return
        val pdus = bundle.get("pdus") as? Array<*> ?: return
        val format = bundle.getString("format")

        val sb = StringBuilder()
        for (pdu in pdus) {
            val sms = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                SmsMessage.createFromPdu(pdu as ByteArray, format)
            } else {
                @Suppress("DEPRECATION")
                SmsMessage.createFromPdu(pdu as ByteArray)
            }
            sb.append(sms?.messageBody ?: "")
        }
        val body = sb.toString()
        Log.d("SmsReceiver", "收到短信: $body")

        // 只保存疑似银行短信
        if (isBankSms(body)) {
            savePendingSms(context, body)
            // 启动悬浮窗服务（如果已在运行则忽略）
            val serviceIntent = Intent(context, FloatingService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        }
    }

    private fun isBankSms(body: String): Boolean {
        val keywords = listOf("银行", "支出", "消费", "扣款", "转入", "转出", "余额", "招商银行", "工商银行", "建设银行", "农业银行", "中国银行", "交通银行", "邮储银行", "中信", "光大", "华夏", "民生", "广发", "平安", "兴业", "浦发", "恒丰", "浙商", "渤海")
        return keywords.any { body.contains(it) }
    }

    private fun savePendingSms(context: Context, body: String) {
        val prefs = context.getSharedPreferences("app_data", Context.MODE_PRIVATE)
        val raw = prefs.getString("pending_sms", "[]") ?: "[]"
        val arr = JSONArray(raw)
        arr.put(JSONObject().apply {
            put("body", body)
            put("time", System.currentTimeMillis())
        })
        prefs.edit().putString("pending_sms", arr.toString()).apply()
    }
}
