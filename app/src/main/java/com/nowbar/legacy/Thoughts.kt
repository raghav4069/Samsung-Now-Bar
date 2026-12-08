package com.nowbar.legacy

import android.content.Context
import android.net.Uri
import java.io.File

/** Built-in pool (assets/thoughts.txt, 10,000 lines) + the user's own thoughts. One is picked per time slot. */
object Thoughts {
    private var builtin: List<String>? = null
    private var cache: List<String>? = null

    private fun customFile(c: Context) = File(c.filesDir, "custom_thoughts.txt")
    fun invalidate() { cache = null }

    private fun loadBuiltin(c: Context): List<String> {
        builtin?.let { return it }
        val l = c.assets.open("thoughts.txt").bufferedReader().use { r -> r.readLines().filter { it.isNotBlank() } }
        builtin = l
        return l
    }

    fun custom(c: Context): List<String> {
        val f = customFile(c)
        return if (f.exists()) f.readLines().filter { it.isNotBlank() } else emptyList()
    }

    fun addCustom(c: Context, text: String) {
        val t = text.trim().replace("\n", " ")
        if (t.isEmpty()) return
        customFile(c).appendText(t + "\n")
        invalidate()
    }

    fun importFile(c: Context, uri: Uri): Int {
        val lines = c.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readLines() } ?: return 0
        val clean = lines.map { it.trim() }.filter { it.length in 3..400 }.distinct()
        if (clean.isEmpty()) return 0
        customFile(c).appendText(clean.joinToString("\n") + "\n")
        invalidate()
        return clean.size
    }

    fun clearCustom(c: Context) { customFile(c).delete(); invalidate() }

    fun pool(c: Context): List<String> {
        cache?.let { return it }
        val l = ArrayList<String>()
        if (Cfg.b(c, "th_builtin", true)) l.addAll(loadBuiltin(c))
        l.addAll(custom(c))
        if (l.isEmpty()) l.add("Add your own thoughts in the Thoughts tab.")
        cache = l
        return l
    }

    fun poolSize(c: Context) = pool(c).size

    private fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)

    /** Same slot -> same thought (survives restarts); a new slot every interval; "skip"/"seed" let the user shuffle. */
    fun current(c: Context): String {
        val p = pool(c)
        val n = p.size.toLong()
        val interval = maxOf(1, Cfg.i(c, "th_interval", 60)) * 60_000L
        val slot = System.currentTimeMillis() / interval + Cfg.i(c, "th_skip", 0)
        var mult = 7919L
        while (gcd(mult, n) != 1L) mult++
        val idx = Math.floorMod(slot * mult + Cfg.i(c, "th_seed", 17), n).toInt()
        return p[idx]
    }
}
