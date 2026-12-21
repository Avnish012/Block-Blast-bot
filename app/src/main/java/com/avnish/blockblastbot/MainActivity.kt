package com.avnish.blockblastbot

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.avnish.blockblastbot.automation.GameAccessibilityService

class MainActivity : AppCompatActivity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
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

        val title = TextView(this).apply {
            text = "BLOCK BLAST AI"
            textSize = 28f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        root.addView(title, matchWidth())

        val subtitle = TextView(this).apply {
            text = "Assistant automatique pour le vrai jeu Block Blast"
            textSize = 14f
            setTextColor(0xFFB8B8C5.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 28)
        }
        root.addView(subtitle, matchWidth())

        status = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 24)
        }
        root.addView(status, matchWidth())

        root.addView(actionButton("Activer les gestes Android") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }, matchWidth())

        root.addView(actionButton("Démarrer le bot") {
            if (GameAccessibilityService.instance != null) {
                status.text = "Service prêt. La capture et la reconnaissance visuelle arrivent dans la prochaine étape."
            } else {
                status.text = "Active d'abord le service d'accessibilité."
            }
        }, matchWidth())

        root.addView(actionButton("Pause") {
            status.text = "Bot en pause."
        }, matchWidth())

        root.addView(actionButton("Arrêter") {
            status.text = "Bot arrêté."
        }, matchWidth())

        val note = TextView(this).apply {
            text = "La première version prépare le moteur et les contrôles. Elle ne joue pas encore automatiquement : la capture d'écran, la reconnaissance des pièces et la calibration tactile doivent être ajoutées et testées."
            textSize = 12f
            setTextColor(0xFFB8B8C5.toInt())
            setPadding(0, 28, 0, 0)
        }
        root.addView(note, matchWidth())

        setContentView(root)
        refreshStatus()
    }

    private fun refreshStatus() {
        if (!::status.isInitialized) return
        status.text = if (GameAccessibilityService.instance != null) {
            "Service de gestes activé"
        } else {
            "Service de gestes non activé"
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
    ).apply {
        bottomMargin = 10
    }
}
