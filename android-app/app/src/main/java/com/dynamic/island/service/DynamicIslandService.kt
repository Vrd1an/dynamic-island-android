package com.dynamic.island.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.dynamic.island.R
import com.dynamic.island.engine.HitboxCollisionEngine
import com.dynamic.island.engine.SpringPhysicsAnimator
import com.dynamic.island.model.IslandScenarioData
import com.dynamic.island.model.ScenarioType
import com.dynamic.island.receiver.BatteryReceiver
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DynamicIslandService : Service() {

    companion object {
        const val ACTION_TRIGGER_SCENARIO = "com.dynamic.island.TRIGGER_SCENARIO"
        const val EXTRA_SCENARIO = "extra_scenario"
        const val ACTION_UPDATE_CALIBRATION = "com.dynamic.island.UPDATE_CALIBRATION"
        const val EXTRA_OFFSET_Y = "extra_offset_y"
        const val EXTRA_WIDTH = "extra_width"
        const val EXTRA_HEIGHT = "extra_height"
    }

    private lateinit var windowManager: WindowManager
    private val collisionEngine = HitboxCollisionEngine()
    private val springAnimator = SpringPhysicsAnimator()

    // Views
    private var statusBarView: View? = null
    private var islandView: View? = null

    // Status Bar Elements
    private var tvStatusTime: TextView? = null
    private var hitboxClock: FrameLayout? = null
    private var hitboxSignal: FrameLayout? = null
    private var hitboxWifi: FrameLayout? = null
    private var hitboxBattery: FrameLayout? = null
    private var tvBatteryPercent: TextView? = null

    // Island Elements
    private var dynamicIslandPill: FrameLayout? = null
    private var compactView: LinearLayout? = null
    private var expandedCardView: LinearLayout? = null
    private var slotLeading: FrameLayout? = null
    private var ivLeadingIcon: ImageView? = null
    private var slotTrailing: FrameLayout? = null
    private var layoutVisualizer: LinearLayout? = null
    private var tvTrailingText: TextView? = null
    private var islandSecondaryBubble: FrameLayout? = null

    // Expanded Elements
    private var tvExpandedTitle: TextView? = null
    private var tvExpandedSubtitle: TextView? = null
    private var btnPlayPause: ImageView? = null

    // State
    private var currentScenario = IslandScenarioData(ScenarioType.IDLE)
    private var isExpanded = false
    private var isPlayingMusic = true
    private var currentPillWidthPx = 0
    private var currentPillHeightPx = 0
    private var offsetYPx = 0

    private val mainHandler = Handler(Looper.getMainLooper())
    private var batteryReceiver: BatteryReceiver? = null
    private var vibrator: Vibrator? = null

    // Clock update runnable
    private val clockRunnable = object : Runnable {
        override fun run() {
            updateClock()
            mainHandler.postDelayed(this, 1000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        initVibrator()
        startForegroundNotification()

        setupViews()
        registerReceivers()
        startClock()
    }

    private fun initVibrator() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    private fun playHapticClick() {
        vibrator?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                it.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else {
                @Suppress("DEPRECATION")
                it.vibrate(25L)
            }
        }
    }

    private fun startForegroundNotification() {
        val channelId = "dynamic_island_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Dynamic Island Active Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Dynamic Island Pro")
            .setContentText("Overlay dan Hitbox Collision aktif di atas layar")
            .setSmallIcon(R.drawable.ic_music_note)
            .setOngoing(true)
            .build()

        startForeground(1001, notification)
    }

    @SuppressLint("InflateParams")
    private fun setupViews() {
        val inflater = LayoutInflater.from(this)

        // 1. Setup Status Bar Overlay (Full Width Layer)
        statusBarView = inflater.inflate(R.layout.overlay_status_bar, null)
        tvStatusTime = statusBarView?.findViewById(R.id.tvStatusTime)
        hitboxClock = statusBarView?.findViewById(R.id.hitboxClock)
        hitboxSignal = statusBarView?.findViewById(R.id.hitboxSignal)
        hitboxWifi = statusBarView?.findViewById(R.id.hitboxWifi)
        hitboxBattery = statusBarView?.findViewById(R.id.hitboxBattery)
        tvBatteryPercent = statusBarView?.findViewById(R.id.tvBatteryPercent)

        val statusParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            dpToPx(48),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
        }
        windowManager.addView(statusBarView, statusParams)

        // 2. Setup Dynamic Island Overlay (Interactive Pill)
        islandView = inflater.inflate(R.layout.overlay_dynamic_island, null)
        dynamicIslandPill = islandView?.findViewById(R.id.dynamicIslandPill)
        compactView = islandView?.findViewById(R.id.compactView)
        expandedCardView = islandView?.findViewById(R.id.expandedCardView)
        slotLeading = islandView?.findViewById(R.id.slotLeading)
        ivLeadingIcon = islandView?.findViewById(R.id.ivLeadingIcon)
        slotTrailing = islandView?.findViewById(R.id.slotTrailing)
        layoutVisualizer = islandView?.findViewById(R.id.layoutVisualizer)
        tvTrailingText = islandView?.findViewById(R.id.tvTrailingText)
        islandSecondaryBubble = islandView?.findViewById(R.id.islandSecondaryBubble)

        tvExpandedTitle = islandView?.findViewById(R.id.tvExpandedTitle)
        tvExpandedSubtitle = islandView?.findViewById(R.id.tvExpandedSubtitle)
        btnPlayPause = islandView?.findViewById(R.id.btnPlayPause)

        // Default dimensions
        offsetYPx = dpToPx(11)
        currentPillWidthPx = dpToPx(124)
        currentPillHeightPx = dpToPx(36)

        dynamicIslandPill?.layoutParams?.width = currentPillWidthPx
        dynamicIslandPill?.layoutParams?.height = currentPillHeightPx

        val islandParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = offsetYPx
        }
        windowManager.addView(islandView, islandParams)

        setupGestures()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupGestures() {
        val pill = dynamicIslandPill ?: return

        pill.setOnClickListener {
            playHapticClick()
            springAnimator.performSqueezePop(pill)
            // Tap toggles expand or launches app
            if (currentScenario.type != ScenarioType.IDLE) {
                toggleExpand()
            }
        }

        pill.setOnLongClickListener {
            playHapticClick()
            if (currentScenario.type != ScenarioType.IDLE && !isExpanded) {
                toggleExpand()
            }
            true
        }

        btnPlayPause?.setOnClickListener {
            playHapticClick()
            isPlayingMusic = !isPlayingMusic
            btnPlayPause?.setImageResource(if (isPlayingMusic) R.drawable.ic_pause else R.drawable.ic_play)
        }
    }

    private fun toggleExpand() {
        isExpanded = !isExpanded
        if (isExpanded) {
            // Expand to Card
            val targetWidth = dpToPx(360)
            val targetHeight = dpToPx(180)
            compactView?.visibility = View.GONE
            expandedCardView?.visibility = View.VISIBLE
            expandedCardView?.alpha = 0f
            expandedCardView?.animate()?.alpha(1f)?.setDuration(200)?.start()

            animateIslandDimensions(targetWidth, targetHeight)
        } else {
            // Collapse to Compact
            expandedCardView?.visibility = View.GONE
            compactView?.visibility = View.VISIBLE

            val targetWidth = dpToPx(currentScenario.compactWidthDp)
            val targetHeight = dpToPx(36)
            animateIslandDimensions(targetWidth, targetHeight)
        }
    }

    private fun animateIslandDimensions(targetWidth: Int, targetHeight: Int) {
        val pill = dynamicIslandPill ?: return

        springAnimator.animateMorph(
            targetView = pill,
            toWidthPx = targetWidth,
            toHeightPx = targetHeight,
            durationMs = 380L,
            onUpdateFrame = { width ->
                currentPillWidthPx = width
                // Evaluate collisions on each frame!
                evaluateHitboxCollisions()
            }
        )
    }

    private fun evaluateHitboxCollisions() {
        val pill = dynamicIslandPill ?: return
        val result = collisionEngine.evaluateCollision(
            islandView = pill,
            clockView = hitboxClock,
            signalView = hitboxSignal,
            wifiView = hitboxWifi,
            batteryView = hitboxBattery,
            cushionPx = dpToPx(6),
            isSplitActive = currentScenario.type == ScenarioType.SPLIT,
            splitBubbleWidthPx = dpToPx(42)
        )

        // Apply smooth fade reactions to colliding status bar icons
        collisionEngine.applyCollisionAnimations(hitboxClock, result.isClockCollided)
        collisionEngine.applyCollisionAnimations(hitboxSignal, result.isSignalCollided)
        collisionEngine.applyCollisionAnimations(hitboxWifi, result.isWifiCollided)
        collisionEngine.applyCollisionAnimations(hitboxBattery, result.isBatteryCollided)
    }

    fun applyScenario(scenario: IslandScenarioData) {
        currentScenario = scenario
        isExpanded = false
        playHapticClick()

        // Reset views
        compactView?.visibility = View.VISIBLE
        expandedCardView?.visibility = View.GONE
        ivLeadingIcon?.visibility = View.GONE
        layoutVisualizer?.visibility = View.GONE
        tvTrailingText?.visibility = View.GONE
        islandSecondaryBubble?.visibility = View.GONE

        when (scenario.type) {
            ScenarioType.IDLE -> {
                animateIslandDimensions(dpToPx(124), dpToPx(36))
            }
            ScenarioType.MUSIC -> {
                ivLeadingIcon?.visibility = View.VISIBLE
                ivLeadingIcon?.setImageResource(R.drawable.ic_music_note)
                layoutVisualizer?.visibility = View.VISIBLE
                tvExpandedTitle?.text = scenario.title.ifEmpty { "Blinding Lights" }
                tvExpandedSubtitle?.text = scenario.subtitle.ifEmpty { "The Weeknd" }
                animateIslandDimensions(dpToPx(215), dpToPx(36))
            }
            ScenarioType.CALL -> {
                ivLeadingIcon?.visibility = View.VISIBLE
                ivLeadingIcon?.setImageResource(R.drawable.ic_call)
                tvTrailingText?.visibility = View.VISIBLE
                tvTrailingText?.text = "01:24"
                tvTrailingText?.setTextColor(getColor(R.color.ios_green))
                tvExpandedTitle?.text = scenario.title.ifEmpty { "Panggilan Masuk" }
                tvExpandedSubtitle?.text = scenario.subtitle.ifEmpty { "Ibu • Seluler" }
                animateIslandDimensions(dpToPx(190), dpToPx(36))
            }
            ScenarioType.TIMER -> {
                ivLeadingIcon?.visibility = View.VISIBLE
                ivLeadingIcon?.setImageResource(R.drawable.ic_timer)
                tvTrailingText?.visibility = View.VISIBLE
                tvTrailingText?.text = "04:59"
                tvTrailingText?.setTextColor(getColor(R.color.ios_orange))
                animateIslandDimensions(dpToPx(180), dpToPx(36))
            }
            ScenarioType.CHARGING -> {
                ivLeadingIcon?.visibility = View.VISIBLE
                ivLeadingIcon?.setImageResource(R.drawable.ic_charging)
                tvTrailingText?.visibility = View.VISIBLE
                tvTrailingText?.text = "Charging 85%"
                tvTrailingText?.setTextColor(getColor(R.color.ios_green))
                animateIslandDimensions(dpToPx(210), dpToPx(36))
            }
            ScenarioType.SPLIT -> {
                ivLeadingIcon?.visibility = View.VISIBLE
                ivLeadingIcon?.setImageResource(R.drawable.ic_music_note)
                layoutVisualizer?.visibility = View.VISIBLE
                islandSecondaryBubble?.visibility = View.VISIBLE
                animateIslandDimensions(dpToPx(160), dpToPx(36))
            }
        }
    }

    private fun registerReceivers() {
        // Battery Receiver
        batteryReceiver = BatteryReceiver(
            onBatteryStatusChanged = { percent, isCharging ->
                tvBatteryPercent?.text = "$percent%"
            },
            onPowerConnected = {
                applyScenario(IslandScenarioData(ScenarioType.CHARGING))
                mainHandler.postDelayed({
                    if (currentScenario.type == ScenarioType.CHARGING) {
                        applyScenario(IslandScenarioData(ScenarioType.IDLE))
                    }
                }, 4000)
            }
        )
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
        }
        ContextCompat.registerReceiver(
            this,
            batteryReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )

        // Internal Broadcast Receiver for Scenario triggers and Calibration updates
        val cmdFilter = IntentFilter().apply {
            addAction(ACTION_TRIGGER_SCENARIO)
            addAction(ACTION_UPDATE_CALIBRATION)
            addAction(IslandNotificationListener.ACTION_NOTIFICATION_RECEIVED)
        }
        ContextCompat.registerReceiver(
            this,
            commandReceiver,
            cmdFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private val commandReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return

            when (intent.action) {
                ACTION_TRIGGER_SCENARIO -> {
                    val sceneName = intent.getStringExtra(EXTRA_SCENARIO) ?: "idle"
                    val scenario = when (sceneName.lowercase()) {
                        "music" -> IslandScenarioData(ScenarioType.MUSIC)
                        "call" -> IslandScenarioData(ScenarioType.CALL)
                        "timer" -> IslandScenarioData(ScenarioType.TIMER)
                        "charging" -> IslandScenarioData(ScenarioType.CHARGING)
                        "split" -> IslandScenarioData(ScenarioType.SPLIT)
                        else -> IslandScenarioData(ScenarioType.IDLE)
                    }
                    applyScenario(scenario)
                }
                ACTION_UPDATE_CALIBRATION -> {
                    val offsetY = intent.getIntExtra(EXTRA_OFFSET_Y, -1)
                    val width = intent.getIntExtra(EXTRA_WIDTH, -1)
                    val height = intent.getIntExtra(EXTRA_HEIGHT, -1)

                    if (offsetY >= 0) {
                        offsetYPx = dpToPx(offsetY)
                        val params = islandView?.layoutParams as? WindowManager.LayoutParams
                        params?.y = offsetYPx
                        params?.let { windowManager.updateViewLayout(islandView, it) }
                    }
                    if (width > 0 && height > 0) {
                        animateIslandDimensions(dpToPx(width), dpToPx(height))
                    }
                }
                IslandNotificationListener.ACTION_NOTIFICATION_RECEIVED -> {
                    val title = intent.getStringExtra(IslandNotificationListener.EXTRA_TITLE) ?: ""
                    val text = intent.getStringExtra(IslandNotificationListener.EXTRA_TEXT) ?: ""
                    applyScenario(
                        IslandScenarioData(
                            type = ScenarioType.CALL,
                            title = title,
                            subtitle = text
                        )
                    )
                }
            }
        }
    }

    private fun startClock() {
        mainHandler.post(clockRunnable)
    }

    private fun updateClock() {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        tvStatusTime?.text = sdf.format(Date())
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    override fun onDestroy() {
        super.onDestroy()
        mainHandler.removeCallbacks(clockRunnable)
        try {
            unregisterReceiver(batteryReceiver)
            unregisterReceiver(commandReceiver)
        } catch (e: Exception) {}

        statusBarView?.let { windowManager.removeView(it) }
        islandView?.let { windowManager.removeView(it) }
    }
}
