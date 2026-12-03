package com.dynamicisland.pro

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.os.Build
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("island_settings", MODE_PRIVATE) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private val bg = 0xFF08090C.toInt()
    private val panel = 0xFF15171D.toInt()
    private val muted = 0xFF9BA1AD.toInt()
    private lateinit var notificationStatus: TextView
    private lateinit var overlayStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureSystemBars()
        buildScreen()
    }

    private fun configureSystemBars() {
        window.statusBarColor = bg
        window.navigationBarColor = bg
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = 0
    }

    override fun onPause() {
        prefs.edit().putBoolean("control_center_visible", false).apply()
        sendBroadcast(Intent("com.dynamicisland.pro.CONTROL_CENTER_HIDDEN").setPackage(packageName))
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        prefs.edit().putBoolean("control_center_visible", true).apply()
        sendBroadcast(Intent("com.dynamicisland.pro.CONTROL_CENTER_VISIBLE").setPackage(packageName))
        configureSystemBars()
        if (::notificationStatus.isInitialized) refreshPermissionStatus()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(88))
        }
        content.addView(TextView(this).apply {
            text = "DYNAMIC ISLAND"
            textSize = 11f
            letterSpacing = .22f
            setTextColor(0xFFBFC5D0.toInt())
        })
        content.addView(TextView(this).apply {
            text = "Control Center"
            textSize = 30f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            setPadding(0, dp(5), 0, dp(4))
        })
        content.addView(TextView(this).apply {
            text = "Atur perilaku, ukuran, dan tampilan island dari satu tempat."
            textSize = 13f
            setTextColor(muted)
            setPadding(0, 0, 0, dp(20))
        })

        notificationStatus = statusLine()
        overlayStatus = statusLine()
        content.addView(notificationStatus)
        content.addView(overlayStatus)
        content.addView(actionButton("AKTIFKAN AKSES NOTIFIKASI") {
            startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
        })
        content.addView(actionButton("AKTIFKAN IZIN TAMPIL DI ATAS APLIKASI") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        })

        section(content, "INTERACTION")
        addToggle(content, "Dynamic Island aktif", "Tampilkan island saat notifikasi masuk", "island_enabled", true)
        addToggle(content, "Swipe untuk menutup", "Geser pill untuk langsung menghilangkannya", "swipe_dismiss", true)
        addToggle(content, "Auto expand", "Buka detail otomatis untuk notifikasi yang masuk", "auto_expand", false)

        section(content, "APPEARANCE & TIMING")
        addSlider(content, "Durasi popup", "popup_seconds", 2, 12, 5, " detik")
        addSlider(content, "Lebar maksimum", "width_dp", 240, 380, 340, " dp")
        addSlider(content, "Jarak dari atas", "top_offset_dp", 0, 80, 34, " dp")

        section(content, "TOOLS")
        content.addView(actionButton("▶  PREVIEW ISLAND") { previewPill() })
        content.addView(actionButton("BUKA PENGATURAN SISTEM APLIKASI") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        })
        content.addView(TextView(this).apply {
            text = "Pengaturan disimpan otomatis di perangkat. Beberapa perubahan perilaku diterapkan pada notifikasi berikutnya."
            textSize = 11f
            setTextColor(muted)
            setPadding(dp(4), dp(14), dp(4), 0)
        })
        scroll.clipToPadding = false
        scroll.isFillViewport = true
        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
        refreshPermissionStatus()
    }

    private fun section(parent: LinearLayout, title: String) {
        parent.addView(TextView(this).apply {
            text = title
            textSize = 11f
            letterSpacing = .14f
            setTextColor(0xFFB9C0CC.toInt())
            setPadding(dp(3), dp(22), 0, dp(10))
        })
    }

    private fun statusLine() = TextView(this).apply {
        textSize = 12f
        setPadding(dp(14), dp(12), dp(14), dp(12))
        setTextColor(Color.WHITE)
        background = rounded(panel, 14)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
    }

    private fun refreshPermissionStatus() {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
            ?.split(":")?.any { it.contains(packageName) } == true
        val overlay = Settings.canDrawOverlays(this)
        notificationStatus.text = (if (enabled) "●  AKSES NOTIFIKASI AKTIF" else "○  AKSES NOTIFIKASI BELUM AKTIF")
        notificationStatus.setTextColor(if (enabled) 0xFF91D9B0.toInt() else 0xFFFFB4A9.toInt())
        overlayStatus.text = (if (overlay) "●  IZIN OVERLAY AKTIF" else "○  IZIN OVERLAY BELUM AKTIF")
        overlayStatus.setTextColor(if (overlay) 0xFF91D9B0.toInt() else 0xFFFFB4A9.toInt())
    }

    private fun addToggle(parent: LinearLayout, title: String, subtitle: String, key: String, default: Boolean) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(12), dp(12))
            background = rounded(panel, 16)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
        }
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(TextView(this).apply {
            text = title
            textSize = 14f
            setTextColor(Color.WHITE)
        })
        labels.addView(TextView(this).apply {
            text = subtitle
            textSize = 11f
            setTextColor(muted)
            setPadding(0, dp(3), dp(6), 0)
        })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        val toggle = Switch(this).apply {
            isChecked = prefs.getBoolean(key, default)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean(key, checked).apply() }
        }
        row.addView(toggle)
        parent.addView(row)
    }

    private fun addSlider(parent: LinearLayout, title: String, key: String, min: Int, max: Int, default: Int, unit: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(11), dp(14), dp(8))
            background = rounded(panel, 16)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
        }
        val label = TextView(this).apply { textSize = 13f; setTextColor(Color.WHITE) }
        card.addView(label)
        val seek = SeekBar(this).apply {
            this.max = max - min
            progress = (prefs.getInt(key, default).coerceIn(min, max) - min)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val value = min + progress
                    label.text = "$title  ·  $value$unit"
                    if (fromUser) prefs.edit().putInt(key, value).apply()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        label.text = "$title  ·  ${min + seek.progress}$unit"
        card.addView(seek)
        parent.addView(card)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 11f
        isAllCaps = false
        setTextColor(Color.WHITE)
        setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF252A34.toInt()))
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(8) }
    }

    private fun previewPill() {
        if (!Settings.canDrawOverlays(this)) {
            android.widget.Toast.makeText(this, "Aktifkan izin overlay terlebih dahulu", android.widget.Toast.LENGTH_LONG).show()
            return
        }
        val wm = getSystemService(WINDOW_SERVICE) as android.view.WindowManager
        val pill = TextView(this).apply {
            text = "●  Dynamic Island Pro"
            textSize = 13f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(13), dp(22), dp(13))
            background = GradientDrawable().apply {
                setColor(0xFF090A0D.toInt()); cornerRadius = dp(28).toFloat()
                setStroke(dp(1), 0xFF555B66.toInt())
            }
            setOnClickListener { try { wm.removeView(this) } catch (_: Exception) {} }
        }
        val params = android.view.WindowManager.LayoutParams(
            android.view.WindowManager.LayoutParams.WRAP_CONTENT,
            android.view.WindowManager.LayoutParams.WRAP_CONTENT,
            android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = dp(prefs.getInt("top_offset_dp", 34)) }
        try { wm.addView(pill, params) } catch (_: Exception) {
            android.widget.Toast.makeText(this, "Preview gagal ditampilkan", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}
