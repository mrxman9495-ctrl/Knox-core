package com.example.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.KnoxPreferencesRepository
import com.example.model.CrosshairConfig
import com.example.model.CrosshairStyle
import com.example.model.HudMode
import com.example.system.SystemTelemetryMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

class KnoxHudOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var windowManager: WindowManager
    private lateinit var telemetryMonitor: SystemTelemetryMonitor
    private lateinit var repository: KnoxPreferencesRepository
    private val mainHandler = Handler(Looper.getMainLooper())

    private var bubbleView: View? = null
    private var panelView: View? = null
    private var crosshairView: View? = null

    private var currentMode: HudMode = HudMode.RISE
    private var currentCrosshair: CrosshairConfig = CrosshairConfig()
    private var panelExpanded = false

    private var fpsCount = 0
    private var measuredFps = 60
    private var lastFpsTimestamp = System.nanoTime()

    private var bubbleLabelView: TextView? = null
    private var statsTextView: TextView? = null
    private var crosshairToggleBtn: TextView? = null
    private var dndToggleBtn: TextView? = null

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            fpsCount++
            val elapsed = frameTimeNanos - lastFpsTimestamp
            if (elapsed >= 1_000_000_000L) {
                measuredFps = ((fpsCount * 1_000_000_000L) / elapsed).toInt().coerceIn(1, 144)
                fpsCount = 0
                lastFpsTimestamp = frameTimeNanos
            }
            if (_isRunning.value) {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

    private val telemetryRunnable = object : Runnable {
        override fun run() {
            if (!_isRunning.value) return
            updateLiveStats()
            mainHandler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        telemetryMonitor = SystemTelemetryMonitor(this)
        repository = KnoxPreferencesRepository(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        startAsForeground()
        if (!_isRunning.value) {
            _isRunning.value = true
            setupOverlays()
            observeSettings()
            Choreographer.getInstance().postFrameCallback(frameCallback)
            mainHandler.post(telemetryRunnable)
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        _isRunning.value = false
        mainHandler.removeCallbacks(telemetryRunnable)
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        removeAllOverlays()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startAsForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, KnoxHudOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.notification_overlay_title))
            .setContentText(getString(R.string.notification_overlay_text))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(0, getString(R.string.notification_action_stop), stopIntent)
            .build()
    }

    private fun observeSettings() {
        serviceScope.launch {
            repository.settingsFlow.collectLatest { state ->
                currentMode = state.hudMode
                currentCrosshair = state.crosshair
                applyModeAccentToBubble()
                updateCrosshairOverlay()
                updateLiveStats()
            }
        }
    }

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            resources.displayMetrics,
        ).toInt()

    @SuppressLint("ClickableViewAccessibility")
    private fun setupOverlays() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12f)
            y = dp(180f)
        }

        val badge = TextView(this).apply {
            text = "KNOX\n60"
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(12f), dp(9f), dp(12f), dp(9f))
            background = createPillBackground(currentMode.accentHex)
        }
        bubbleLabelView = badge

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        badge.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (kotlin.math.abs(dx) > 6 || kotlin.math.abs(dy) > 6) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    runCatching { windowManager.updateViewLayout(badge, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) togglePanel()
                    true
                }
                else -> false
            }
        }

        bubbleView = badge
        runCatching { windowManager.addView(badge, params) }
        updateCrosshairOverlay()
    }

    private fun togglePanel() {
        panelExpanded = !panelExpanded
        if (panelExpanded) showPanel() else hidePanel()
    }

    private fun showPanel() {
        if (panelView != null) return
        val accent = currentMode.accentHex
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16f), dp(14f), dp(16f), dp(14f))
            background = GradientDrawable().apply {
                setColor(0xEB0B0F18.toInt())
                cornerRadius = dp(20f).toFloat()
                setStroke(dp(1.5f), accent)
            }
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "KNOX CORE HUD"
            setTextColor(accent)
            textSize = 13f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val closeBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding(dp(14f), dp(4f), dp(4f), dp(4f))
            setOnClickListener { togglePanel() }
        }
        header.addView(title)
        header.addView(closeBtn)
        container.addView(header)

        val stats = TextView(this).apply {
            setTextColor(0xFFF3F6FC.toInt())
            textSize = 12f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            setPadding(0, dp(10f), 0, dp(10f))
        }
        statsTextView = stats
        container.addView(stats)

        // Mode switcher row
        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(10f))
        }
        listOf(HudMode.ECO, HudMode.BALANCE, HudMode.RISE).forEach { mode ->
            val btn = createChip(mode.label.uppercase(Locale.ROOT), mode.accentHex) {
                serviceScope.launch { repository.setHudMode(mode) }
            }
            modeRow.addView(
                btn,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(dp(3f), 0, dp(3f), 0)
                }
            )
        }
        container.addView(modeRow)

        // Action toggles row
        val actionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val chBtn = createChip("Crosshair", 0xFF232E42.toInt()) {
            serviceScope.launch {
                repository.saveCrosshair(currentCrosshair.copy(enabled = !currentCrosshair.enabled))
            }
        }
        crosshairToggleBtn = chBtn

        val dndBtn = createChip("DND", 0xFF232E42.toInt()) {
            val current = telemetryMonitor.readTelemetry(measuredFps).isDndEnabled
            telemetryMonitor.toggleDnd(!current)
            updateLiveStats()
        }
        dndToggleBtn = dndBtn

        val stopBtn = createChip("STOP", 0xFF780C1B.toInt()) { stopSelf() }

        listOf(chBtn, dndBtn, stopBtn).forEach { b ->
            actionRow.addView(
                b,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(dp(3f), 0, dp(3f), 0)
                }
            )
        }
        container.addView(actionRow)

        val panelParams = WindowManager.LayoutParams(
            dp(290f),
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
            y = dp(72f)
        }

        panelView = container
        runCatching { windowManager.addView(container, panelParams) }
        updateLiveStats()
    }

    private fun hidePanel() {
        panelView?.let { runCatching { windowManager.removeView(it) } }
        panelView = null
        statsTextView = null
        crosshairToggleBtn = null
        dndToggleBtn = null
    }

    private fun updateCrosshairOverlay() {
        if (!currentCrosshair.enabled) {
            crosshairView?.let { runCatching { windowManager.removeView(it) } }
            crosshairView = null
            return
        }
        val existing = crosshairView as? OverlayCrosshairCanvasView
        if (existing != null) {
            existing.config = currentCrosshair
            existing.invalidate()
            return
        }

        val view = OverlayCrosshairCanvasView(this, currentCrosshair)
        val sizePx = dp(84f)
        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
        }
        crosshairView = view
        runCatching { windowManager.addView(view, params) }
    }

    private fun applyModeAccentToBubble() {
        bubbleLabelView?.background = createPillBackground(currentMode.accentHex)
    }

    private fun updateLiveStats() {
        val t = telemetryMonitor.readTelemetry(measuredFps)
        bubbleLabelView?.text = "KNOX\n${t.fps}"
        statsTextView?.text = String.format(
            Locale.getDefault(),
            "BAT %d%%  •  %.1f°C  •  %d FPS\nRAM %.1f / %.1f GB  •  %d Hz",
            t.batteryPercent,
            t.temperatureC,
            t.fps,
            t.usedRamGb,
            t.totalRamGb,
            t.refreshRateHz,
        )
        crosshairToggleBtn?.text = if (currentCrosshair.enabled) "Aim: ON" else "Aim: OFF"
        dndToggleBtn?.text = if (t.isDndEnabled) "DND: ON" else "DND: OFF"
    }

    private fun createPillBackground(accentHex: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(0xD80A0E17.toInt())
            cornerRadius = dp(18f).toFloat()
            setStroke(dp(1.5f), accentHex)
        }

    private fun createChip(text: String, bgColor: Int, onClick: () -> Unit): TextView =
        TextView(this).apply {
            this.text = text
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(8f), dp(10f), dp(8f), dp(10f))
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = dp(10f).toFloat()
            }
            setOnClickListener { onClick() }
        }

    private fun removeAllOverlays() {
        hidePanel()
        bubbleView?.let { runCatching { windowManager.removeView(it) } }
        bubbleView = null
        crosshairView?.let { runCatching { windowManager.removeView(it) } }
        crosshairView = null
    }

    private class OverlayCrosshairCanvasView(
        context: Context,
        var config: CrosshairConfig,
    ) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val density = resources.displayMetrics.density
            val half = (config.sizeDp * density) / 2f
            val stroke = (config.thicknessDp * density).coerceAtLeast(1.5f)
            val gap = config.gapDp * density
            val alphaInt = (config.opacity.coerceIn(0.2f, 1f) * 255).toInt()
            val baseColor = config.colorHex.toInt()
            val drawColor = Color.argb(
                alphaInt,
                Color.red(baseColor),
                Color.green(baseColor),
                Color.blue(baseColor),
            )

            paint.color = drawColor
            paint.strokeWidth = stroke
            paint.strokeCap = Paint.Cap.ROUND
            paint.style = Paint.Style.STROKE

            when (config.style) {
                CrosshairStyle.DOT -> {
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(cx, cy, stroke * 1.9f, paint)
                }
                CrosshairStyle.CROSS -> {
                    canvas.drawLine(cx - half, cy, cx - gap, cy, paint)
                    canvas.drawLine(cx + gap, cy, cx + half, cy, paint)
                    canvas.drawLine(cx, cy - half, cx, cy - gap, paint)
                    canvas.drawLine(cx, cy + gap, cx, cy + half, paint)
                }
                CrosshairStyle.CIRCLE_DOT -> {
                    canvas.drawCircle(cx, cy, half * 0.72f, paint)
                    canvas.drawLine(cx - half, cy, cx - gap, cy, paint)
                    canvas.drawLine(cx + gap, cy, cx + half, cy, paint)
                    canvas.drawLine(cx, cy - half, cx, cy - gap, paint)
                    canvas.drawLine(cx, cy + gap, cx, cy + half, paint)
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(cx, cy, stroke * 1.1f, paint)
                }
                CrosshairStyle.BRACKET -> {
                    val r = half * 0.85f
                    val rect = RectF(cx - r, cy - r, cx + r, cy + r)
                    canvas.drawArc(rect, 140f, 80f, false, paint)
                    canvas.drawArc(rect, -40f, 80f, false, paint)
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(cx, cy, stroke * 1.1f, paint)
                }
                CrosshairStyle.T_SHAPE -> {
                    canvas.drawLine(cx - half, cy, cx - gap, cy, paint)
                    canvas.drawLine(cx + gap, cy, cx + half, cy, paint)
                    canvas.drawLine(cx, cy + gap, cx, cy + half, paint)
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(cx, cy, stroke, paint)
                }
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "knox_core_hud_overlay"
        private const val NOTIFICATION_ID = 4201
        const val ACTION_STOP = "com.example.overlay.STOP_HUD"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context): Boolean {
            if (!Settings.canDrawOverlays(context)) return false
            val intent = Intent(context, KnoxHudOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            return true
        }

        fun stop(context: Context) {
            if (_isRunning.value) {
                context.stopService(Intent(context, KnoxHudOverlayService::class.java))
            }
        }
    }
}
