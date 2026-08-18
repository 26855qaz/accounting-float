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

private const val TAG = "AccountingFloat"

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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            perms[Manifest.permission.POST_NOTIFICATIONS] != true) {
            Log.w(TAG, "未获得通知权限，前台服务通知可能无法显示")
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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
                allowFileAccessFromFileURLs = true
                allowUniversalAccessFromFileURLs = true
            }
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

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: android.webkit.WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                Log.e(TAG, "WebView error: ${error?.description}")
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                Log.d(TAG, "WebView page finished: $url")
            }
        }
        webView.addJavascriptInterface(WebAppInterface(this), "AndroidBridge")

        // 加载本地 assets 中的 index.html
        webView.loadUrl("file:///android_asset/index.html")

        // 检查悬浮窗权限
        if (!Settings.canDrawOverlays(this)) {
            requestOverlayPermission()
        } else {
            startFloatingServiceSafe()
        }

        // 请求必要权限
        requestEssentialPermissions()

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
            startFloatingServiceSafe()
        } else {
            Toast.makeText(this, "未获得悬浮窗权限", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startFloatingServiceSafe() {
        try {
            val intent = Intent(this, FloatingService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "启动悬浮窗服务失败", e)
            Toast.makeText(this, "悬浮窗服务启动失败：${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun startFloatingService() {
        startFloatingServiceSafe()
    }

    private fun requestEssentialPermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissions.add(Manifest.permission.RECEIVE_SMS)
        permissions.add(Manifest.permission.READ_SMS)

        val toRequest = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()

        if (toRequest.isNotEmpty()) {
            smsPermissionLauncher.launch(toRequest)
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
            try {
                val obj = JSONObject(json)
                val budget = obj.optDouble("budget", 0.0)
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

