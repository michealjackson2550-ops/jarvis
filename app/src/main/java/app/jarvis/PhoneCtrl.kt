package app.jarvis

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.provider.Settings

object PhoneCtrl {
    fun run(ctx: Context, raw: String): String? {
        val tr = raw.trim()
        if (tr.startsWith("setkey ", true)) { val k = tr.substring(7).trim(); if (k.length < 10) return "Key looks too short."; ctx.getSharedPreferences("jarvis_key", Context.MODE_PRIVATE).edit().putString("url", "gemini:$k").apply(); return "Gemini key saved! Close and reopen Jarvis." }
        if (tr.equals("clearkey", true)) { ctx.getSharedPreferences("jarvis_key", Context.MODE_PRIVATE).edit().remove("url").apply(); return "Gemini key cleared." }
        val t = raw.lowercase().trim()
        if (Regex("(torch|light|flash).*\\bon\\b|\\bon\\b.*(torch|light|flash)").containsMatchIn(t)) {
            return torch(ctx, true)
        }
        if (Regex("(torch|light|flash).*\\boff\\b|\\boff\\b.*(torch|light|flash)").containsMatchIn(t)) {
            return torch(ctx, false)
        }
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if ("volume up" in t || "louder" in t) {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
            return "Volume up."
        }
        if ("volume down" in t || "quieter" in t) {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
            return "Volume down."
        }
        if ("mute" in t || "silent" in t) {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, AudioManager.FLAG_SHOW_UI)
            return "Muted."
        }
        if ("bluetooth" in t) {
            ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return "Opened Bluetooth toggle (Android blocks silent switching)."
        }
        if ("wifi" in t || "wi-fi" in t || "internet" in t) {
            val act = if (Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_WIFI_SETTINGS
            ctx.startActivity(Intent(act).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return "Opened Wi-Fi panel."
        }
        return null
    }
    private fun torch(ctx: Context, on: Boolean): String = try {
        val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cm.cameraIdList.first()
        cm.setTorchMode(id, on)
        if (on) "Flashlight on." else "Flashlight off."
    } catch (e: Exception) { "Could not toggle flashlight." }
}
