package com.dynamicisland.pro

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private var testPill: View? = null
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionStatus()
    }

    private lateinit var notificationStatus: TextView
    private lateinit var overlayStatus: TextView

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(36), dp(24), dp(24))
            setBackgroundColor(0xFF08090C.toInt())
        }
        root.addView(TextView(this).apply {
            text = "DYNAMIC ISLAND PRO"
            textSize = 23f
            setTextColor(0xFFF5F5F7.toInt())
            letterSpacing = .08f
        })
        root.addView(TextView(this).apply {
            text = "Obsidian • Adaptive camera layout"
            textSize = 13f
            setTextColor(0xFF9DA3AE.toInt())
            setPadding(0, dp(8), 0, dp(26))
        })
        notificationStatus = statusLine()
        overlayStatus = statusLine()
        root.addView(notificationStatus)
        root.addView(overlayStatus)
        root.addView(actionButton("BUKA IZIN AKSES NOTIFIKASI") {
            startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
        })
        root.addView(actionButton("BUKA IZIN TAMPIL DI ATAS APLIKASI") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        })
        root.addView(actionButton("▶  TEST PILL SEKARANG") { showTestPill() })
        root.addView(actionButton("BUKA PENGATURAN APLIKASI") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        })
        root.addView(TextView(this).apply {
            text = "Tekan TEST PILL. Jika pill contoh muncul, izin overlay berfungsi. Setelah itu kita uji penerimaan notifikasi WhatsApp."
            textSize = 12f
            setTextColor(0xFF9298A3.toInt())
            setPadding(0, dp(22), 0, 0)
        })
        setContentView(root)
    }

    private fun statusLine() = TextView(this).apply {
        textSize = 14f
        setPadding(dp(14), dp(12), dp(14), dp(12))
        setTextColor(Color.WHITE)
        background = GradientDrawable().apply {
            setColor(0xFF191C23.toInt())
            cornerRadius = dp(14).toFloat()
        }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) }
    }

    private fun refreshPermissionStatus() {
        if (!::notificationStatus.isInitialized) return
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
            ?.split(":")
            ?.any { it.contains(packageName) } == true
        val overlay = Settings.canDrawOverlays(this)
        notificationStatus.text = (if (enabled) "●  AKSES NOTIFIKASI: AKTIF" else "○  AKSES NOTIFIKASI: BELUM AKTIF")
        notificationStatus.setTextColor(if (enabled) 0xFF8FE0B0.toInt() else 0xFFFFB4A9.toInt())
        overlayStatus.text = (if (overlay) "●  IZIN OVERLAY: AKTIF" else "○  IZIN OVERLAY: BELUM AKTIF")
        overlayStatus.setTextColor(if (overlay) 0xFF8FE0B0.toInt() else 0xFFFFB4A9.toInt())
    }

    private fun showTestPill() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Izin tampil di atas aplikasi belum aktif", Toast.LENGTH_LONG).show()
            return
        }
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        testPill?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        val pill = TextView(this).apply {
            text = "●  DYNAMIC ISLAND PRO  ·  TEST BERHASIL"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(15), dp(22), dp(15))
            background = GradientDrawable().apply {
                setColor(0xFF090A0D.toInt())
                cornerRadius = dp(28).toFloat()
                setStroke(dp(1), 0xFF777D89.toInt())
            }
            elevation = dp(12).toFloat()
            setOnClickListener {
                try { wm.removeView(this) } catch (_: Exception) {}
                testPill = null
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(70)
        }
        try {
            wm.addView(pill, params)
            testPill = pill
            Toast.makeText(this, "Test pill ditampilkan. Ketuk pill untuk menutup.", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Overlay gagal: ${e.javaClass.simpleName}", Toast.LENGTH_LONG).show()
        }
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setTextColor(0xFFFFFFFF.toInt())
        setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF242832.toInt()))
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, dp(54)).apply { bottomMargin = dp(12) }
    }

    override fun onDestroy() {
        testPill?.let {
            try { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) } catch (_: Exception) {}
        }
        testPill = null
        super.onDestroy()
    }
}