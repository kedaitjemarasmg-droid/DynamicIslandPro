package com.dynamicisland.pro

import android.app.Notification
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class IslandNotificationListener : NotificationListenerService() {
    private var windowManager: WindowManager? = null
    private var island: View? = null
    private var expanded = false
    private var latestTitle = "Notifikasi"
    private var latestText = "Ada notifikasi baru"
    private var latestPackage = ""
    private var replyAction: Notification.Action? = null
    private val handler = Handler(Looper.getMainLooper())
    private val timeout = Runnable { hideIsland() }

    private val prefs by lazy { getSharedPreferences("island_settings", Context.MODE_PRIVATE) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onListenerConnected() {
        super.onListenerConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!prefs.getBoolean("island_enabled", true)) return
        val n = sbn.notification
        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?.takeIf { it.isNotBlank() } ?: appLabel(sbn.packageName)
        val body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: "Notifikasi baru"
        if (body.isBlank()) return
        latestTitle = title.take(48)
        latestText = body.take(180)
        latestPackage = sbn.packageName
        replyAction = n.actions?.firstOrNull { action -> action.remoteInputs?.isNotEmpty() == true }
        expanded = prefs.getBoolean("auto_expand", false)
        showIsland()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName == latestPackage) hideIsland()
    }

    private fun appLabel(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) { "Aplikasi" }

    private fun showIsland() {
        if (!SettingsAccess.canDraw(this)) return
        handler.removeCallbacks(timeout)
        val wm = windowManager ?: (getSystemService(WINDOW_SERVICE) as WindowManager).also { windowManager = it }
        island?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(12), dp(15), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.rgb(9, 10, 13))
                cornerRadius = dp(25).toFloat()
                setStroke(dp(1), Color.rgb(58, 62, 72))
            }
            elevation = dp(10).toFloat()
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(TextView(this).apply {
            text = "●"
            textSize = 10f
            setTextColor(Color.rgb(145, 205, 175))
            setPadding(0, 0, dp(8), 0)
        })
        header.addView(TextView(this).apply {
            text = latestTitle
            textSize = 13f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            maxLines = 1
        }, LinearLayout.LayoutParams(0, dp(22), 1f))
        root.addView(header)
        root.addView(TextView(this).apply {
            text = latestText
            textSize = 13f
            setTextColor(Color.rgb(218, 221, 228))
            maxLines = if (expanded) 5 else 2
            setPadding(0, dp(5), 0, dp(3))
        })
        if (expanded) {
            val input = EditText(this).apply {
                hint = if (replyAction == null) "Balasan cepat tidak tersedia" else "Tulis balasan…"
                setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY)
                textSize = 13f
                isEnabled = replyAction != null
                setSingleLine(true)
                setPadding(dp(10), 0, dp(10), 0)
                background = GradientDrawable().apply {
                    setColor(Color.rgb(28, 30, 36)); cornerRadius = dp(14).toFloat()
                }
            }
            root.addView(input, LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(8) })
            val actions = LinearLayout(this).apply { gravity = Gravity.END; orientation = LinearLayout.HORIZONTAL }
            actions.addView(smallButton("Tutup") { expanded = false; showIsland() })
            if (replyAction != null) actions.addView(smallButton("Kirim") {
                sendReply(input.text.toString())
                hideIsland()
            })
            root.addView(actions)
        } else {
            root.addView(TextView(this).apply {
                text = if (replyAction != null) "Ketuk untuk balas" else "Ketuk untuk melihat"
                textSize = 10f
                setTextColor(Color.rgb(145, 151, 162))
                setPadding(0, dp(4), 0, 0)
            })
            root.setOnClickListener { expanded = true; showIsland() }
        }

        var downX = 0f
        var downY = 0f
        root.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    val threshold = dp(48)
                    val swiped = kotlin.math.abs(dx) > threshold || dy < -threshold
                    if (swiped && prefs.getBoolean("swipe_dismiss", true)) {
                        view.animate().alpha(0f).translationY(-dp(12).toFloat()).setDuration(150)
                            .withEndAction { hideIsland() }.start()
                    } else if (kotlin.math.abs(dx) < dp(12) && kotlin.math.abs(dy) < dp(12) && !expanded) {
                        expanded = true
                        showIsland()
                    } else {
                        view.performClick()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> true
                else -> true
            }
        }

        val width = dp(prefs.getInt("width_dp", 340).coerceIn(240, 380))
        val params = WindowManager.LayoutParams(
            minOf(resources.displayMetrics.widthPixels - dp(32), width),
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            (if (expanded) 0 else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(prefs.getInt("top_offset_dp", 34).coerceIn(0, 80))
        }
        island = root
        try {
            wm.addView(root, params)
            if (!expanded) {
                val seconds = prefs.getInt("popup_seconds", 5).coerceIn(2, 12)
                handler.postDelayed(timeout, seconds * 1000L)
            }
        } catch (_: Exception) { island = null }
    }

    private fun smallButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 11f
        isAllCaps = false
        setTextColor(Color.WHITE)
        setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(42, 46, 55)))
        setOnClickListener { action() }
    }

    private fun sendReply(message: String) {
        if (message.isBlank()) return
        val action = replyAction ?: return
        val remoteInputs = action.remoteInputs ?: return
        val fillIn = Intent()
        val results = Bundle()
        remoteInputs.forEach { results.putCharSequence(it.resultKey, message) }
        RemoteInput.addResultsToIntent(remoteInputs, fillIn, results)
        try { action.actionIntent.send(this, 0, fillIn) } catch (_: Exception) {}
    }

    private fun hideIsland() {
        handler.removeCallbacks(timeout)
        island?.let { view ->
            try { windowManager?.removeView(view) } catch (_: Exception) {}
        }
        island = null
        expanded = false
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        hideIsland()
        super.onDestroy()
    }
}

private object SettingsAccess {
    fun canDraw(context: Context): Boolean =
        Build.VERSION.SDK_INT < 23 || android.provider.Settings.canDrawOverlays(context)
}
