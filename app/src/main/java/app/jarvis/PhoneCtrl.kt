package app.jarvis
import android.app.SearchManager; import android.content.*; import android.hardware.camera2.*; import android.media.*; import android.net.Uri
import android.os.*; import android.provider.*; import android.view.KeyEvent
object PhoneCtrl {
    private fun go(c: Context, i: Intent) = runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    private fun key(c: Context, code: Int) { val a = c.getSystemService(AudioManager::class.java); val t = SystemClock.uptimeMillis(); a.dispatchMediaKeyEvent(KeyEvent(t,t,KeyEvent.ACTION_DOWN,code,0)); a.dispatchMediaKeyEvent(KeyEvent(t,t,KeyEvent.ACTION_UP,code,0)) }
    private fun norm(x: String) = x.lowercase().replace(Regex("[^a-z0-9]"), "")
    private fun torch(c: Context, on: Boolean): String = runCatching { val m = c.getSystemService(CameraManager::class.java); m.setTorchMode(m.cameraIdList.first { m.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE)==true }, on); if (on) "Flashlight on." else "Flashlight off." }.getOrElse { "Couldn't toggle flashlight." }
    private fun searchApp(c: Context, pkg: String, q: String): Boolean { val i = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).putExtra(SearchManager.QUERY, q).setPackage(pkg); return go(c, i).isSuccess }
    fun run(ctx: Context, raw: String): String? {
        val tr = raw.trim(); val s = tr.lowercase().replace(Regex("^(hey |ok )?(jarvis[, ]+)?(can you |could you |please )+"), "").replace(Regex("( for me| please| now)$"), "").trim()
        val p = ctx.getSharedPreferences("jarvis_key", Context.MODE_PRIVATE)
        if (tr.startsWith("setkey ", true)) { val k = tr.substring(7).trim(); if (k.length < 10) return "Key looks too short."; p.edit().putString("url", "gemini:$k").apply(); return "Gemini key saved! Force-stop and reopen Jarvis." }
        if (s == "clearkey") { p.edit().remove("url").apply(); return "Gemini key cleared." }
        if (tr.startsWith("setvoice ", true)) { val k = tr.substring(9).trim(); if (k.length < 10) return "Key looks too short."; p.edit().putString("eleven", k).apply(); return "ElevenLabs voice saved!" }
        if (s == "clearvoice") { p.edit().remove("eleven").apply(); return "ElevenLabs voice cleared." }
        if (s == "clearmem") { Bridge.clearMem(); return "Memory cleared." }
        if ("youtube" in s && ("play" in s || "watch" in s || "search" in s || "video" in s)) { val q = s.replace(Regex("(play|watch|search|find|some|on|in|youtube|video|videos|me|a)"), " ").trim().ifEmpty { "trending" }; go(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(q)))); return "Opening YouTube for $q." }
        if (("audiomack" in s || "audio mark" in s) && ("play" in s || "listen" in s || "song" in s || "music" in s)) { val q = s.replace(Regex("(play|listen|to|on|in|audiomack|audio mark|song|music|me|a|this)"), " ").trim(); if (q.isNotEmpty() && searchApp(ctx, "com.audiomack", q)) return "Searching $q in Audiomack."; ctx.packageManager.getLaunchIntentForPackage("com.audiomack")?.let { go(ctx, it); return "Opening Audiomack." } }
        if (("light" in s || "torch" in s || "flash" in s) && "on" in s) return torch(ctx, true)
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
        if (s.startsWith("open ")) { val q = norm(s.removePrefix("open ").removeSuffix("app").trim()); val pm = ctx.packageManager; val apps = pm.getInstalledApplications(0).filter { pm.getLaunchIntentForPackage(it.packageName) != null }; val hit = apps.firstOrNull { norm(pm.getApplicationLabel(it).toString()) == q } ?: apps.firstOrNull { norm(pm.getApplicationLabel(it).toString()).contains(q) }; if (hit != null) { go(ctx, pm.getLaunchIntentForPackage(hit.packageName)!!); return "Opening ${pm.getApplicationLabel(hit)}." } }
        return null
    }
}
