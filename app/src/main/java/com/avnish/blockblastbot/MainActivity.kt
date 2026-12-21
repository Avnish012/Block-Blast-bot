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
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.avnish.blockblastbot.automation.CalibrationConfig
import com.avnish.blockblastbot.automation.GameAccessibilityService
import com.avnish.blockblastbot.automation.GameAutomationEngine
import com.avnish.blockblastbot.capture.ScreenCaptureService

class MainActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var calibrationInput: EditText
    private var receiverRegistered = false

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ScreenCaptureService.ACTION_FRAME -> {
                    val width = intent.getIntExtra(ScreenCaptureService.EXTRA_WIDTH, 0)
                    val height = intent.getIntExtra(ScreenCaptureService.EXTRA_HEIGHT, 0)
                    val frames = intent.getLongExtra(ScreenCaptureService.EXTRA_FRAME_COUNT, 0L)
                    if (width > 0 && height > 0) status.text = "Capture active : ${width} × ${height} px — ${frames} images."
                }
                GameAutomationEngine.ACTION_STATUS -> {
                    status.text = intent.getStringExtra(GameAutomationEngine.EXTRA_STATUS) ?: "État du bot mis à jour."
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter().apply {
            addAction(ScreenCaptureService.ACTION_FRAME)
            addAction(GameAutomationEngine.ACTION_STATUS)
        }
        ContextCompat.registerReceiver(this, statusReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiverRegistered = true
    }

    override fun onStop() {
        if (receiverRegistered) {
            unregisterReceiver(statusReceiver)
            receiverRegistered = false
        }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun buildScreen() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 28, 24, 28)
            setBackgroundColor(0xFF101116.toInt())
        }
        content.addView(TextView(this).apply {
            text = "BLOCK BLAST AI"
            textSize = 27f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }, matchWidth())
        content.addView(TextView(this).apply {
            text = "Bot pour le vrai jeu Block Blast"
            textSize = 14f
            setTextColor(0xFFB8B8C5.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 20)
        }, matchWidth())

        status = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 18)
        }
        content.addView(status, matchWidth())

        content.addView(actionButton("1. Autoriser la capture d’écran") { requestScreenCapture() }, matchWidth())
        content.addView(actionButton("2. Activer les gestes Android") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }, matchWidth())

        content.addView(TextView(this).apply {
            text = "CALIBRATION DE L'ÉCRAN"
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 18, 0, 8)
        }, matchWidth())
        content.addView(TextView(this).apply {
            text = "Entre 16 coordonnées normalisées entre 0 et 1, séparées par des virgules. Ordre : plateau (gauche,haut,droite,bas), puis les trois zones des pièces dans le même ordre. Mesure les rectangles sur la capture complète. Ne démarre pas avec des valeurs estimées."
            textSize = 12f
            setTextColor(0xFFB8B8C5.toInt())
        }, matchWidth())
        calibrationInput = EditText(this).apply {
            setText(getSharedPreferences(CalibrationConfig.PREFS, Context.MODE_PRIVATE)
                .getString(CalibrationConfig.KEY_RECTANGLES, ""))
            hint = "16 valeurs séparées par des virgules"
            textSize = 13f
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF888899.toInt())
            minLines = 3
            maxLines = 5
            gravity = Gravity.TOP
            setPadding(12, 12, 12, 12)
            setBackgroundColor(0xFF252630.toInt())
        }
        content.addView(calibrationInput, matchWidth())
        content.addView(actionButton("Enregistrer la calibration") { saveCalibration() }, matchWidth())
        content.addView(actionButton("Démarrer le bot") {
            startService(Intent(this, ScreenCaptureService::class.java).setAction(ScreenCaptureService.ACTION_AUTOMATION_START))
        }, matchWidth())
        content.addView(actionButton("Mettre en pause") {
            startService(Intent(this, ScreenCaptureService::class.java).setAction(ScreenCaptureService.ACTION_AUTOMATION_PAUSE))
        }, matchWidth())
        content.addView(actionButton("Arrêter la capture") {
            startService(Intent(this, ScreenCaptureService::class.java).setAction(ScreenCaptureService.ACTION_STOP))
            status.text = "Capture arrêtée."
        }, matchWidth())

        val scroll = ScrollView(this).apply { addView(content) }
        setContentView(scroll)
        refreshStatus()
    }

    private fun saveCalibration() {
        val config = CalibrationConfig.parse(calibrationInput.text.toString())
        if (config == null) {
            status.text = "Calibration invalide : exactement 16 coordonnées valides sont nécessaires."
            return
        }
        getSharedPreferences(CalibrationConfig.PREFS, Context.MODE_PRIVATE).edit()
            .putString(CalibrationConfig.KEY_RECTANGLES, config.encode())
            .putBoolean("calibrated", true)
            .apply()
        status.text = "Calibration enregistrée. Vérifie les zones avant de démarrer."
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        @Suppress("DEPRECATION")
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE)
    }

    @Deprecated("Activity result is retained for compatibility with the current activity.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CAPTURE && resultCode == Activity.RESULT_OK && data != null) {
            val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, resultCode)
                putExtra(ScreenCaptureService.EXTRA_PERMISSION_DATA, data)
            }
            ContextCompat.startForegroundService(this, serviceIntent)
            status.text = "Autorisation accordée. Capture en démarrage…"
        } else if (requestCode == REQUEST_CAPTURE) {
            status.text = "Capture non autorisée."
        }
    }

    private fun refreshStatus() {
        if (!::status.isInitialized) return
        status.text = if (GameAccessibilityService.instance != null) {
            "Service de gestes activé. Autorise la capture et configure la calibration."
        } else {
            "Active le service de gestes Android et autorise la capture."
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
    ).apply { bottomMargin = 8 }

    companion object {
        private const val REQUEST_CAPTURE = 4101
    }
}
