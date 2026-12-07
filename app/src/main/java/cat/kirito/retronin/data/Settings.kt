package cat.kirito.retronin.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Preferències globals de l'app. Totes funcionen sense cap pagament: tot és desbloquejat. */
data class AppSettings(
    val romFolderUri: String? = null,
    val skinId: String = "lite_polar",
    val padOpacity: Float = 0.85f,
    val haptics: Boolean = true,
    val portraitScreens: String = "top-bottom",
    val landscapeScreens: String = "hybrid-top",
    val autoSaveOnExit: Boolean = true,
    val fastForwardSpeed: Int = 2,
    val filter: String = "sharp", // sharp | smooth | lcd | upscale
    val accent: String = "neo",  // color principal de la interfície
    val coverSize: String = "m",   // s | m | l
    val showTitles: Boolean = true,
    /** Mode comandament: sense botons a la pantalla i pantalles tan grans com es pugui. */
    val controllerMode: Boolean = false,
)

class SettingsRepository private constructor(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    init {
        // v0.5: en horitzontal, per defecte la pantalla principal gran (híbrida)
        if (prefs.getInt("configVersion", 1) < 2) {
            runCatching {
                val e = prefs.edit()
                e.putString("landscapeScreens", "hybrid-top")
                e.putInt("configVersion", 2)
                e.apply()
            }
        }
        // v0.8: el color per defecte passa a ser el degradat de neó
        if (prefs.getInt("configVersion", 1) < 3) {
            runCatching {
                val e = prefs.edit()
                e.putString("accent", "neo")
                e.putInt("configVersion", 3)
                e.apply()
            }
        }
    }

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun read() = AppSettings(
        romFolderUri = prefs.getString("romFolderUri", null),
        skinId = prefs.getString("skinId", "lite_polar")!!,
        padOpacity = prefs.getFloat("padOpacity", 0.85f),
        haptics = prefs.getBoolean("haptics", true),
        // "costat a costat" en vertical ja no existeix (no tenia sentit)
        portraitScreens = prefs.getString("portraitScreens", "top-bottom")!!.let { if (it == "left-right") "top-bottom" else it },
        landscapeScreens = prefs.getString("landscapeScreens", "hybrid-top")!!,
        autoSaveOnExit = prefs.getBoolean("autoSaveOnExit", true),
        fastForwardSpeed = prefs.getInt("fastForwardSpeed", 2),
        filter = prefs.getString("filter", "sharp")!!,
        accent = prefs.getString("accent", "neo")!!,
        coverSize = prefs.getString("coverSize", "m")!!,
        showTitles = prefs.getBoolean("showTitles", true),
        controllerMode = prefs.getBoolean("controllerMode", false),
    )

    fun update(block: (AppSettings) -> AppSettings) {
        val s = block(_settings.value)
        prefs.edit()
            .putString("romFolderUri", s.romFolderUri)
            .putString("skinId", s.skinId)
            .putFloat("padOpacity", s.padOpacity)
            .putBoolean("haptics", s.haptics)
            .putString("portraitScreens", s.portraitScreens)
            .putString("landscapeScreens", s.landscapeScreens)
            .putBoolean("autoSaveOnExit", s.autoSaveOnExit)
            .putInt("fastForwardSpeed", s.fastForwardSpeed)
            .putString("filter", s.filter)
            .putString("accent", s.accent)
            .putString("coverSize", s.coverSize)
            .putBoolean("showTitles", s.showTitles)
            .putBoolean("controllerMode", s.controllerMode)
            .apply()
        _settings.value = s
    }

    /** Skin triada per a un joc concret (si no n'hi ha, s'usa la global). */
    fun gameSkin(gameId: String, system: cat.kirito.retronin.systems.GameSystem = cat.kirito.retronin.systems.GameSystem.NDS): String =
        prefs.getString("skin_$gameId", null)
            ?: if (system == cat.kirito.retronin.systems.GameSystem.NDS) _settings.value.skinId else system.defaultSkin
    fun setGameSkin(gameId: String, skinId: String) {
        prefs.edit().putString("skin_$gameId", skinId).apply()
        _gameSkinVersion.value++
    }
    private val _gameSkinVersion = MutableStateFlow(0)
    val gameSkinVersion: StateFlow<Int> = _gameSkinVersion.asStateFlow()

    /** Distribucions de controls desades (JSON), una per orientació. */
    fun loadPadLayout(key: String): String? = prefs.getString("pad_$key", null)
    fun savePadLayout(key: String, json: String?) {
        // les previsualitzacions de skins desades com a imatge mostren la distribució antiga
        cat.kirito.retronin.ui.game.SkinPreviewCache.clear()
        prefs.edit().apply { if (json == null) remove("pad_$key") else putString("pad_$key", json) }.apply()
    }

    companion object {
        @Volatile private var instance: SettingsRepository? = null
        fun get(context: Context) = instance ?: synchronized(this) {
            instance ?: SettingsRepository(context.applicationContext).also { instance = it }
        }
    }
}
