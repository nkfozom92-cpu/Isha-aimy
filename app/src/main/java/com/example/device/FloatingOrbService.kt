package com.example.device

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Draggable futuristic ISHA floating bubble overlay displayed over the phone's home screen
 * and other apps. Never runs an always-listening background mic — tapping triggers quick
 * actions (Speak, Read Screen, Chat, Close) via MainActivity or Accessibility.
 */
class FloatingOrbService : Service() {

    private var windowManager: WindowManager? = null
    private var rootContainer: LinearLayout? = null
    private var menuContainer: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var isMenuOpen = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        if (canDrawOverlay(this)) {
            createOverlayView()
            _isRunning.value = true
        } else {
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        removeOverlayView()
        _isRunning.value = false
        super.onDestroy()
    }

    private fun startAsForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.floating_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.floating_notification_text)
                setShowBadge(false)
            }
            manager?.createNotificationChannel(channel)
        }

        val openIntent = PendingIntent.getActivity(
            this,
            101,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            102,
            Intent(this, FloatingOrbService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.floating_notification_title))
            .setContentText(getString(R.string.floating_notification_text))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.floating_action_stop), stopIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createOverlayView() {
        windowManager = getSystemService(WindowManager::class.java)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(240)
        }
        params = lp

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        // Floating ISHA neon circular button
        val orbSize = dp(58)
        val orbButton = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(orbSize, orbSize)
            elevation = dp(10).toFloat()
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#FF0A1433"),
                    Color.parseColor("#FF050814")
                )
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2), Color.parseColor("#FF00E5FF"))
            }
            contentDescription = getString(R.string.floating_orb_desc)
        }

        val innerGlowRing = View(this).apply {
            layoutParams = FrameLayout.LayoutParams(dp(44), dp(44), Gravity.CENTER)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2), Color.parseColor("#CC9B5CFF"))
                setColor(Color.parseColor("#2200E5FF"))
            }
        }

        val orbIcon = ImageView(this).apply {
            layoutParams = FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER)
            setImageResource(android.R.drawable.ic_btn_speak_now)
            setColorFilter(Color.parseColor("#FF00E5FF"))
            contentDescription = getString(R.string.floating_orb_desc)
        }

        orbButton.addView(innerGlowRing)
        orbButton.addView(orbIcon)

        // Expandable compact quick-action menu
        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#E60B1228"))
                setStroke(dp(1), Color.parseColor("#6600E5FF"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
            }
        }

        menu.addView(createMenuButton(getString(R.string.floating_action_voice), "#FF00E5FF") {
            toggleMenu(false)
            launchMain(EXTRA_START_VOICE)
        })
        menu.addView(createMenuButton(getString(R.string.floating_action_read_screen), "#FFB388FF") {
            toggleMenu(false)
            launchMain(EXTRA_READ_SCREEN)
        })
        menu.addView(createMenuButton(getString(R.string.floating_action_chat), "#FFF1F6FF") {
            toggleMenu(false)
            launchMain(EXTRA_OPEN_CHAT)
        })
        menu.addView(createMenuButton(getString(R.string.floating_action_stop), "#FFFF5A7A") {
            stopSelf()
        })

        menuContainer = menu
        container.addView(orbButton)
        container.addView(menu)

        // Drag + tap listener
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        orbButton.setOnTouchListener { _, event ->
            val currentParams = params ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = currentParams.x
                    initialY = currentParams.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) {
                        moved = true
                    }
                    if (moved) {
                        currentParams.x = (initialX + dx).coerceAtLeast(0)
                        currentParams.y = (initialY + dy).coerceAtLeast(dp(24))
                        runCatching { windowManager?.updateViewLayout(container, currentParams) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        toggleMenu(!isMenuOpen)
                    } else {
                        // Snap smoothly to nearest left/right edge
                        val displayWidth = resources.displayMetrics.widthPixels
                        val mid = displayWidth / 2
                        currentParams.x = if (currentParams.x + orbSize / 2 < mid) {
                            dp(12)
                        } else {
                            (displayWidth - orbSize - dp(12)).coerceAtLeast(0)
                        }
                        runCatching { windowManager?.updateViewLayout(container, currentParams) }
                    }
                    true
                }
                else -> false
            }
        }

        rootContainer = container
        runCatching {
            windowManager?.addView(container, lp)
        }.onFailure {
            stopSelf()
        }
    }

    private fun createMenuButton(label: String, hexColor: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor(hexColor))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            minHeight = dp(40)
            minWidth = dp(128)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener { onClick() }
        }
    }

    private fun toggleMenu(open: Boolean) {
        isMenuOpen = open
        menuContainer?.visibility = if (open) View.VISIBLE else View.GONE
        val container = rootContainer ?: return
        val lp = params ?: return
        runCatching { windowManager?.updateViewLayout(container, lp) }
    }

    private fun launchMain(extraKey: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(extraKey, true)
        }
        startActivity(intent)
    }

    private fun removeOverlayView() {
        rootContainer?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        rootContainer = null
        menuContainer = null
        params = null
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    companion object {
        const val ACTION_STOP = "com.example.action.STOP_FLOATING_ORB"
        const val EXTRA_START_VOICE = "extra_start_voice"
        const val EXTRA_OPEN_CHAT = "extra_open_chat"
        const val EXTRA_READ_SCREEN = "extra_read_screen"

        private const val CHANNEL_ID = "isha_floating_orb_channel"
        private const val NOTIFICATION_ID = 4102

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun canDrawOverlay(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Settings.canDrawOverlays(context)
            } else {
                true
            }
        }

        fun start(context: Context) {
            val intent = Intent(context, FloatingOrbService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingOrbService::class.java))
        }
    }
}
