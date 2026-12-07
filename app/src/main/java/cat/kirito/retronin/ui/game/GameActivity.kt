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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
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
import cat.kirito.retronin.CrashLog
import cat.kirito.retronin.data.Game
import cat.kirito.retronin.data.LibraryRepository
import cat.kirito.retronin.data.SettingsRepository
import cat.kirito.retronin.systems.GameSystem
import cat.kirito.retronin.emu.RomCache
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
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import java.io.File

class GameActivity : ComponentActivity() {

    private lateinit var game: Game
    private lateinit var saves: Saves
    private lateinit var retroView: GLRetroView
    /** Disposició de pantalles amb què s'ha arrencat el nucli (no es canvia en calent). */
    private var runningMode = "top-bottom"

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
    /** Es completa quan aquesta activitat s'ha destruït del tot. */
    val destroyed = kotlinx.coroutines.CompletableDeferred<Unit>()
    private var emulatorStarted by mutableStateOf(false)
    private var prepareProgress by mutableStateOf(0f)
    /** Cert quan el nucli ja s'ha alliberat: a partir d'aquí no es pot tocar el natiu. */
    private var released = false
    private var aborted = false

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
        if (!cat.kirito.retronin.emu.Bios.ready(this, game.system)) {
            Toast.makeText(
                this, "Els jocs de ${game.system.displayName} necessiten la BIOS original. Importa-la a Ajustos → BIOS.",
                Toast.LENGTH_LONG,
            ).show()
            finish(); return
        }
        saves = Saves(this, game.saveName)
        LibraryRepository.get(this).markPlayed(game.id)

        portrait = resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE
        skinId = settingsRepo.gameSkin(game.id, game.system)
        runningMode = screenLayoutFor(portrait)

