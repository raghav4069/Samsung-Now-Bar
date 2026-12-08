package com.nowbar.legacy

import android.content.Context

/** Tiny typed settings store for the Plus features. */
object Cfg {
    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("cfg2", Context.MODE_PRIVATE)
    fun i(c: Context, k: String, d: Int) = sp(c).getInt(k, d)
    fun b(c: Context, k: String, d: Boolean) = sp(c).getBoolean(k, d)
    fun s(c: Context, k: String, d: String) = sp(c).getString(k, d) ?: d
    fun set(c: Context, k: String, v: Int) { sp(c).edit().putInt(k, v).apply() }
    fun set(c: Context, k: String, v: Boolean) { sp(c).edit().putBoolean(k, v).apply() }
    fun set(c: Context, k: String, v: String) { sp(c).edit().putString(k, v).apply() }
}
