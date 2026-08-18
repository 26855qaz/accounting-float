package com.example.accountingfloat

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.app.NotificationCompat

class FloatingService : Service() {

    private var windowManager: WindowManager? = null
    private var floatingView: View? = null
    private var params: WindowManager.LayoutParams? = null

    private lateinit var floatingButton: ImageView
    private lateinit var expandedPanel: LinearLayout
    private lateinit var tvBalance: TextView
    private lateinit var progressBar: ProgressBar

    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var isExpanded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        serviceInstance = this
        startForeground()
        initFloatingWindow()
    }

    private fun startForeground() {
        val channelId = "accounting_float_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.channel_desc)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("悬浮记账本运行中")
            .setContentText("点击查看详情")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        startForeground(1, notification)
    }

    private fun initFloatingWindow() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        floatingView = LayoutInflater.from(this).inflate(R.layout.floating_widget, null)

        floatingButton = floatingView!!.findViewById(R.id.floatingButton)
        expandedPanel = floatingView!!.findViewById(R.id.expandedPanel)
        tvBalance = floatingView!!.findViewById(R.id.tvBalance)
        progressBar = floatingView!!.findViewById(R.id.progressBar)

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 200
        }

        setupTouchListener()
        setupClickListener()

        try {
            windowManager?.addView(floatingView, params)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 初始显示折叠状态
        showCollapsed()
    }

    private fun setupTouchListener() {
        floatingView?.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params!!.x
                    initialY = params!!.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    params!!.x = initialX + (event.rawX - initialTouchX).toInt()
                    params!!.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager?.updateViewLayout(floatingView, params)
                    true
                }
                else -> false
            }
        }
    }

    private fun setupClickListener() {
        floatingButton.setOnClickListener {
            toggleExpanded()
        }
        expandedPanel.setOnClickListener {
            openMainActivity()
        }
    }

    private fun toggleExpanded() {
        isExpanded = !isExpanded
        if (isExpanded) {
            showExpanded()
        } else {
            showCollapsed()
        }
    }

    private fun showCollapsed() {
        floatingButton.visibility = View.VISIBLE
        expandedPanel.visibility = View.GONE
        params?.width = WindowManager.LayoutParams.WRAP_CONTENT
        params?.height = WindowManager.LayoutParams.WRAP_CONTENT
        windowManager?.updateViewLayout(floatingView, params)
    }

    private fun showExpanded() {
        floatingButton.visibility = View.GONE
        expandedPanel.visibility = View.VISIBLE
        params?.width = WindowManager.LayoutParams.WRAP_CONTENT
        params?.height = WindowManager.LayoutParams.WRAP_CONTENT
        windowManager?.updateViewLayout(floatingView, params)

        // 3 秒后自动收起
        floatingView?.removeCallbacks(autoCollapseRunnable)
        floatingView?.postDelayed(autoCollapseRunnable, 3000)
    }

    private val autoCollapseRunnable = Runnable {
        if (isExpanded) {
            isExpanded = false
            showCollapsed()
        }
    }

    private fun openMainActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(intent)
    }

    private fun updateView(remain: String, percent: Float, overBudget: Boolean) {
        tvBalance.text = remain
        tvBalance.setTextColor(
            if (overBudget) getColor(android.R.color.holo_red_dark)
            else getColor(android.R.color.black)
        )
        progressBar.progress = (percent * 100).toInt()
        val colorRes = when {
            overBudget -> android.R.color.holo_red_dark
            percent > 0.8f -> android.R.color.holo_orange_dark
            else -> android.R.color.holo_green_dark
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            progressBar.progressTintList = android.content.res.ColorStateList.valueOf(getColor(colorRes))
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            windowManager?.removeView(floatingView)
        } catch (_: Exception) {
        }
    }

    companion object {
        private var serviceInstance: FloatingService? = null

        fun updateBalance(context: Context, remain: String, percent: Float, overBudget: Boolean) {
            serviceInstance?.updateView(remain, percent, overBudget)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        serviceInstance = this
        return START_STICKY
    }
}
