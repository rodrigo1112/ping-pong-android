package com.arcade.pingpong

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import com.arcade.pingpong.model.GameMode
import com.arcade.pingpong.model.GameState
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.arcade.pingpong.ui.NeonUi
import kotlin.math.max
import com.arcade.pingpong.audio.ProceduralAudioEngine
import com.arcade.pingpong.data.SharedPrefsGameStorage
import com.arcade.pingpong.engine.EngineCallbacks
import com.arcade.pingpong.engine.PongEngine
import com.arcade.pingpong.engine.SfxEvent
import com.arcade.pingpong.model.SkinTheme
import com.arcade.pingpong.render.PongSurfaceView
import com.arcade.pingpong.ui.OverlayController

/**
 * Activity principal 100% nativa en Kotlin (sin WebView ni Capacitor).
 * - Pantalla completa inmersiva (WindowInsetsControllerCompat + soporte notch/cutout).
 * - Orientación horizontal bloqueada en AndroidManifest.
 * - Pausa y reanuda limpiamente tanto el hilo de 60 FPS (SurfaceView) como el sintetizador AudioTrack.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var audioEngine: ProceduralAudioEngine
    private lateinit var engine: PongEngine
    private lateinit var surfaceView: PongSurfaceView
    private lateinit var overlayController: OverlayController
    private var vibrator: Vibrator? = null
    private var hudButtonGestureActive: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        vibrator = resolveVibrator()
        audioEngine = ProceduralAudioEngine()
        val storage = SharedPrefsGameStorage(this)

        engine = PongEngine(
            storage = storage,
            callbacks = object : EngineCallbacks {
                override fun onPlaySfx(event: SfxEvent, param: Float) {
                    audioEngine.sfxMuted = engine.settings.sfxMuted
                    audioEngine.playSfx(event, param)
                }

                override fun onSyncMusic(shouldPlay: Boolean, trackId: String) {
                    audioEngine.musicMuted = engine.settings.musicMuted
                    audioEngine.syncMusic(shouldPlay, trackId)
                }

                override fun onHaptic(durationMs: Long) {
                    triggerVibration(durationMs)
                }

                override fun onUiChanged() {
                    if (::overlayController.isInitialized) {
                        overlayController.refreshAllUi()
                    }
                }

                override fun onScoreChanged(bumpWho: String?) {
                    if (::overlayController.isInitialized) {
                        overlayController.updateScores(bumpWho)
                    }
                }

                override fun onPowerBarsChanged() {
                    if (::overlayController.isInitialized) {
                        overlayController.updatePowerBars()
                    }
                }

                override fun onSkinChanged(skin: SkinTheme) {
                    if (::overlayController.isInitialized) {
                        overlayController.applyTheme(skin)
                    }
                }

                override fun onToast(kicker: String, title: String, icon: String, durationMs: Long) {
                    if (::overlayController.isInitialized) {
                        overlayController.enqueueToast(kicker, title, icon, durationMs)
                    }
                }

                override fun onStaticRenderNeeded() {
                    if (::surfaceView.isInitialized) {
                        surfaceView.requestStaticRender()
                    }
                }

                override fun onLoopStateChanged(shouldRun: Boolean) {
                    if (::surfaceView.isInitialized) {
                        surfaceView.setLoopActive(shouldRun)
                    }
                }

                override fun onExitApp() {
                    runOnUiThread { finish() }
                }
            }
        )

        surfaceView = PongSurfaceView(this, engine)
        overlayController = OverlayController(this, engine, surfaceView)
        setContentView(overlayController.rootLayout)

        // Respetar zonas de notch/cutout en pantallas modernas en horizontal
        val basePadH = NeonUi.dp(this, 10f)
        val basePadV = NeonUi.dp(this, 5f)
        ViewCompat.setOnApplyWindowInsetsListener(overlayController.rootLayout) { v, insets ->
            val cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
            v.setPadding(
                max(basePadH, cutout.left),
                max(basePadV, cutout.top),
                max(basePadH, cutout.right),
                max(basePadV, cutout.bottom)
            )
            insets
        }

        audioEngine.sfxMuted = engine.settings.sfxMuted
        audioEngine.musicMuted = engine.settings.musicMuted
        engine.init()
        audioEngine.start()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                engine.handleSystemBack(SystemClock.elapsedRealtime())
            }
        })
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        audioEngine.onResume()
        engine.onAppResume()
        surfaceView.onHostResume()
    }

    override fun onPause() {
        engine.onAppPause()
        surfaceView.onHostPause()
        audioEngine.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        surfaceView.releaseResources()
        audioEngine.release()
        super.onDestroy()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (::engine.isInitialized && ::overlayController.isInitialized && ::surfaceView.isInitialized) {
            val activePlay = engine.state == GameState.PLAYING || engine.state == GameState.COUNTDOWN
            if (activePlay) {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        hudButtonGestureActive = overlayController.isRawTouchOnHudButtons(ev.rawX, ev.rawY)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (hudButtonGestureActive) {
                            hudButtonGestureActive = false
                            return super.dispatchTouchEvent(ev)
                        }
                    }
                }
                if (hudButtonGestureActive) {
                    return super.dispatchTouchEvent(ev)
                }
                // Entrega directa a pantalla completa (100% izquierda + derecha + márgenes, en coords de ventana)
                val handled = surfaceView.handleScreenTouch(ev, window.decorView)
                if (handled) return true
            } else {
                hudButtonGestureActive = false
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val isTwoP = engine.mode == GameMode.TWO_P
        val isRepeat = (event?.repeatCount ?: 0) > 0
        when (keyCode) {
            KeyEvent.KEYCODE_W -> { engine.setKeyMove(0, isUp = true, pressed = true); return true }
            KeyEvent.KEYCODE_S -> { engine.setKeyMove(0, isUp = false, pressed = true); return true }
            KeyEvent.KEYCODE_D -> { if (!isRepeat) engine.triggerForwardLunge(0); return true }
            KeyEvent.KEYCODE_DPAD_UP -> { engine.setKeyMove(if (isTwoP) 1 else 0, isUp = true, pressed = true); return true }
            KeyEvent.KEYCODE_DPAD_DOWN -> { engine.setKeyMove(if (isTwoP) 1 else 0, isUp = false, pressed = true); return true }
            KeyEvent.KEYCODE_DPAD_RIGHT -> { if (!isTwoP && !isRepeat) { engine.triggerForwardLunge(0); return true } }
            KeyEvent.KEYCODE_DPAD_LEFT -> { if (isTwoP && !isRepeat) { engine.triggerForwardLunge(1); return true } }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_P -> {
                if (!isRepeat) {
                    if (engine.state == GameState.ORBS_GUIDE) engine.closeOrbsGuide()
                    else engine.togglePause()
                }
                return true
            }
            KeyEvent.KEYCODE_M -> { if (!isRepeat) engine.toggleSfxMute(); return true }
            KeyEvent.KEYCODE_N -> { if (!isRepeat) engine.toggleMusicMute(); return true }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_W -> { engine.setKeyMove(0, isUp = true, pressed = false); return true }
            KeyEvent.KEYCODE_S -> { engine.setKeyMove(0, isUp = false, pressed = false); return true }
            KeyEvent.KEYCODE_DPAD_UP -> { engine.setKeyMove(0, isUp = true, pressed = false); engine.setKeyMove(1, isUp = true, pressed = false); return true }
            KeyEvent.KEYCODE_DPAD_DOWN -> { engine.setKeyMove(0, isUp = false, pressed = false); engine.setKeyMove(1, isUp = false, pressed = false); return true }
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = lp
        }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    @Suppress("DEPRECATION")
    private fun resolveVibrator(): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun triggerVibration(durationMs: Long) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                v.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }
}
