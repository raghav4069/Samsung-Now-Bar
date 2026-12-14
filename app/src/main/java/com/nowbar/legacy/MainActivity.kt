package com.nowbar.legacy

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var ui: UiKit
    private lateinit var content: FrameLayout
    private lateinit var tabRow: LinearLayout
    private val names = listOf("Home", "Display", "Thoughts", "Themes", "Now Bar", "Tools", "About")
    private var tab = 0
    private var renderedTab = -1
    private var etA: EditText? = null
    private var etB: EditText? = null
    private var etStatus: EditText? = null
    private var etMin: EditText? = null
    private var etCustom: EditText? = null
    private var etThought: EditText? = null
    private val reqImg = 11
    private val reqTxt = 12
    private val reqVideo = 13

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = UiKit(this)
        window.statusBarColor = ui.bg
        window.navigationBarColor = ui.bg
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(ui.bg)
        root.addView(ui.text("One UI Now Bar \u2013 Plus", 22f, ui.fg, true).apply { setPadding(ui.dp(20), ui.dp(18), ui.dp(20), 0) })
        root.addView(ui.text("Always-on display \u2022 Thoughts \u2022 Live activities", 12f, ui.sub).apply { setPadding(ui.dp(20), ui.dp(2), ui.dp(20), ui.dp(10)) })
        tabRow = LinearLayout(this)
        tabRow.orientation = LinearLayout.HORIZONTAL
        tabRow.setPadding(ui.dp(14), 0, ui.dp(14), ui.dp(6))
        val hs = HorizontalScrollView(this)
        hs.isHorizontalScrollBarEnabled = false
        hs.addView(tabRow)
        root.addView(hs)
        content = FrameLayout(this)
        root.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        paintTabs()
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        if (Prefs.enabled(this)) NowBarService.start(this)
        NowBarService.instance?.startSources()
        render()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        NowBarService.instance?.startSources()
        render()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null) return
        if (requestCode == reqImg) {
            val ok = ThemeStore.importImage(this, uri)
            Toast.makeText(this, if (ok) "Picture set" else "Could not read that picture", Toast.LENGTH_SHORT).show()
        } else if (requestCode == reqTxt) {
            val n = Thoughts.importFile(this, uri)
            Toast.makeText(this, "Imported $n thoughts", Toast.LENGTH_SHORT).show()
        } else if (requestCode == reqVideo) {
            val ok = ThemeStore.importVideo(this, uri)
            Toast.makeText(this, if (ok) "Live video background set" else "Could not import video (maximum 100 MB; try MP4)", Toast.LENGTH_LONG).show()
        }
        render()
    }

    private fun paintTabs() {
        tabRow.removeAllViews()
        names.forEachIndexed { i, n ->
            val t = ui.text(n, 14f, if (i == tab) 0xFF000000.toInt() else ui.fg, true)
            t.setPadding(ui.dp(16), ui.dp(8), ui.dp(16), ui.dp(8))
            t.background = ui.round(if (i == tab) ui.acc else ui.cardBg, 18)
            t.setOnClickListener { tab = i; paintTabs(); render() }
            tabRow.addView(t, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = ui.dp(8) })
        }
    }

    private fun render() {
        val oldY = (content.getChildAt(0) as? ScrollView)?.scrollY ?: 0
        val sameTab = renderedTab == tab
        content.removeAllViews()
        val page = LinearLayout(this)
        page.orientation = LinearLayout.VERTICAL
        page.setPadding(ui.dp(16), ui.dp(8), ui.dp(16), ui.dp(32))
        when (tab) {
            0 -> homePage(page)
            1 -> displayPage(page)
            2 -> thoughtsPage(page)
            3 -> themesPage(page)
            4 -> nowBarPage(page)
            5 -> toolsPage(page)
            else -> aboutPage(page)
        }
        val sv = ScrollView(this)
        sv.addView(page)
        content.addView(sv)
        if (sameTab) sv.post { sv.scrollTo(0, oldY) }
        renderedTab = tab
    }

    private fun intervalText(m: Int): String = when {
        m % 1440 == 0 -> "${m / 1440} day(s)"
        m % 60 == 0 -> "${m / 60} hour(s)"
        else -> "$m min"
    }

    // ------------------------------------------------------------------ HOME
    private fun homePage(p: LinearLayout) {
        val a = this
        with(ui) {
            p.addView(card("Status") {
                toggle("AOD", Cfg.b(a, "aod_enabled", true)) { on ->
                    Cfg.set(a, "aod_enabled", on)
                    if (!on) a.sendBroadcast(Intent(AodActivity.ACTION_DISABLE))
                }
                note("AOD controls automatic and manual clock display. Off stops the AOD; on allows it on supported locked-screen wakes.")
                note("Quick Settings tile: swipe down twice, tap Edit (pencil), find AOD, then drag it into your Control Center.")
                toggle("Now Bar service", Prefs.enabled(a)) { on ->
                    Prefs.setEnabled(a, on)
                    if (on) NowBarService.start(a) else NowBarService.stop(a)
                }
                note("A light foreground service that watches calls, music, timers, charging and notifications.")
                button("Open always-on display now", true) { a.startActivity(Intent(a, AodActivity::class.java)) }
                button("Preview Now Bar pill") {
                    if (NowBarState.visible(a).isEmpty()) Toast.makeText(a, "Nothing live yet \u2013 start the stopwatch in Tools.", Toast.LENGTH_LONG).show()
                    else a.startActivity(Intent(a, LockPillActivity::class.java))
                }
            })
            p.addView(card("Setup checklist") {
                val listenerOk = a.getSystemService(NotificationManager::class.java)
                    .isNotificationListenerAccessGranted(ComponentName(a, NowBarListenerService::class.java))
                permRow("Notification access (music, navigation, other apps)", listenerOk, "Grant") {
                    a.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
                permRow("Display over other apps (lets the display start while locked)", Settings.canDrawOverlays(a), "Grant") {
                    a.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.packageName)))
                }
                val phoneOk = a.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED &&
                    a.checkSelfPermission(Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED
                permRow("Phone (call status, answer / end buttons)", phoneOk, "Grant") {
                    a.requestPermissions(arrayOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.ANSWER_PHONE_CALLS), 1)
                }
                val battOk = a.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(a.packageName)
                permRow("Battery exemption (keeps the service alive on Samsung)", battOk, "Allow") {
                    a.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + a.packageName)))
                }
                note("Also remove this app from Device care \u25B8 Battery \u25B8 Sleeping apps.")
            })
            p.addView(card("How the lock-screen part works") {
                note("Android 10 does not let apps draw over, or replace, Samsung's secure lock screen, and this app never tries to. " +
                    "Instead the display is a normal full-screen clock that opens above the lock screen when you wake the phone. " +
                    "Touch it once and the real lock screen (PIN / fingerprint) is right behind it. Keeping the screen on uses battery: " +
                    "choose a timeout and brightness in the Display tab.")
            })
        }
    }

    // --------------------------------------------------------------- DISPLAY
    private fun displayPage(p: LinearLayout) {
        val a = this
        val pos = listOf("Top", "Center", "Bottom")
        with(ui) {
            p.addView(card("When to show") {
                label("Start the display")
                chips(listOf("Manual only", "Every wake on lock screen", "Only while charging"), Cfg.i(a, "aod_mode", 1)) { Cfg.set(a, "aod_mode", it) }
                label("Stay on for")
                val opts = listOf(1, 5, 15, 60, 0)
                chips(listOf("1 min", "5 min", "15 min", "1 hour", "Until touched"), opts.indexOf(Cfg.i(a, "aod_timeout", 15)).coerceAtLeast(0)) { Cfg.set(a, "aod_timeout", opts[it]) }
                slider("Brightness", 0, 100, Cfg.i(a, "aod_bright", 0), { if (it == 0) "System" else "$it%" }) { Cfg.set(a, "aod_bright", it) }
                note("\"Until touched\" keeps the screen lit until you touch it or press power. It drains battery.")
                button("Test it now", true) { a.startActivity(Intent(a, AodActivity::class.java)) }
            })
            p.addView(card("Clock") {
                toggle("Show clock", Cfg.b(a, "aod_clock", true)) { Cfg.set(a, "aod_clock", it) }
                toggle("24-hour time", Cfg.b(a, "aod_24h", false)) { Cfg.set(a, "aod_24h", it) }
                toggle("Show seconds", Cfg.b(a, "aod_seconds", false)) { Cfg.set(a, "aod_seconds", it) }
                toggle("Show date", Cfg.b(a, "aod_date", true)) { Cfg.set(a, "aod_date", it) }
                slider("Clock size", 40, 140, Cfg.i(a, "aod_clock_size", 72), { "$it sp" }) { Cfg.set(a, "aod_clock_size", it) }
                label("Font")
                chips(listOf("Sans", "Light", "Serif", "Mono", "Condensed"), Cfg.i(a, "font", 1)) { Cfg.set(a, "font", it) }
            })
            p.addView(card("Positions") {
                label("Clock & date"); chips(pos, Cfg.i(a, "pos_clock", 1)) { Cfg.set(a, "pos_clock", it) }
                label("Thought"); chips(pos, Cfg.i(a, "pos_thought", 1)) { Cfg.set(a, "pos_thought", it) }
                label("Now Bar pill"); chips(pos, Cfg.i(a, "pos_pill", 2)) { Cfg.set(a, "pos_pill", it) }
                label("Alignment"); chips(listOf("Left", "Center", "Right"), Cfg.i(a, "aod_align", 1)) { Cfg.set(a, "aod_align", it) }
            })
            p.addView(card("Extras") {
                toggle("Show Now Bar pill on the display", Cfg.b(a, "aod_pill", true)) { Cfg.set(a, "aod_pill", it) }
                toggle("Slowly shift content (protects the screen from burn-in)", Cfg.b(a, "aod_shift", true)) { Cfg.set(a, "aod_shift", it) }
                toggle("Show \"Made by Raghav Gaur\" at the bottom", Cfg.b(a, "show_credit", true)) { Cfg.set(a, "show_credit", it) }
            })
        }
    }

    // -------------------------------------------------------------- THOUGHTS
    private fun thoughtsPage(p: LinearLayout) {
        val a = this
        with(ui) {
            p.addView(card("Thought right now") {
                addView(text(Thoughts.current(a), 17f, fg).apply { setLineSpacing(0f, 1.2f); setPadding(0, 0, 0, dp(6)) })
                note("Library: ${Thoughts.poolSize(a)} thoughts \u2022 changes every ${intervalText(Cfg.i(a, "th_interval", 60))}")
                buttonRow(
                    B("Next thought") { Cfg.set(a, "th_skip", Cfg.i(a, "th_skip", 0) + 1); render() },
                    B("Shuffle order") { Cfg.set(a, "th_seed", (1..99999).random()); render() })
            })
            p.addView(card("Change every") {
                val iv = listOf(10, 30, 60, 180, 360, 1440)
                val cur = Cfg.i(a, "th_interval", 60)
                val sel = if (iv.contains(cur)) iv.indexOf(cur) else 6
                chips(listOf("10 min", "30 min", "1 hour", "3 hours", "6 hours", "24 hours", "Custom"), sel) {
                    if (it < 6) { Cfg.set(a, "th_interval", iv[it]); render() }
                }
                label("Custom (minutes, 1\u201310080)")
                etCustom = input("Minutes", cur.toString(), true)
                button("Apply custom time") {
                    val m = etCustom?.text.toString().toIntOrNull()
                    if (m != null && m in 1..10080) { Cfg.set(a, "th_interval", m); render() }
                    else Toast.makeText(a, "Enter 1 to 10080 minutes", Toast.LENGTH_SHORT).show()
                }
                note("Default is one new thought per hour. The same thought stays for the whole period.")
            })
            p.addView(card("Library") {
                toggle("Use the built-in 10,000 thoughts", Cfg.b(a, "th_builtin", true)) { Cfg.set(a, "th_builtin", it); Thoughts.invalidate(); render() }
                note("Your own thoughts: ${Thoughts.custom(a).size}")
                etThought = input("Write your own thought", "", false)
                buttonRow(
                    B("Add") {
                        val t = etThought?.text.toString()
                        if (t.isNotBlank()) { Thoughts.addCustom(a, t); render() }
                    },
                    B("Import .txt") {
                        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
                        i.addCategory(Intent.CATEGORY_OPENABLE); i.type = "text/plain"
                        a.startActivityForResult(i, reqTxt)
                    },
                    B("Clear mine") {
                        AlertDialog.Builder(a).setTitle("Delete all your own thoughts?")
                            .setPositiveButton("Delete") { _, _ -> Thoughts.clearCustom(a); render() }
                            .setNegativeButton("Cancel", null).show()
                    })
                note("Import a plain text file with one thought per line.")
            })
            p.addView(card("On the display") {
                toggle("Show a thought", Cfg.b(a, "th_show", true)) { Cfg.set(a, "th_show", it) }
                slider("Text size", 12, 32, Cfg.i(a, "th_size", 18), { "$it sp" }) { Cfg.set(a, "th_size", it) }
            })
        }
    }

    // ---------------------------------------------------------------- THEMES
    private fun themePreview(): View {
        val a = this
        val box = FrameLayout(this)
        val img = ThemeStore.imageFile(this)
        if (Cfg.i(this, "bg_type", 0) == 2 && img.exists()) {
            val iv = ImageView(this)
            iv.scaleType = ImageView.ScaleType.CENTER_CROP
            iv.setImageBitmap(BitmapFactory.decodeFile(img.path, BitmapFactory.Options().apply { inSampleSize = 4 }))
            box.addView(iv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        } else {
            box.background = ThemeStore.bgDrawable(this)
        }
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER
        val tf = ThemeStore.typeface(this)
        val clock = ui.text("10:42", 44f, ThemeStore.text(this))
        clock.typeface = tf
        col.addView(clock)
        col.addView(ui.text("Tuesday, 8 December", 13f, ThemeStore.text(this)))
        val pill = ui.text("\u266A  Now playing", 13f, ThemeStore.pillText(this), true)
        pill.setPadding(ui.dp(16), ui.dp(9), ui.dp(16), ui.dp(9))
        pill.background = ui.round(ThemeStore.pillColor(this), Cfg.i(this, "pill_radius", 22))
        col.addView(pill, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.dp(12) })
        box.addView(col, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val holder = FrameLayout(a)
        holder.addView(box, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(190)))
        holder.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = ui.dp(12) }
        return holder
    }

    private fun themesPage(p: LinearLayout) {
        val a = this
        p.addView(themePreview())
        with(ui) {
            p.addView(card("Presets") {
                chips(ThemeStore.presets.map { it.name }, -1) { ThemeStore.apply(a, ThemeStore.presets[it]); render() }
                note("Pick a preset, then fine-tune anything below.")
            })
            p.addView(card("Background") {
                val t = Cfg.i(a, "bg_type", 0)
                chips(listOf("Solid", "Gradient", "Picture", "Video"), t.coerceIn(0, 3)) { Cfg.set(a, "bg_type", it); render() }
                if (t != 2 && t != 3) colorRow(if (t == 1) "Top color" else "Background color", ThemeStore.bg1(a)) { Cfg.set(a, "bg1", it); render() }
                if (t == 1) colorRow("Bottom color", ThemeStore.bg2(a)) { Cfg.set(a, "bg2", it); render() }
                if (t == 2) {
                    button("Choose a picture") {
                        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
                        i.addCategory(Intent.CATEGORY_OPENABLE); i.type = "image/*"
                        a.startActivityForResult(i, reqImg)
                    }
                    button("Use current phone wallpaper (snapshot)") {
                        val ok = ThemeStore.importCurrentWallpaper(a)
                        Toast.makeText(a, if (ok) "Current wallpaper snapshot applied" else "Could not read current wallpaper", Toast.LENGTH_SHORT).show()
                        render()
                    }
                    button("Remove picture") { ThemeStore.imageFile(a).delete(); Cfg.set(a, "bg_type", 0); render() }
                    slider("Darken picture", 0, 80, Cfg.i(a, "img_dim", 35), { "$it%" }) { Cfg.set(a, "img_dim", it) }
                    if (!ThemeStore.imageFile(a).exists()) note("No picture chosen yet.")
                }
                if (t == 3) {
                    button("Choose looping video") {
                        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
                        i.addCategory(Intent.CATEGORY_OPENABLE); i.type = "video/*"
                        a.startActivityForResult(i, reqVideo)
                    }
                    button("Remove video") { ThemeStore.videoFile(a).delete(); Cfg.set(a, "bg_type", 0); render() }
                    slider("Darken video", 0, 80, Cfg.i(a, "img_dim", 35), { "$it%" }) { Cfg.set(a, "img_dim", it) }
                    note(if (ThemeStore.videoFile(a).exists()) "Video ready: loops silently behind the clock while the AOD is open." else "Choose an MP4 video (up to 100 MB). Video playback uses extra battery.")
                }
            })
            p.addView(card("Colors") {
                colorRow("Clock & text", ThemeStore.text(a)) { Cfg.set(a, "text", it); render() }
                colorRow("Accent (icons, progress)", ThemeStore.accent(a)) { Cfg.set(a, "accent", it); render() }
                colorRow("Now Bar pill", ThemeStore.pillBase(a)) { Cfg.set(a, "pill", it); render() }
                slider("Pill opacity", 30, 100, Cfg.i(a, "pill_alpha", 90), { "$it%" }) { Cfg.set(a, "pill_alpha", it); render() }
                slider("Pill roundness", 8, 30, Cfg.i(a, "pill_radius", 22), { "$it dp" }) { Cfg.set(a, "pill_radius", it); render() }
            })
            p.addView(card("Font") {
                chips(listOf("Sans", "Light", "Serif", "Mono", "Condensed"), Cfg.i(a, "font", 1)) { Cfg.set(a, "font", it); render() }
            })
        }
    }

    // --------------------------------------------------------------- NOW BAR
    private fun nowBarPage(p: LinearLayout) {
        val a = this
        with(ui) {
            p.addView(card("Lock-screen pill window") {
                toggle("Small pill window on the lock screen", Prefs.pill(a)) { Prefs.setPill(a, it) }
                note("Used only when the display is set to \"Manual only\" (Display tab). Touch outside the pill hides it so it can never block unlocking.")
                slider("Distance from bottom", 0, 200, Prefs.bottomDp(a), { "$it dp" }) { Prefs.setBottomDp(a, it) }
            })
            p.addView(card("Privacy") {
                toggle("Show other apps' notification text on the lock screen", Prefs.showContents(a)) { Prefs.setShowContents(a, it) }
                note("Off (default): navigation and other-app activities show only the app name and no action buttons.")
            })
            p.addView(card("Activities to show") {
                Kind.values().filter { it != Kind.OTHER }.forEach { k ->
                    toggle(k.label, Prefs.kindOn(a, k)) { Prefs.setKindOn(a, k, it) }
                }
            })
        }
    }

    // ----------------------------------------------------------------- TOOLS
    private fun saveSports() {
        SportsStore.save(this, etA?.text.toString(), etB?.text.toString(), etStatus?.text.toString())
    }

    private fun toolsPage(p: LinearLayout) {
        val a = this
        with(ui) {
            p.addView(card("Stopwatch") {
                buttonRow(B("Start") { TimerEngine.swStart(a) }, B("Pause") { TimerEngine.swPause(a) }, B("Reset") { TimerEngine.swReset(a) })
            })
            p.addView(card("Countdown timer") {
                etMin = input("Minutes", "", true)
                buttonRow(
                    B("Start") {
                        val m = etMin?.text.toString().toLongOrNull()
                        if (m == null || m <= 0L) Toast.makeText(a, "Enter minutes", Toast.LENGTH_SHORT).show()
                        else TimerEngine.tmStartNew(a, m * 60_000L)
                    },
                    B("Pause") { TimerEngine.tmPause(a) },
                    B("Cancel") { TimerEngine.tmCancel(a) })
            })
            p.addView(card("Sports score (manual)") {
                note("No live feed: enter the teams and update the score yourself, here or from the pill.")
                toggle("Show sports score", SportsStore.on(a)) { SportsStore.setOn(a, it) }
                etA = input("Team A", SportsStore.teamA(a), false)
                etB = input("Team B", SportsStore.teamB(a), false)
                etStatus = input("Status (e.g. 2nd half 67')", SportsStore.status(a), false)
                label("Score: ${SportsStore.teamA(a).ifBlank { "Home" }} ${SportsStore.score(a, 0)} \u2013 ${SportsStore.score(a, 1)} ${SportsStore.teamB(a).ifBlank { "Away" }}")
                buttonRow(B("Save") { saveSports(); render() }, B("A +1") { saveSports(); SportsStore.bump(a, 0, 1); render() }, B("A \u22121") { saveSports(); SportsStore.bump(a, 0, -1); render() })
                buttonRow(B("Reset") { saveSports(); SportsStore.resetScore(a); render() }, B("B +1") { saveSports(); SportsStore.bump(a, 1, 1); render() }, B("B \u22121") { saveSports(); SportsStore.bump(a, 1, -1); render() })
            })
            p.addView(card("Other ongoing activities") {
                note("Tick the apps whose ongoing notifications (downloads, recorders, rides\u2026) should appear. Navigation apps are always included.")
                val svc = NowBarListenerService.instance
                if (svc == null) {
                    note("Grant notification access on the Home tab to list apps.")
                } else {
                    val pkgs = LinkedHashSet<String>()
                    try { svc.activeNotifications?.forEach { if (it.isOngoing && it.packageName != a.packageName) pkgs.add(it.packageName) } } catch (e: Exception) {}
                    pkgs.addAll(Prefs.allowed(a))
                    if (pkgs.isEmpty()) note("No other app has an ongoing notification right now.")
                    pkgs.forEach { pkg ->
                        toggle(NotificationSource.label(a, pkg), pkg in Prefs.allowed(a)) { on ->
                            Prefs.setAllowed(a, pkg, on)
                            NowBarListenerService.instance?.let { NotificationSource.rescan(it) }
                        }
                    }
                    button("Refresh list") { render() }
                }
            })
        }
    }

    // ----------------------------------------------------------------- ABOUT
    private fun aboutPage(p: LinearLayout) {
        with(ui) {
            p.addView(card("One UI Now Bar \u2013 Plus") {
                addView(text("Version 2.0", 13f, sub))
                addView(text("Made by Raghav Gaur", 20f, fg, true).apply { setPadding(0, dp(12), 0, dp(4)) })
                note("Built for the Samsung Galaxy J8 (Android 10, One UI 2).")
            })
            p.addView(card("Family") {
                val rows = listOf(
                    "Father" to "Shyam Gaur",
                    "Mother" to "Sheetal Gaur",
                    "Sisters" to "Shatakshi, Pihu, Aditi",
                    "Brothers" to "Dev, Abhijeet, Bhavya")
                rows.forEach { (role, who) ->
                    addView(text(role, 12f, sub).apply { setPadding(0, dp(8), 0, 0) })
                    addView(text(who, 16f, fg, true))
                }
            })
            p.addView(card("Good to know") {
                note("\u2022 Does not replace or imitate the lock screen; the real PIN / fingerprint screen is always one touch away.")
                note("\u2022 Needs no root. No data leaves your phone.")
                note("\u2022 Thoughts: 10,000 built-in lines made by combining hand-written parts; add your own in the Thoughts tab.")
            })
        }
    }
}
