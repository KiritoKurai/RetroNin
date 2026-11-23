package cat.kirito.retronin.ui.game

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import cat.kirito.retronin.skins.SkinGeometry
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.lifecycleScope
import cat.kirito.retronin.data.Game
import cat.kirito.retronin.data.LibraryRepository
import cat.kirito.retronin.data.SettingsRepository
import cat.kirito.retronin.emu.MelonDs
import cat.kirito.retronin.emu.Saves
import cat.kirito.retronin.input.PadControl
import cat.kirito.retronin.input.PadItem
import cat.kirito.retronin.input.PadLayout
import cat.kirito.retronin.skins.Skins
import cat.kirito.retronin.ui.theme.RetroNinTheme
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import com.swordfish.libretrodroid.ShaderConfig
import com.swordfish.libretrodroid.Variable
import com.swordfish.libretrodroid.ViewportAlignment
import com.swordfish.libretrodroid.VirtualFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class GameActivity : ComponentActivity() {

    private lateinit var game: Game
    private lateinit var saves: Saves
    private lateinit var retroView: GLRetroView
    private var romFd: ParcelFileDescriptor? = null

    private val settingsRepo by lazy { SettingsRepository.get(this) }

    // Cicle de vida propi per a l'emulador: així el podem pausar quan s'obre el menú.
    private val emuOwner = object : LifecycleOwner {
        val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
    }
    private var activityState = Lifecycle.State.INITIALIZED

    // Estat de la UI
    private var menuOpen by mutableStateOf(false)
    private var editing by mutableStateOf(false)
    private var fastForward by mutableStateOf(false)
    private var portrait by mutableStateOf(true)
    private var layout by mutableStateOf<PadLayout?>(null)
    private var geometry: SkinGeometry? = null
    private var skinId by mutableStateOf(Skins.DEFAULT_ID)
    private var viewportPending = true
    private var selectedControl by mutableStateOf<PadControl?>(null)
    private var gameReady = false

    private val emulationRunning get() = emuOwner.registry.currentState.isAtLeast(Lifecycle.State.RESUMED)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemBars()

        val found = intent.getStringExtra(EXTRA_GAME_ID)?.let { LibraryRepository.get(this).find(it) }
        if (found == null) {
            Toast.makeText(this, "No s'ha trobat el joc", Toast.LENGTH_LONG).show()
            finish(); return
        }
        game = found
        saves = Saves(this, game.saveName)
        LibraryRepository.get(this).markPlayed(game.id)

        val fd = runCatching { contentResolver.openFileDescriptor(Uri.parse(game.uri), "r") }.getOrNull()
        if (fd == null) {
            Toast.makeText(this, "No es pot obrir la ROM. Torna a triar la carpeta.", Toast.LENGTH_LONG).show()
            finish(); return
        }
        romFd = fd

        portrait = resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE
        val settings = settingsRepo.settings.value
        skinId = settingsRepo.gameSkin(game.id)

        val data = GLRetroViewData(this).apply {
            coreFilePath = MelonDs.CORE_LIB
            gameVirtualFiles = listOf(VirtualFile(game.fileName, fd))
            systemDirectory = File(filesDir, "system").apply { mkdirs() }.absolutePath
            savesDirectory = saves.savesPath
            variables = MelonDs.defaultVariables(screenLayoutFor(portrait))
                .map { Variable(it.key, it.value) }.toTypedArray()
            saveRAMState = saves.readSram()
            shader = shaderFor(settings.filter)
            viewportAlignment = ViewportAlignment.CENTER
            preferLowLatencyAudio = true
            rumbleEventsEnabled = false
        }
        retroView = GLRetroView(this, data)
        emuOwner.registry.addObserver(retroView)

        // Sincronitza el cicle de vida de l'emulador amb el de l'activitat (excepte si el menú és obert)
        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            activityState = event.targetState
            syncEmuLifecycle()
        })

        // En el primer fotograma: carrega la desada automàtica si l'usuari ha triat "Continuar"
        lifecycleScope.launch {
            retroView.getGLRetroEvents().first { it is GLRetroView.GLRetroEvents.FrameRendered }
            gameReady = true
            applyViewportIfPossible()
            if (intent.getBooleanExtra(EXTRA_RESUME, false)) {
                saves.readState(Saves.AUTO_SLOT)?.let { retroView.unserializeState(it) }
            }
        }
        lifecycleScope.launch {
            retroView.getGLRetroErrors().collect {
                Toast.makeText(this@GameActivity, "Error de l'emulador ($it)", Toast.LENGTH_LONG).show()
                finish()
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    editing -> finishEditing(save = true)
                    menuOpen -> closeMenu()
                    else -> openMenu()
                }
            }
        })

        setContent {
            RetroNinTheme {
                val s by settingsRepo.settings.collectAsState()
                val skin = Skins.byId(skinId)
                BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
                    val d = LocalDensity.current
                    val wPx = with(d) { maxWidth.toPx() }
                    val hPx = with(d) { maxHeight.toPx() }
                    val sideBySide = (if (wPx < hPx) s.portraitScreens else s.landscapeScreens) == "left-right"
                    val g = remember(wPx, hPx, sideBySide) { SkinGeometry.compute(wPx, hPx, d.density, sideBySide = sideBySide) }
                    LaunchedEffect(g) {
                        geometry = g
                        if (!editing) layout = loadLayout()
                        viewportPending = true
                        applyViewportIfPossible()
                    }

                    AndroidView(factory = { retroView }, modifier = Modifier.fillMaxSize())
                    ConsoleBody(skin, g, layout)

                    val currentLayout = layout ?: return@BoxWithConstraints
                    GamePadOverlay(
                        layout = currentLayout,
                        skin = skin,
                        opacity = s.padOpacity,
                        haptics = s.haptics,
                        fastForwardOn = fastForward,
                        listener = padListener,
                        geometry = g,
                        editMode = editing,
                        selected = selectedControl,
                        onSelect = { selectedControl = it },
                        onItemChanged = { layout = currentLayout.replace(it) },
                    )

                    if (editing) {
                        LayoutEditorBar(
                            selected = selectedControl?.let { c -> currentLayout.items.first { it.control == c } },
                            onChange = { layout = currentLayout.replace(it) },
                            onReset = { layout = g.defaultLayout() },
                            onDone = { finishEditing(save = true) },
                            onCancel = { finishEditing(save = false) },
                        )
                    }

                    if (menuOpen) {
                        PauseMenu(
                            game = game,
                            saves = saves,
                            settings = s,
                            onResume = ::closeMenu,
                            onSaveState = ::saveState,
                            onLoadState = ::loadState,
                            onReset = { retroView.reset(useEmulationThread = false); closeMenu() },
                            onEditControls = {
                                menuOpen = false
                                editing = true
                                syncEmuLifecycle()
                            },
                            skinId = skinId,
                            onSkin = { id -> skinId = id; settingsRepo.setGameSkin(game.id, id) },
                            onOpacity = { v -> settingsRepo.update { it.copy(padOpacity = v) } },
                            onFilter = { f ->
                                settingsRepo.update { it.copy(filter = f) }
                                retroView.shader = shaderFor(f)
                            },
                            onScreens = { value ->
                                settingsRepo.update {
                                    if (portrait) it.copy(portraitScreens = value) else it.copy(landscapeScreens = value)
                                }
                                applyScreenLayout()
                            },
                            portrait = portrait,
                            onQuit = ::quit,
                        )
                    }
                }
            }
        }
    }

    private val padListener = object : PadListener {
        override fun onKey(keyCode: Int, pressed: Boolean) {
            retroView.sendKeyEvent(if (pressed) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP, keyCode)
        }
        override fun onDpad(x: Float, y: Float) {
            retroView.sendMotionEvent(GLRetroView.MOTION_SOURCE_DPAD, x, y)
        }
        override fun onMenu() = openMenu()
        override fun onFastForward() {
            fastForward = !fastForward
            retroView.frameSpeed = if (fastForward) settingsRepo.settings.value.fastForwardSpeed else 1
        }
    }

    // ---------- Menú i pausa ----------

    private fun openMenu() {
        if (menuOpen) return
        // Desa la SRAM mentre l'emulació encara corre (fil d'emulació segur)
        persistSram(useEmulationThread = emulationRunning)
        menuOpen = true
        syncEmuLifecycle()
    }

    private fun closeMenu() {
        menuOpen = false
        syncEmuLifecycle()
        applyViewportIfPossible()
        hideSystemBars()
    }

    private fun syncEmuLifecycle() {
        val target = if ((menuOpen || editing) && activityState.isAtLeast(Lifecycle.State.STARTED))
            Lifecycle.State.STARTED else activityState
        // El registre no pot tornar a INITIALIZED un cop creat
        if (target == Lifecycle.State.INITIALIZED) return
        if (emuOwner.registry.currentState == Lifecycle.State.DESTROYED) return
        emuOwner.registry.currentState = target
    }

    private fun finishEditing(save: Boolean) {
        if (save) layout?.let { settingsRepo.savePadLayout(layoutKey(), it.toJson()) }
        else layout = loadLayout()
        editing = false
        selectedControl = null
        syncEmuLifecycle()
        applyViewportIfPossible()
    }

    // ---------- Desades ----------

    private fun saveState(slot: Int) {
        if (!gameReady) return
        val data = runCatching { retroView.serializeState(useEmulationThread = emulationRunning) }.getOrNull()
        if (data == null || data.isEmpty()) {
            toast("No s'ha pogut desar"); return
        }
        lifecycleScope.launch(Dispatchers.IO) { saves.writeState(slot, data) }
        toast("Desat a la ranura $slot")
        closeMenu()
    }

    private fun loadState(slot: Int) {
        if (!gameReady) return
        val data = saves.readState(slot) ?: run { toast("Ranura buida"); return }
        val ok = runCatching { retroView.unserializeState(data, useEmulationThread = emulationRunning) }.getOrDefault(false)
        toast(if (ok) "Carregat" else "No s'ha pogut carregar")
        if (ok) closeMenu()
    }

    private fun persistSram(useEmulationThread: Boolean) {
        if (!gameReady) return
        val sram = runCatching { retroView.serializeSRAM(useEmulationThread) }.getOrNull() ?: return
        saves.writeSram(sram)
    }

    private fun quit() {
        persistAll()
        finish()
    }

    private fun persistAll() {
        if (!gameReady) return
        val running = emulationRunning
        persistSram(running)
        if (settingsRepo.settings.value.autoSaveOnExit) {
            runCatching { retroView.serializeState(running) }.getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.let { saves.writeState(Saves.AUTO_SLOT, it) }
        }
    }

    override fun onPause() {
        // Desa abans que l'emulador es pausi (així funciona si es tanca l'app des de recents)
        persistAll()
        super.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (emuOwner.registry.currentState != Lifecycle.State.INITIALIZED) {
            emuOwner.registry.currentState = Lifecycle.State.DESTROYED
        }
        runCatching { romFd?.close() }
    }

    // ---------- Orientació i pantalles ----------

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val newPortrait = newConfig.orientation != Configuration.ORIENTATION_LANDSCAPE
        if (newPortrait != portrait) {
            if (editing) finishEditing(save = true)
            portrait = newPortrait
            applyScreenLayout()
        }
        hideSystemBars()
    }

    /** Col·loca la imatge del joc dins del marc de la skin. Només amb l'emulació en marxa. */
    private fun applyViewportIfPossible() {
        val g = geometry ?: return
        if (!viewportPending || !gameReady || !emulationRunning) return
        retroView.viewport = g.normalizedScreen
        viewportPending = false
    }

    private fun applyScreenLayout() {
        if (gameReady) retroView.updateVariables(Variable(MelonDs.SCREEN_LAYOUT, screenLayoutFor(portrait)))
    }

    private fun screenLayoutFor(portrait: Boolean): String {
        val s = settingsRepo.settings.value
        return if (portrait) s.portraitScreens else s.landscapeScreens
    }

    private fun layoutKey(): String {
        val sideBySide = screenLayoutFor(portrait) == "left-right"
        return "v3_" + (if (portrait) "portrait" else "landscape") + if (sideBySide) "_lr" else ""
    }

    private fun loadLayout(): PadLayout? {
        val g = geometry ?: return null
        return PadLayout.fromJson(settingsRepo.loadPadLayout(layoutKey()), g.defaultLayout())
    }

    // ---------- Comandaments físics ----------

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val fromGamepad = event.isFromSource(InputDevice.SOURCE_GAMEPAD) || event.isFromSource(InputDevice.SOURCE_JOYSTICK)
        if (fromGamepad && !menuOpen && !editing) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BUTTON_MODE, KeyEvent.KEYCODE_BUTTON_THUMBR -> {
                    if (event.action == KeyEvent.ACTION_DOWN) openMenu(); return true
                }
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    retroView.sendKeyEvent(event.action, event.keyCode); return true
                }
            }
            if (KeyEvent.isGamepadButton(event.keyCode)) {
                retroView.sendKeyEvent(event.action, event.keyCode)
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.isFromSource(InputDevice.SOURCE_JOYSTICK) && !menuOpen && !editing) {
            val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
            val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
            val lx = event.getAxisValue(MotionEvent.AXIS_X)
            val ly = event.getAxisValue(MotionEvent.AXIS_Y)
            // El joystick esquerre també mou la creu (la DS no té palanca analògica)
            val x = if (hatX != 0f) hatX else snap(lx)
            val y = if (hatY != 0f) hatY else snap(ly)
            retroView.sendMotionEvent(GLRetroView.MOTION_SOURCE_DPAD, x, y)
            return true
        }
        return super.dispatchGenericMotionEvent(event)
    }

    private fun snap(v: Float) = when {
        v > 0.5f -> 1f
        v < -0.5f -> -1f
        else -> 0f
    }

    // ---------- Utilitats ----------

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    companion object {
        private const val EXTRA_GAME_ID = "game_id"
        private const val EXTRA_RESUME = "resume"

        fun launch(context: Context, gameId: String, resume: Boolean) {
            context.startActivity(
                Intent(context, GameActivity::class.java)
                    .putExtra(EXTRA_GAME_ID, gameId)
                    .putExtra(EXTRA_RESUME, resume)
            )
        }

        fun shaderFor(filter: String): ShaderConfig = when (filter) {
            "smooth" -> ShaderConfig.Default
            "lcd" -> ShaderConfig.LCD
            "upscale" -> ShaderConfig.CUT2()
            else -> ShaderConfig.Sharp
        }
    }
}