        // Primer preparem una còpia local de la ROM (només el primer cop, o si ha canviat)
        lifecycleScope.launch {
            val rom = runCatching {
                RomCache.prepare(this@GameActivity, game) { p -> runOnUiThread { prepareProgress = p } }
            }.getOrElse { e ->
                CrashLog.record(this@GameActivity, "No s'ha pogut copiar la ROM: ${e.stackTraceToString()}")
                Toast.makeText(this@GameActivity, "No es pot obrir la ROM. Torna a triar la carpeta.", Toast.LENGTH_LONG).show()
                finish(); return@launch
            }
            if (isFinishing || isDestroyed) return@launch
            // La PSP necessita els seus fitxers de sistema (fonts, etc.) a la carpeta system
            if (game.system == GameSystem.PSP) withContext(Dispatchers.IO) { runCatching { installPpssppAssets() } }
            // L'emulador natiu és únic per procés: esperem que la partida anterior s'acabi
            // de tancar del tot (vista inclosa) abans de crear-ne una de nova.
            active?.takeIf { it !== this@GameActivity }?.let { prev ->
                withTimeoutOrNull(3000) { prev.destroyed.await() }
                prev.releaseEmulator()
            }
            if (isFinishing || isDestroyed) return@launch
            active = this@GameActivity
            startEmulator(rom.absolutePath)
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
                    val mode = runningMode
                    // mode comandament: sense botons (excepte mentre s'editen els controls)
                    val bare = s.controllerMode && !editing
                    val g = remember(wPx, hPx, mode, bare) {
                        SkinGeometry.compute(wPx, hPx, d.density, screenLayout = mode, system = game.system, bare = bare)
                    }
                    LaunchedEffect(g, skinId) {
                        geometry = g
                        // zones de les pantalles (la tàctil pot canviar de mida en mode comandament)
                        if (game.system.splitQuads(runningMode) != null)
                            com.swordfish.libretrodroid.LibretroDroid.setSplitLayout(g.splitQuads())
                        if (!editing) layout = loadLayout()
                        viewportPending = true
                        applyViewportIfPossible()
                    }

                    if (emulatorStarted) AndroidView(factory = { retroView }, modifier = Modifier.fillMaxSize())
                    ConsoleBody(skin, g, if (bare) null else layout)
                    if (!emulatorStarted) PreparingOverlay(g, prepareProgress)
                    if (bare) {
                        // tocar el marc (fora de les pantalles) obre el menú
                        FrameMenuTargets(g) { openMenu() }
                    }

                    val currentLayout = layout ?: return@BoxWithConstraints
                    if (!bare) GamePadOverlay(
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
                            onReset = { layout = g.defaultLayout(skin) },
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
                            onReset = { if (emulatorUsable) retroView.reset(useEmulationThread = false); closeMenu() },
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
                                if (emulatorUsable) retroView.shader = shaderFor(f)
                            },
                            onControllerMode = { on -> settingsRepo.update { it.copy(controllerMode = on) } },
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

    /** Crea l'emulador un cop la ROM és a punt. */
    private fun startEmulator(romPath: String) {
        val settings = settingsRepo.settings.value

        // Disposició híbrida: la pantalla tàctil es dibuixa a dalt a la dreta
        com.swordfish.libretrodroid.LibretroDroid.setSplitLayout(
            geometry?.takeIf { it.mode == runningMode }?.splitQuads() ?: game.system.splitQuads(runningMode)
        )
        com.swordfish.libretrodroid.LibretroDroid.setFillViewport(game.system.fillsScreen)

        val data = GLRetroViewData(this).apply {
            coreFilePath = game.system.coreLib
            gameFilePath = romPath
            systemDirectory = File(filesDir, "system").apply { mkdirs() }.absolutePath
            savesDirectory = saves.savesPath
            variables = game.system.variables(runningMode)
                .map { Variable(it.key, it.value) }.toTypedArray()
            saveRAMState = saves.readSram()
            shader = shaderFor(settings.filter)
            viewportAlignment = ViewportAlignment.CENTER
            preferLowLatencyAudio = !game.system.heavy
            rumbleEventsEnabled = false
        }
        retroView = GLRetroView(this, data)
        emuOwner.registry.addObserver(retroView)
        // Observador afegit DESPRÉS de la vista: en els esdeveniments de baixada s'avisa
        // abans que ella. Així, just abans que el nucli es destrueixi, desem la partida i
        // marquem que ja no es pot tocar (desar després del destroy feia petar l'app en girar).
        emuOwner.registry.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_DESTROY && !released) {
                if (!aborted) persistAll()
                released = true
            }
        })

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
            val rotateSlot = intent.getIntExtra(EXTRA_RESUME_SLOT, -1)
            if (rotateSlot >= 0) {
                // ve d'un canvi d'orientació: continua exactament on era
                saves.readState(rotateSlot)?.let { st -> runCatching { retroView.unserializeState(st) } }
                intent.removeExtra(EXTRA_RESUME_SLOT)
            } else if (intent.getBooleanExtra(EXTRA_RESUME, false)) {
                val ok = saves.readState(Saves.AUTO_SLOT)?.let { state ->
                    runCatching { retroView.unserializeState(state) }.getOrDefault(false)
                } ?: false
                if (!ok) toast("No s'ha pogut recuperar la partida automàtica: comença des de l'última desada del joc")
            }
            intent.removeExtra(EXTRA_RESUME)
        }
        lifecycleScope.launch {
            retroView.getGLRetroErrors().collect { code ->
                val msg = when (code) {
                    GLRetroView.ERROR_LOAD_LIBRARY -> "No s'ha pogut carregar l'emulador de ${game.system.displayName}"
                    GLRetroView.ERROR_LOAD_GAME -> when {
                        game.fileName.endsWith(".cue", true) ->
                            "No s'ha pogut obrir el joc. Comprova que els fitxers .bin del .cue siguin a la mateixa carpeta."
                        game.system == GameSystem.PSX || game.system == GameSystem.PSP || game.system == GameSystem.SEGACD ->
                            "No s'ha pogut obrir el joc com a ${game.system.displayName}. Si és d'una altra consola, canvia-la a la fitxa del joc."
                        else -> "No s'ha pogut obrir el joc. Comprova que el fitxer no estigui malmès."
                    }
                    GLRetroView.ERROR_GL_NOT_COMPATIBLE -> "Aquest mòbil no és compatible amb el renderitzador"
                    GLRetroView.ERROR_SERIALIZATION -> "La partida desada no és compatible"
                    else -> "L'emulador s'ha aturat inesperadament"
                }
                CrashLog.record(this@GameActivity, "Error de l'emulador ($code): $msg")
                Toast.makeText(this@GameActivity, msg, Toast.LENGTH_LONG).show()
                aborted = true // el nucli queda avortat: no hi cridem res més, però sí que l'alliberarem
                finish()
            }
        }

        emulatorStarted = true
    }

    private val padListener = object : PadListener {
        override fun onKey(keyCode: Int, pressed: Boolean) {
            if (!emulatorUsable) return
            retroView.sendKeyEvent(if (pressed) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP, keyCode)
        }
        override fun onDpad(x: Float, y: Float) {
            if (!emulatorUsable) return
            retroView.sendMotionEvent(GLRetroView.MOTION_SOURCE_DPAD, x, y)
        }
        override fun onMenu() = openMenu()
        override fun onAnalog(x: Float, y: Float) {
            if (!emulatorUsable) return
            retroView.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_LEFT, x, y)
        }
        private val cPressed = mutableSetOf<PadControl>()
        override fun onCButton(control: PadControl, pressed: Boolean) {
            if (!emulatorUsable) return
            if (pressed) cPressed += control else cPressed -= control
            val cx = (if (PadControl.C_RIGHT in cPressed) 1f else 0f) - (if (PadControl.C_LEFT in cPressed) 1f else 0f)
            val cy = (if (PadControl.C_DOWN in cPressed) 1f else 0f) - (if (PadControl.C_UP in cPressed) 1f else 0f)
            retroView.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_RIGHT, cx, cy)
        }
        override fun onFastForward() {
            if (!emulatorUsable) return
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
        if (released) return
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
        if (!gameReady || !emulatorUsable) return
        val data = runCatching { retroView.serializeState(useEmulationThread = emulationRunning) }.getOrNull()
        if (data == null || data.isEmpty()) {
            toast("No s'ha pogut desar"); return
        }
        lifecycleScope.launch(Dispatchers.IO) { saves.writeState(slot, data) }
        toast("Desat a la ranura $slot")
        closeMenu()
    }

    private fun loadState(slot: Int) {
        if (!gameReady || !emulatorUsable) return
        val data = saves.readState(slot) ?: run { toast("Ranura buida"); return }
        val ok = runCatching { retroView.unserializeState(data, useEmulationThread = emulationRunning) }.getOrDefault(false)
        toast(if (ok) "Carregat" else "No s'ha pogut carregar")
        if (ok) closeMenu()
    }

    private fun persistSram(useEmulationThread: Boolean) {
        if (!gameReady || released || aborted) return
        val sram = runCatching { retroView.serializeSRAM(useEmulationThread) }.getOrNull() ?: return
        saves.writeSram(sram)
    }

    private fun quit() {
        // Només desem: el nucli s'allibera a onDestroy, quan la vista OpenGL ja s'ha
        // desmuntat. Alliberar-lo abans feia que la vista cridés el nucli destruït (petava).
        persistAll()
        finish()
    }

    /** Desa i allibera el nucli natiu immediatament (sense esperar a onDestroy). */
    private fun releaseEmulator() {
        if (released) return
        if (!::retroView.isInitialized) { released = true; return }
        if (!aborted) persistAll()
        released = true
        val st = emuOwner.registry.currentState
        if (st != Lifecycle.State.INITIALIZED && st != Lifecycle.State.DESTROYED) {
            runCatching { emuOwner.registry.currentState = Lifecycle.State.DESTROYED }
        }
    }

    private fun persistAll() {
        if (!gameReady || released || aborted) return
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
        releaseEmulator()
        if (active === this) active = null
        destroyed.complete(Unit)
    }



    // ---------- Orientació i pantalles ----------

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val newPortrait = newConfig.orientation != Configuration.ORIENTATION_LANDSCAPE
        if (newPortrait != portrait) {
            if (editing) finishEditing(save = true)
            portrait = newPortrait
            if (screenLayoutFor(portrait) != runningMode) restartWithLayout()
        }
        hideSystemBars()
    }

    /** Col·loca la imatge del joc dins del marc de la skin. Només amb l'emulació en marxa. */
    private fun applyViewportIfPossible() {
        if (released) return
        val g = geometry ?: return
        if (!viewportPending || !gameReady || !emulationRunning) return
        retroView.viewport = g.normalizedScreen
        viewportPending = false
    }

    /**
     * Canviar la disposició de pantalles en calent deformava la imatge, així que
     * desem l'estat i reiniciem l'activitat amb la disposició nova (tarda un moment).
     */
    private fun applyScreenLayout() {
        if (screenLayoutFor(portrait) != runningMode) restartWithLayout()
    }

    private fun restartWithLayout() {
        if (emulatorUsable && gameReady) {
            val st = runCatching { retroView.serializeState(emulationRunning) }.getOrNull()
            if (st != null && st.isNotEmpty()) {
                saves.writeState(Saves.ROTATE_SLOT, st)
                intent.putExtra(EXTRA_RESUME_SLOT, Saves.ROTATE_SLOT)
            }
        }
        recreate()
    }

    private fun screenLayoutFor(portrait: Boolean): String {
        if (!game.system.hasScreenLayouts) return game.system.fixedLayout(portrait)
        val s = settingsRepo.settings.value
        return if (portrait) s.portraitScreens else s.landscapeScreens
    }

    private fun layoutKey(): String {
        return PadLayout.storageKey(portrait, screenLayoutFor(portrait), game.system.id)
    }

    private fun loadLayout(): PadLayout? {
        val g = geometry ?: return null
        return PadLayout.fromJson(settingsRepo.loadPadLayout(layoutKey()), g.defaultLayout(Skins.byId(skinId)))
    }

    // ---------- Comandaments físics ----------

    private val emulatorUsable get() = ::retroView.isInitialized && !released && !aborted

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (!emulatorUsable) return super.dispatchKeyEvent(event)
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
        if (!emulatorUsable) return super.dispatchGenericMotionEvent(event)
        if (event.isFromSource(InputDevice.SOURCE_JOYSTICK) && !menuOpen && !editing) {
            val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
            val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
            val lx = event.getAxisValue(MotionEvent.AXIS_X)
            val ly = event.getAxisValue(MotionEvent.AXIS_Y)
            if (game.system.hasStick) {
                // consoles amb palanca: palanques reals → analògiques, creu → creu
                retroView.sendMotionEvent(GLRetroView.MOTION_SOURCE_DPAD, hatX, hatY)
                retroView.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_LEFT, lx, ly)
                retroView.sendMotionEvent(
                    GLRetroView.MOTION_SOURCE_ANALOG_RIGHT,
                    event.getAxisValue(MotionEvent.AXIS_Z), event.getAxisValue(MotionEvent.AXIS_RZ),
                )
                return true
            }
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

    /** Descomprimeix els fitxers de PPSSPP (només el primer cop o si canvia la versió de l'app). */
    private fun installPpssppAssets() {
        val dir = File(File(filesDir, "system"), "PPSSPP")
        val stamp = File(dir, ".retronin_version")
        val version = cat.kirito.retronin.BuildConfig.VERSION_CODE.toString()
        if (stamp.exists() && stamp.readText() == version) return
        dir.mkdirs()
        val root = dir.canonicalPath + File.separator
        assets.open("ppsspp.zip").use { raw ->
            java.util.zip.ZipInputStream(raw.buffered()).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    val out = File(dir, e.name)
                    if (!out.canonicalPath.startsWith(root)) continue   // protecció contra rutes estranyes
                    if (e.isDirectory) out.mkdirs()
                    else { out.parentFile?.mkdirs(); out.outputStream().use { zip.copyTo(it) } }
                }
            }
        }
        stamp.writeText(version)
    }

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    companion object {
        /** Partida activa (n'hi pot haver una tancant-se mentre se n'obre una altra). */
        @Volatile private var active: GameActivity? = null

        private const val EXTRA_GAME_ID = "game_id"
        private const val EXTRA_RESUME = "resume"
        private const val EXTRA_RESUME_SLOT = "resume_slot"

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

/** En mode comandament, les quatre franges del marc (fora de les pantalles) obren el menú. */
@androidx.compose.runtime.Composable
private fun FrameMenuTargets(g: SkinGeometry, onMenu: () -> Unit) {
    val d = androidx.compose.ui.platform.LocalDensity.current
    val sc = g.screen
    val zones = listOf(
        androidx.compose.ui.geometry.Rect(0f, 0f, g.width, sc.top),
        androidx.compose.ui.geometry.Rect(0f, sc.bottom, g.width, g.height),
        androidx.compose.ui.geometry.Rect(0f, sc.top, sc.left, sc.bottom),
        androidx.compose.ui.geometry.Rect(sc.right, sc.top, g.width, sc.bottom),
    ) + listOfNotNull(g.deadZone)
    zones.filter { it.width > 1f && it.height > 1f }.forEach { r ->
        with(d) {
            androidx.compose.foundation.layout.Box(
                androidx.compose.ui.Modifier
                    .offset(r.left.toDp(), r.top.toDp())
                    .size(r.width.toDp(), r.height.toDp())
                    .clickable(
                        interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null, onClick = onMenu,
                    ),
            )
        }
    }
}
