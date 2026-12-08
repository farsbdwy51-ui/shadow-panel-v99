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
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.res.ResourcesCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppLanguage
import com.example.data.SensitivityField
import com.example.data.ShadowPanelState
import com.example.data.ShadowRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var repository: ShadowRepository
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var bubbleView: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null

    private var panelView: View? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private var reticleView: View? = null
    private var reticleParams: WindowManager.LayoutParams? = null

    private var isPanelExpanded = false
    private var currentState: ShadowPanelState = ShadowPanelState()

    // Live UI references inside panel for instant updates without tearing down scroll state
    private var panelTitleView: TextView? = null
    private var profileNameView: TextView? = null
    private var reticleToggleView: TextView? = null
    private val fieldValueViews = mutableMapOf<SensitivityField, TextView>()
    private val fieldTitleViews = mutableMapOf<SensitivityField, TextView>()
    private var openAppBtnView: TextView? = null
    private var stopServiceBtnView: TextView? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        repository = ShadowRepository.getInstance(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopOverlayGracefully()
                return START_NOT_STICKY
            }
            ACTION_RESET_POSITION -> {
                serviceScope.launch {
                    repository.resetOverlayPositions()
                }
                applyResetPositionsToWindows()
                return START_STICKY
            }
            ACTION_TOGGLE_EXPAND -> {
                toggleExpandedPanel()
                return START_STICKY
            }
        }

        if (!Settings.canDrawOverlays(this)) {
            OverlayStateHolder.setRunning(false)
            stopSelf()
            return START_NOT_STICKY
        }

        startAsForeground()
        OverlayStateHolder.setRunning(true)

        if (bubbleView == null) {
            attachBubbleView()
            observeRepositoryState()
        }

        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        clampWindowPositionsToScreen()
        if (isPanelExpanded) {
            panelView?.let { view ->
                panelParams?.let { params ->
                    val maxW = calculatePanelWidthPx()
                    params.width = maxW
                    updateViewLayoutSafe(view, params)
                }
            }
        }
    }

    override fun onDestroy() {
        removeAllOverlayViews()
        OverlayStateHolder.setRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startAsForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, OverlayService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.overlay_notif_title))
            .setContentText(getString(R.string.overlay_notif_body))
            .setContentIntent(openPending)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.overlay_notif_open), openPending)
            .addAction(0, getString(R.string.overlay_notif_stop), stopPending)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.overlay_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun observeRepositoryState() {
        serviceScope.launch {
            repository.stateFlow.collectLatest { state ->
                currentState = state
                applyStateToViews(state)
            }
        }
    }

    private fun applyStateToViews(state: ShadowPanelState) {
        val alpha = state.overlayConfig.opacityPercent / 100f
        bubbleView?.alpha = alpha
        panelView?.alpha = alpha

        if (!isPanelExpanded) {
            bubbleParams?.let { params ->
                params.x = state.overlayConfig.bubbleX
                params.y = state.overlayConfig.bubbleY
                bubbleView?.let { updateViewLayoutSafe(it, params) }
            }
        } else {
            panelParams?.let { params ->
                params.x = state.overlayConfig.panelX
                params.y = state.overlayConfig.panelY
                panelView?.let { updateViewLayoutSafe(it, params) }
            }
        }

        updatePanelContent(state)
        syncReticleGuide(state.overlayConfig.showCrosshairGuide)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachBubbleView() {
        val sizePx = dp(58)
        val container = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#EE0A0A0E"))
                setStroke(dp(2), Color.parseColor("#FF173A"))
            }
            elevation = dp(10).toFloat()
            val pad = dp(6)
            setPadding(pad, pad, pad, pad)
        }

        val icon = ImageView(this).apply {
            setImageResource(R.drawable.shadow_panel_icon_1796755279242)
            scaleType = ImageView.ScaleType.CENTER_CROP
            clipToOutline = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#080B12"))
            }
            contentDescription = getString(R.string.app_name)
        }
        container.addView(
            icon,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        val params = createBaseOverlayParams(
            width = sizePx,
            height = sizePx,
            x = currentState.overlayConfig.bubbleX,
            y = currentState.overlayConfig.bubbleY
        )

        var initialX = 0
        var initialY = 0
        var touchStartX = 0f
        var touchStartY = 0f
        var isDragging = false
        val touchSlop = dp(6)

        container.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchStartX).roundToInt()
                    val dy = (event.rawY - touchStartY).roundToInt()
                    if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        isDragging = true
                    }
                    if (isDragging) {
                        val metrics = resources.displayMetrics
                        params.x = (initialX + dx).coerceIn(0, (metrics.widthPixels - sizePx).coerceAtLeast(0))
                        params.y = (initialY + dy).coerceIn(0, (metrics.heightPixels - sizePx).coerceAtLeast(0))
                        updateViewLayoutSafe(container, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging) {
                        toggleExpandedPanel()
                    } else {
                        val savedX = params.x
                        val savedY = params.y
                        serviceScope.launch {
                            repository.updateOverlayConfig { it.copy(bubbleX = savedX, bubbleY = savedY) }
                        }
                    }
                    true
                }
                else -> false
            }
        }

        bubbleView = container
        bubbleParams = params
        addViewSafe(container, params)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachPanelView() {
        val cairoTypeface = runCatching { ResourcesCompat.getFont(this, R.font.cairo) }.getOrNull()
        val orbitronTypeface = runCatching { ResourcesCompat.getFont(this, R.font.orbitron) }.getOrNull()
        val monoTypeface = runCatching { ResourcesCompat.getFont(this, R.font.jetbrains_mono) }.getOrNull()

        val panelWidth = calculatePanelWidthPx()
        val maxScrollHeight = (resources.displayMetrics.heightPixels * 0.52f).roundToInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#F20B0C11"))
                setStroke(dp(1), Color.parseColor("#FF173A"))
            }
            elevation = dp(14).toFloat()
            val p = dp(12)
            setPadding(p, dp(10), p, p)
        }

        val params = createBaseOverlayParams(
            width = panelWidth,
            height = WindowManager.LayoutParams.WRAP_CONTENT,
            x = currentState.overlayConfig.panelX,
            y = currentState.overlayConfig.panelY
        )

        // Draggable Header Row
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(2), dp(2), dp(8))
        }

        val badgeIcon = ImageView(this).apply {
            setImageResource(R.drawable.shadow_panel_icon_1796755279242)
            scaleType = ImageView.ScaleType.CENTER_CROP
            clipToOutline = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(1), Color.parseColor("#FF173A"))
            }
        }
        headerRow.addView(badgeIcon, LinearLayout.LayoutParams(dp(28), dp(28)))

        val titleView = TextView(this).apply {
            text = "SHADOW V99"
            setTextColor(Color.parseColor("#F5F6FA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = orbitronTypeface ?: Typeface.DEFAULT_BOLD
            setPadding(dp(8), 0, dp(8), 0)
        }
        panelTitleView = titleView
        headerRow.addView(titleView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val minimizeBtn = createHeaderButton("—", "#1D202C", "#F5F6FA") {
            collapseToBubble()
        }
        headerRow.addView(minimizeBtn, LinearLayout.LayoutParams(dp(34), dp(30)).apply {
            marginEnd = dp(6)
        })

        val closeBtn = createHeaderButton("✕", "#6B0018", "#FF4562") {
            stopOverlayGracefully()
        }
        headerRow.addView(closeBtn, LinearLayout.LayoutParams(dp(34), dp(30)))

        // Drag gesture on Header
        var initX = 0
        var initY = 0
        var startRawX = 0f
        var startRawY = 0f
        headerRow.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initX = params.x
                    initY = params.y
                    startRawX = event.rawX
                    startRawY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val metrics = resources.displayMetrics
                    val dx = (event.rawX - startRawX).roundToInt()
                    val dy = (event.rawY - startRawY).roundToInt()
                    params.x = (initX + dx).coerceIn(0, (metrics.widthPixels - panelWidth).coerceAtLeast(0))
                    params.y = (initY + dy).coerceIn(0, (metrics.heightPixels - dp(120)).coerceAtLeast(0))
                    updateViewLayoutSafe(root, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val savedX = params.x
                    val savedY = params.y
                    serviceScope.launch {
                        repository.updateOverlayConfig { it.copy(panelX = savedX, panelY = savedY) }
                    }
                    true
                }
                else -> false
            }
        }
        root.addView(headerRow)

        // Divider
        root.addView(View(this).apply {
            setBackgroundColor(Color.parseColor("#33FF173A"))
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply {
            bottomMargin = dp(8)
        })

        // Active Profile Switcher Bar
        val profileRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#161822"))
                setStroke(dp(1), Color.parseColor("#2A2E40"))
            }
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }

        val prevProfileBtn = createHeaderButton("◀", "#232635", "#FF4562") {
            cycleProfile(-1)
        }
        val profileTitle = TextView(this).apply {
            setTextColor(Color.parseColor("#F5F6FA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = cairoTypeface ?: Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            maxLines = 1
        }
        profileNameView = profileTitle
        val nextProfileBtn = createHeaderButton("▶", "#232635", "#FF4562") {
            cycleProfile(1)
        }

        profileRow.addView(prevProfileBtn, LinearLayout.LayoutParams(dp(30), dp(28)))
        profileRow.addView(profileTitle, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        profileRow.addView(nextProfileBtn, LinearLayout.LayoutParams(dp(30), dp(28)))
        root.addView(profileRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8)
        })

        // Scrollable Sensitivity Controls
        val scrollView = ScrollView(this).apply {
            isVerticalScrollBarEnabled = true
        }
        val fieldsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        fieldValueViews.clear()
        fieldTitleViews.clear()
        val overlayFields = listOf(
            SensitivityField.GENERAL,
            SensitivityField.RED_DOT,
            SensitivityField.SCOPE_2X,
            SensitivityField.SCOPE_4X,
            SensitivityField.SNIPER_SCOPE,
            SensitivityField.FREE_LOOK
        )

        overlayFields.forEach { field ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = GradientDrawable().apply {
                    cornerRadius = dp(10).toFloat()
                    setColor(Color.parseColor("#13141C"))
                }
                setPadding(dp(8), dp(6), dp(8), dp(6))
            }

            val label = TextView(this).apply {
                setTextColor(Color.parseColor("#B5BACB"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                typeface = cairoTypeface ?: Typeface.DEFAULT
            }
            fieldTitleViews[field] = label

            val minusBtn = createHeaderButton("-", "#222534", "#F5F6FA") {
                adjustField(field, -2)
            }

            val valueText = TextView(this).apply {
                setTextColor(Color.parseColor("#FF4562"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = monoTypeface ?: Typeface.MONOSPACE
                gravity = Gravity.CENTER
            }
            fieldValueViews[field] = valueText

            val plusBtn = createHeaderButton("+", "#3A0816", "#FF4562") {
                adjustField(field, 2)
            }

            row.addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(minusBtn, LinearLayout.LayoutParams(dp(28), dp(28)))
            row.addView(valueText, LinearLayout.LayoutParams(dp(38), ViewGroup.LayoutParams.WRAP_CONTENT))
            row.addView(plusBtn, LinearLayout.LayoutParams(dp(28), dp(28)))

            fieldsContainer.addView(
                row,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(5)
                }
            )
        }
        scrollView.addView(fieldsContainer)
        root.addView(scrollView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, maxScrollHeight).apply {
            bottomMargin = dp(8)
        })

        // Crosshair Guide Toggle + Bottom Action Row
        val reticleBtn = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = cairoTypeface ?: Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(7), dp(8), dp(7))
            setOnClickListener {
                serviceScope.launch {
                    repository.updateOverlayConfig {
                        it.copy(showCrosshairGuide = !it.showCrosshairGuide)
                    }
                }
            }
        }
        reticleToggleView = reticleBtn
        root.addView(reticleBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(8)
        })

        val bottomActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val openBtn = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#F5F6FA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = cairoTypeface ?: Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#1D202C"))
                setStroke(dp(1), Color.parseColor("#32374C"))
            }
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setOnClickListener {
                val launch = Intent(this@OverlayService, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                startActivity(launch)
                collapseToBubble()
            }
        }
        openAppBtnView = openBtn

        val stopBtn = TextView(this).apply {
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = cairoTypeface ?: Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#B30026"))
            }
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setOnClickListener {
                stopOverlayGracefully()
            }
        }
        stopServiceBtnView = stopBtn

        bottomActions.addView(openBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(6)
        })
        bottomActions.addView(stopBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(bottomActions)

        panelView = root
        panelParams = params
        addViewSafe(root, params)
        updatePanelContent(currentState)
    }

    private fun updatePanelContent(state: ShadowPanelState) {
        val isAr = state.language == AppLanguage.AR
        val active = state.activeSensitivity
        profileNameView?.text = active.name

        fieldValueViews.forEach { (field, textView) ->
            textView.text = active.valueFor(field).toString()
        }
        fieldTitleViews.forEach { (field, titleView) ->
            titleView.text = when (field) {
                SensitivityField.GENERAL -> if (isAr) "الحساسية العامة" else "General"
                SensitivityField.RED_DOT -> if (isAr) "نقطة حمراء" else "Red Dot"
                SensitivityField.SCOPE_2X -> if (isAr) "منظار 2X" else "2X Scope"
                SensitivityField.SCOPE_4X -> if (isAr) "منظار 4X" else "4X Scope"
                SensitivityField.SNIPER_SCOPE -> if (isAr) "القناص" else "Sniper"
                SensitivityField.FREE_LOOK -> if (isAr) "نظرة حرة" else "Free Look"
                SensitivityField.DPI -> "DPI"
            }
        }

        reticleToggleView?.apply {
            val enabled = state.overlayConfig.showCrosshairGuide
            text = if (isAr) {
                if (enabled) "علامة التصويب المرجعية: مفعّلة" else "علامة التصويب المرجعية: متوقفة"
            } else {
                if (enabled) "Reticle Guide: ON" else "Reticle Guide: OFF"
            }
            setTextColor(if (enabled) Color.parseColor("#00E676") else Color.parseColor("#A0A5B8"))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(if (enabled) Color.parseColor("#162B22") else Color.parseColor("#161822"))
                setStroke(dp(1), Color.parseColor(if (enabled) "#00E676" else "#2B2F40"))
            }
        }

        openAppBtnView?.text = if (isAr) "فتح التطبيق" else "Open App"
        stopServiceBtnView?.text = if (isAr) "إيقاف اللوحة" else "Stop Panel"
    }

    private fun syncReticleGuide(enabled: Boolean) {
        if (enabled && reticleView == null) {
            val sizePx = dp(34)
            val reticle = object : View(this) {
                private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(180, 255, 23, 58)
                    style = Paint.Style.STROKE
                    strokeWidth = dp(1.5f).toFloat()
                }
                private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(220, 255, 69, 98)
                    style = Paint.Style.FILL
                }

                override fun onDraw(canvas: Canvas) {
                    super.onDraw(canvas)
                    val cx = width / 2f
                    val cy = height / 2f
                    canvas.drawCircle(cx, cy, dp(10).toFloat(), ringPaint)
                    canvas.drawCircle(cx, cy, dp(2).toFloat(), dotPaint)
                }
            }
            val params = WindowManager.LayoutParams(
                sizePx,
                sizePx,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
            }
            reticleView = reticle
            reticleParams = params
            addViewSafe(reticle, params)
        } else if (!enabled && reticleView != null) {
            removeViewSafe(reticleView)
            reticleView = null
            reticleParams = null
        }
    }

    private fun toggleExpandedPanel() {
        if (isPanelExpanded) collapseToBubble() else expandToPanel()
    }

    private fun expandToPanel() {
        isPanelExpanded = true
        OverlayStateHolder.setExpanded(true)
        removeViewSafe(bubbleView)
        bubbleView = null
        bubbleParams = null
        if (panelView == null) {
            attachPanelView()
        }
    }

    private fun collapseToBubble() {
        isPanelExpanded = false
        OverlayStateHolder.setExpanded(false)
        removeViewSafe(panelView)
        panelView = null
        panelParams = null
        fieldValueViews.clear()
        fieldTitleViews.clear()
        if (bubbleView == null) {
            attachBubbleView()
        }
    }

    private fun cycleProfile(delta: Int) {
        val list = currentState.sensitivityProfiles
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == currentState.activeSensitivityId }.coerceAtLeast(0)
        val nextIdx = (currentIdx + delta + list.size) % list.size
        val nextId = list[nextIdx].id
        serviceScope.launch {
            repository.selectSensitivityProfile(nextId)
        }
    }

    private fun adjustField(field: SensitivityField, delta: Int) {
        val currentVal = currentState.activeSensitivity.valueFor(field)
        val nextVal = (currentVal + delta).coerceIn(field.min, field.max)
        serviceScope.launch {
            repository.updateActiveSensitivityField(field, nextVal)
        }
    }

    private fun applyResetPositionsToWindows() {
        bubbleParams?.let { params ->
            params.x = 24
            params.y = 260
            bubbleView?.let { updateViewLayoutSafe(it, params) }
        }
        panelParams?.let { params ->
            params.x = 40
            params.y = 180
            panelView?.let { updateViewLayoutSafe(it, params) }
        }
    }

    private fun clampWindowPositionsToScreen() {
        val metrics = resources.displayMetrics
        bubbleParams?.let { params ->
            val size = dp(58)
            params.x = params.x.coerceIn(0, (metrics.widthPixels - size).coerceAtLeast(0))
            params.y = params.y.coerceIn(0, (metrics.heightPixels - size).coerceAtLeast(0))
            bubbleView?.let { updateViewLayoutSafe(it, params) }
        }
        panelParams?.let { params ->
            val w = calculatePanelWidthPx()
            params.x = params.x.coerceIn(0, (metrics.widthPixels - w).coerceAtLeast(0))
            params.y = params.y.coerceIn(0, (metrics.heightPixels - dp(120)).coerceAtLeast(0))
            panelView?.let { updateViewLayoutSafe(it, params) }
        }
    }

    private fun stopOverlayGracefully() {
        removeAllOverlayViews()
        OverlayStateHolder.setRunning(false)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun removeAllOverlayViews() {
        removeViewSafe(bubbleView)
        removeViewSafe(panelView)
        removeViewSafe(reticleView)
        bubbleView = null
        panelView = null
        reticleView = null
        bubbleParams = null
        panelParams = null
        reticleParams = null
        isPanelExpanded = false
    }

    private fun createBaseOverlayParams(
        width: Int,
        height: Int,
        x: Int,
        y: Int
    ): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            width,
            height,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x
            this.y = y
        }
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun calculatePanelWidthPx(): Int {
        val screenWidth = resources.displayMetrics.widthPixels
        return min(dp(300), (screenWidth * 0.86f).roundToInt()).coerceAtLeast(dp(220))
    }

    private fun createHeaderButton(
        label: String,
        bgHex: String,
        textHex: String,
        onClick: () -> Unit
    ): TextView = TextView(this).apply {
        text = label
        gravity = Gravity.CENTER
        setTextColor(Color.parseColor(textHex))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        typeface = Typeface.DEFAULT_BOLD
        background = GradientDrawable().apply {
            cornerRadius = dp(8).toFloat()
            setColor(Color.parseColor(bgHex))
        }
        setOnClickListener { onClick() }
    }

    private fun addViewSafe(view: View, params: WindowManager.LayoutParams) {
        runCatching { windowManager.addView(view, params) }
    }

    private fun updateViewLayoutSafe(view: View, params: WindowManager.LayoutParams) {
        if (view.isAttachedToWindow) {
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    private fun removeViewSafe(view: View?) {
        if (view != null) {
            runCatching { windowManager.removeViewImmediate(view) }
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).roundToInt()

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            resources.displayMetrics
        ).roundToInt()

    companion object {
        const val ACTION_START = "com.example.overlay.ACTION_START"
        const val ACTION_STOP = "com.example.overlay.ACTION_STOP"
        const val ACTION_RESET_POSITION = "com.example.overlay.ACTION_RESET_POSITION"
        const val ACTION_TOGGLE_EXPAND = "com.example.overlay.ACTION_TOGGLE_EXPAND"

        private const val CHANNEL_ID = "shadow_panel_overlay_channel"
        private const val NOTIFICATION_ID = 9901
    }
}
