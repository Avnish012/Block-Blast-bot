package com.avnish.blockblastbot.capture

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.graphics.Bitmap
import com.avnish.blockblastbot.automation.GameAutomationEngine
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.SystemClock
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager

/**
 * Keeps the user's explicitly approved screen-capture session alive.
 * Captured frames are processed locally by the calibrated automation engine.
 */
class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var workerThread: HandlerThread? = null
    private var worker: Handler? = null
    private var frameCount = 0L
    private var lastBroadcastAt = 0L
    private lateinit var automationEngine: GameAutomationEngine

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        automationEngine = GameAutomationEngine(this)
        workerThread = HandlerThread("block-blast-screen-capture").also { it.start() }
        worker = Handler(workerThread!!.looper)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_AUTOMATION_START) {
            if (projection == null) {
                broadcastAutomationStatus("Autorise d’abord la capture d’écran. Le bot attend une capture active.")
                return START_NOT_STICKY
            }
            val started = automationEngine.start()
            broadcastAutomationStatus(if (started) "Bot démarré. Analyse des images…" else "Calibration manquante ou invalide : configure les 16 coordonnées avant de démarrer.")
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_AUTOMATION_PAUSE) {
            automationEngine.pause()
            broadcastAutomationStatus("Bot en pause.")
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_STOP) {
            automationEngine.pause()
            stopCapture()
            stopSelf()
            return START_NOT_STICKY
        }
        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        val permissionData = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(EXTRA_PERMISSION_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_PERMISSION_DATA)
        }
        if (resultCode == 0 || permissionData == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("Block Blast Bot")
            .setContentText("Capture d’écran autorisée active")
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        startCapture(resultCode, permissionData)
        return START_NOT_STICKY
    }

    private fun startCapture(resultCode: Int, permissionData: Intent) {
        if (projection != null) return
        try {
            val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, permissionData).also { mediaProjection ->
                mediaProjection.registerCallback(object : MediaProjection.Callback() {
                    override fun onStop() {
                        stopCapture()
                        stopSelf()
                    }
                }, worker)
            }

            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
            val width = metrics.widthPixels.coerceAtLeast(1)
            val height = metrics.heightPixels.coerceAtLeast(1)
            val density = metrics.densityDpi

            imageReader = ImageReader.newInstance(width, height, android.graphics.PixelFormat.RGBA_8888, 2)
            imageReader?.setOnImageAvailableListener({ reader ->
                val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
                try {
                    val plane = image.planes[0]
                    val buffer = plane.buffer
                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride
                    val rowPadding = rowStride - pixelStride * image.width
                    val paddedWidth = image.width + rowPadding / pixelStride
                    val padded = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
                    padded.copyPixelsFromBuffer(buffer)
                    val frame = if (paddedWidth == image.width) padded else Bitmap.createBitmap(padded, 0, 0, image.width, image.height)
                    if (frame !== padded) padded.recycle()
                    automationEngine.processFrame(frame)
                    frame.recycle()
                } catch (error: Exception) {
                    Log.w(TAG, "Unable to decode captured frame", error)
                } finally {
                    image.close()
                }
                frameCount++
                val now = SystemClock.elapsedRealtime()
                if (now - lastBroadcastAt >= 1000L) {
                    lastBroadcastAt = now
                    sendBroadcast(Intent(ACTION_FRAME).setPackage(packageName).apply {
                        putExtra(EXTRA_FRAME_COUNT, frameCount)
                        putExtra(EXTRA_WIDTH, width)
                        putExtra(EXTRA_HEIGHT, height)
                    })
                }
            }, worker)

            virtualDisplay = projection?.createVirtualDisplay(
                "BlockBlastBotCapture",
                width,
                height,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader?.surface,
                null,
                worker
            )
            sendBroadcast(Intent(ACTION_FRAME).setPackage(packageName).apply {
                putExtra(EXTRA_FRAME_COUNT, 0L)
                putExtra(EXTRA_WIDTH, width)
                putExtra(EXTRA_HEIGHT, height)
            })
        } catch (error: Exception) {
            Log.e(TAG, "Unable to start screen capture", error)
            stopCapture()
            stopSelf()
        }
    }

    private fun broadcastAutomationStatus(message: String) {
        sendBroadcast(Intent(GameAutomationEngine.ACTION_STATUS).setPackage(packageName).putExtra(GameAutomationEngine.EXTRA_STATUS, message))
    }

    private fun stopCapture() {
        if (::automationEngine.isInitialized) automationEngine.pause()
        imageReader?.setOnImageAvailableListener(null, null)
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        val activeProjection = projection
        projection = null
        activeProjection?.stop()
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Capture Block Blast", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopCapture()
        workerThread?.quitSafely()
        workerThread = null
        worker = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_FRAME = "com.avnish.blockblastbot.CAPTURE_FRAME"
        const val ACTION_STOP = "com.avnish.blockblastbot.STOP_CAPTURE"
        const val ACTION_AUTOMATION_START = "com.avnish.blockblastbot.AUTOMATION_START"
        const val ACTION_AUTOMATION_PAUSE = "com.avnish.blockblastbot.AUTOMATION_PAUSE"
        const val EXTRA_RESULT_CODE = "capture_result_code"
        const val EXTRA_PERMISSION_DATA = "capture_permission_data"
        const val EXTRA_FRAME_COUNT = "capture_frame_count"
        const val EXTRA_WIDTH = "capture_width"
        const val EXTRA_HEIGHT = "capture_height"
        private const val CHANNEL_ID = "block_blast_capture"
        private const val NOTIFICATION_ID = 4102
        private const val TAG = "ScreenCaptureService"
    }
}
