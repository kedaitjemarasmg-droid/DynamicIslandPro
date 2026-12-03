package com.dynamicisland.pro

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
            setPadding(0, dp(8), 0, dp(30))
        })
        root.addView(TextView(this).apply {
            text = "Aktifkan dua izin berikut agar pill dapat membaca notifikasi dan tampil di atas aplikasi lain."
            textSize = 15f
            setTextColor(0xFFE5E7EB.toInt())
            setPadding(0, 0, 0, dp(20))
        })
        root.addView(actionButton("1  •  IZIN AKSES NOTIFIKASI") {
            startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
        })
        root.addView(actionButton("2  •  IZIN TAMPIL DI ATAS APLIKASI") {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        })
        root.addView(actionButton("BUKA PENGATURAN APLIKASI") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        })
        root.addView(TextView(this).apply {
            text = "Tahap awal: notifikasi masuk akan muncul sebagai pill. Balasan cepat hanya tersedia jika aplikasi sumber menyediakan aksi balas Android."
            textSize = 12f
            setTextColor(0xFF9298A3.toInt())
            setPadding(0, dp(24), 0, 0)
        })
        setContentView(root)
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setTextColor(0xFFFFFFFF.toInt())
        setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF242832.toInt()))
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)).apply {
            bottomMargin = dp(12)
        }
    }
}
