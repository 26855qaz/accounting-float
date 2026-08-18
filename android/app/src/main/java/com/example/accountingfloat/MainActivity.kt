package com.example.accountingfloat

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    private val overlayLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { checkOverlayAndStart() }

    private val smsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.RECEIVE_SMS] == true) {
            Toast.makeText(this, "短信监听已开启", Toast.LENGTH_SHORT).show()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            cacheMode = WebSettings.LOAD_DEFAULT
        }
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                return false
            }
        }
        webView.addJavascriptInterface(WebAppInterface(this), "AndroidBridge")

        // 加载本地 assets 中的 index.html
        webView.loadUrl("file:///android_asset/index.html")

        // 检查悬浮窗权限
        if (!Settings.canDrawOverlays(this)) {
            requestOverlayPermission()
        } else {
            startFloatingService()
        }

        // 请求短信权限
        requestSmsPermission()

        // 处理从通知/悬浮窗跳转来的意图
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val smsBody = intent?.getStringExtra("sms_body")
        if (!smsBody.isNullOrEmpty()) {
            injectSmsToWeb(smsBody)
        }
    }

    private fun requestOverlayPermission() {
        AlertDialog.Builder(this)
            .setTitle("需要悬浮窗权限")
            .setMessage("记账悬浮窗需要“显示在其他应用上层”权限，才能在桌面显示余额。")
            .setPositiveButton("去开启") { _, _ ->
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                overlayLauncher.launch(intent)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun checkOverlayAndStart() {
        if (Settings.canDrawOverlays(this)) {
            startFloatingService()
        } else {
            Toast.makeText(this, "未获得悬浮窗权限", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startFloatingService() {
        val intent = Intent(this, FloatingService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun requestSmsPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            when {
                ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) ==
                        PackageManager.PERMISSION_GRANTED -> {
                    // 静态 SmsReceiver 已在 Manifest 注册，无需动态注册
                }
                shouldShowRequestPermissionRationale(Manifest.permission.RECEIVE_SMS) -> {
                    AlertDialog.Builder(this)
                        .setTitle("短信权限")
                        .setMessage("需要短信权限来自动识别银行扣款短信并记账。")
                        .setPositiveButton("同意") { _, _ ->
                            smsPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.RECEIVE_SMS,
                                    Manifest.permission.READ_SMS
                                )
                            )
                        }
                        .setNegativeButton("取消", null)
                        .show()
                }
                else -> {
                    smsPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.RECEIVE_SMS,
                            Manifest.permission.READ_SMS
                        )
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        processPendingSms()
    }

    private fun processPendingSms() {
        val prefs = getSharedPreferences("app_data", Context.MODE_PRIVATE)
        val raw = prefs.getString("pending_sms", "[]") ?: "[]"
        try {
            val arr = org.json.JSONArray(raw)
            if (arr.length() == 0) return
            for (i in 0 until arr.length()) {
                val body = arr.getJSONObject(i).optString("body", "")
                if (body.isNotEmpty()) injectSmsToWeb(body)
            }
            prefs.edit().remove("pending_sms").apply()
        } catch (e: Exception) {
            Log.e("MainActivity", "process pending sms error", e)
        }
    }

    fun injectSmsToWeb(smsBody: String) {
        val json = JSONObject().apply { put("body", smsBody) }.toString()
        val js = "javascript:if(window.receiveSmsFromAndroid){window.receiveSmsFromAndroid($json);}"
        webView.evaluateJavascript(js) {}
    }

    fun updateFloatingWindow(remain: String, percent: Float, overBudget: Boolean) {
        FloatingService.updateBalance(this, remain, percent, overBudget)
    }

    inner class WebAppInterface(private val context: Context) {

        @JavascriptInterface
        fun showToast(message: String) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }

        @JavascriptInterface
        fun saveData(json: String) {
            getSharedPreferences("app_data", Context.MODE_PRIVATE)
                .edit()
                .putString("accounting_state", json)
                .apply()
            // 尝试解析余额并更新悬浮窗
            try {
                val obj = JSONObject(json)
                val budget = obj.optDouble("budget", 0.0)
                val subway = obj.optDouble("subwayCost", 4.0)
                val today = obj.optString("lastSubwayDate", "")
                val expenses = obj.optJSONArray("expenses")
                var spent = 0.0
                if (expenses != null) {
                    for (i in 0 until expenses.length()) {
                        val e = expenses.getJSONObject(i)
                        if (e.optString("date") == today) {
                            spent += e.optDouble("amount", 0.0)
                        }
                    }
                }
                val remain = budget - spent
                val percent = if (budget > 0) (spent / budget).toFloat() else 0f
                updateFloatingWindow(
                    "¥%.2f".format(remain),
                    percent.coerceIn(0f, 1f),
                    remain < 0
                )
            } catch (e: Exception) {
                Log.e("WebAppInterface", "parse error", e)
            }
        }

        @JavascriptInterface
        fun loadData(): String {
            return getSharedPreferences("app_data", Context.MODE_PRIVATE)
                .getString("accounting_state", "{}") ?: "{}"
        }

        @JavascriptInterface
        fun openMainWindow() {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            context.startActivity(intent)
        }
    }
}
