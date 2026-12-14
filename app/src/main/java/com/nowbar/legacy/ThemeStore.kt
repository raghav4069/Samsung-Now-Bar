package com.nowbar.legacy

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

class Preset(val name: String, val bg1: Int, val bg2: Int, val text: Int, val accent: Int, val pill: Int)

object ThemeStore {
    val presets = listOf(
        Preset("AMOLED Black", 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF8AB4F8.toInt(), 0xFF1C1C1E.toInt()),
        Preset("Samsung Blue", 0xFF0B1F3A.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF4FC3F7.toInt(), 0xFF132B4D.toInt()),
        Preset("Sunset", 0xFF2D0F3F.toInt(), 0xFFFF7E5F.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFD166.toInt(), 0xFF2A1033.toInt()),
        Preset("Forest", 0xFF06231A.toInt(), 0xFF0B3D2E.toInt(), 0xFFE8F5E9.toInt(), 0xFF81C784.toInt(), 0xFF0F2F25.toInt()),
        Preset("Rose", 0xFF2A0A18.toInt(), 0xFF5C1A3A.toInt(), 0xFFFFE6F0.toInt(), 0xFFFF80AB.toInt(), 0xFF3A0F25.toInt()),
        Preset("Ocean", 0xFF001F3F.toInt(), 0xFF006B8F.toInt(), 0xFFEAFBFF.toInt(), 0xFF7FDBFF.toInt(), 0xFF023047.toInt()),
        Preset("Paper Light", 0xFFF5F1E8.toInt(), 0xFFE9E2D0.toInt(), 0xFF1B1B1B.toInt(), 0xFF6D4C41.toInt(), 0xFFFFFFFF.toInt()),
        Preset("Graphite", 0xFF121212.toInt(), 0xFF2C2C2C.toInt(), 0xFFEDEDED.toInt(), 0xFFBDBDBD.toInt(), 0xFF1E1E1E.toInt())
    )

    fun apply(c: Context, p: Preset) {
        Cfg.set(c, "bg1", p.bg1); Cfg.set(c, "bg2", p.bg2); Cfg.set(c, "text", p.text)
        Cfg.set(c, "accent", p.accent); Cfg.set(c, "pill", p.pill)
        Cfg.set(c, "bg_type", if (p.bg1 == p.bg2) 0 else 1)
    }

    fun bg1(c: Context) = Cfg.i(c, "bg1", 0xFF000000.toInt())
    fun bg2(c: Context) = Cfg.i(c, "bg2", 0xFF000000.toInt())
    fun text(c: Context) = Cfg.i(c, "text", 0xFFFFFFFF.toInt())
    fun accent(c: Context) = Cfg.i(c, "accent", 0xFF8AB4F8.toInt())
    fun pillBase(c: Context) = Cfg.i(c, "pill", 0xFF1C1C1E.toInt())

    fun bgDrawable(c: Context): Drawable =
        if (Cfg.i(c, "bg_type", 0) == 1) GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(bg1(c), bg2(c)))
        else ColorDrawable(bg1(c))

    fun pillColor(c: Context): Int {
        val a = Cfg.i(c, "pill_alpha", 90) * 255 / 100
        return (pillBase(c) and 0x00FFFFFF) or (a shl 24)
    }

    fun pillText(c: Context): Int {
        val p = pillBase(c)
        val l = 0.299 * Color.red(p) + 0.587 * Color.green(p) + 0.114 * Color.blue(p)
        return if (l > 150) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()
    }

    fun typeface(c: Context): Typeface = when (Cfg.i(c, "font", 1)) {
        0 -> Typeface.SANS_SERIF
        1 -> Typeface.create("sans-serif-light", Typeface.NORMAL)
        2 -> Typeface.SERIF
        3 -> Typeface.MONOSPACE
        else -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
    }

    fun imageFile(c: Context) = File(c.filesDir, "bg.jpg")
    fun videoFile(c: Context) = File(c.filesDir, "bg_video.mp4")

    /** Imports a still image and keeps a private app copy so the AOD does not depend on URI grants. */
    fun importImage(c: Context, uri: Uri): Boolean {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return false
            imageFile(c).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            videoFile(c).delete()
            Cfg.set(c, "bg_type", 2)
            true
        } catch (e: Exception) { false }
    }

    /** Imports a muted looping-video source; limit the private copy to 100 MB for older phones. */
    fun importVideo(c: Context, uri: Uri): Boolean {
        return try {
            val input = c.contentResolver.openInputStream(uri) ?: return false
            val temp = File(c.filesDir, "bg_video.tmp")
            var total = 0L
            input.use { source ->
                FileOutputStream(temp).use { output ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        val n = source.read(buffer)
                        if (n < 0) break
                        total += n
                        if (total > 100L * 1024L * 1024L) { temp.delete(); return false }
                        output.write(buffer, 0, n)
                    }
                }
            }
            if (total == 0L) { temp.delete(); return false }
            if (!temp.renameTo(videoFile(c))) {
                temp.copyTo(videoFile(c), overwrite = true)
                temp.delete()
            }
            imageFile(c).delete()
            Cfg.set(c, "bg_type", 3)
            true
        } catch (e: Exception) {
            File(c.filesDir, "bg_video.tmp").delete()
            false
        }
    }

    /**
     * Android does not expose another app's live-wallpaper animation as a drawable/video surface.
     * This saves the currently visible system wallpaper as a still-image snapshot.
     */
    fun importCurrentWallpaper(c: Context): Boolean {
        return try {
            val drawable = WallpaperManager.getInstance(c).drawable ?: return false
            val metrics = c.resources.displayMetrics
            val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: metrics.widthPixels
            val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: metrics.heightPixels
            val scale = minOf(1f, 1600f / maxOf(w, h))
            val bitmap = Bitmap.createBitmap((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            FileOutputStream(imageFile(c)).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            videoFile(c).delete()
            Cfg.set(c, "bg_type", 2)
            true
        } catch (e: Exception) { false }
    }
}
