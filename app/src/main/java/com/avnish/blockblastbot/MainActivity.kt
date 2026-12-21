package com.avnish.blockblastbot

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.avnish.blockblastbot.automation.GameAccessibilityService
import com.avnish.blockblastbot.capture.ScreenCaptureService

class MainActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private var receiverRegistered = false

    private val captureReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val width = intent?.getIntExtra(ScreenCaptureService.EXTRA_WIDTH, 0) ?: 0
            val height = intent?.getIntExtra(ScreenCaptureService.EXTRA_HEIGHT, 0) ?: 0
            val frames = intent?.getLongExtra(ScreenCaptureService.EXTRA_FRAME_COUNT, 0L) ?: 0L
            if (::status.isInitialized && width > 0 && height > 0) {
                status.text = "Capture active : ${width} × ${height} px — ${frames} images reçues.\nReconnaissance du plateau en préparation."
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(this, captureReceiver, IntentFilter(ScreenCaptureService.ACTION_FRAME), ContextCompat.RECEIVER_NOT_EXPORTED)
        receiverRegistered = true
    }

    override fun onStop() {
        if (receiverRegistered) {
            unregisterReceiver(captureReceiver)
            receiverRegistered = false
        }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(0xFF101116.toInt())
        }
        content.addView(TextView(this).apply {
            text = "BLOCK BLAST AI"
            textSize = 28f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }, matchWidth())

        content.addView(TextView(this).apply {
            text = "Assistant pour le vrai jeu Block Blast"
            textSize = 14f
            setTextColor(0xFFB8B8C5.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 28)
        }, matchWidth())

        status = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 24)
        }
        content.addView(status, matchWidth())

        content.addView(actionButton("Autoriser la capture d’écran") { requestScreenCapture() }, matchWidth())
        content.addView(actionButton("Activer les gestes Android") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }, matchWidth())
        content.addView(actionButton("Enregistrer la calibration") { saveCalibration() }, matchWidth())
        content.addView(actionButton("Démarrer le bot") {
            startService(Intent(this, ScreenCaptureService::class.java).setAction(ScreenCaptureService.ACTION_AUTOMATION_START))
        }, matchWidth())
        content.addView(actionButton("Mettre le bot en pause") {
            startService(Intent(this, ScreenCaptureService::class.java).setAction(ScreenCaptureService.ACTION_AUTOMATION_PAUSE))
        }, matchWidth())
        content.addView(actionButton("Arrêter la capture") {
            startService(Intent(this, ScreenCaptureService::class.java).setAction(ScreenCaptureService.ACTION_STOP))
            status.text = "Capture arrêtée."
        }, matchWidth())

        content.addView(TextView(this).apply {
            text = "La capture utilise l’autorisation Android officielle et affiche une notification pendant son fonctionnement. Cette version vérifie la réception des images ; la détection automatique des cases et le jeu autonome restent à intégrer et à tester sur le téléphone."
            textSize = 12f
            setTextColor(0xFFB8B8C5.toInt())
            setPadding(0, 28, 0, 0)
        }, matchWidth())

        setContentView(root)
        refreshStatus()
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        @Suppress("DEPRECATION")
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE)
    }

    @Deprecated("Activity result is used for compatibility with the current simple activity.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CAPTURE && resultCode == Activity.RESULT_OK && data != null) {
            val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, resultCode)
                putExtra(ScreenCaptureService.EXTRA_PERMISSION_DATA, data)
            }
            ContextCompat.startForegroundService(this, serviceIntent)
            status.text = "Autorisation accordée. Démarrage de la capture…"
        } else if (requestCode == REQUEST_CAPTURE) {
            status.text = "Capture non autorisée. Tu peux réessayer quand tu veux."
        }
    }

    private fun refreshStatus() {
        if (!::status.isInitialized) return
        status.text = if (GameAccessibilityService.instance != null) {
            "Service de gestes Android activé.\nAutorise la capture pour commencer."
        } else {
            "Active le service de gestes et autorise la capture d’écran."
        }
    }

    private fun actionButton(label: String, action: () -> Unit) =
        Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
        }

    private fun matchWidth() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = 10 }

    companion object {
        private const val REQUEST_CAPTURE = 4101
    }
}
