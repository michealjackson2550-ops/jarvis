package app.jarvis
import android.content.*; import android.hardware.camera2.*; import android.media.*; import android.net.Uri
import android.os.*; import android.provider.*; import android.view.KeyEvent
object PhoneCtrl {
    private fun go(c: Context, i: Intent) = c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    private fun key(c: Context, code: Int) { val a = c.getSystemService(AudioManager::class.java); val t = SystemClock.uptimeMillis(); a.dispatchMediaKeyEvent(KeyEvent(t,t,KeyEvent.ACTION_DOWN,code,0)); a.dispatchMediaKeyEvent(KeyEvent(t,t,KeyEvent.ACTION_UP,code,0)) }
    private fun torch(c: Context, on: Boolean): String = runCatching { val m = c.getSystemService(CameraManager::class.java); m.setTorchMode(m.cameraIdList.first { m.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE)==true }, on); if (on) "Flashlight on." else "Flashlight off." }.getOrElse { "Couldn't toggle flashlight." }
    fun run(ctx: Context, raw: String): String? {
        val tr = raw.trim(); val s = tr.lowercase().replace(Regex("^(hey |ok )?(jarvis[, ]+)?(can you |could you |please )+"), "").replace(Regex("( for me| please| app| now)$"), "").trim()
        if (tr.startsWith("setkey ", true)) { val k = tr.substring(7).trim(); if (k.length < 10) return "Key looks too short."; ctx.getSharedPreferences("jarvis_key", Context.MODE_PRIVATE).edit().putString("url", "gemini:$k").apply(); return "Gemini key saved! Force-stop and reopen Jarvis." }
        if (tr.startsWith("setvoice ", true)) { val k = tr.substring(9).trim(); if (k.length < 10) return "Key looks too short."; ctx.getSharedPreferences("jarvis_key", Context.MODE_PRIVATE).edit().putString("eleven", k).apply(); return "ElevenLabs voice saved!" }
        if (s == "clearvoice") { ctx.getSharedPreferences("jarvis_key", Context.MODE_PRIVATE).edit().remove("eleven").apply(); return "ElevenLabs voice cleared." }
        if (s == "clearkey") { ctx.getSharedPreferences("jarvis_key", Context.MODE_PRIVATE).edit().remove("url").apply(); return "Gemini key cleared." }
        if (("light" in s || "torch" in s || "flash" in s) && ("on" in s || "turn on" in s)) return torch(ctx, true)
        if (("light" in s || "torch" in s || "flash" in s) && "off" in s) return torch(ctx, false)
        val am = ctx.getSystemService(AudioManager::class.java)
        if ("volume up" in s || "louder" in s) { am.adjustVolume(AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI); return "Volume up." }
        if ("volume down" in s || "quieter" in s) { am.adjustVolume(AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI); return "Volume down." }
        if (s == "mute" || "mute volume" in s) { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI); return "Muted." }
        if ("pause" in s || "play music" in s || "resume" in s) { key(ctx, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); return "Done." }
        if ("next song" in s || "next track" in s || "skip" in s) { key(ctx, KeyEvent.KEYCODE_MEDIA_NEXT); return "Skipped." }
        if ("previous song" in s || "last song" in s) { key(ctx, KeyEvent.KEYCODE_MEDIA_PREVIOUS); return "Previous track." }
        if ("bluetooth" in s) { go(ctx, Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); return "Opening Bluetooth." }
        if ("wifi" in s || "wi-fi" in s || "internet" in s) { go(ctx, Intent(if (Build.VERSION.SDK_INT>=29) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_WIFI_SETTINGS)); return "Opening Wi-Fi." }
        if ("camera" in s && "open" in s) { go(ctx, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)); return "Opening camera." }
        if (s == "settings" || s == "open settings") { go(ctx, Intent(Settings.ACTION_SETTINGS)); return "Opening settings." }
        if (s.startsWith("call ") || s.startsWith("dial ")) { val n = tr.replace(Regex("[^0-9+#*]"), ""); if (n.length >= 3) { go(ctx, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$n"))); return "Dialing $n." }; go(ctx, Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)); return "Opening contacts." }
        if ("contact" in s) { go(ctx, Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)); return "Opening contacts." }
        if (s.startsWith("open ")) { val q = s.removePrefix("open ").trim(); val pm = ctx.packageManager; val hit = pm.getInstalledApplications(0).firstOrNull { pm.getApplicationLabel(it).toString().lowercase().contains(q) && pm.getLaunchIntentForPackage(it.packageName) != null }; if (hit != null) { go(ctx, pm.getLaunchIntentForPackage(hit.packageName)!!); return "Opening ${pm.getApplicationLabel(hit)}." } }
        return null
    }
}
