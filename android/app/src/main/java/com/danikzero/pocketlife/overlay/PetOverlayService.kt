package com.danikzero.pocketlife.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.danikzero.pocketlife.MainActivity
import com.danikzero.pocketlife.R
import com.danikzero.pocketlife.sprites.SpriteLoader
import kotlin.math.abs
import kotlin.math.roundToInt

class PetOverlayService : Service() {
    private enum class Interaction { NONE, PICKUP, DRAG, RELEASE }
    private enum class Action { NONE, JUMP, LIE, SLEEP, WAKE, SIT }

    private lateinit var windowManager: WindowManager
    private var overlay: View? = null
    private var params: WindowManager.LayoutParams? = null
    private var birthFrames: List<Bitmap> = emptyList()
    private var petFrames: List<Bitmap> = emptyList()
    private var walkFrames: List<Bitmap> = emptyList()
    private var blinkFrames: List<Bitmap> = emptyList()
    private var jumpFrames: List<Bitmap> = emptyList()
    private var lieFrames: List<Bitmap> = emptyList()
    private var sleepFrames: List<Bitmap> = emptyList()
    private var wakeFrames: List<Bitmap> = emptyList()
    private var sitFrames: List<Bitmap> = emptyList()
    private var pickupFrames: List<Bitmap> = emptyList()
    private var dragFrames: List<Bitmap> = emptyList()
    private var releaseFrames: List<Bitmap> = emptyList()
    private var petImage: ImageView? = null
    private var emotionImage: ImageView? = null
    private var emotionBitmap: Bitmap? = null
    private var petIsBorn = false
    private var hatching = false
    private var hatchFrame = 0
    private var idleFrame = 0
    private var walkFrame = 0
    private var blinkFrame = 0
    private var blinking = false
    private var nextBlinkAt = 0L
    private var interaction = Interaction.NONE
    private var interactionFrame = 0
    private var action = Action.NONE
    private var actionFrame = 0
    private var idleTicks = 0
    private var walking = false
    private var screenOn = true
    private var screenReceiverRegistered = false
    private var targetX = 0
    private var targetY = 0
    private var dragging = false
    private var dragSmootherRunning = false
    private var lastDragFrameAt = 0L
    private val animationHandler = Handler(Looper.getMainLooper())
    private val dragSmoother = object : Runnable {
        override fun run() {
            if (!screenOn) {
                dragSmootherRunning = false
                return
            }
            val root = overlay
            val currentParams = params
            if (root == null || currentParams == null) {
                dragSmootherRunning = false
                return
            }
            val now = SystemClock.uptimeMillis()
            val deltaSeconds = (now - lastDragFrameAt).coerceAtLeast(0L) / 1_000f
            lastDragFrameAt = now
            val factor = (deltaSeconds * DRAG_LERP_SPEED).coerceIn(0f, 1f)
            currentParams.x = lerpCoordinate(currentParams.x, targetX, factor)
            currentParams.y = lerpCoordinate(currentParams.y, targetY, factor)
            runCatching { windowManager.updateViewLayout(root, currentParams) }
            if (dragging || currentParams.x != targetX || currentParams.y != targetY) {
                animationHandler.postDelayed(this, DRAG_FRAME_DELAY_MS)
            } else {
                dragSmootherRunning = false
            }
        }
    }
    private val hideEmotion = Runnable {
        emotionImage?.animate()?.cancel()
        emotionImage?.visibility = View.GONE
        emotionImage?.setImageDrawable(null)
        emotionBitmap?.recycle()
        emotionBitmap = null
    }
    private val frameLoop = object : Runnable {
        override fun run() {
            if (!screenOn || overlay == null) return
            if (hatching) {
                setPetFrame(birthFrames[hatchFrame])
                if (hatchFrame == birthFrames.lastIndex) {
                    hatching = false
                    petIsBorn = true
                    idleFrame = 0
                    nextBlinkAt = SystemClock.uptimeMillis() + BLINK_INTERVAL_MS
                    setPetFrame(petFrames.first())
                    showEmotion("19_sparkles")
                    animationHandler.postDelayed(this, IDLE_FRAME_DELAY_MS)
                } else {
                    hatchFrame++
                    animationHandler.postDelayed(this, HATCH_FRAME_DELAY_MS)
                }
            } else if (petIsBorn && interaction != Interaction.NONE) {
                when (interaction) {
                    Interaction.PICKUP -> {
                        setPetFrame(pickupFrames[interactionFrame])
                        if (interactionFrame < pickupFrames.lastIndex) {
                            interactionFrame++
                            animationHandler.postDelayed(this, INTERACTION_FRAME_DELAY_MS)
                        }
                    }
                    Interaction.DRAG -> {
                        setPetFrame(dragFrames[interactionFrame])
                        interactionFrame = (interactionFrame + 1) % dragFrames.size
                        animationHandler.postDelayed(this, INTERACTION_FRAME_DELAY_MS)
                    }
                    Interaction.RELEASE -> {
                        setPetFrame(releaseFrames[interactionFrame])
                        if (interactionFrame < releaseFrames.lastIndex) {
                            interactionFrame++
                            animationHandler.postDelayed(this, INTERACTION_FRAME_DELAY_MS)
                        } else {
                            interaction = Interaction.NONE
                            interactionFrame = 0
                            petImage?.scaleX = 1f
                            idleFrame = 0
                            setPetFrame(petFrames.first())
                            animationHandler.postDelayed(this, IDLE_FRAME_DELAY_MS)
                        }
                    }
                    Interaction.NONE -> Unit
                }
            } else if (petIsBorn && action != Action.NONE) {
                var actionFrames = actionFrames(action)
                if (actionFrame >= actionFrames.size) {
                    when (action) {
                        Action.LIE -> {
                            action = Action.SLEEP
                            actionFrame = 0
                            actionFrames = sleepFrames
                        }
                        Action.SLEEP -> {
                            actionFrame = 0
                        }
                        else -> {
                            action = Action.NONE
                            actionFrame = 0
                            idleFrame = 0
                            setPetFrame(petFrames.first())
                            animationHandler.postDelayed(this, IDLE_FRAME_DELAY_MS)
                            return
                        }
                    }
                }
                setPetFrame(actionFrames[actionFrame])
                actionFrame++
                animationHandler.postDelayed(this, actionFrameDelay())
            } else if (petIsBorn) {
                when {
                    walking -> {
                        walkFrame = (walkFrame + 1) % walkFrames.size
                        setPetFrame(walkFrames[walkFrame])
                        animationHandler.postDelayed(this, WALK_FRAME_DELAY_MS)
                    }
                    blinking -> {
                        if (blinkFrame >= blinkFrames.size) {
                            blinking = false
                            blinkFrame = 0
                            nextBlinkAt = SystemClock.uptimeMillis() + BLINK_INTERVAL_MS
                            setPetFrame(petFrames.first())
                            animationHandler.postDelayed(this, IDLE_FRAME_DELAY_MS)
                        } else {
                            setPetFrame(blinkFrames[blinkFrame])
                            blinkFrame++
                            animationHandler.postDelayed(this, BLINK_FRAME_DELAY_MS)
                        }
                    }
                    SystemClock.uptimeMillis() >= nextBlinkAt -> {
                        blinking = true
                        blinkFrame = 1
                        setPetFrame(blinkFrames.first())
                        animationHandler.postDelayed(this, BLINK_FRAME_DELAY_MS)
                    }
                    else -> {
                        idleTicks++
                        if (idleTicks >= IDLE_TICKS_BEFORE_SIT) {
                            idleTicks = 0
                            action = Action.SIT
                            actionFrame = 0
                        }
                        idleFrame = (idleFrame + 1) % petFrames.size
                        setPetFrame(petFrames[idleFrame])
                        animationHandler.postDelayed(this, IDLE_FRAME_DELAY_MS)
                    }
                }
            }
        }
    }
    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenOn = false
                    animationHandler.removeCallbacks(frameLoop)
                    animationHandler.removeCallbacks(dragSmoother)
                    dragSmootherRunning = false
                }
                Intent.ACTION_SCREEN_ON -> {
                    screenOn = true
                    startFrameLoop()
                    if (dragging || params?.x != targetX || params?.y != targetY) startDragSmoother()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        running = true
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        screenOn = (getSystemService(POWER_SERVICE) as PowerManager).isInteractive
        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(this, screenStateReceiver, screenFilter, ContextCompat.RECEIVER_NOT_EXPORTED)
        screenReceiverRegistered = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_HATCH) {
            playHatching()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_EMOTION) {
            intent.getStringExtra(EXTRA_EMOTION)?.let(::showEmotion)
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_MOVEMENT) {
            setWalking(intent.getBooleanExtra(EXTRA_WALKING, false))
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_SLEEP) {
            setSleeping(intent.getBooleanExtra(EXTRA_SLEEPING, false))
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        val born = intent?.getBooleanExtra(EXTRA_PET_BORN, false) ?: false
        val initialEmotion = intent?.getStringExtra(EXTRA_EMOTION)
        val initialWalking = intent?.getBooleanExtra(EXTRA_WALKING, false) ?: false
        val initialSleeping = intent?.getBooleanExtra(EXTRA_SLEEPING, false) ?: false
        if (overlay == null) showOverlay(born, initialEmotion, initialWalking, initialSleeping)
        else {
            if (initialEmotion != null) showEmotion(initialEmotion)
            if (born && !petIsBorn && !hatching) {
                petIsBorn = true
                walking = initialWalking
                blinking = false
                idleFrame = 0
                walkFrame = 0
                nextBlinkAt = SystemClock.uptimeMillis() + BLINK_INTERVAL_MS
                setPetFrame(if (walking) walkFrames.first() else petFrames.first())
                startFrameLoop()
            } else if (born && petIsBorn && walking != initialWalking) {
                setWalking(initialWalking)
            }
            if (born && petIsBorn && initialSleeping != (action == Action.SLEEP || action == Action.LIE)) {
                setSleeping(initialSleeping)
            }
        }
        return START_NOT_STICKY
    }

    private fun showOverlay(born: Boolean, initialEmotion: String?, initialWalking: Boolean, initialSleeping: Boolean) {
        birthFrames = SpriteLoader.loadFrames(this, "nascimento", "birth")
        petFrames = SpriteLoader.loadFrames(this, "ocioso", "pet")
        walkFrames = SpriteLoader.loadFrames(this, "caminhando", "walk", SpriteLoader.WALK_FRAME_COUNT)
        blinkFrames = SpriteLoader.loadFrames(this, "piscando", "blink", SpriteLoader.BLINK_FRAME_COUNT)
        jumpFrames = SpriteLoader.loadFrames(this, "pulando", "jump", SpriteLoader.JUMP_FRAME_COUNT)
        lieFrames = SpriteLoader.loadFrames(this, "deitando", "lie", SpriteLoader.LIE_FRAME_COUNT)
        sleepFrames = SpriteLoader.loadFrames(this, "deitando", "sleep", SpriteLoader.SLEEP_FRAME_COUNT)
        wakeFrames = SpriteLoader.loadFrames(this, "acordando", "wake", SpriteLoader.WAKE_FRAME_COUNT)
        sitFrames = SpriteLoader.loadFrames(this, "sentando", "sit", SpriteLoader.SIT_FRAME_COUNT)
        pickupFrames = SpriteLoader.loadFrames(this, "arrastar", "pickup", SpriteLoader.PICKUP_FRAME_COUNT)
        dragFrames = SpriteLoader.loadFrames(this, "arrastar", "drag", SpriteLoader.DRAG_FRAME_COUNT)
        releaseFrames = SpriteLoader.loadFrames(this, "arrastar", "release", SpriteLoader.RELEASE_FRAME_COUNT)
        petIsBorn = born
        walking = born && initialWalking
        action = if (born && initialSleeping) Action.SLEEP else Action.NONE
        blinking = false
        nextBlinkAt = SystemClock.uptimeMillis() + BLINK_INTERVAL_MS
        val initialFrame = when {
            !born -> birthFrames.first()
            initialSleeping -> sleepFrames.first()
            walking -> walkFrames.first()
            else -> petFrames.first()
        }
        val image = ImageView(this).apply {
            setImageBitmap(initialFrame)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = null
        }
        petImage = image
        val emotion = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            visibility = View.GONE
            contentDescription = null
        }
        emotionImage = emotion
        val container = FrameLayout(this).apply {
            setBackgroundResource(android.R.color.transparent)
            contentDescription = getString(R.string.overlay_pet_description)
            isClickable = true
            setOnClickListener {
                val openApp = Intent(this@PetOverlayService, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                startActivity(openApp)
            }
            setOnTouchListener(DragTouchListener())
            addView(image, FrameLayout.LayoutParams(dp(112), dp(112), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
            addView(emotion, FrameLayout.LayoutParams(dp(52), dp(52), Gravity.TOP or Gravity.END))
        }
        val savedPosition = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
        val screen = resources.displayMetrics
        val windowParams = WindowManager.LayoutParams(
            dp(144), dp(144),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = savedPosition.getInt(POSITION_X, dp(16)).coerceIn(0, (screen.widthPixels - dp(144)).coerceAtLeast(0))
            y = savedPosition.getInt(POSITION_Y, dp(120)).coerceIn(0, (screen.heightPixels - dp(144)).coerceAtLeast(0))
        }
        targetX = windowParams.x
        targetY = windowParams.y
        windowManager.addView(container, windowParams)
        overlay = container
        params = windowParams
        initialEmotion?.let(::showEmotion)
        startFrameLoop()
    }

    private inner class DragTouchListener : View.OnTouchListener {
        private var downX = 0f
        private var downY = 0f
        private var lastX = 0f
        private var initialX = 0
        private var initialY = 0
        override fun onTouch(view: View, event: MotionEvent): Boolean {
            val currentParams = params ?: return false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    lastX = event.rawX
                    initialX = currentParams.x
                    initialY = currentParams.y
                    targetX = currentParams.x
                    targetY = currentParams.y
                    dragging = false
                    view.isPressed = true
                    beginPickup()
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dragDistanceX = event.rawX - downX
                    val dragDistanceY = event.rawY - downY
                    if (kotlin.math.abs(dragDistanceX) >= dp(8) || kotlin.math.abs(dragDistanceY) >= dp(8)) {
                        dragging = true
                        beginDragging(event.rawX - lastX)
                        targetX = (initialX + (event.rawX - downX).roundToInt())
                            .coerceIn(0, (resources.displayMetrics.widthPixels - view.width).coerceAtLeast(0))
                        targetY = (initialY + (event.rawY - downY).roundToInt())
                            .coerceIn(0, (resources.displayMetrics.heightPixels - view.height).coerceAtLeast(0))
                        startDragSmoother()
                    }
                    lastX = event.rawX
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    view.isPressed = false
                    dragging = false
                    finishInteraction()
                    if (kotlin.math.abs(event.rawX - downX) < dp(8) && kotlin.math.abs(event.rawY - downY) < dp(8)) {
                        view.performClick()
                    } else {
                        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                            .putInt(POSITION_X, targetX)
                            .putInt(POSITION_Y, targetY)
                            .apply()
                    }
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    view.isPressed = false
                    dragging = false
                    finishInteraction()
                    return true
                }
            }
            return false
        }
    }

    private fun setPetFrame(frame: Bitmap) {
        petImage?.setImageBitmap(frame)
    }

    private fun setWalking(isWalking: Boolean) {
        if (!petIsBorn || hatching || walking == isWalking) return
        walking = isWalking
        if (isWalking && action == Action.SIT) action = Action.NONE
        blinking = false
        blinkFrame = 0
        walkFrame = 0
        idleFrame = 0
        nextBlinkAt = SystemClock.uptimeMillis() + BLINK_INTERVAL_MS
        setPetFrame(if (walking) walkFrames.first() else petFrames.first())
        startFrameLoop()
    }

    private fun setSleeping(isSleeping: Boolean) {
        if (!petIsBorn || hatching) return
        val nextAction = if (isSleeping) Action.LIE else Action.WAKE
        if (isSleeping && (action == Action.SLEEP || action == Action.LIE)) return
        if (!isSleeping && action != Action.SLEEP && action != Action.LIE) return
        walking = false
        interaction = Interaction.NONE
        action = nextAction
        actionFrame = 0
        startFrameLoop()
    }

    private fun actionFrames(current: Action): List<Bitmap> = when (current) {
        Action.JUMP -> jumpFrames
        Action.LIE -> lieFrames
        Action.SLEEP -> sleepFrames
        Action.WAKE -> wakeFrames
        Action.SIT -> sitFrames
        Action.NONE -> petFrames
    }

    private fun actionFrameDelay(): Long = when (action) {
        Action.SIT -> SIT_FRAME_DELAY_MS
        Action.SLEEP -> SLEEP_FRAME_DELAY_MS
        else -> ACTION_FRAME_DELAY_MS
    }

    private fun beginPickup() {
        if (!petIsBorn || hatching) return
        interaction = Interaction.PICKUP
        interactionFrame = 0
        petImage?.scaleX = 1f
        animationHandler.removeCallbacks(frameLoop)
        startFrameLoop()
    }

    private fun beginDragging(directionX: Float) {
        if (!petIsBorn || hatching) return
        val wasDragging = interaction == Interaction.DRAG
        if (interaction != Interaction.DRAG) {
            interaction = Interaction.DRAG
            interactionFrame = 0
        }
        petImage?.scaleX = if (directionX < 0f) -1f else 1f
        if (!wasDragging) startFrameLoop()
    }

    private fun finishInteraction() {
        if (!petIsBorn || hatching || interaction == Interaction.NONE) return
        interaction = Interaction.RELEASE
        interactionFrame = 0
        startFrameLoop()
    }

    private fun startFrameLoop() {
        if (!screenOn || overlay == null || (!petIsBorn && !hatching)) return
        animationHandler.removeCallbacks(frameLoop)
        animationHandler.post(frameLoop)
    }

    private fun startDragSmoother() {
        if (!screenOn || dragSmootherRunning) return
        dragSmootherRunning = true
        lastDragFrameAt = SystemClock.uptimeMillis()
        animationHandler.post(dragSmoother)
    }

    private fun playHatching() {
        if (overlay == null || birthFrames.size != SpriteLoader.FRAME_COUNT || hatching) return
        hatching = true
        action = Action.NONE
        petIsBorn = false
        walking = false
        blinking = false
        hatchFrame = 0
        animationHandler.removeCallbacks(frameLoop)
        showEmotion("05_surprise")
        startFrameLoop()
    }

    private fun showEmotion(name: String) {
        if (overlay == null || name !in EMOTION_SPRITES) return
        if (name == "21_motion" && petIsBorn) {
            action = Action.JUMP
            actionFrame = 0
            startFrameLoop()
        }
        val sticker = emotionImage ?: return
        val nextBitmap = SpriteLoader.loadBitmap(this, "onomatopeias/$name.png")
        animationHandler.removeCallbacks(hideEmotion)
        emotionBitmap?.recycle()
        emotionBitmap = nextBitmap
        sticker.setImageBitmap(nextBitmap)
        sticker.visibility = View.VISIBLE
        sticker.alpha = 0f
        sticker.scaleX = 0.65f
        sticker.scaleY = 0.65f
        sticker.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180).start()
        animationHandler.postDelayed(hideEmotion, EMOTION_DURATION_MS)
    }

    private fun buildNotification(): Notification {
        val stopIntent = PendingIntent.getService(
            this, 1, Intent(this, PetOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val openIntent = PendingIntent.getActivity(
            this, 2, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_text))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(0, getString(R.string.overlay_stop), stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, getString(R.string.overlay_channel), NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()

    private fun lerpCoordinate(current: Int, target: Int, factor: Float): Int =
        if (abs(target - current) <= 1) target
        else lerp(current.toFloat(), target.toFloat(), factor).roundToInt()

    private fun lerp(start: Float, end: Float, factor: Float): Float = start + (end - start) * factor

    override fun onDestroy() {
        animationHandler.removeCallbacksAndMessages(null)
        dragSmootherRunning = false
        overlay?.let { view -> runCatching { windowManager.removeView(view) } }
        overlay = null
        if (screenReceiverRegistered) unregisterReceiver(screenStateReceiver)
        screenReceiverRegistered = false
        birthFrames.forEach { if (!it.isRecycled) it.recycle() }
        petFrames.forEach { if (!it.isRecycled) it.recycle() }
        walkFrames.forEach { if (!it.isRecycled) it.recycle() }
        blinkFrames.forEach { if (!it.isRecycled) it.recycle() }
        (jumpFrames + lieFrames + sleepFrames + wakeFrames + sitFrames).forEach { if (!it.isRecycled) it.recycle() }
        emotionBitmap?.let { if (!it.isRecycled) it.recycle() }
        birthFrames = emptyList()
        petFrames = emptyList()
        walkFrames = emptyList()
        blinkFrames = emptyList()
        jumpFrames = emptyList()
        lieFrames = emptyList()
        sleepFrames = emptyList()
        wakeFrames = emptyList()
        sitFrames = emptyList()
        petImage = null
        emotionImage = null
        emotionBitmap = null
        running = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP = "com.danikzero.pocketlife.overlay.STOP"
        private const val ACTION_HATCH = "com.danikzero.pocketlife.overlay.HATCH"
        private const val ACTION_EMOTION = "com.danikzero.pocketlife.overlay.EMOTION"
        private const val ACTION_MOVEMENT = "com.danikzero.pocketlife.overlay.MOVEMENT"
        private const val ACTION_SLEEP = "com.danikzero.pocketlife.overlay.SLEEP"
        private const val CHANNEL_ID = "pet_overlay"
        private const val NOTIFICATION_ID = 21
        private const val PREFERENCES = "pet_overlay"
        private const val POSITION_X = "position_x"
        private const val POSITION_Y = "position_y"
        private const val EXTRA_PET_BORN = "pet_is_born"
        private const val EXTRA_EMOTION = "emotion_sprite"
        private const val EXTRA_WALKING = "pet_is_walking"
        private const val EXTRA_SLEEPING = "pet_is_sleeping"
        private const val HATCH_FRAME_DELAY_MS = 180L
        private const val IDLE_FRAME_DELAY_MS = 180L
        private const val WALK_FRAME_DELAY_MS = 140L
        private const val BLINK_INTERVAL_MS = 5_500L
        private const val BLINK_FRAME_DELAY_MS = 100L
        private const val ACTION_FRAME_DELAY_MS = 110L
        private const val SIT_FRAME_DELAY_MS = 170L
        private const val SLEEP_FRAME_DELAY_MS = 260L
        private const val IDLE_TICKS_BEFORE_SIT = 24
        private const val INTERACTION_FRAME_DELAY_MS = 90L
        private const val DRAG_LERP_SPEED = 16f
        private const val DRAG_FRAME_DELAY_MS = 16L
        private const val EMOTION_DURATION_MS = 1_700L
        private val EMOTION_SPRITES = setOf(
            "01_sleep", "02_attention", "03_exclamation", "04_question", "05_surprise", "06_idea",
            "07_speech", "08_love_bubble", "09_music", "10_thirst", "11_puff", "12_confusion",
            "13_anger", "14_fire", "15_gloom", "16_dizzy", "17_nausea", "18_defeat", "19_sparkles",
            "20_hearts", "21_motion", "22_impact", "23_broken_heart", "24_healing", "25_energy_low",
            "26_energy_medium_low", "27_energy_medium", "28_energy_full", "29_lightning", "30_charging",
        )
        @Volatile private var running = false

        fun start(context: Context, petIsBorn: Boolean = false, emotion: String? = null, walking: Boolean = false, sleeping: Boolean = false) {
            val intent = Intent(context, PetOverlayService::class.java)
                .putExtra(EXTRA_PET_BORN, petIsBorn)
                .putExtra(EXTRA_EMOTION, emotion)
                .putExtra(EXTRA_WALKING, walking)
                .putExtra(EXTRA_SLEEPING, sleeping)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, PetOverlayService::class.java))
        }

        fun playHatching(context: Context) {
            if (running) context.startService(Intent(context, PetOverlayService::class.java).setAction(ACTION_HATCH))
        }

        fun showEmotion(context: Context, name: String) {
            if (running && name in EMOTION_SPRITES) {
                context.startService(Intent(context, PetOverlayService::class.java)
                    .setAction(ACTION_EMOTION)
                    .putExtra(EXTRA_EMOTION, name))
            }
        }

        fun setWalking(context: Context, walking: Boolean) {
            if (running) context.startService(Intent(context, PetOverlayService::class.java)
                .setAction(ACTION_MOVEMENT)
                .putExtra(EXTRA_WALKING, walking))
        }

        fun setSleeping(context: Context, sleeping: Boolean) {
            if (running) context.startService(Intent(context, PetOverlayService::class.java)
                .setAction(ACTION_SLEEP)
                .putExtra(EXTRA_SLEEPING, sleeping))
        }
    }
}
