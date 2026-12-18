package app.jarvis
import android.content.Context; import android.media.MediaPlayer; import android.os.*
import org.json.JSONObject; import java.io.File; import java.net.*; import kotlin.concurrent.thread
object ElevenTts {
    private var mp: MediaPlayer? = null
    private fun done(cb: () -> Unit) = Handler(Looper.getMainLooper()).post { cb() }
    fun speak(ctx: Context, text: String, onDone: () -> Unit): Boolean {
        val k = ctx.getSharedPreferences("jarvis_key", Context.MODE_PRIVATE).getString("eleven", null)?.takeIf { it.isNotBlank() } ?: return false
        val t = text.trim().take(350); if (t.isEmpty()) return false
        thread {
            try {
                val c = URL("https://api.elevenlabs.io/v1/text-to-speech/JBFqnCBsd6RMkjVDRZzb/stream?output_format=mp3_44100_64").openConnection() as HttpURLConnection
                c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 8000; c.readTimeout = 15000
                c.setRequestProperty("xi-api-key", k); c.setRequestProperty("Content-Type", "application/json")
                val vs = JSONObject().put("stability", 0.45).put("similarity_boost", 0.78).put("style", 0.35).put("use_speaker_boost", true)
                val body = JSONObject().put("text", t).put("model_id", "eleven_flash_v2_5").put("voice_settings", vs)
                c.outputStream.use { it.write(body.toString().toByteArray()) }
                val f = File(ctx.cacheDir, "jarvis_el.mp3")
                c.inputStream.use { i -> f.outputStream().use { i.copyTo(it) } }
                done { runCatching { mp?.release(); mp = MediaPlayer().apply { setDataSource(f.absolutePath); setOnCompletionListener { it.release(); mp = null; done(onDone) }; prepare(); start() } }.onFailure { done(onDone) } }
            } catch (_: Exception) { done(onDone) }
        }
        return true
    }
}
