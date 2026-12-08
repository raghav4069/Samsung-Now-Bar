package com.nowbar.legacy

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class B(val label: String, val fn: () -> Unit)

/** Small dark-UI toolkit used by the settings app. */
class UiKit(private val c: Context) {
    val bg = 0xFF0F1115.toInt()
    val cardBg = 0xFF1A1D24.toInt()
    val fg = 0xFFFFFFFF.toInt()
    val sub = 0xFF9AA0AA.toInt()
    val acc = 0xFF4FC3F7.toInt()
    private val wrap = ViewGroup.LayoutParams.WRAP_CONTENT
    private val match = ViewGroup.LayoutParams.MATCH_PARENT

    fun dp(v: Int) = (v * c.resources.displayMetrics.density + 0.5f).toInt()
    fun round(color: Int, r: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(r).toFloat() }

    fun text(t: String, sp: Float = 14f, color: Int = fg, bold: Boolean = false) = TextView(c).apply {
        text = t; textSize = sp; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    fun card(title: String?, build: LinearLayout.() -> Unit): View {
        val box = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = round(cardBg, 16)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        if (title != null) box.addView(text(title, 16f, fg, true).apply { setPadding(0, 0, 0, dp(6)) })
        box.build()
        box.layoutParams = LinearLayout.LayoutParams(match, wrap).apply { bottomMargin = dp(12) }
        return box
    }

    fun LinearLayout.label(t: String) { addView(text(t, 13f, sub).apply { setPadding(0, dp(10), 0, dp(4)) }) }
    fun LinearLayout.note(t: String) { addView(text(t, 12f, sub).apply { setPadding(0, dp(6), 0, 0) }) }

    fun LinearLayout.toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        addView(Switch(c).apply {
            text = label; setTextColor(fg); isChecked = checked; setPadding(0, dp(8), 0, dp(8))
            setOnCheckedChangeListener { _, v -> onChange(v) }
        })
    }

    fun LinearLayout.chips(labels: List<String>, sel: Int, onSel: (Int) -> Unit) {
        val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        val views = ArrayList<TextView>()
        labels.forEach { l ->
            val t = text(l, 13f, fg).apply { setPadding(dp(14), dp(8), dp(14), dp(8)) }
            views.add(t)
            row.addView(t, LinearLayout.LayoutParams(wrap, wrap).apply { marginEnd = dp(8) })
        }
        fun paint(s: Int) {
            views.forEachIndexed { i, v ->
                v.background = round(if (i == s) acc else 0xFF2A2F3A.toInt(), 18)
                v.setTextColor(if (i == s) 0xFF000000.toInt() else fg)
            }
        }
        views.forEachIndexed { i, v -> v.setOnClickListener { paint(i); onSel(i) } }
        paint(sel)
        addView(HorizontalScrollView(c).apply { isHorizontalScrollBarEnabled = false; addView(row) })
    }

