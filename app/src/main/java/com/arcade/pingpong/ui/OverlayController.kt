package com.arcade.pingpong.ui

import android.content.Context
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.arcade.pingpong.R
import com.arcade.pingpong.engine.PongEngine
import com.arcade.pingpong.model.*
import com.arcade.pingpong.render.PongSurfaceView
import java.util.ArrayDeque
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Controlador de toda la interfaz nativa (HUD alineado, notificaciones flotantes y las 13 pantallas de menús).
 * 100% paridad funcional y visual con Neon Pong v2.1.0, adaptándose en vivo a cualquiera de las 10 skins.
 */
class OverlayController(
    private val ctx: Context,
    private val engine: PongEngine,
    private val surfaceView: PongSurfaceView
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    // Raíz completa de la Activity (captura táctil en TODA la pantalla, incluyendo márgenes)
    val rootLayout: FullScreenTouchRoot

    // HUD superior
    private val hudRow: FrameLayout
    private val pauseBtn: ImageButton
    private val musicBtn: ImageButton
    private val sfxBtn: ImageButton
    private val labelLeft: TextView
    private val scorePlayerText: TextView
    private val powerP1Wrap: LinearLayout
    private val powerP1Bar: NeonProgressBar
    private val powerP1Text: TextView

    private val diffLabel: TextView
    private val targetLabel: TextView

    private val labelRight: TextView
    private val scoreAiText: TextView
    private val powerP2Wrap: LinearLayout
    private val powerP2Bar: NeonProgressBar
    private val powerP2Text: TextView

    // Escenario 16:10 + Borde neón + Toast + Overlays
    private val stageBox: AspectStageLayout
    private val stageBorderView: View
    private val overlayContainer: FrameLayout
    private val toastContainer: LinearLayout
    private val toastIcon: TextView
    private val toastKicker: TextView
    private val toastTitle: TextView
    private var lastShopScrollY: Int = 0
    private var lastShopTabRendered: String = "arenas"
    private var activeShopScroll: ScrollView? = null
    private val hitRect = Rect()

    fun isRawTouchOnHudButtons(rawX: Float, rawY: Float): Boolean {
        val x = rawX.toInt()
        val y = rawY.toInt()
        if (pauseBtn.visibility == View.VISIBLE && isPointInView(pauseBtn, x, y)) return true
        if (isPointInView(musicBtn, x, y)) return true
        if (isPointInView(sfxBtn, x, y)) return true
        return false
    }

    private fun isPointInView(v: View, rawX: Int, rawY: Int): Boolean {
        if (!v.isShown) return false
        v.getGlobalVisibleRect(hitRect)
        return hitRect.contains(rawX, rawY)
    }

    // Footer
    private val footerHint: TextView

    private data class ToastItem(val kicker: String, val title: String, val icon: String, val durationMs: Long)
    private val toastQueue = ArrayDeque<ToastItem>()
    private var toastActive = false
    private val hideToastRunnable = Runnable {
        toastContainer.animate().alpha(0f).setDuration(180L).withEndAction {
            toastContainer.visibility = View.GONE
            toastActive = false
            showNextToast()
        }.start()
    }

    init {
        rootLayout = FullScreenTouchRoot(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(engine.activeSkin.bgColor)
            val padH = NeonUi.dp(ctx, 10f)
            val padV = NeonUi.dp(ctx, 5f)
            setPadding(padH, padV, padH, padV)
            onScreenTouch = { ev -> surfaceView.handleScreenTouch(ev, this) }
        }

        // ==========================================================
        //  1. HUD superior (marcador perfectamente alineado)
        // ==========================================================
        hudRow = FrameLayout(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = NeonUi.dp(ctx, 4f)
            }
        }

        pauseBtn = NeonUi.iconButton(ctx, R.drawable.ic_pause, 36f, 18f, "Pausar partida") {
            engine.togglePause()
        }.apply {
            layoutParams = FrameLayout.LayoutParams(NeonUi.dp(ctx, 36f), NeonUi.dp(ctx, 36f)).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
            }
            visibility = View.GONE
        }
        hudRow.addView(pauseBtn)

        // Fila central de marcador (3 columnas: P1 | Centro | P2)
        val scoreGrid = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            val sideMargin = NeonUi.dp(ctx, 84f)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER
                leftMargin = sideMargin
                rightMargin = sideMargin
            }
        }

        // Columna Jugador 1 (izquierda)
        val colP1 = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = NeonUi.dp(ctx, 12f)
            }
        }
        val scoreRowP1 = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.BOTTOM
        }
        labelLeft = NeonUi.styledText(ctx, "TÚ", 10.5f, bold = true).apply {
            letterSpacing = 0.14f
            setPadding(0, 0, NeonUi.dp(ctx, 8f), NeonUi.dp(ctx, 3f))
        }
        scorePlayerText = NeonUi.styledText(ctx, "0", 24f, bold = true, mono = true)
        scoreRowP1.addView(labelLeft)
        scoreRowP1.addView(scorePlayerText)

        powerP1Wrap = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            layoutParams = LinearLayout.LayoutParams(NeonUi.dp(ctx, 120f), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = NeonUi.dp(ctx, 2f)
            }
            visibility = View.GONE
        }
        powerP1Bar = NeonProgressBar(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(0, NeonUi.dp(ctx, 6.5f), 1f)
        }
        powerP1Text = NeonUi.styledText(ctx, "0%", 9.5f, bold = true, mono = true, gravity = Gravity.END).apply {
            layoutParams = LinearLayout.LayoutParams(NeonUi.dp(ctx, 30f), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = NeonUi.dp(ctx, 5f)
            }
        }
        powerP1Wrap.addView(powerP1Bar)
        powerP1Wrap.addView(powerP1Text)
        colP1.addView(scoreRowP1)
        colP1.addView(powerP1Wrap)

        // Columna Centro (Modo / Ronda + Objetivo)
        val colCenter = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        diffLabel = NeonUi.styledText(ctx, "TORNEO", 11f, bold = true, gravity = Gravity.CENTER).apply {
            letterSpacing = 0.12f
        }
        targetLabel = NeonUi.styledText(ctx, "PRIMERO A 5", 9.5f, bold = false, gravity = Gravity.CENTER).apply {
            letterSpacing = 0.08f
            setPadding(0, NeonUi.dp(ctx, 2f), 0, 0)
        }
        colCenter.addView(diffLabel)
        colCenter.addView(targetLabel)

        // Columna Jugador 2 / IA (derecha)
        val colP2 = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = NeonUi.dp(ctx, 12f)
            }
        }
        val scoreRowP2 = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.BOTTOM
        }
        scoreAiText = NeonUi.styledText(ctx, "0", 24f, bold = true, mono = true)
        labelRight = NeonUi.styledText(ctx, "IA", 10.5f, bold = true).apply {
            letterSpacing = 0.14f
            setPadding(NeonUi.dp(ctx, 8f), 0, 0, NeonUi.dp(ctx, 3f))
        }
        scoreRowP2.addView(scoreAiText)
        scoreRowP2.addView(labelRight)

        powerP2Wrap = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            layoutParams = LinearLayout.LayoutParams(NeonUi.dp(ctx, 120f), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = NeonUi.dp(ctx, 2f)
            }
            visibility = View.GONE
        }
        powerP2Text = NeonUi.styledText(ctx, "0%", 9.5f, bold = true, mono = true, gravity = Gravity.START).apply {
            layoutParams = LinearLayout.LayoutParams(NeonUi.dp(ctx, 30f), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                rightMargin = NeonUi.dp(ctx, 5f)
            }
        }
        powerP2Bar = NeonProgressBar(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(0, NeonUi.dp(ctx, 6.5f), 1f)
        }
        powerP2Wrap.addView(powerP2Text)
        powerP2Wrap.addView(powerP2Bar)
        colP2.addView(scoreRowP2)
        colP2.addView(powerP2Wrap)

        scoreGrid.addView(colP1)
        scoreGrid.addView(colCenter)
        scoreGrid.addView(colP2)
        hudRow.addView(scoreGrid)

        // Controles independientes de Música y SFX (derecha)
        val audioRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
            }
        }
        musicBtn = NeonUi.iconButton(ctx, R.drawable.ic_music_on, 36f, 18f, "Música") {
            engine.toggleMusicMute()
        }.apply {
            (layoutParams as LinearLayout.LayoutParams).rightMargin = NeonUi.dp(ctx, 6f)
        }
        sfxBtn = NeonUi.iconButton(ctx, R.drawable.ic_sfx_on, 36f, 18f, "Efectos SFX") {
            engine.toggleSfxMute()
        }
        audioRow.addView(musicBtn)
        audioRow.addView(sfxBtn)
        hudRow.addView(audioRow)

        rootLayout.addView(hudRow)

        // ==========================================================
        //  2. Stage central 16:10 (SurfaceView + Overlays + Toast)
        // ==========================================================
        val stageWrapper = FrameLayout(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }

        stageBox = AspectStageLayout(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
            val borderPad = NeonUi.dp(ctx, 2f)
            setPadding(borderPad, borderPad, borderPad, borderPad)
            clipToOutline = true
        }

        stageBox.addView(
            surfaceView,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )

        // Marco neón superpuesto para que SurfaceView nunca tape el borde en ninguna versión de Android
        stageBorderView = View(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            isClickable = false
            isFocusable = false
        }
        stageBox.addView(stageBorderView)

        overlayContainer = FrameLayout(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        stageBox.addView(overlayContainer)

        // Notificación flotante (Trofeos, Misiones, Nivel, Salir)
        toastContainer = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val padH = NeonUi.dp(ctx, 14f)
            val padV = NeonUi.dp(ctx, 7f)
            setPadding(padH, padV, padH, padV)
            visibility = View.GONE
            alpha = 0f
            elevation = NeonUi.dp(ctx, 8f).toFloat()
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            ).apply {
                topMargin = NeonUi.dp(ctx, 10f)
            }
        }
        toastIcon = NeonUi.styledText(ctx, "★", 16f, 0xFFFACC15.toInt(), bold = true).apply {
            setPadding(0, 0, NeonUi.dp(ctx, 10f), 0)
        }
        val toastBody = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        toastKicker = NeonUi.styledText(ctx, "TROFEO DESBLOQUEADO", 9f, 0xFFFACC15.toInt(), bold = true).apply {
            letterSpacing = 0.10f
        }
        toastTitle = NeonUi.styledText(ctx, "", 12f, 0xFFFFFFFF.toInt(), bold = true)
        toastBody.addView(toastKicker)
        toastBody.addView(toastTitle)
        toastContainer.addView(toastIcon)
        toastContainer.addView(toastBody)
        stageBox.addView(toastContainer)

        stageWrapper.addView(stageBox)
        rootLayout.addView(stageWrapper)

        // ==========================================================
        //  3. Barra inferior de ayuda
        // ==========================================================
        footerHint = NeonUi.styledText(
            ctx,
            "3 Smash cargan la Barra al 100% y disparan la Pelota Furiosa",
            10f,
            gravity = Gravity.CENTER
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = NeonUi.dp(ctx, 3f)
            }
        }
        rootLayout.addView(footerHint)
    }

    // ==========================================================
    //  Actualizaciones desde el Engine (siempre en hilo UI)
    // ==========================================================
    fun applyTheme(skin: SkinTheme) {
        mainHandler.post { applyThemeImmediate(skin) }
    }

    fun updateScores(bumpWho: String?) {
        mainHandler.post { updateScoresImmediate(bumpWho) }
    }

    fun updatePowerBars() {
        mainHandler.post { updatePowerBarsImmediate() }
    }

    fun refreshAllUi() {
        mainHandler.post {
            applyThemeImmediate(engine.activeSkin)
            updateHudLabelsImmediate()
            updateScoresImmediate(null)
            updatePowerBarsImmediate()
            renderAudioButtonsImmediate()
            renderOverlayForState()
        }
    }

    fun enqueueToast(kicker: String, title: String, icon: String, durationMs: Long) {
        mainHandler.post {
            toastQueue.add(ToastItem(kicker, title, icon, durationMs))
            showNextToast()
        }
    }

    private fun showNextToast() {
        if (toastActive || toastQueue.isEmpty()) return
        val item = toastQueue.removeFirst()
        toastActive = true
        val skin = engine.activeSkin
        toastContainer.background = NeonUi.roundedBg(
            skin.panelColor,
            0xFFFACC15.toInt(),
            NeonUi.dp(ctx, 1.5f),
            NeonUi.dp(ctx, if (skin.pixelated) 4f else 12f).toFloat()
        )
        toastIcon.text = item.icon
        toastKicker.text = item.kicker
        toastTitle.text = item.title
        toastTitle.setTextColor(skin.textColor)
        toastContainer.visibility = View.VISIBLE
        toastContainer.alpha = 0f
        toastContainer.animate().alpha(1f).setDuration(180L).start()
        mainHandler.removeCallbacks(hideToastRunnable)
        mainHandler.postDelayed(hideToastRunnable, item.durationMs)
    }

    private fun applyThemeImmediate(skin: SkinTheme) {
        rootLayout.setBackgroundColor(skin.bgColor)
        val stageRadius = NeonUi.dp(ctx, if (skin.pixelated) 4f else 12f).toFloat()
        stageBox.background = NeonUi.roundedBg(
            skin.bgColor,
            skin.stageBorder,
            NeonUi.dp(ctx, 2f),
            stageRadius
        )
        stageBorderView.background = NeonUi.roundedBg(
            0x00000000,
            skin.stageBorder,
            NeonUi.dp(ctx, 2f),
            stageRadius
        )

        val isRetro = skin.id == "retro89"
        val hudPrimary = if (isRetro) 0xFF0F380F.toInt() else skin.accent1Bright
        val hudSecondary = if (isRetro) 0xFF0F380F.toInt() else skin.accent2Bright
        val hudMuted = if (isRetro) 0xFF306230.toInt() else skin.mutedColor
        val hudCenter = if (isRetro) 0xFF0F380F.toInt() else skin.textColor

        labelLeft.setTextColor(hudMuted)
        labelRight.setTextColor(hudMuted)
        scorePlayerText.setTextColor(hudPrimary)
        scoreAiText.setTextColor(if (engine.mode == GameMode.SURVIVAL && engine.survivalNewRecord) 0xFFFDBA74.toInt() else hudSecondary)
        diffLabel.setTextColor(hudCenter)
        targetLabel.setTextColor(if (engine.mode == GameMode.SURVIVAL && engine.survivalLevel > 1) 0xFFFB923C.toInt() else hudMuted)
        footerHint.setTextColor(hudMuted)

        val tf = Typeface.create(if (skin.pixelated) Typeface.MONOSPACE else Typeface.SANS_SERIF, Typeface.BOLD)
        diffLabel.typeface = tf
        labelLeft.typeface = tf
        labelRight.typeface = tf

        renderAudioButtonsImmediate()
        updatePowerBarsImmediate()
    }

    private fun renderAudioButtonsImmediate() {
        val skin = engine.activeSkin
        val isRetro = skin.id == "retro89"
        val r = NeonUi.dp(ctx, if (skin.pixelated) 4f else 10f).toFloat()
        val stroke = NeonUi.dp(ctx, 1.3f)

        val activeBorder = if (isRetro) 0xFF0F380F.toInt() else NeonUi.withAlpha(skin.accent1, 0.55f)
        val activeBg = if (isRetro) 0x240F380F else skin.cardBgColor
        val activeTint = if (isRetro) 0xFF0F380F.toInt() else skin.textColor
        val mutedBorder = if (isRetro) 0x730F380F else NeonUi.withAlpha(skin.mutedColor, 0.35f)
        val mutedBg = if (isRetro) 0x100F380F else NeonUi.withAlpha(skin.cardBgColor, 0.5f)
        val mutedTint = if (isRetro) 0xFF306230.toInt() else skin.mutedColor

        val showPause = engine.state == GameState.PLAYING || engine.state == GameState.COUNTDOWN || engine.state == GameState.PAUSED
        pauseBtn.visibility = if (showPause) View.VISIBLE else View.GONE
        pauseBtn.background = NeonUi.roundedBg(activeBg, activeBorder, stroke, r)
        pauseBtn.setColorFilter(activeTint)

        val musicMuted = engine.settings.musicMuted
        musicBtn.setImageResource(if (musicMuted) R.drawable.ic_music_off else R.drawable.ic_music_on)
        musicBtn.background = NeonUi.roundedBg(if (musicMuted) mutedBg else activeBg, if (musicMuted) mutedBorder else activeBorder, stroke, r)
        musicBtn.setColorFilter(if (musicMuted) mutedTint else activeTint)

        val sfxMuted = engine.settings.sfxMuted
        sfxBtn.setImageResource(if (sfxMuted) R.drawable.ic_sfx_off else R.drawable.ic_sfx_on)
        sfxBtn.background = NeonUi.roundedBg(if (sfxMuted) mutedBg else activeBg, if (sfxMuted) mutedBorder else activeBorder, stroke, r)
        sfxBtn.setColorFilter(if (sfxMuted) mutedTint else activeTint)
    }

    private fun updateHudLabelsImmediate() {
        val skin = engine.activeSkin
        when (engine.mode) {
            GameMode.TOURNAMENT -> {
                val round = GameCatalog.TOURNAMENT_ROUNDS[engine.tournament.currentRound.coerceIn(0, 3)]
                labelLeft.text = "TÚ"; labelRight.text = "IA"
                diffLabel.text = "R${round.index + 1}/4 · ${round.shortName.uppercase()}"
                targetLabel.text = "${skin.arenaTitle.uppercase()} · A ${GameConstants.TOURNAMENT_WIN_SCORE}"
                footerHint.text = "Torneo R${round.index + 1}: ${round.rivalName} · 3 Smash = Pelota Furiosa"
            }
            GameMode.TWO_P -> {
                labelLeft.text = "J1"; labelRight.text = "J2"
                diffLabel.text = "2 JUGADORES"
                targetLabel.text = "PRIMERO A ${GameConstants.QUICK_WIN_SCORE}"
                footerHint.text = "Mitad izq: J1 · Mitad der: J2 (multitáctil) · 3 Smash = Pelota Furiosa"
            }
            GameMode.SURVIVAL -> {
                labelLeft.text = "RACHA"; labelRight.text = "RÉCORD"
                diffLabel.text = "SUPERVIVENCIA"
                targetLabel.text = "IA NV. ${engine.survivalLevel}"
                footerHint.text = "Cada 5 golpes la IA acelera · 3 Smash = Pelota Furiosa"
            }
            GameMode.VS_AI -> {
                labelLeft.text = "TÚ"; labelRight.text = "IA"
                diffLabel.text = engine.difficulty.label
                targetLabel.text = "PRIMERO A ${GameConstants.QUICK_WIN_SCORE}"
                footerHint.text = "Arrastrá para mover · Empujá o deslizá rápido para SMASH · 3 Smash = Pelota Furiosa"
            }
        }
    }

    private fun updateScoresImmediate(bumpWho: String?) {
        if (engine.mode == GameMode.SURVIVAL) {
            scorePlayerText.text = engine.survivalHits.toString()
            scoreAiText.text = engine.survivalBest.toString()
            if (engine.survivalNewRecord) scoreAiText.setTextColor(0xFFFDBA74.toInt())
        } else {
            scorePlayerText.text = engine.scorePlayer.toString()
            scoreAiText.text = engine.scoreAi.toString()
        }
        if (bumpWho == "player" || bumpWho == "both") bumpView(scorePlayerText)
        if (bumpWho == "ai" || bumpWho == "both") bumpView(scoreAiText)
    }

    private fun bumpView(v: View) {
        v.animate().cancel()
        v.scaleX = 1.24f; v.scaleY = 1.24f
        v.animate().scaleX(1f).scaleY(1f).setDuration(220L).start()
    }

    private fun updatePowerBarsImmediate() {
        val activeMatch = engine.state == GameState.PLAYING || engine.state == GameState.COUNTDOWN || engine.state == GameState.PAUSED
        val showP2 = activeMatch && engine.mode == GameMode.TWO_P
        val skin = engine.activeSkin
        val isRetro = skin.id == "retro89"

        // En 1J: powerP1Wrap = VISIBLE y powerP2Wrap = INVISIBLE (conserva altura exacta para alinear TÚ y IA!)
        powerP1Wrap.visibility = if (activeMatch) View.VISIBLE else View.GONE
        powerP2Wrap.visibility = when {
            !activeMatch -> View.GONE
            showP2 -> View.VISIBLE
            else -> View.INVISIBLE
        }

        val p1Pct = engine.player.power.roundToInt().coerceIn(0, 100)
        val p1Ready = p1Pct >= 100
        powerP1Bar.cornerRadiusPx = if (isRetro) 2f else 999f
        powerP1Bar.trackColor = if (isRetro) 0x380F380F else 0x3394A3B8
        powerP1Bar.borderColor = if (p1Ready) 0xFFFDBA74.toInt() else if (isRetro) 0xFF0F380F.toInt() else 0x5994A3B8
        powerP1Bar.fillColor = when {
            p1Ready -> if (isRetro) 0xFFDC2626.toInt() else 0xFFF97316.toInt()
            isRetro -> 0xFF0F380F.toInt()
            else -> skin.accent1
        }
        powerP1Bar.progress = p1Pct / 100f
        powerP1Text.text = if (p1Ready) "MAX" else "$p1Pct%"
        powerP1Text.setTextColor(when {
            p1Ready -> if (isRetro) 0xFF7F1D1D.toInt() else 0xFFFDBA74.toInt()
            isRetro -> 0xFF306230.toInt()
            else -> skin.mutedColor
        })

        val p2Pct = engine.ai.power.roundToInt().coerceIn(0, 100)
        val p2Ready = p2Pct >= 100
        powerP2Bar.cornerRadiusPx = if (isRetro) 2f else 999f
        powerP2Bar.trackColor = if (isRetro) 0x380F380F else 0x3394A3B8
        powerP2Bar.borderColor = if (p2Ready) 0xFFFDBA74.toInt() else if (isRetro) 0xFF0F380F.toInt() else 0x5994A3B8
        powerP2Bar.fillColor = when {
            p2Ready -> if (isRetro) 0xFFDC2626.toInt() else 0xFFF97316.toInt()
            isRetro -> 0xFF0F380F.toInt()
            else -> skin.accent2
        }
        powerP2Bar.progress = p2Pct / 100f
        powerP2Text.text = if (p2Ready) "MAX" else "$p2Pct%"
        powerP2Text.setTextColor(when {
            p2Ready -> if (isRetro) 0xFF7F1D1D.toInt() else 0xFFFDBA74.toInt()
            isRetro -> 0xFF306230.toInt()
            else -> skin.mutedColor
        })
    }

    // ==========================================================
    //  Renderizador de las 13 Pantallas de Overlays
    // ==========================================================
    private fun renderOverlayForState() {
        // Conserva posición de scroll en Tienda al comprar/equipar en la misma pestaña
        activeShopScroll?.let {
            if (engine.state == GameState.SKINS && engine.shopTab == lastShopTabRendered) {
                lastShopScrollY = it.scrollY
            } else {
                lastShopScrollY = 0
            }
        }
        activeShopScroll = null

        overlayContainer.removeAllViews()
        val state = engine.state
        if (state == GameState.PLAYING || state == GameState.COUNTDOWN) {
            overlayContainer.visibility = View.GONE
            return
        }
        overlayContainer.visibility = View.VISIBLE
        val skin = engine.activeSkin

        val content: View = when (state) {
            GameState.MENU -> buildMenuOverlay(skin)
            GameState.ONBOARDING -> wrapScrollSafe(buildOnboardingOverlay(skin), skin)
            GameState.QUICKPLAY -> wrapScrollSafe(buildQuickPlayOverlay(skin), skin)
            GameState.SETUP_2P -> wrapScrollSafe(buildSetup2POverlay(skin), skin)
            GameState.SETUP_SURVIVAL -> wrapScrollSafe(buildSetupSurvivalOverlay(skin), skin)
            GameState.ORBS_GUIDE -> buildOrbsGuideOverlay(skin)
            GameState.MISSIONS -> buildMissionsOverlay(skin)
            GameState.SKINS -> buildShopOverlay(skin)
            GameState.TROPHIES -> buildTrophiesOverlay(skin)
            GameState.SETTINGS -> wrapScrollSafe(buildSettingsOverlay(skin), skin)
            GameState.INTERMISSION -> wrapScrollSafe(buildIntermissionOverlay(skin), skin)
            GameState.PAUSED -> wrapScrollSafe(buildPauseOverlay(skin), skin)
            GameState.GAMEOVER -> wrapScrollSafe(buildGameOverOverlay(skin), skin)
            else -> return
        }
        overlayContainer.addView(
            content,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )
    }

    private fun wrapScrollSafe(panel: View, skin: SkinTheme): ScrollView {
        return ScrollView(ctx).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            setBackgroundColor(skin.panelColor)
            isClickable = true
            addView(
                panel,
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
            )
        }
    }

    private fun overlayPanel(skin: SkinTheme, centerContent: Boolean = true): LinearLayout {
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (centerContent) Gravity.CENTER else Gravity.TOP or Gravity.CENTER_HORIZONTAL
            setBackgroundColor(skin.panelColor)
            val padH = NeonUi.dp(ctx, 18f)
            val padV = NeonUi.dp(ctx, 10f)
            setPadding(padH, padV, padH, padV)
            isClickable = true // consume toques sobre el overlay
        }
    }

    private fun buildOrbsControlRow(skin: SkinTheme, mode: GameMode): LinearLayout {
        val enabled = engine.areOrbsEnabledForMode(mode)
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = NeonUi.dp(ctx, 7f)
                bottomMargin = NeonUi.dp(ctx, 7f)
            }
        }
        val toggleBtn = NeonUi.secondaryButton(
            ctx,
            label = if (enabled) "Orbes de Poder: ACTIVADOS" else "Orbes de Poder: DESACTIVADOS",
            skin = skin,
            compact = true,
            borderColor = if (enabled) skin.accent1 else NeonUi.withAlpha(skin.mutedColor, 0.5f),
            textColor = if (enabled) skin.accent1Bright else skin.mutedColor
        ) {
            engine.toggleOrbsForMode(mode)
        }
        val infoSize = NeonUi.dp(ctx, 30f)
        val infoBtn = NeonUi.styledText(
            ctx, "!", 13.5f, skin.accent1Bright, bold = true, gravity = Gravity.CENTER
        ).apply {
            background = NeonUi.roundedBg(
                NeonUi.withAlpha(skin.accent1, 0.16f),
                skin.accent1,
                NeonUi.dp(ctx, 1.4f),
                infoSize * 0.5f
            )
            layoutParams = LinearLayout.LayoutParams(infoSize, infoSize).apply {
                leftMargin = NeonUi.dp(ctx, 8f)
            }
            contentDescription = "Ver tipos de orbes y qué hacen"
            isClickable = true
            isFocusable = true
            setOnClickListener { engine.openOrbsGuide(engine.state) }
        }
        row.addView(toggleBtn)
        row.addView(infoBtn)
        return row
    }

    private fun buildHeaderBar(skin: SkinTheme, title: String, badgeText: String?, onBack: () -> Unit, extraRight: View? = null): LinearLayout {
        val bar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = NeonUi.dp(ctx, 7f)
            }
        }
        val left = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        left.addView(NeonUi.styledText(ctx, title, 16f, skin.textColor, bold = true, mono = skin.pixelated).apply {
            letterSpacing = 0.08f
        })
        if (badgeText != null) {
            left.addView(pillView(skin, badgeText, skin.accent3, skin.textColor).apply {
                (layoutParams as LinearLayout.LayoutParams).leftMargin = NeonUi.dp(ctx, 8f)
            })
        }
        bar.addView(left)
        if (extraRight != null) {
            bar.addView(extraRight)
        }
        bar.addView(NeonUi.secondaryButton(ctx, "VOLVER", skin, compact = true) { onBack() }.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = NeonUi.dp(ctx, 6f)
            }
        })
        return bar
    }

    private fun pillView(skin: SkinTheme, text: String, borderColor: Int, textColor: Int): TextView {
        val padH = NeonUi.dp(ctx, 8f)
        val padV = NeonUi.dp(ctx, 3f)
        return NeonUi.styledText(ctx, text, 9.5f, textColor, bold = true, mono = skin.pixelated).apply {
            background = NeonUi.roundedBg(
                NeonUi.withAlpha(borderColor, 0.2f),
                borderColor,
                NeonUi.dp(ctx, 1f),
                NeonUi.dp(ctx, if (skin.pixelated) 3f else 999f).toFloat()
            )
            setPadding(padH, padV, padH, padV)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
    }

    // ---------- 1. MENÚ PRINCIPAL ----------
    private fun buildMenuOverlay(skin: SkinTheme): View {
        val frame = FrameLayout(ctx).apply {
            setBackgroundColor(skin.panelColor)
            isClickable = true
        }

        // Contenido central desplazable si la pantalla es chica (con margen superior para las esquinas)
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val padH = NeonUi.dp(ctx, 14f)
            setPadding(padH, NeonUi.dp(ctx, 36f), padH, NeonUi.dp(ctx, 8f))
        }

        // Esquina superior izquierda: Perfil (Nivel, Rango, Barra XP, Créditos, Racha)
        val cornerMargin = NeonUi.dp(ctx, 8f)
        val profilePill = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = NeonUi.roundedBg(
                skin.cardBgColor,
                NeonUi.withAlpha(skin.accent1, 0.5f),
                NeonUi.dp(ctx, 1f),
                NeonUi.dp(ctx, if (skin.pixelated) 4f else 999f).toFloat()
            )
            val pH = NeonUi.dp(ctx, 10f); val pV = NeonUi.dp(ctx, 4f)
            setPadding(pH, pV, pH, pV)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.START
            ).apply {
                topMargin = cornerMargin
                leftMargin = cornerMargin
            }
        }
        profilePill.addView(NeonUi.styledText(ctx, "NV. ${engine.profile.level}", 10.5f, skin.accent1Bright, bold = true, mono = true))
        profilePill.addView(NeonUi.styledText(ctx, "  ${GameConstants.getRankTitle(engine.profile.level)}", 10.5f, skin.textColor, bold = true))
        val xpBar = NeonProgressBar(ctx).apply {
            val xpTarget = GameConstants.xpForLevel(engine.profile.level).coerceAtLeast(1)
            progress = engine.profile.xp.toFloat() / xpTarget.toFloat()
            trackColor = 0x3394A3B8
            borderColor = NeonUi.withAlpha(skin.accent1, 0.4f)
            fillColor = skin.accent1Bright
            layoutParams = LinearLayout.LayoutParams(NeonUi.dp(ctx, 44f), NeonUi.dp(ctx, 5f)).apply {
                leftMargin = NeonUi.dp(ctx, 7f)
                rightMargin = NeonUi.dp(ctx, 7f)
            }
        }
        profilePill.addView(xpBar)
        profilePill.addView(NeonUi.styledText(ctx, "${engine.profile.coins} ◈", 10.5f, 0xFFFACC15.toInt(), bold = true, mono = true))
        if (engine.profile.dailyStreak > 0) {
            profilePill.addView(NeonUi.styledText(ctx, "  🔥 ${engine.profile.dailyStreak}d", 10f, 0xFFFB923C.toInt(), bold = true))
        }

        // Esquina superior derecha: Botón de Ajustes centrado en su recuadro
        val settingsSize = NeonUi.dp(ctx, 32f)
        val settingsBtn = NeonUi.iconButton(ctx, R.drawable.ic_settings, 32f, 17f, "Ajustes") {
            engine.openSettingsMenu()
        }.apply {
            val r = NeonUi.dp(ctx, if (skin.pixelated) 4f else 9f).toFloat()
            background = NeonUi.roundedBg(skin.cardBgColor, NeonUi.withAlpha(skin.accent1, 0.55f), NeonUi.dp(ctx, 1.2f), r)
            setColorFilter(skin.textColor)
            layoutParams = FrameLayout.LayoutParams(settingsSize, settingsSize, Gravity.TOP or Gravity.END).apply {
                topMargin = cornerMargin
                rightMargin = cornerMargin
            }
        }

        // Título NEON PONG
        val titleSpan = SpannableString("NEON PONG").apply {
            setSpan(ForegroundColorSpan(skin.accent1Bright), 0, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(ForegroundColorSpan(skin.accent2Bright), 5, 9, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        val titleView = NeonUi.styledText(ctx, "", 24f, skin.textColor, bold = true, mono = skin.pixelated, gravity = Gravity.CENTER).apply {
            text = titleSpan
            letterSpacing = 0.14f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = NeonUi.dp(ctx, 6f) }
        }
        root.addView(titleView)

        // CTA Principal: MODO TORNEO
        val round = GameCatalog.TOURNAMENT_ROUNDS[engine.tournament.currentRound.coerceIn(0, 3)]
        val ctaSub = when {
            engine.tournament.currentRound > 0 -> "Continuar · Ronda ${round.index + 1}/4 (${round.shortName})"
            engine.tournament.tournamentsWon > 0 -> {
                val t = if (engine.tournament.tournamentsWon == 1) "1 título" else "${engine.tournament.tournamentsWon} títulos"
                "4 Rondas · $t · Desbloqueá Canchas"
            }
            else -> "4 Rondas · Desbloqueá Canchas"
        }
        val tournamentCta = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = NeonUi.gradientBg(
                intArrayOf(skin.accent1, skin.accent1Bright),
                GradientDrawable.Orientation.LEFT_RIGHT,
                radiusPx = NeonUi.dp(ctx, if (skin.pixelated) 4f else 12f).toFloat()
            )
            val pH = NeonUi.dp(ctx, 26f); val pV = NeonUi.dp(ctx, 7f)
            setPadding(pH, pV, pH, pV)
            layoutParams = LinearLayout.LayoutParams(NeonUi.dp(ctx, 280f), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = NeonUi.dp(ctx, 7f)
            }
            isClickable = true; isFocusable = true
            setOnClickListener { engine.openTournamentIntermission(false, null) }
        }
        tournamentCta.addView(NeonUi.styledText(ctx, "MODO TORNEO", 14.5f, skin.textDark, bold = true, mono = skin.pixelated, gravity = Gravity.CENTER).apply {
            letterSpacing = 0.10f
        })
        tournamentCta.addView(NeonUi.styledText(ctx, ctaSub, 10f, NeonUi.withAlpha(skin.textDark, 0.85f), bold = true, mono = skin.pixelated, gravity = Gravity.CENTER))
        root.addView(tournamentCta)

        // Fila 1 de modos secundarios
        val row1 = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = NeonUi.dp(ctx, 6f) }
        }
        val gap = NeonUi.dp(ctx, 7f)
        row1.addView(NeonUi.secondaryButton(ctx, "Partida Rápida", skin, compact = true, borderColor = skin.accent1) {
            engine.openQuickPlayMenu()
        })
        row1.addView(NeonUi.secondaryButton(ctx, "2 Jugadores", skin, compact = true, borderColor = skin.accent2) {
            engine.openSetup2PMenu()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { leftMargin = gap }
        })
        row1.addView(NeonUi.secondaryButton(ctx, "Supervivencia", skin, compact = true, borderColor = 0xFFFB923C.toInt()) {
            engine.openSetupSurvivalMenu()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { leftMargin = gap }
        })
        root.addView(row1)

        // Fila 2: Misiones, Tienda / Skins, Trofeos y Récords
        val doneCount = engine.daily.missions.count { it.done }
        val missionTag = if (doneCount == GameConstants.DAILY_MISSION_COUNT && !engine.daily.bonusClaimed) "★" else "$doneCount/${GameConstants.DAILY_MISSION_COUNT}"
        val row2 = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = NeonUi.dp(ctx, 6f) }
        }
        row2.addView(NeonUi.secondaryButton(ctx, "Misiones [$missionTag]", skin, compact = true, borderColor = 0xFF22C55E.toInt()) {
            engine.openMissionsMenu()
        })
        row2.addView(NeonUi.secondaryButton(ctx, "Tienda / Skins", skin, compact = true, borderColor = skin.accent3) {
            engine.openSkinsMenu()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { leftMargin = gap }
        })
        row2.addView(NeonUi.secondaryButton(ctx, "Trofeos y Récords", skin, compact = true, borderColor = 0xFFFACC15.toInt()) {
            engine.openTrophiesMenu()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { leftMargin = gap }
        })
        root.addView(row2)

        // Estado + ayuda
        val eqSkin = GameCatalog.getSkin(engine.equippedSkinId)
        val supPart = if (engine.survivalBest > 0) " · Sup.: ${engine.survivalBest}" else ""
        root.addView(NeonUi.styledText(
            ctx,
            "Arena: ${eqSkin.name} · Skins: ${engine.unlockedSkins.size}/${GameCatalog.SKIN_ORDER.size} · Trofeos: ${engine.unlockedTrophies.size}/${GameCatalog.TROPHIES.size}$supPart",
            10f, skin.mutedColor, gravity = Gravity.CENTER
        ))
        root.addView(NeonUi.styledText(
            ctx,
            "3 golpes Smash cargan el 100% y desatan la PELOTA FURIOSA · 8 Orbes de Poder en cancha",
            9.5f, NeonUi.withAlpha(skin.mutedColor, 0.85f), gravity = Gravity.CENTER
        ).apply { setPadding(0, NeonUi.dp(ctx, 2f), 0, 0) })

        val bodyScroll = ScrollView(ctx).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            addView(
                root,
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
            )
        }
        frame.addView(bodyScroll)
        frame.addView(profilePill)
        frame.addView(settingsBtn)
        return frame
    }

    // ---------- 2. ONBOARDING ----------
    private fun buildOnboardingOverlay(skin: SkinTheme): View {
        val root = overlayPanel(skin, centerContent = true)
        root.addView(NeonUi.styledText(ctx, "¡BIENVENIDO A NEON PONG!", 17f, skin.accent1Bright, bold = true, mono = skin.pixelated, gravity = Gravity.CENTER).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = NeonUi.dp(ctx, 10f)
            }
        })
        val cardsRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = NeonUi.dp(ctx, 12f)
            }
        }
        val items = listOf(
            "1" to "Mové y Rematá: Arrastrá para mover. Empujá adelante, deslizá rápido o pegá con los bordes para hacer SMASH (+34%).",
            "2" to "Pelota Furiosa: Con 3 Smash llenás la barra al 100% y tu próximo tiro sale ardiendo a velocidad extrema.",
            "3" to "8 Orbes, 10 Arenas y Misiones: Golpeá orbes en cancha, ganá el Torneo y completá misiones diarias para ganar ◈ Monedas."
        )
        for ((idx, pair) in items.withIndex()) {
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                background = NeonUi.roundedBg(skin.cardBgColor, NeonUi.withAlpha(skin.accent1, 0.4f), NeonUi.dp(ctx, 1f), NeonUi.dp(ctx, 10f).toFloat())
                val p = NeonUi.dp(ctx, 10f)
                setPadding(p, p, p, p)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                    if (idx > 0) leftMargin = NeonUi.dp(ctx, 8f)
                }
            }
            card.addView(NeonUi.styledText(ctx, pair.first, 14f, skin.accent1Bright, bold = true, mono = true))
            card.addView(NeonUi.styledText(ctx, pair.second, 10.5f, skin.textColor).apply {
                setPadding(0, NeonUi.dp(ctx, 4f), 0, 0)
            })
            cardsRow.addView(card)
        }
        root.addView(cardsRow)
        root.addView(NeonUi.primaryButton(ctx, "¡A JUGAR!", skin) { engine.dismissOnboarding() })
        return root
    }

    // ---------- 3. PARTIDA RÁPIDA ----------
    private fun buildQuickPlayOverlay(skin: SkinTheme): View {
        val root = overlayPanel(skin, centerContent = true)
        val eqSkin = GameCatalog.getSkin(engine.equippedSkinId)
        root.addView(NeonUi.styledText(ctx, "PARTIDA RÁPIDA", 18f, skin.textColor, bold = true, mono = skin.pixelated, gravity = Gravity.CENTER))

        val arenaRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, NeonUi.dp(ctx, 4f), 0, NeonUi.dp(ctx, 8f))
        }
        arenaRow.addView(NeonUi.styledText(ctx, "Primero a ${GameConstants.QUICK_WIN_SCORE} · Arena: ${eqSkin.name}", 11f, skin.mutedColor))
        if (engine.unlockedSkins.size > 1) {
            arenaRow.addView(NeonUi.secondaryButton(ctx, "Cambiar ↻", skin, compact = true, borderColor = skin.accent3) {
                engine.cycleEquippedUnlockedSkin()
            }.apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = NeonUi.dp(ctx, 8f)
                }
            })
        }
        root.addView(arenaRow)

        val diffRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        for ((idx, diff) in Difficulty.entries.withIndex()) {
            val selected = engine.difficulty == diff
            val btn = NeonUi.secondaryButton(
                ctx, diff.label, skin, compact = true,
                borderColor = if (selected) skin.accent1 else NeonUi.withAlpha(skin.mutedColor, 0.45f),
                textColor = if (selected) skin.textDark else skin.textColor,
                fillColor = if (selected) skin.accent1 else skin.cardBgColor
            ) {
                engine.selectDifficulty(diff)
            }.apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    if (idx > 0) leftMargin = NeonUi.dp(ctx, 8f)
                }
            }
            diffRow.addView(btn)
        }
        root.addView(diffRow)
        root.addView(buildOrbsControlRow(skin, GameMode.VS_AI))

        val actions = actionRow(
            NeonUi.primaryButton(ctx, "JUGAR", skin) { engine.startMatch(GameMode.VS_AI) },
            NeonUi.secondaryButton(ctx, "VOLVER", skin) { engine.goToMenu() }
        )
        root.addView(actions)
        return root
    }

    // ---------- 4. 2 JUGADORES ----------
    private fun buildSetup2POverlay(skin: SkinTheme): View {
        val root = overlayPanel(skin, centerContent = true)
        val eqSkin = GameCatalog.getSkin(engine.equippedSkinId)
        root.addView(NeonUi.styledText(ctx, "2 JUGADORES", 18f, skin.accent2Bright, bold = true, mono = skin.pixelated, gravity = Gravity.CENTER))
        val infoRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, NeonUi.dp(ctx, 6f), 0, NeonUi.dp(ctx, 6f))
        }
        infoRow.addView(NeonUi.styledText(
            ctx,
            "Multitáctil · Mitad izq: J1 / Mitad der: J2 · Arena: ${eqSkin.name}",
            11f, skin.mutedColor, gravity = Gravity.CENTER
        ))
        if (engine.unlockedSkins.size > 1) {
            infoRow.addView(NeonUi.secondaryButton(ctx, "Cambiar ↻", skin, compact = true, borderColor = skin.accent3) {
                engine.cycleEquippedUnlockedSkin()
            }.apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = NeonUi.dp(ctx, 8f)
                }
            })
        }
        root.addView(infoRow)
        root.addView(buildOrbsControlRow(skin, GameMode.TWO_P))
        root.addView(actionRow(
            NeonUi.primaryButton(ctx, "JUGAR 2J", skin) { engine.startMatch(GameMode.TWO_P) },
            NeonUi.secondaryButton(ctx, "VOLVER", skin) { engine.goToMenu() }
        ))
        return root
    }

    // ---------- 5. SUPERVIVENCIA ----------
    private fun buildSetupSurvivalOverlay(skin: SkinTheme): View {
        val root = overlayPanel(skin, centerContent = true)
        val unit = if (engine.survivalBest == 1) "golpe" else "golpes"
        root.addView(NeonUi.styledText(ctx, "SUPERVIVENCIA", 18f, 0xFFFB923C.toInt(), bold = true, mono = skin.pixelated, gravity = Gravity.CENTER))
        root.addView(NeonUi.styledText(
            ctx,
            "La IA acelera cada ${GameConstants.SURVIVAL_HITS_PER_LEVEL} golpes · Récord actual: ${engine.survivalBest} $unit",
            11f, skin.mutedColor, gravity = Gravity.CENTER
        ).apply { setPadding(0, NeonUi.dp(ctx, 6f), 0, NeonUi.dp(ctx, 6f)) })
        root.addView(buildOrbsControlRow(skin, GameMode.SURVIVAL))
        root.addView(actionRow(
            NeonUi.primaryButton(ctx, "INICIAR RACHA", skin) { engine.startMatch(GameMode.SURVIVAL) },
            NeonUi.secondaryButton(ctx, "VOLVER", skin) { engine.goToMenu() }
        ))
        return root
    }

    // ---------- 6. GUÍA DE LOS 8 ORBES ----------
    private fun buildOrbsGuideOverlay(skin: SkinTheme): View {
        val root = overlayPanel(skin, centerContent = false)
        root.addView(buildHeaderBar(skin, "GUÍA DE ORBES", "8 PODERES", onBack = { engine.closeOrbsGuide() }))
        root.addView(NeonUi.styledText(
            ctx,
            "Golpeá un orbe con la pelota para aplicar el efecto al último jugador que la tocó",
            10f, skin.mutedColor, gravity = Gravity.CENTER
        ).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = NeonUi.dp(ctx, 6f)
            }
        })

        val scroll = ScrollView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            isVerticalScrollBarEnabled = false
        }
        val grid = buildTwoColumnGrid(GameCatalog.ORB_TYPES.map { orb ->
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = NeonUi.roundedBg(
                    skin.cardBgColor,
                    NeonUi.withAlpha(orb.color, 0.55f),
                    NeonUi.dp(ctx, 1.2f),
                    NeonUi.dp(ctx, if (skin.pixelated) 4f else 10f).toFloat()
                )
                val p = NeonUi.dp(ctx, 8f)
                setPadding(p, p, p, p)
            }
            val swatchSize = NeonUi.dp(ctx, 30f)
            val swatch = NeonUi.styledText(ctx, orb.symbol, 15f, 0xFF0B0F19.toInt(), bold = true, gravity = Gravity.CENTER).apply {
                background = NeonUi.roundedBg(orb.color, radiusPx = swatchSize * 0.5f)
                layoutParams = LinearLayout.LayoutParams(swatchSize, swatchSize).apply {
                    rightMargin = NeonUi.dp(ctx, 8f)
                }
            }
            val info = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            info.addView(NeonUi.styledText(ctx, orb.name, 11f, skin.textColor, bold = true))
            info.addView(NeonUi.styledText(ctx, orb.desc, 9.5f, skin.mutedColor).apply {
                setPadding(0, NeonUi.dp(ctx, 2f), 0, 0)
            })
            card.addView(swatch)
            card.addView(info)
            card
        })
        scroll.addView(grid)
        root.addView(scroll)
        return root
    }

    // ---------- 7. MISIONES PROGRESIVAS (6 activas de Básica a Élite + Tandas escalables) ----------
    private fun buildMissionsOverlay(skin: SkinTheme): View {
        val root = overlayPanel(skin, centerContent = false)
        val coinsPill = pillView(skin, "${engine.profile.coins} ◈", 0xFFFACC15.toInt(), 0xFFFACC15.toInt())
        val tierBadge = "TANDA NV. ${engine.daily.tier} · RACHA: ${engine.profile.dailyStreak}d"
        root.addView(buildHeaderBar(skin, "MISIONES", tierBadge, onBack = { engine.goToMenu() }, extraRight = coinsPill))

        val scroll = ScrollView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            isVerticalScrollBarEnabled = false
        }
        val grid = buildTwoColumnGrid(engine.daily.missions.map { m ->
            val rankColor = when (m.difficultyRank) {
                1 -> 0xFF38BDF8.toInt()
                2 -> 0xFF4ADE80.toInt()
                3 -> 0xFFFACC15.toInt()
                4 -> 0xFFFB923C.toInt()
                5 -> 0xFFF472B6.toInt()
                else -> 0xFFC084FC.toInt()
            }
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = NeonUi.roundedBg(
                    skin.cardBgColor,
                    if (m.done) 0xFF22C55E.toInt() else NeonUi.withAlpha(rankColor, 0.5f),
                    NeonUi.dp(ctx, 1.2f),
                    NeonUi.dp(ctx, if (skin.pixelated) 4f else 10f).toFloat()
                )
                val p = NeonUi.dp(ctx, 8f)
                setPadding(p, p, p, p)
            }
            val main = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val titleRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            titleRow.addView(pillView(skin, GameCatalog.missionRankLabel(m.difficultyRank), rankColor, rankColor).apply {
                (layoutParams as LinearLayout.LayoutParams).rightMargin = NeonUi.dp(ctx, 5f)
            })
            titleRow.addView(NeonUi.styledText(ctx, m.title, 10f, skin.textColor, bold = true).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            main.addView(titleRow)

            val barRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, NeonUi.dp(ctx, 5f), 0, 0)
            }
            val bar = NeonProgressBar(ctx).apply {
                progress = m.progress.toFloat() / m.target.coerceAtLeast(1).toFloat()
                fillColor = if (m.done) 0xFF22C55E.toInt() else rankColor
                borderColor = NeonUi.withAlpha(rankColor, 0.4f)
                layoutParams = LinearLayout.LayoutParams(0, NeonUi.dp(ctx, 6f), 1f)
            }
            val prog = NeonUi.styledText(ctx, "${m.progress}/${m.target}", 9.5f, skin.mutedColor, bold = true, mono = true).apply {
                setPadding(NeonUi.dp(ctx, 6f), 0, 0, 0)
            }
            barRow.addView(bar); barRow.addView(prog)
            main.addView(barRow)

            val reward = NeonUi.styledText(
                ctx,
                if (m.done) "✓" else "+${m.reward} ◈",
                10.5f,
                if (m.done) 0xFF4ADE80.toInt() else 0xFFFACC15.toInt(),
                bold = true,
                mono = true
            ).apply { setPadding(NeonUi.dp(ctx, 7f), 0, 0, 0) }

            card.addView(main); card.addView(reward)
            card
        })
        scroll.addView(grid)
        root.addView(scroll)

        // Barra inferior del Cofre + Escalado a la siguiente Tanda más difícil
        val completed = engine.daily.missions.count { it.done }
        val allDone = completed == engine.daily.missions.size
        val chestCoins = engine.getDailyChestReward()
        val bonusBar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = NeonUi.roundedBg(
                skin.cardBgColor,
                if (allDone && !engine.daily.bonusClaimed) 0xFFFACC15.toInt() else NeonUi.withAlpha(skin.accent1, 0.35f),
                NeonUi.dp(ctx, 1.2f),
                NeonUi.dp(ctx, 10f).toFloat()
            )
            val pH = NeonUi.dp(ctx, 12f); val pV = NeonUi.dp(ctx, 7f)
            setPadding(pH, pV, pH, pV)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = NeonUi.dp(ctx, 6f)
            }
        }
        val bonusMsg = when {
            engine.daily.bonusClaimed -> "¡Tanda superada! Desbloqueaste la Tanda NV. ${engine.profile.missionTier} (mucho más difícil):"
            allDone -> "¡Todas completas! Abrí tu Cofre y subí al Nivel de Misiones ${engine.profile.missionTier + 1}:"
            else -> "Completá las ${GameConstants.DAILY_MISSION_COUNT} misiones ($completed/${GameConstants.DAILY_MISSION_COUNT}) para el Cofre (+$chestCoins ◈)"
        }
        bonusBar.addView(NeonUi.styledText(ctx, bonusMsg, 10f, skin.textColor, bold = allDone).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        if (allDone && !engine.daily.bonusClaimed) {
            bonusBar.addView(NeonUi.primaryButton(ctx, "COBRAR +$chestCoins ◈", skin, compact = true) {
                engine.claimDailyBonus()
            })
        } else if (engine.daily.bonusClaimed) {
            bonusBar.addView(NeonUi.primaryButton(ctx, "TANDA NV. ${engine.profile.missionTier} →", skin, compact = true) {
                engine.startNextMissionWave()
            })
        }
        root.addView(bonusBar)
        return root
    }

    // ---------- 8. TIENDA: ARENAS (10) Y ESTELAS (8) ----------
    private fun buildShopOverlay(skin: SkinTheme): View {
        val root = overlayPanel(skin, centerContent = false)
        val header = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = NeonUi.dp(ctx, 7f)
            }
        }
        val isArenas = engine.shopTab == "arenas"
        val tabArenas = NeonUi.secondaryButton(
            ctx, "ARENAS (${GameCatalog.SKIN_ORDER.size})", skin, compact = true,
            borderColor = if (isArenas) skin.accent1 else NeonUi.withAlpha(skin.mutedColor, 0.4f),
            textColor = if (isArenas) skin.textDark else skin.textColor,
            fillColor = if (isArenas) skin.accent1 else skin.cardBgColor
        ) { engine.selectShopTab("arenas") }
        val tabTrails = NeonUi.secondaryButton(
            ctx, "ESTELAS (${GameCatalog.TRAIL_ORDER.size})", skin, compact = true,
            borderColor = if (!isArenas) skin.accent1 else NeonUi.withAlpha(skin.mutedColor, 0.4f),
            textColor = if (!isArenas) skin.textDark else skin.textColor,
            fillColor = if (!isArenas) skin.accent1 else skin.cardBgColor
        ) { engine.selectShopTab("trails") }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = NeonUi.dp(ctx, 6f)
            }
        }
        header.addView(tabArenas)
        header.addView(tabTrails)
        header.addView(View(ctx).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        header.addView(pillView(skin, "${engine.profile.coins} ◈", 0xFFFACC15.toInt(), 0xFFFACC15.toInt()))
        if (isArenas) {
            val tourneyToggle = NeonUi.secondaryButton(
                ctx,
                if (engine.tournamentUseEquippedSkin) "Torneo: Equipada" else "Torneo: Alternadas",
                skin, compact = true,
                borderColor = NeonUi.withAlpha(skin.accent3, 0.6f)
            ) { engine.toggleTournamentUseEquippedSkin() }.apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = NeonUi.dp(ctx, 6f)
                }
            }
            header.addView(tourneyToggle)
        }
        header.addView(NeonUi.secondaryButton(ctx, "VOLVER", skin, compact = true) { engine.goToMenu() }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = NeonUi.dp(ctx, 6f)
            }
        })
        root.addView(header)

        val scroll = ScrollView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            isVerticalScrollBarEnabled = false
        }
        activeShopScroll = scroll
        lastShopTabRendered = engine.shopTab
        if (lastShopScrollY > 0) {
            val savedY = lastShopScrollY
            scroll.post { scroll.scrollTo(0, savedY) }
        }

        val cards = if (isArenas) {
            GameCatalog.SKIN_ORDER.map { id ->
                val s = GameCatalog.getSkin(id)
                val unlocked = engine.unlockedSkins.contains(id)
                val equipped = engine.equippedSkinId == id
                val canBuy = !unlocked && s.price > 0 && engine.profile.coins >= s.price
                val tagText = when {
                    equipped -> "EQUIPADA"
                    unlocked -> "EQUIPAR"
                    s.price > 0 -> "${s.price} ◈"
                    else -> "TORNEO"
                }
                val tagColor = when {
                    equipped -> skin.accent1
                    unlocked -> 0xFF4ADE80.toInt()
                    canBuy -> 0xFFFACC15.toInt()
                    else -> skin.mutedColor
                }
                buildShopCard(
                    skin = skin,
                    preview = ShopPreviewView(ctx, s.previewStart, s.previewMid, s.previewEnd, s.playerColor, s.ballColor, s.aiColor, s.pixelated),
                    name = s.name,
                    desc = if (unlocked) s.styleDesc else s.unlockHint,
                    tagText = tagText,
                    tagColor = tagColor,
                    highlighted = equipped || canBuy,
                    locked = !unlocked && !canBuy
                ) { engine.buyOrEquipSkin(id) }
            }
        } else {
            GameCatalog.TRAIL_ORDER.map { id ->
                val tr = GameCatalog.TRAILS.getValue(id)
                val unlocked = engine.unlockedTrails.contains(id)
                val equipped = engine.equippedTrailId == id
                val canBuy = !unlocked && engine.profile.coins >= tr.price
                val tagText = when {
                    equipped -> "EQUIPADA"
                    unlocked -> "EQUIPAR"
                    else -> "${tr.price} ◈"
                }
                val tagColor = when {
                    equipped -> skin.accent1
                    unlocked -> 0xFF4ADE80.toInt()
                    canBuy -> 0xFFFACC15.toInt()
                    else -> skin.mutedColor
                }
                buildShopCard(
                    skin = skin,
                    preview = ShopPreviewView(ctx, tr.previewStart, tr.previewMid, tr.previewEnd),
                    name = tr.name,
                    desc = tr.desc,
                    tagText = tagText,
                    tagColor = tagColor,
                    highlighted = equipped || canBuy,
                    locked = !unlocked && !canBuy
                ) { engine.buyOrEquipTrail(id) }
            }
        }

        scroll.addView(buildTwoColumnGrid(cards))
        root.addView(scroll)
        return root
    }

    private fun buildShopCard(
        skin: SkinTheme,
        preview: View,
        name: String,
        desc: String,
        tagText: String,
        tagColor: Int,
        highlighted: Boolean,
        locked: Boolean,
        onClick: () -> Unit
    ): View {
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = NeonUi.roundedBg(
                skin.cardBgColor,
                if (highlighted) tagColor else NeonUi.withAlpha(skin.mutedColor, 0.35f),
                NeonUi.dp(ctx, if (highlighted) 1.5f else 1f),
                NeonUi.dp(ctx, if (skin.pixelated) 4f else 10f).toFloat()
            )
            alpha = if (locked) 0.72f else 1f
            val p = NeonUi.dp(ctx, 8f)
            setPadding(p, p, p, p)
            isClickable = true; isFocusable = true
            setOnClickListener { onClick() }

            addView(preview.apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, NeonUi.dp(ctx, 26f)).apply {
                    bottomMargin = NeonUi.dp(ctx, 5f)
                }
            })
            val head = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            head.addView(NeonUi.styledText(ctx, name, 11f, skin.textColor, bold = true).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            head.addView(pillView(skin, tagText, tagColor, tagColor))
            addView(head)
            addView(NeonUi.styledText(ctx, desc, 9.5f, skin.mutedColor).apply {
                setPadding(0, NeonUi.dp(ctx, 3f), 0, 0)
            })
        }
    }

    // ---------- 9. TROFEOS (12) Y RÉCORDS ----------
    private fun buildTrophiesOverlay(skin: SkinTheme): View {
        val root = overlayPanel(skin, centerContent = false)
        root.addView(buildHeaderBar(skin, "TROFEOS Y RÉCORDS", "${engine.unlockedTrophies.size} / ${GameCatalog.TROPHIES.size}", onBack = { engine.goToMenu() }))

        // Barra de 4 récords
        val recBar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = NeonUi.dp(ctx, 7f)
            }
        }
        val stats = listOf(
            "TORNEOS" to engine.records.tournamentsWon.toString(),
            "MEJOR RACHA" to engine.records.bestWinStreak.toString(),
            "MÁX. PELOTEO" to engine.records.maxRally.toString(),
            "SÚPER GOLPES" to engine.records.totalSuperShots.toString()
        )
        for ((idx, pair) in stats.withIndex()) {
            val box = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = NeonUi.roundedBg(
                    skin.cardBgColor,
                    NeonUi.withAlpha(skin.accent1, 0.4f),
                    NeonUi.dp(ctx, 1f),
                    NeonUi.dp(ctx, if (skin.pixelated) 4f else 9f).toFloat()
                )
                val pV = NeonUi.dp(ctx, 5f)
                setPadding(NeonUi.dp(ctx, 6f), pV, NeonUi.dp(ctx, 6f), pV)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx > 0) leftMargin = NeonUi.dp(ctx, 6f)
                }
            }
            box.addView(NeonUi.styledText(ctx, pair.first, 8.5f, skin.mutedColor, bold = true, gravity = Gravity.CENTER))
            box.addView(NeonUi.styledText(ctx, pair.second, 15f, skin.accent1Bright, bold = true, mono = true, gravity = Gravity.CENTER))
            recBar.addView(box)
        }
        root.addView(recBar)

        val scroll = ScrollView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            isVerticalScrollBarEnabled = false
        }
        val cards = GameCatalog.TROPHIES.map { t ->
            val unlocked = engine.unlockedTrophies.contains(t.id)
            val tagText = when {
                unlocked -> "LISTO"
                t.metric == "skinsCount" -> "${engine.unlockedSkins.size}/${t.target}"
                t.metric == "survivalBest" -> "${min(engine.survivalBest, t.target)}/${t.target}"
                t.metric == "playerLevel" -> "${min(engine.profile.level, t.target)}/${t.target}"
                t.metric == "tournamentsWon" -> "${min(engine.records.tournamentsWon, t.target)}/${t.target}"
                t.metric == "bestWinStreak" -> "${min(engine.records.bestWinStreak, t.target)}/${t.target}"
                t.metric == "totalSuperShots" -> "${min(engine.records.totalSuperShots, t.target)}/${t.target}"
                t.metric == "maxRally" -> "${min(engine.records.maxRally, t.target)}/${t.target}"
                t.metric == "totalOrbs" -> "${min(engine.records.totalOrbs, t.target)}/${t.target}"
                t.metric == "totalSmashes" -> "${min(engine.records.totalSmashes, t.target)}/${t.target}"
                else -> "BLOQUEADO"
            }
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = NeonUi.roundedBg(
                    skin.cardBgColor,
                    if (unlocked) 0xFFFACC15.toInt() else NeonUi.withAlpha(skin.mutedColor, 0.3f),
                    NeonUi.dp(ctx, if (unlocked) 1.4f else 1f),
                    NeonUi.dp(ctx, if (skin.pixelated) 4f else 10f).toFloat()
                )
                alpha = if (unlocked) 1f else 0.72f
                val p = NeonUi.dp(ctx, 8f)
                setPadding(p, p, p, p)
            }
            val medalSize = NeonUi.dp(ctx, 28f)
            val medal = NeonUi.styledText(
                ctx,
                if (unlocked) t.icon else "?",
                13f,
                if (unlocked) 0xFF0B0F19.toInt() else skin.mutedColor,
                bold = true,
                gravity = Gravity.CENTER
            ).apply {
                background = NeonUi.roundedBg(
                    if (unlocked) 0xFFFDBA74.toInt() else NeonUi.withAlpha(skin.mutedColor, 0.2f),
                    radiusPx = medalSize * 0.5f
                )
                layoutParams = LinearLayout.LayoutParams(medalSize, medalSize).apply {
                    rightMargin = NeonUi.dp(ctx, 8f)
                }
            }
            val info = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val top = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            top.addView(NeonUi.styledText(ctx, t.name, 10.5f, skin.textColor, bold = true).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            top.addView(pillView(skin, tagText, if (unlocked) skin.accent1 else skin.mutedColor, if (unlocked) skin.accent1Bright else skin.mutedColor))
            info.addView(top)
            info.addView(NeonUi.styledText(ctx, t.desc, 9.5f, skin.mutedColor).apply {
                setPadding(0, NeonUi.dp(ctx, 2f), 0, 0)
            })
            card.addView(medal); card.addView(info)
            card
        }
        scroll.addView(buildTwoColumnGrid(cards))
        root.addView(scroll)
        return root
    }

    // ---------- 10. AJUSTES Y PRIVACIDAD ----------
    private fun buildSettingsOverlay(skin: SkinTheme): View {
        val root = overlayPanel(skin, centerContent = false)
        root.addView(buildHeaderBar(skin, "AJUSTES", "Beta 3.0.0", onBack = { engine.goToMenu() }))

        val rows = listOf(
            Triple("Música procedural", if (!engine.settings.musicMuted) "ON" else "OFF", !engine.settings.musicMuted) to { engine.toggleMusicMute() },
            Triple("Efectos de sonido (SFX)", if (!engine.settings.sfxMuted) "ON" else "OFF", !engine.settings.sfxMuted) to { engine.toggleSfxMute() },
            Triple("Vibración háptica", if (engine.settings.haptics) "ON" else "OFF", engine.settings.haptics) to { engine.toggleHaptics() },
            Triple("Guía de los 8 Orbes", "VER !", true) to { engine.openOrbsGuide(GameState.SETTINGS) }
        )

        val grid = buildTwoColumnGrid(rows.map { (info, action) ->
            val (label, valText, on) = info
            LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = NeonUi.roundedBg(
                    skin.cardBgColor,
                    NeonUi.withAlpha(skin.accent1, 0.45f),
                    NeonUi.dp(ctx, 1.2f),
                    NeonUi.dp(ctx, if (skin.pixelated) 4f else 10f).toFloat()
                )
                val pH = NeonUi.dp(ctx, 11f); val pV = NeonUi.dp(ctx, 8f)
                setPadding(pH, pV, pH, pV)
                isClickable = true; isFocusable = true
                setOnClickListener { action() }
                addView(NeonUi.styledText(ctx, label, 11f, skin.textColor, bold = true).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                addView(pillView(skin, valText, if (on) skin.accent1 else skin.mutedColor, if (on) skin.accent1Bright else skin.mutedColor))
            }
        })
        root.addView(grid)

        val privacyBox = NeonUi.styledText(
            ctx,
            "Privacidad (100% Offline): Neon Pong no recopila, envía ni comparte datos personales ni requiere internet. Tu progreso se guarda únicamente en este dispositivo.",
            10f, skin.mutedColor
        ).apply {
            background = NeonUi.roundedBg(skin.cardBgColor, NeonUi.withAlpha(skin.mutedColor, 0.35f), NeonUi.dp(ctx, 1f), NeonUi.dp(ctx, 9f).toFloat())
            val p = NeonUi.dp(ctx, 9f)
            setPadding(p, p, p, p)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = NeonUi.dp(ctx, 8f)
                bottomMargin = NeonUi.dp(ctx, 8f)
            }
        }
        root.addView(privacyBox)

        val resetLabel = if (engine.resetConfirmArmed) "¿SEGURO? TOCÁ DE NUEVO" else "BORRAR PROGRESO"
        root.addView(actionRow(
            NeonUi.secondaryButton(ctx, "VER TUTORIAL", skin, compact = true) { engine.openOnboarding() },
            NeonUi.secondaryButton(ctx, resetLabel, skin, compact = true, borderColor = 0xFFEF4444.toInt(), textColor = 0xFFFCA5A5.toInt()) {
                engine.tapResetProgress()
            }
        ))
        return root
    }

    // ---------- 11. PANTALLA INTERMEDIA DE TORNEO ----------
    private fun buildIntermissionOverlay(skin: SkinTheme): View {
        val root = overlayPanel(skin, centerContent = true)
        val info = engine.lastIntermissionInfo ?: return root

        // Stepper de 4 rondas
        val stepper = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = NeonUi.dp(ctx, 6f)
            }
        }
        for (r in GameCatalog.TOURNAMENT_ROUNDS) {
            val done = engine.tournament.completedRounds[r.index]
            val current = r.index == engine.tournament.currentRound
            val prefix = if (done) "✓" else "${r.index + 1}."
            val border = when {
                done -> 0xFF22C55E.toInt()
                current -> skin.accent1
                else -> NeonUi.withAlpha(skin.mutedColor, 0.35f)
            }
            val txt = when {
                done -> 0xFF4ADE80.toInt()
                current -> skin.accent1Bright
                else -> skin.mutedColor
            }
            stepper.addView(pillView(skin, "$prefix ${r.shortName}", border, txt).apply {
                if (r.index > 0) (layoutParams as LinearLayout.LayoutParams).leftMargin = NeonUi.dp(ctx, 5f)
            })
        }
        root.addView(stepper)

        root.addView(NeonUi.styledText(
            ctx, info.heading, 17f,
            if (info.isVictory) 0xFF4ADE80.toInt() else skin.textColor,
            bold = true, mono = skin.pixelated, gravity = Gravity.CENTER
        ))

        if (info.unlockBannerText != null) {
            root.addView(pillView(skin, info.unlockBannerText, 0xFFFACC15.toInt(), 0xFFFEF08A.toInt()).apply {
                (layoutParams as LinearLayout.LayoutParams).topMargin = NeonUi.dp(ctx, 5f)
            })
        }

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = NeonUi.roundedBg(
                skin.cardBgColor,
                NeonUi.withAlpha(skin.accent1, 0.5f),
                NeonUi.dp(ctx, 1.2f),
                NeonUi.dp(ctx, if (skin.pixelated) 4f else 11f).toFloat()
            )
            val pH = NeonUi.dp(ctx, 16f); val pV = NeonUi.dp(ctx, 8f)
            setPadding(pH, pV, pH, pV)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = NeonUi.dp(ctx, 6f)
            }
        }
        val topCard = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        topCard.addView(pillView(skin, info.stageBadge, skin.accent1, skin.accent1Bright))
        topCard.addView(NeonUi.styledText(ctx, "  ${info.arenaName}", 12.5f, skin.textColor, bold = true))
        card.addView(topCard)
        card.addView(NeonUi.styledText(ctx, info.rivalDesc, 10f, skin.mutedColor, gravity = Gravity.CENTER).apply {
            setPadding(0, NeonUi.dp(ctx, 4f), 0, 0)
        })
        root.addView(card)

        root.addView(buildOrbsControlRow(skin, GameMode.TOURNAMENT))

        val btns = mutableListOf<View>(
            NeonUi.primaryButton(ctx, info.playBtnText, skin) { engine.startMatch(GameMode.TOURNAMENT) }
        )
        if (info.showResetBtn) {
            btns.add(NeonUi.secondaryButton(ctx, "REINICIAR TORNEO", skin, compact = true) { engine.startNewTournament() })
        }
        btns.add(NeonUi.secondaryButton(ctx, "MENÚ", skin, compact = true) { engine.goToMenu() })
        root.addView(actionRow(*btns.toTypedArray()))
        return root
    }

    // ---------- 12. PAUSA ----------
    private fun buildPauseOverlay(skin: SkinTheme): View {
        val root = overlayPanel(skin, centerContent = true)
        root.addView(NeonUi.styledText(ctx, "PAUSA", 22f, skin.textColor, bold = true, mono = skin.pixelated, gravity = Gravity.CENTER))
        val sub = if (engine.mode == GameMode.TOURNAMENT) {
            val r = GameCatalog.TOURNAMENT_ROUNDS[engine.tournament.currentRound.coerceIn(0, 3)]
            "Torneo · Ronda ${r.index + 1}/4 (${r.stageName}) · ${skin.arenaTitle}"
        } else {
            "Tocá CONTINUAR para volver a la partida"
        }
        root.addView(NeonUi.styledText(ctx, sub, 11f, skin.mutedColor, gravity = Gravity.CENTER).apply {
            setPadding(0, NeonUi.dp(ctx, 6f), 0, NeonUi.dp(ctx, 14f))
        })
        root.addView(actionRow(
            NeonUi.primaryButton(ctx, "CONTINUAR", skin) { engine.togglePause() },
            NeonUi.secondaryButton(ctx, "REINICIAR", skin) { engine.startMatch() },
            NeonUi.secondaryButton(ctx, "MENÚ", skin) { engine.goToMenu() }
        ))
        return root
    }

    // ---------- 13. FIN DE PARTIDA ----------
    private fun buildGameOverOverlay(skin: SkinTheme): View {
        val root = overlayPanel(skin, centerContent = true)
        val info = engine.lastGameOverInfo ?: return root

        val titleColor = when (info.titleStyle) {
            "record" -> 0xFFFACC15.toInt()
            "win" -> skin.accent1Bright
            else -> skin.accent2Bright
        }
        root.addView(NeonUi.styledText(ctx, info.title, 22f, titleColor, bold = true, mono = skin.pixelated, gravity = Gravity.CENTER))
        root.addView(NeonUi.styledText(ctx, info.scoreText, 24f, skin.textColor, bold = true, mono = true, gravity = Gravity.CENTER).apply {
            setPadding(0, NeonUi.dp(ctx, 4f), 0, NeonUi.dp(ctx, 6f))
        })
        if (info.rewardsText != null) {
            root.addView(pillView(skin, info.rewardsText, 0xFFFACC15.toInt(), 0xFFFEF08A.toInt()).apply {
                (layoutParams as LinearLayout.LayoutParams).bottomMargin = NeonUi.dp(ctx, 5f)
            })
        }
        if (info.unlockBannerText != null) {
            root.addView(pillView(skin, info.unlockBannerText, skin.accent1, skin.accent1Bright).apply {
                (layoutParams as LinearLayout.LayoutParams).bottomMargin = NeonUi.dp(ctx, 5f)
            })
        }
        if (info.detailText != null) {
            root.addView(NeonUi.styledText(ctx, info.detailText, 11f, skin.mutedColor, gravity = Gravity.CENTER).apply {
                setPadding(0, 0, 0, NeonUi.dp(ctx, 8f))
            })
        }

        val btns = mutableListOf<View>(
            NeonUi.primaryButton(ctx, info.primaryBtnText, skin) {
                if (engine.mode == GameMode.TOURNAMENT && engine.tournamentChampionRun) engine.startNewTournament()
                else engine.startMatch()
            }
        )
        if (info.extraBtnText != null) {
            btns.add(NeonUi.secondaryButton(ctx, info.extraBtnText, skin, compact = true) {
                if (engine.mode == GameMode.TOURNAMENT && engine.tournamentChampionRun) engine.openSkinsMenu()
                else engine.startNewTournament()
            })
        }
        btns.add(NeonUi.secondaryButton(ctx, "MENÚ", skin, compact = true) { engine.goToMenu() })
        root.addView(actionRow(*btns.toTypedArray()))
        return root
    }

    private fun actionRow(vararg buttons: View): LinearLayout {
        val gap = NeonUi.dp(ctx, 8f)
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = NeonUi.dp(ctx, 4f)
            }
            for ((idx, b) in buttons.withIndex()) {
                val lp = (b.layoutParams as? LinearLayout.LayoutParams)
                    ?: LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                if (idx > 0) lp.leftMargin = gap
                b.layoutParams = lp
                addView(b)
            }
        }
    }

    private fun buildTwoColumnGrid(items: List<View>): LinearLayout {
        val gap = NeonUi.dp(ctx, 6f)
        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        var i = 0
        while (i < items.size) {
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    if (i > 0) topMargin = gap
                }
            }
            val left = items[i]
            left.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            row.addView(left)

            if (i + 1 < items.size) {
                val right = items[i + 1]
                right.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                    leftMargin = gap
                }
                row.addView(right)
            } else {
                val spacer = View(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 1, 1f).apply { leftMargin = gap }
                }
                row.addView(spacer)
            }
            container.addView(row)
            i += 2
        }
        return container
    }
}
