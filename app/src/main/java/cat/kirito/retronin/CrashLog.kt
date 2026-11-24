package cat.kirito.retronin

import android.app.ActivityManager
import android.app.Application
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Registre d'errors: desa els tancaments inesperats (de Kotlin i també del codi
 * natiu de l'emulador, via ApplicationExitInfo) perquè es puguin consultar i
 * copiar des de l'app i així poder-los arreglar.
 */
object CrashLog {
    private fun file(context: Context) = File(context.filesDir, "crash_report.txt")
    private fun seenFile(context: Context) = File(context.filesDir, "crash_seen.txt")

    fun install(app: Application) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            runCatching { record(app, "Excepció al fil ${thread.name}:\n${e.stackTraceToString()}") }
            previous?.uncaughtException(thread, e)
        }
        runCatching { collectNativeExits(app) }
    }

    fun record(context: Context, text: String) {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(Date())
        val header = "RetroNin ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · Android ${Build.VERSION.RELEASE} · ${Build.MODEL}"
        file(context).appendText("=== $stamp ===\n$header\n$text\n\n")
    }

    fun read(context: Context): String? = file(context).takeIf { it.exists() && it.length() > 0 }?.readText()

    fun clear(context: Context) { file(context).delete() }

    /** Tancaments del procés anterior (inclosos els del codi natiu) que no hagin passat per Kotlin. */
    private fun collectNativeExits(context: Context) {
        if (Build.VERSION.SDK_INT < 30) return
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val lastSeen = seenFile(context).takeIf { it.exists() }?.readText()?.toLongOrNull() ?: 0L
        val exits = am.getHistoricalProcessExitReasons(context.packageName, 0, 5)
            .filter { it.timestamp > lastSeen }
            .filter {
                it.reason == ApplicationExitInfo.REASON_CRASH_NATIVE ||
                    it.reason == ApplicationExitInfo.REASON_ANR ||
                    it.reason == ApplicationExitInfo.REASON_CRASH
            }
        exits.maxOfOrNull { it.timestamp }?.let { seenFile(context).writeText(it.toString()) }
        exits.filter { it.reason != ApplicationExitInfo.REASON_CRASH } // les de Kotlin ja les tenim
            .forEach { info ->
                val kind = if (info.reason == ApplicationExitInfo.REASON_ANR) "L'app s'ha penjat (ANR)" else "Tancament del codi natiu"
                // La traça nativa ve en format binari (tombstone): en traiem només el text llegible
                val trace = runCatching {
                    info.traceInputStream?.use { it.readBytes() }?.let { bytes ->
                        val lines = String(bytes, Charsets.ISO_8859_1)
                            .split(Regex("[^\\x20-\\x7E]+"))
                            .filter { it.length >= 6 }
                        // Primer, el que importa: senyal, causa i funcions de l'emulador
                        val key = Regex("(?i)melonds|retrodroid|libretro|GLThread|SIG[A-Z]+|abort|dereference|fdsan|Cause")
                        val important = lines.filter { key.containsMatchIn(it) }.distinct().take(80)
                        (important.joinToString("\n") + "\n--- inici de la traça ---\n" + lines.joinToString("\n")).take(9000)
                    }
                }.getOrNull()
                record(context, "$kind: ${info.description ?: ""}\n${trace ?: "(sense traça)"}")
            }
    }
}

class RetroNinApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
    }
}
