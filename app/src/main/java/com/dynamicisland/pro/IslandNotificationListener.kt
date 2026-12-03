package com.dynamicisland.pro

import android.app.Notification
import android.app.RemoteInput
import android.content.Context
import android.content.BroadcastReceiver
import android.content.IntentFilter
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
    private var island: LinearLayout? = null
    private var titleView: TextView? = null
    private var bodyView: TextView? = null
    private var hintView: TextView? = null
    private var replyBox: LinearLayout? = null
    private var replyInput: EditText? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var expanded = false
    private var latestTitle = "Notifikasi"
    private var latestText = "Ada notifikasi baru"
    private var latestPackage = ""
    private var replyAction: Notification.Action? = null
    private val handler = Handler(Looper.getMainLooper())
    private val timeout = Runnable { hideIsland() }
    private val prefs by lazy { getSharedPreferences("island_settings", Context.MODE_PRIVATE) }
    private val controlCenterReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                "com.dynamicisland.pro.CONTROL_CENTER_VISIBLE",
                "com.dynamicisland.pro.CONTROL_CENTER_HIDDEN" -> hideIsland()
            }
        }
    }
    private var receiverRegistered = false

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply {
            addAction("com.dynamicisland.pro.CONTROL_CENTER_VISIBLE")
            addAction("com.dynamicisland.pro.CONTROL_CENTER_HIDDEN")
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(controlCenterReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(controlCenterReceiver, filter)
        }
        receiverRegistered = true
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onListenerConnected() {
        super.onListenerConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        // Never show the app own foreground/service notification inside its own island.
        if (sbn.packageName == packageName) return
        if (prefs.getBoolean("control_center_visible", false)) {
            hideIsland()
            return
        }
        if (!prefs.getBoolean("island_enabled", true)) return
        val n = sbn.notification
        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?.takeIf { it.isNotBlank() } ?: appLabel(sbn.packageName)
        val body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: "Notifikasi baru"
        if (body.isBlank()) return
        latestTitle = IslandBehavior.notificationTitle(title)
        latestText = IslandBehavior.notificationBody(body)
        latestPackage = sbn.packageName
        replyAction = n.actions?.firstOrNull { it.remoteInputs?.isNotEmpty() == true }
        expanded = prefs.getBoolean("auto_expand", false)
        showOrUpdateIsland()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName == latestPackage) hideIsland()
    }

    private fun appLabel(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) { "Aplikasi" }

    // Create the overlay once. Later notifications and expand/collapse only update existing views.
    private fun showOrUpdateIsland() {
        if (!SettingsAccess.canDraw(this)) return
        handler.removeCallbacks(timeout)
        val wm = windowManager ?: (getSystemService(WINDOW_SERVICE) as WindowManager).also { windowManager = it }
        if (island == null) createIsland()
        titleView?.text = latestTitle
        bodyView?.text = latestText
        hintView?.text = if (replyAction != null) "Ketuk untuk membalas" else "Ketuk untuk melihat"
        updateExpandedState()
        val root = island ?: return
        if (root.parent == null) {
            try {
                wm.addView(root, layoutParams)
                root.alpha = 0f
                root.translationY = -dp(8).toFloat()
                root.animate().alpha(1f).translationY(0f).setDuration(220).start()
            } catch (_: Exception) { island = null; return }
        } else {
            try { wm.updateViewLayout(root, layoutParams) } catch (_: Exception) {}
            root.animate().cancel()
            root.alpha = 1f
            root.translationY = 0f
        }
        if (!expanded) {
            val seconds = IslandBehavior.popupSeconds(prefs.getInt("popup_seconds", 5))
            handler.postDelayed(timeout, seconds * 1000L)
        }
    }

    private fun createIsland() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(11), dp(15), dp(11))
            background = GradientDrawable().apply {
                setColor(Color.rgb(9, 10, 13))
                cornerRadius = dp(25).toFloat()
                setStroke(dp(1), Color.rgb(58, 62, 72))
            }
            elevation = dp(10).toFloat()
            isClickable = true
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(TextView(this).apply {
            text = "●"; textSize = 10f
            setTextColor(Color.rgb(145, 205, 175))
            setPadding(0, 0, dp(8), 0)
        })
        titleView = TextView(this).apply {
            textSize = 13f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            maxLines = 1
        }
        header.addView(titleView, LinearLayout.LayoutParams(0, dp(22), 1f))
        root.addView(header)
        bodyView = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.rgb(218, 221, 228))
            maxLines = 2
            setPadding(0, dp(5), 0, dp(3))
        }
        root.addView(bodyView)
        hintView = TextView(this).apply {
            textSize = 10f
            setTextColor(Color.rgb(145, 151, 162))
            setPadding(0, dp(4), 0, 0)
        }
        root.addView(hintView)
        replyBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
        }
        replyInput = EditText(this).apply {
            hint = "Tulis balasan…"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            textSize = 13f
            setSingleLine(true)
            setPadding(dp(10), 0, dp(10), 0)
            background = GradientDrawable().apply {
                setColor(Color.rgb(28, 30, 36)); cornerRadius = dp(14).toFloat()
            }
        }
        replyBox?.addView(replyInput, LinearLayout.LayoutParams(0, dp(42), 1f))
        replyBox?.addView(smallButton("Kirim") {
            sendReply(replyInput?.text?.toString().orEmpty())
            hideIsland()
        })
        root.addView(replyBox)
        root.setOnClickListener {
            if (!expanded) {
                expanded = true
                handler.removeCallbacks(timeout)
                updateExpandedState()
                updateWindowFlags()
            }
        }
        var downX = 0f
        var downY = 0f
        root.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY; true
                }
                MotionEvent.ACTION_UP -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    val swiped = IslandBehavior.shouldDismissSwipe(dx, dy, dp(48).toFloat(), prefs.getBoolean("swipe_dismiss", true))
                    if (swiped) {
                        handler.removeCallbacks(timeout)
                        view.animate().alpha(0f).translationY(-dp(10).toFloat())
                            .setDuration(160).withEndAction { hideIsland() }.start()
                    } else if (kotlin.math.abs(dx) < dp(12) && kotlin.math.abs(dy) < dp(12)) {
                        view.performClick()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> true
                else -> true
            }
        }
        val width = dp(IslandBehavior.islandWidthDp(prefs.getInt("width_dp", 340)))
        layoutParams = WindowManager.LayoutParams(
            minOf(resources.displayMetrics.widthPixels - dp(32), width),
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(IslandBehavior.topOffsetDp(prefs.getInt("top_offset_dp", 34)))
        }
        island = root
    }

    private fun updateExpandedState() {
        bodyView?.maxLines = if (expanded) 5 else 2
        hintView?.visibility = if (expanded) View.GONE else View.VISIBLE
        replyBox?.visibility = if (expanded && replyAction != null) View.VISIBLE else View.GONE
        island?.let { root ->
            root.animate().cancel()
            root.animate().scaleX(if (expanded) 1.015f else 1f).scaleY(if (expanded) 1.015f else 1f)
                .setDuration(180).start()
        }
        try { island?.let { windowManager?.updateViewLayout(it, layoutParams) } } catch (_: Exception) {}
    }

    private fun updateWindowFlags() {
        // Allow focus only in expanded mode so supported quick replies can receive keyboard input.
        layoutParams?.flags = (if (expanded) 0 else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        try { island?.let { windowManager?.updateViewLayout(it, layoutParams) } } catch (_: Exception) {}
    }

    private fun smallButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label; textSize = 11f; isAllCaps = false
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
            view.animate().cancel()
            try { windowManager?.removeView(view) } catch (_: Exception) {}
        }
        island = null
        titleView = null; bodyView = null; hintView = null
        replyBox = null; replyInput = null; layoutParams = null
        expanded = false
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        hideIsland()
        if (receiverRegistered) {
            try { unregisterReceiver(controlCenterReceiver) } catch (_: Exception) {}
            receiverRegistered = false
        }
        super.onDestroy()
    }
}

private object SettingsAccess {
    fun canDraw(context: Context): Boolean =
        Build.VERSION.SDK_INT < 23 || android.provider.Settings.canDrawOverlays(context)
}
