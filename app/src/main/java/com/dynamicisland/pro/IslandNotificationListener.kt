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
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.Gravity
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

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onListenerConnected() {
        super.onListenerConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val n = sbn.notification
        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.takeIf { it.isNotBlank() } ?: appLabel(sbn.packageName)
        val body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: "Notifikasi baru"
        if (body.isBlank()) return
        latestTitle = title.take(48)
        latestText = body.take(180)
        latestPackage = sbn.packageName
        replyAction = n.actions?.firstOrNull { action -> action.remoteInputs?.isNotEmpty() == true }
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
        val wm = windowManager ?: (getSystemService(WINDOW_SERVICE) as WindowManager).also { windowManager = it }
        island?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.rgb(10, 11, 14))
                cornerRadius = dp(25).toFloat()
                setStroke(dp(1), Color.rgb(65, 68, 76))
            }
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(TextView(this).apply {
            text = "●"
            textSize = 11f
            setTextColor(Color.rgb(125, 205, 170))
            setPadding(0, 0, dp(8), 0)
        })
        header.addView(TextView(this).apply {
            text = latestTitle
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            maxLines = 1
        }, LinearLayout.LayoutParams(0, dp(22), 1f))
        header.addView(TextView(this).apply {
            text = "DYNAMIC"
            textSize = 9f
            letterSpacing = .12f
            setTextColor(Color.rgb(150, 155, 165))
        })
        root.addView(header)
        root.addView(TextView(this).apply {
            text = latestText
            textSize = 13f
            setTextColor(Color.rgb(220, 223, 230))
            maxLines = if (expanded) 5 else 2
            setPadding(0, dp(5), 0, dp(3))
        })
        if (expanded) {
            val input = EditText(this).apply {
                hint = if (replyAction == null) "Aplikasi ini tidak menyediakan balasan cepat" else "Tulis balasan…"
                setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY)
                textSize = 13f
                isEnabled = replyAction != null
                setSingleLine(true)
                setPadding(dp(10), 0, dp(10), 0)
                background = GradientDrawable().apply {
                    setColor(Color.rgb(30, 32, 38)); cornerRadius = dp(15).toFloat()
                }
            }
            root.addView(input, LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(8) })
            val actions = LinearLayout(this).apply { gravity = Gravity.END; orientation = LinearLayout.HORIZONTAL }
            actions.addView(smallButton("Tutup") { expanded = false; showIsland() })
            if (replyAction != null) actions.addView(smallButton("Kirim") {
                sendReply(input.text.toString())
                expanded = false
                hideIsland()
            })
            root.addView(actions)
        } else {
            root.addView(TextView(this).apply {
                text = if (replyAction != null) "Ketuk untuk balas  ·  geser tidak diperlukan" else "Ketuk untuk melihat"
                textSize = 10f
                setTextColor(Color.rgb(145, 151, 162))
                setPadding(0, dp(4), 0, 0)
            })
            root.setOnClickListener { expanded = true; showIsland() }
        }
        val params = WindowManager.LayoutParams(
            minOf(resources.displayMetrics.widthPixels - dp(40), dp(380)),
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            (if (expanded) 0 else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(34)
        }
        island = root
        try { wm.addView(root, params) } catch (_: Exception) { island = null }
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
        island?.let { try { windowManager?.removeView(it) } catch (_: Exception) {} }
        island = null
        expanded = false
    }

    override fun onDestroy() {
        hideIsland()
        super.onDestroy()
    }
}

private object SettingsAccess {
    fun canDraw(context: Context): Boolean =
        Build.VERSION.SDK_INT < 23 || android.provider.Settings.canDrawOverlays(context)
}
