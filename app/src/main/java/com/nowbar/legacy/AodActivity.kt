package com.nowbar.legacy

import android.app.Activity
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import kotlin.random.Random

/**
 * Always-on clock display. It is an ordinary full-screen activity (showWhenLocked + keep-screen-on), NOT a lock screen:
 * it has no PIN pad, never dismisses the keyguard on its own, and any touch outside the pill closes it so the real
 * Samsung lock screen is right behind it. "Open" on a pill item goes through the system's own unlock prompt.
 */
class AodActivity : Activity() {
    companion object {
        @Volatile var alive = false
        const val ACTION_DISABLE = "com.nowbar.legacy.action.DISABLE_AOD"
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var content: LinearLayout
    private var pill: NowBarView? = null
    private var pillWrap: FrameLayout? = null
    private var thought: TextView? = null
    private var backgroundVideo: VideoView? = null
    private var videoReady = false
    private var leavingToLockScreen = false
    private val stateListener: () -> Unit = { refreshPill() }

    private val closer = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { finish() }
    }
    private val thoughtTick = object : Runnable {
        override fun run() { showThought(true); scheduleThought() }
    }
    private val shiftTick = object : Runnable {
        override fun run() {
            val m = dp(10)
            content.animate().translationX(Random.nextInt(-m, m + 1).toFloat())
                .translationY(Random.nextInt(-m, m + 1).toFloat()).setDuration(2000).start()
            handler.postDelayed(this, 60_000)
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density + 0.5f).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        alive = true
        setShowWhenLocked(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

        val br = Cfg.i(this, "aod_bright", 0)
        if (br > 0) {
            val lp = window.attributes
            lp.screenBrightness = br / 100f
            window.attributes = lp
        }

        val fgColor = ThemeStore.text(this)
        val fg2 = (fgColor and 0x00FFFFFF) or (0xB8 shl 24)
        val tf = ThemeStore.typeface(this)
        val ag = when (Cfg.i(this, "aod_align", 1)) { 0 -> Gravity.START; 2 -> Gravity.END; else -> Gravity.CENTER_HORIZONTAL }
        val match = ViewGroup.LayoutParams.MATCH_PARENT
        val wrap = ViewGroup.LayoutParams.WRAP_CONTENT

        val root = FrameLayout(this)
        val bgType = Cfg.i(this, "bg_type", 0)
        val img = ThemeStore.imageFile(this)
        val video = ThemeStore.videoFile(this)
        if (bgType == 3 && video.exists()) {
            val vv = VideoView(this)
            vv.isClickable = false
            vv.isFocusable = false
            vv.setVideoPath(video.absolutePath)
            vv.setOnPreparedListener { player ->
                player.isLooping = true
                player.setVolume(0f, 0f)
                videoReady = true
                player.start()
            }
            vv.setOnErrorListener { _, _, _ ->
                Toast.makeText(applicationContext, "This video format could not be played. Try an MP4 video.", Toast.LENGTH_LONG).show()
                false
            }
            backgroundVideo = vv
            root.addView(vv, FrameLayout.LayoutParams(match, match))
            val dim = View(this)
            dim.setBackgroundColor((Cfg.i(this, "img_dim", 35) * 255 / 100) shl 24)
            root.addView(dim, FrameLayout.LayoutParams(match, match))
        } else if ((bgType == 2 || bgType == 3) && img.exists()) {
            val iv = ImageView(this)
            iv.scaleType = ImageView.ScaleType.CENTER_CROP
            iv.setImageBitmap(BitmapFactory.decodeFile(img.path))
            root.addView(iv, FrameLayout.LayoutParams(match, match))
            val dim = View(this)
            dim.setBackgroundColor((Cfg.i(this, "img_dim", 35) * 255 / 100) shl 24)
            root.addView(dim, FrameLayout.LayoutParams(match, match))
        } else {
            root.background = ThemeStore.bgDrawable(this)
        }

        content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(24), dp(48), dp(24), dp(48))
        val zones = Array(3) { i ->
            val z = LinearLayout(this)
            z.orientation = LinearLayout.VERTICAL
            z.gravity = when (i) { 0 -> Gravity.TOP; 1 -> Gravity.CENTER_VERTICAL; else -> Gravity.BOTTOM }
            z
        }
        zones.forEach { content.addView(it, LinearLayout.LayoutParams(match, 0, 1f)) }
        fun put(pos: Int, v: View) {
            val lp = LinearLayout.LayoutParams(match, wrap)
            lp.topMargin = dp(10); lp.bottomMargin = dp(10)
            zones[pos.coerceIn(0, 2)].addView(v, lp)
        }

        // ---- clock + date (TextClock updates itself; no timers from us) ----
        if (Cfg.b(this, "aod_clock", true)) {
            val use24 = Cfg.b(this, "aod_24h", false)
            val secs = Cfg.b(this, "aod_seconds", false)
            val tpat = (if (use24) "HH:mm" else "h:mm") + (if (secs) ":ss" else "")
            val box = LinearLayout(this)
            box.orientation = LinearLayout.VERTICAL
            val clock = TextClock(this)
            clock.format12Hour = tpat
            clock.format24Hour = tpat
            clock.textSize = Cfg.i(this, "aod_clock_size", 72).toFloat()
            clock.setTextColor(fgColor)
            clock.typeface = tf
            clock.gravity = ag
            clock.includeFontPadding = false
            box.addView(clock, LinearLayout.LayoutParams(match, wrap))
            val parts = ArrayList<String>()
            if (Cfg.b(this, "aod_date", true)) parts.add("EEEE, d MMMM")
            if (!use24) parts.add("a")
            if (parts.isNotEmpty()) {
                val pat = parts.joinToString(" \u00B7 ")
                val date = TextClock(this)
                date.format12Hour = pat
                date.format24Hour = pat
                date.textSize = 18f
                date.setTextColor(fg2)
                date.typeface = tf
                date.gravity = ag
                box.addView(date, LinearLayout.LayoutParams(match, wrap))
            }
            put(Cfg.i(this, "pos_clock", 1), box)
        }

        // ---- thought ----
        if (Cfg.b(this, "th_show", true)) {
            val tv = TextView(this)
            tv.textSize = Cfg.i(this, "th_size", 18).toFloat()
            tv.setTextColor(fg2)
            tv.typeface = Typeface.create(tf, Typeface.ITALIC)
            tv.gravity = ag
            tv.setLineSpacing(0f, 1.15f)
            tv.maxLines = 7
            thought = tv
            put(Cfg.i(this, "pos_thought", 1), tv)
        }

        // ---- Now Bar pill ----
        if (Cfg.b(this, "aod_pill", true)) {
            val p = NowBarView(this) { openItem(it) }
            val wrapBox = FrameLayout(this)
            wrapBox.addView(p, FrameLayout.LayoutParams(wrap, wrap, ag))
            pill = p
            pillWrap = wrapBox
            put(Cfg.i(this, "pos_pill", 2), wrapBox)
        }
        root.addView(content, FrameLayout.LayoutParams(match, match))

        if (Cfg.b(this, "show_credit", true)) {
            val credit = TextView(this)
            credit.text = "Made by Raghav Gaur"
            credit.textSize = 11f
            credit.setTextColor((fgColor and 0x00FFFFFF) or (0x66 shl 24))
            val lp = FrameLayout.LayoutParams(wrap, wrap, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
            lp.bottomMargin = dp(12)
            root.addView(credit, lp)
        }

        // A simple upward gesture hands control back to Samsung's genuine secure lock screen.
        val gesture = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                if (pill?.expanded == true) pill?.collapse() else showSystemLockScreen()
                return true
            }
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                if (e1 != null && e1.y - e2.y > dp(70) && kotlin.math.abs(velocityY) > dp(250)) {
                    showSystemLockScreen()
                    return true
                }
                return false
            }
        })
        root.setOnTouchListener { _, event -> gesture.onTouchEvent(event) }

        val lockHint = TextView(this)
        lockHint.text = "↑  Swipe up for lock screen"
        lockHint.textSize = 13f
        lockHint.gravity = Gravity.CENTER
        lockHint.setTextColor((fgColor and 0x00FFFFFF) or (0xB8 shl 24))
        lockHint.setPadding(dp(18), dp(10), dp(18), dp(10))
        lockHint.setOnClickListener { showSystemLockScreen() }
        val hintLp = FrameLayout.LayoutParams(wrap, wrap, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        hintLp.bottomMargin = dp(34)
        root.addView(lockHint, hintLp)

        root.alpha = 0f
        setContentView(root)
        // Soft fade-in and slight upward settle when the AOD appears.
        root.animate().alpha(1f).setDuration(260).setInterpolator(DecelerateInterpolator()).start()
        content.translationY = dp(16).toFloat()
        content.animate().translationY(0f).setDuration(360).setInterpolator(DecelerateInterpolator()).start()

        registerReceiver(closer, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_USER_PRESENT); addAction(ACTION_DISABLE)
        })

        showThought(false)
        scheduleThought()
        if (Cfg.b(this, "aod_shift", true)) handler.postDelayed(shiftTick, 60_000)
        val mins = Cfg.i(this, "aod_timeout", 15)
        if (mins > 0) handler.postDelayed({ Session.suppress = true; finish() }, mins * 60_000L)
    }

    override fun onStart() { super.onStart(); NowBarState.addListener(stateListener); refreshPill() }
    override fun onStop() { NowBarState.removeListener(stateListener); super.onStop() }

    override fun onPause() {
        backgroundVideo?.pause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (videoReady) backgroundVideo?.start()
    }

    override fun onDestroy() {
        alive = false
        handler.removeCallbacksAndMessages(null)
        backgroundVideo?.stopPlayback()
        backgroundVideo = null
        try { unregisterReceiver(closer) } catch (e: IllegalArgumentException) {}
        super.onDestroy()
    }

    override fun onBackPressed() { exit() }

    private fun exit() { Session.suppress = true; finish() }

    /** Finishes only this AOD window; Android's real PIN/pattern/fingerprint keyguard remains underneath. */
    private fun showSystemLockScreen() {
        if (leavingToLockScreen || isFinishing) return
        leavingToLockScreen = true
        Session.suppress = true
        // Animate the AOD upward, then reveal Samsung's genuine secure keyguard.
        window.decorView.animate().translationY(-window.decorView.height.toFloat())
            .alpha(0f)
            .setDuration(230)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction { finish() }
            .start()
    }

    private fun refreshPill() {
        val p = pill ?: return
        val items = NowBarState.visible(this)
        if (items.isEmpty()) pillWrap?.visibility = View.GONE
        else { pillWrap?.visibility = View.VISIBLE; p.bind(items) }
    }

    private fun showThought(animate: Boolean) {
        val tv = thought ?: return
        val t = Thoughts.current(this)
        if (tv.text.toString() == t) return
        if (animate) tv.animate().alpha(0f).setDuration(600).withEndAction {
            tv.text = t
            tv.animate().alpha(1f).setDuration(600).start()
        }.start() else tv.text = t
    }

    private fun scheduleThought() {
        val interval = maxOf(1, Cfg.i(this, "th_interval", 60)) * 60_000L
        handler.postDelayed(thoughtTick, interval - System.currentTimeMillis() % interval + 500)
    }

    private fun openItem(item: Item) {
        val pi = item.open ?: return
        getSystemService(KeyguardManager::class.java).requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() {
                try { pi.send() } catch (e: PendingIntent.CanceledException) {}
                finish()
            }
            override fun onDismissError() { Toast.makeText(applicationContext, "Unlock your phone to open this", Toast.LENGTH_SHORT).show() }
        })
    }
}