    fun LinearLayout.slider(label: String, lo: Int, hi: Int, value: Int, fmt: (Int) -> String, onDone: (Int) -> Unit) {
        val lab = text("$label: ${fmt(value)}", 13f, sub).apply { setPadding(0, dp(10), 0, 0) }
        val sb = SeekBar(c).apply {
            max = hi - lo
            progress = value - lo
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) { lab.text = "$label: ${fmt(p + lo)}" }
                override fun onStartTrackingTouch(s: SeekBar) {}
                override fun onStopTrackingTouch(s: SeekBar) { onDone(s.progress + lo) }
            })
        }
        addView(lab); addView(sb)
    }

    fun LinearLayout.button(label: String, primary: Boolean = false, onClick: () -> Unit) {
        addView(text(label, 14f, if (primary) 0xFF000000.toInt() else fg, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(11), dp(16), dp(11))
            background = round(if (primary) acc else 0xFF2A2F3A.toInt(), 12)
            setOnClickListener { onClick() }
        }, LinearLayout.LayoutParams(match, wrap).apply { topMargin = dp(8) })
    }

    fun LinearLayout.buttonRow(vararg items: B) {
        val r = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        items.forEach { b ->
            r.addView(text(b.label, 13f, fg, true).apply {
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(11), dp(8), dp(11))
                background = round(0xFF2A2F3A.toInt(), 12)
                setOnClickListener { b.fn() }
            }, LinearLayout.LayoutParams(0, wrap, 1f).apply { marginEnd = dp(6) })
        }
        addView(r, LinearLayout.LayoutParams(match, wrap).apply { topMargin = dp(8) })
    }

    fun LinearLayout.input(hint: String, value: String, number: Boolean): EditText {
        val e = EditText(c).apply {
            this.hint = hint; setText(value); setSingleLine(); setTextColor(fg); setHintTextColor(sub)
            if (number) inputType = InputType.TYPE_CLASS_NUMBER
        }
        addView(e)
        return e
    }

    fun LinearLayout.permRow(label: String, ok: Boolean, fixLabel: String, fix: () -> Unit) {
        val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(6), 0, dp(6)) }
        row.addView(text("\u25CF ", 14f, if (ok) 0xFF66BB6A.toInt() else 0xFFFFB74D.toInt(), true))
        row.addView(text(label, 14f), LinearLayout.LayoutParams(0, wrap, 1f))
        if (!ok) row.addView(text(fixLabel, 13f, 0xFF000000.toInt(), true).apply {
            setPadding(dp(14), dp(7), dp(14), dp(7)); background = round(acc, 16); setOnClickListener { fix() }
        })
        addView(row)
    }

    fun LinearLayout.colorRow(label: String, value: Int, onPick: (Int) -> Unit) {
        var cur = value
        val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(6), 0, dp(6)) }
        val swatch = View(c).apply { background = round(cur or 0xFF000000.toInt(), 8) }
        row.addView(swatch, LinearLayout.LayoutParams(dp(34), dp(34)))
        row.addView(text(label, 14f).apply { setPadding(dp(12), 0, 0, 0) }, LinearLayout.LayoutParams(0, wrap, 1f))
        row.addView(text("Change", 13f, fg, true).apply {
            setPadding(dp(14), dp(7), dp(14), dp(7)); background = round(0xFF2A2F3A.toInt(), 16)
            setOnClickListener { pickColor(label, cur) { v -> cur = v; swatch.background = round(v, 8); onPick(v) } }
        })
        addView(row)
    }

    private fun pickColor(title: String, start: Int, done: (Int) -> Unit) {
        var color = start or 0xFF000000.toInt()
        val box = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(12), dp(20), 0) }
        val preview = View(c)
        val hex = EditText(c).apply { setSingleLine() }
        val bars = Array(3) { SeekBar(c).apply { max = 255 } }
        val shifts = intArrayOf(16, 8, 0)
        val names = arrayOf("Red", "Green", "Blue")
        fun refresh() {
            preview.background = round(color, 8)
            hex.setText(String.format("#%06X", color and 0xFFFFFF))
        }
        box.addView(preview, LinearLayout.LayoutParams(match, dp(48)))
        box.addView(hex)
        for (k in 0..2) {
            bars[k].progress = (color shr shifts[k]) and 0xFF
            bars[k].setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    color = (0xFF shl 24) or (bars[0].progress shl 16) or (bars[1].progress shl 8) or bars[2].progress
                    refresh()
                }
                override fun onStartTrackingTouch(s: SeekBar) {}
                override fun onStopTrackingTouch(s: SeekBar) {}
            })
            box.addView(TextView(c).apply { text = names[k] })
            box.addView(bars[k])
        }
        refresh()
        AlertDialog.Builder(c).setTitle(title).setView(box)
            .setPositiveButton("Apply") { _, _ ->
                val parsed = try { Color.parseColor(hex.text.toString().trim()) } catch (e: Exception) { color }
                done(parsed or 0xFF000000.toInt())
            }
            .setNegativeButton("Cancel", null).show()
    }
}
