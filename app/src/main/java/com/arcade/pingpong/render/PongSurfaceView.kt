package com.arcade.pingpong.render

import android.content.Context
import android.graphics.*
import android.os.Build
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.arcade.pingpong.engine.PaddleState
import com.arcade.pingpong.engine.PongEngine
import com.arcade.pingpong.model.GameCatalog
import com.arcade.pingpong.model.GameConstants
import com.arcade.pingpong.model.GameMode
import com.arcade.pingpong.model.GameState
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Motor gráfico 100% nativo sobre SurfaceView + hilo dedicado con límite estricto a 60 FPS (System.nanoTime).
 * - Cero asignaciones de memoria dentro de drawFrame() (todos los Paint y RectF pre-asignados).
 * - Cero BlurMaskFilter en tiempo real (brillo simulado con sprites pre-renderizados y aros concéntricos).
 * - Multi-touch real en onTouchEvent() con seguimiento independiente por pointerId para 2 Jugadores.
 */
class PongSurfaceView(
    context: Context,
    private val engine: PongEngine
) : SurfaceView(context), SurfaceHolder.Callback {

    private val assets = SkinAssetCache()
    private val renderRng = Random.Default

    // Todos los Paint, Typeface y RectF pre-asignados fuera del bucle de dibujo (ZERO GC)
    private val sansBold: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    private val monoBold: Typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    private var lastRallyDrawn = -1
    private var cachedRallyText = ""
    private var lastServeKey = ""
    private var cachedServeMsg = "SAQUE HACIA TI"

    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    private val comboTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.CENTER
        typeface = sansBold
    }
    private val orbTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF0B0F19.toInt()
        textSize = 18f
        textAlign = Paint.Align.CENTER
        typeface = sansBold
    }
    private val calloutStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        strokeJoin = Paint.Join.ROUND
        textSize = 18f
        textAlign = Paint.Align.CENTER
        typeface = sansBold
    }
    private val calloutFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        textSize = 18f
        textAlign = Paint.Align.CENTER
        typeface = sansBold
    }
    private val serveTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        textSize = 16f
        textAlign = Paint.Align.CENTER
        typeface = sansBold
    }

    private val dstRect = RectF()
    private val bgDstRect = RectF(
        -SkinAssetCache.BG_PAD,
        -SkinAssetCache.BG_PAD,
        GameConstants.W + SkinAssetCache.BG_PAD,
        GameConstants.H + SkinAssetCache.BG_PAD
    )

    private val trailAlphas = IntArray(GameConstants.TRAIL_LENGTH)
    private val trailSizes = FloatArray(GameConstants.TRAIL_LENGTH)
    private val trailSmashSizes = FloatArray(GameConstants.TRAIL_LENGTH)
    private val trailFuriousSizes = FloatArray(GameConstants.TRAIL_LENGTH)

    @Volatile private var surfaceReady = false
    @Volatile private var loopRequested = false
    @Volatile private var staticDrawPending = false
    @Volatile private var threadRunning = false
    private var renderThread: Thread? = null
    private val threadWakeLock = Object()

    init {
        holder.addCallback(this)
        isFocusable = true
        for (i in 0 until GameConstants.TRAIL_LENGTH) {
            val k = (i + 1f) / GameConstants.TRAIL_LENGTH
            trailAlphas[i] = (k * 0.48f * 255f).toInt().coerceIn(0, 255)
            trailSizes[i] = GameConstants.BALL_R * 2f * (0.45f + k * 0.78f)
            trailSmashSizes[i] = GameConstants.BALL_R * 2f * (0.62f + k * 1.08f)
            trailFuriousSizes[i] = GameConstants.BALL_R * 2f * (0.85f + k * 1.48f)
        }
    }

    fun setLoopActive(active: Boolean) {
        loopRequested = active
        synchronized(threadWakeLock) {
            threadWakeLock.notifyAll()
        }
    }

    fun requestStaticRender() {
        staticDrawPending = true
        synchronized(threadWakeLock) {
            threadWakeLock.notifyAll()
        }
    }

    fun onHostPause() {
        stopRenderThread()
    }

    fun onHostResume() {
        if (surfaceReady) {
            startRenderThread()
            requestStaticRender()
        }
    }

    fun releaseResources() {
        stopRenderThread()
        assets.release()
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        surfaceReady = true
        startRenderThread()
        requestStaticRender()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        surfaceReady = true
        requestStaticRender()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        surfaceReady = false
        stopRenderThread()
    }

    private fun startRenderThread() {
        if (threadRunning) return
        threadRunning = true
        val t = Thread({ runGameLoop() }, "NeonPong-Render60")
        t.priority = Thread.MAX_PRIORITY - 1
        renderThread = t
        t.start()
    }

    private fun stopRenderThread() {
        threadRunning = false
        synchronized(threadWakeLock) {
            threadWakeLock.notifyAll()
        }
        val t = renderThread
        renderThread = null
        if (t != null && t !== Thread.currentThread()) {
            try {
                t.join(400L)
            } catch (_: InterruptedException) {
            }
        }
    }

    private fun runGameLoop() {
        var lastUpdateNs = System.nanoTime()

        while (threadRunning) {
            if (!surfaceReady) {
                waitUntilNotified(60L)
                lastUpdateNs = System.nanoTime()
                continue
            }

            if (!loopRequested) {
                if (staticDrawPending) {
                    staticDrawPending = false
                    renderOnce()
                }
                waitUntilNotified(100L)
                lastUpdateNs = System.nanoTime()
                continue
            }

            val frameStartNs = System.nanoTime()
            val dt = ((frameStartNs - lastUpdateNs) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
            lastUpdateNs = frameStartNs

            engine.update(dt, frameStartNs / 1_000_000L)
            renderOnce()

            // Límite estricto a 60 FPS para protección térmica
            val elapsedNs = System.nanoTime() - frameStartNs
            val sleepNs = GameConstants.FRAME_PERIOD_NS - elapsedNs
            if (sleepNs > 1_000_000L) {
                try {
                    Thread.sleep(sleepNs / 1_000_000L, (sleepNs % 1_000_000L).toInt())
                } catch (_: InterruptedException) {
                }
            }
        }
    }

    private fun waitUntilNotified(timeoutMs: Long) {
        synchronized(threadWakeLock) {
            if (threadRunning && (!surfaceReady || (!loopRequested && !staticDrawPending))) {
                try {
                    threadWakeLock.wait(timeoutMs)
                } catch (_: InterruptedException) {
                }
            }
        }
    }

    private fun renderOnce() {
        if (!surfaceReady) return
        val canvas = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                holder.lockHardwareCanvas()
            } else {
                holder.lockCanvas()
            }
        } catch (_: Exception) {
            try {
                holder.lockCanvas()
            } catch (_: Exception) {
                null
            }
        } ?: return

        try {
            synchronized(engine.stateLock) {
                drawFrame(canvas)
            }
        } finally {
            try {
                holder.unlockCanvasAndPost(canvas)
            } catch (_: Exception) {
            }
        }
    }

    private fun drawFrame(canvas: Canvas) {
        val cw = canvas.width.toFloat()
        val ch = canvas.height.toFloat()
        if (cw <= 0f || ch <= 0f) return

        val sprites = assets.getSprites(engine.activeSkinId)
        val skin = engine.activeSkin

        canvas.save()
        canvas.scale(cw / GameConstants.W, ch / GameConstants.H)

        val hasShake = engine.shake > 0.1f
        if (hasShake) {
            val sx = (renderRng.nextFloat() * 2f - 1f) * engine.shake * 0.5f
            val sy = (renderRng.nextFloat() * 2f - 1f) * engine.shake * 0.5f
            canvas.translate(sx, sy)
        }

        // 1. Fondo offscreen pre-renderizado
        bitmapPaint.alpha = 255
        bitmapPaint.isFilterBitmap = !skin.pixelated
        canvas.drawBitmap(sprites.bg, null, bgDstRect, bitmapPaint)

        // 2. Marca de agua de peloteo / Fiebre
        drawCourtCombo(canvas, skin.playerColor, skin.pixelated)

        // 3. Escudos traseros
        drawShields(canvas)

        // 4. Orbe de Poder
        drawOrb(canvas)

        // 5. Anillos de impacto
        drawRings(canvas)

        // 6. Paletas
        drawPaddle(canvas, engine.player, sprites.player, sprites.playerFlash, sprites)
        drawPaddle(canvas, engine.ai, sprites.ai, sprites.aiFlash, sprites)

        // 7. Partículas
        drawParticles(canvas, skin.particles)

        // 8. Pelota + Estela
        if (engine.state != GameState.GAMEOVER) {
            drawBall(canvas, sprites)
        }

        // 9. Textos flotantes de acción (¡SMASH!, ¡PELOTA FURIOSA!, Orbes...)
        drawCallouts(canvas, skin.calloutStroke, skin.pixelated)

        // 10. Cuenta regresiva 3-2-1
        if (engine.state == GameState.COUNTDOWN ||
            (engine.state == GameState.PAUSED && engine.pausedFrom == GameState.COUNTDOWN)
        ) {
            drawCountdown(canvas, sprites, skin.serveText, skin.pixelated)
        }

        canvas.restore()
    }

    private fun drawCourtCombo(canvas: Canvas, playerColor: Int, pixelated: Boolean) {
        if (engine.state != GameState.PLAYING || engine.rally < 4) return
        if (engine.rally != lastRallyDrawn) {
            lastRallyDrawn = engine.rally
            cachedRallyText = "×${engine.rally}"
        }
        val isFever = engine.rally >= 10
        comboTextPaint.color = if (isFever) 0xFFFB923C.toInt() else playerColor
        comboTextPaint.alpha = if (isFever) 72 else 41
        comboTextPaint.typeface = if (pixelated) monoBold else sansBold
        comboTextPaint.textSize = if (pixelated) 42f else 44f
        val baseY = GameConstants.H * 0.5f - (comboTextPaint.descent() + comboTextPaint.ascent()) * 0.5f
        canvas.drawText(cachedRallyText, GameConstants.W * 0.5f, baseY, comboTextPaint)
        if (isFever) {
            comboTextPaint.textSize = 13f
            canvas.drawText("¡FIEBRE!", GameConstants.W * 0.5f, GameConstants.H * 0.5f + 36f, comboTextPaint)
        }
    }

    private fun drawShields(canvas: Canvas) {
        if (engine.player.shield) {
            fillPaint.color = 0x3838BDF8
            canvas.drawRect(0f, 0f, 12f, GameConstants.H, fillPaint)
            fillPaint.color = 0xFF38BDF8.toInt()
            canvas.drawRect(4f, 0f, 8f, GameConstants.H, fillPaint)
        }
        if (engine.ai.shield) {
            fillPaint.color = 0x3838BDF8
            canvas.drawRect(GameConstants.W - 12f, 0f, GameConstants.W, GameConstants.H, fillPaint)
            fillPaint.color = 0xFF38BDF8.toInt()
            canvas.drawRect(GameConstants.W - 8f, 0f, GameConstants.W - 4f, GameConstants.H, fillPaint)
        }
    }

    private fun drawOrb(canvas: Canvas) {
        val o = engine.orb
        if (!o.active) return
        val r = o.r * (1f + sin(o.pulse) * 0.1f)
        fillPaint.color = o.color
        fillPaint.alpha = 41; canvas.drawCircle(o.x, o.y, r + 11f, fillPaint)
        fillPaint.alpha = 87; canvas.drawCircle(o.x, o.y, r + 4f, fillPaint)
        fillPaint.alpha = 235; canvas.drawCircle(o.x, o.y, r - 2f, fillPaint)
        fillPaint.alpha = 255
        val baseline = o.y - (orbTextPaint.descent() + orbTextPaint.ascent()) * 0.5f
        canvas.drawText(o.symbol, o.x, baseline, orbTextPaint)
    }

    private fun drawRings(canvas: Canvas) {
        for (r in engine.rings) {
            if (!r.active) continue
            strokePaint.color = r.color
            strokePaint.alpha = ((r.life / r.maxLife) * 0.75f * 255f).toInt().coerceIn(0, 255)
            canvas.drawCircle(r.x, r.y, r.r, strokePaint)
        }
    }

    private fun drawPaddle(
        canvas: Canvas,
        p: PaddleState,
        baseBmp: Bitmap,
        flashBmp: Bitmap,
        sprites: SkinAssetCache.SkinSprites
    ) {
        val scaleY = p.h / GameConstants.PADDLE_H
        val padY = SkinAssetCache.PADDLE_PAD * scaleY
        val left = p.x - SkinAssetCache.PADDLE_PAD
        val top = p.y - padY
        dstRect.set(left, top, left + SkinAssetCache.PADDLE_SPRITE_W, top + p.h + padY * 2f)

        bitmapPaint.alpha = 255
        canvas.drawBitmap(baseBmp, null, dstRect, bitmapPaint)

        if (p.freezeTimer > 0f) {
            bitmapPaint.alpha = 166
            canvas.drawBitmap(sprites.paddleFreeze, null, dstRect, bitmapPaint)
        }

        val chargeAlpha = maxOf(p.smashFlash, (p.lunge / GameConstants.MAX_LUNGE_X) * 0.55f)
        if (chargeAlpha > 0.04f) {
            bitmapPaint.alpha = (chargeAlpha.coerceIn(0f, 0.9f) * 255f).toInt()
            canvas.drawBitmap(sprites.paddleSmash, null, dstRect, bitmapPaint)
        }

        if (p.flash > 0.01f) {
            bitmapPaint.alpha = (p.flash.coerceIn(0f, 1f) * 255f).toInt()
            canvas.drawBitmap(flashBmp, null, dstRect, bitmapPaint)
        }
        bitmapPaint.alpha = 255
    }

    private fun drawBall(canvas: Canvas, sprites: SkinAssetCache.SkinSprites) {
        val b = engine.ball
        val ghostFactor: Float = if (b.ghostTimer > 0f) {
            val edgeDist = min(b.x, GameConstants.W - b.x)
            val nearPaddleBoost = ((190f - edgeDist) / 190f).coerceIn(0f, 1f) * 0.52f
            val pulse = 0.14f + 0.14f * (0.5f + 0.5f * sin(b.ghostTimer * 16f))
            (pulse + nearPaddleBoost).coerceIn(0.12f, 0.80f)
        } else {
            1f
        }

        val tCount = engine.trailCount
        if (tCount > 0) {
            val startSlot = GameConstants.TRAIL_LENGTH - tCount
            for (i in 0 until tCount) {
                val idx = (engine.trailHead - tCount + i + GameConstants.TRAIL_LENGTH) % GameConstants.TRAIL_LENGTH
                val slot = startSlot + i
                val stateCode = engine.trailState[idx].toInt()
                val size = when (stateCode) {
                    2 -> trailFuriousSizes[slot]
                    1 -> trailSmashSizes[slot]
                    else -> trailSizes[slot]
                }
                val baseAlpha = when (stateCode) {
                    2 -> min(235, (trailAlphas[slot] * 1.85f).toInt())
                    1 -> min(255, (trailAlphas[slot] * 1.35f).toInt())
                    else -> trailAlphas[slot]
                }
                val alpha = (baseAlpha * ghostFactor).toInt().coerceIn(0, 255)
                val bmp = if (stateCode > 0) {
                    sprites.trailDotSmash
                } else {
                    assets.getCustomTrailBitmap(engine.equippedTrailId, idx, sprites.trailDot)
                }
                val tx = engine.trailX[idx]
                val ty = engine.trailY[idx]
                val half = size * 0.5f
                dstRect.set(tx - half, ty - half, tx + half, ty + half)
                bitmapPaint.alpha = alpha
                canvas.drawBitmap(bmp, null, dstRect, bitmapPaint)
            }
            bitmapPaint.alpha = 255
        }

        if (b.zigzagTimer > 0f) {
            strokePaint.color = 0xFFA3E635.toInt()
            strokePaint.alpha = ((165f * ghostFactor).toInt()).coerceIn(24, 200)
            canvas.drawCircle(b.x, b.y, GameConstants.BALL_R + 7f + sin(b.zigzagPhase * 2f) * 3f, strokePaint)
        }
        if (b.ghostTimer > 0f) {
            strokePaint.color = 0xFFE879F9.toInt()
            strokePaint.alpha = (95f * ghostFactor).toInt().coerceIn(18, 120)
            canvas.drawCircle(b.x, b.y, GameConstants.BALL_R + 5f, strokePaint)
        }

        if (b.isFurious) {
            // Pelota Furiosa: 5 círculos concéntricos semitransparentes (CERO BlurMaskFilter)
            fillPaint.color = 0xFFEF4444.toInt()
            fillPaint.alpha = (41 * ghostFactor).toInt(); canvas.drawCircle(b.x, b.y, 34f, fillPaint)
            fillPaint.alpha = (77 * ghostFactor).toInt(); canvas.drawCircle(b.x, b.y, 24f, fillPaint)
            fillPaint.color = 0xFFF97316.toInt()
            fillPaint.alpha = (148 * ghostFactor).toInt(); canvas.drawCircle(b.x, b.y, 16.5f, fillPaint)
            fillPaint.color = 0xFFFDBA74.toInt()
            fillPaint.alpha = (224 * ghostFactor).toInt(); canvas.drawCircle(b.x, b.y, 11.5f, fillPaint)
            fillPaint.color = 0xFFFFFFFF.toInt()
            fillPaint.alpha = (255 * ghostFactor).toInt(); canvas.drawCircle(b.x, b.y, GameConstants.BALL_R + 1.5f, fillPaint)
            fillPaint.alpha = 255
        } else if (b.isSmash) {
            val h = SkinAssetCache.BALL_SMASH_SPRITE_HALF
            dstRect.set(b.x - h, b.y - h, b.x + h, b.y + h)
            bitmapPaint.alpha = (255 * ghostFactor).toInt()
            canvas.drawBitmap(sprites.ballSmash, null, dstRect, bitmapPaint)
            bitmapPaint.alpha = 255
        } else {
            val h = SkinAssetCache.BALL_SPRITE_HALF
            dstRect.set(b.x - h, b.y - h, b.x + h, b.y + h)
            bitmapPaint.alpha = (255 * ghostFactor).toInt()
            canvas.drawBitmap(sprites.ball, null, dstRect, bitmapPaint)
            bitmapPaint.alpha = 255
        }
    }

    private fun drawParticles(canvas: Canvas, palette: IntArray) {
        val count = engine.particleCount
        if (count == 0) return
        var lastColorIdx = -1
        for (i in 0 until count) {
            val cIdx = engine.pColor[i].toInt()
            if (cIdx != lastColorIdx) {
                fillPaint.color = if (cIdx in palette.indices) palette[cIdx] else palette[0]
                lastColorIdx = cIdx
            }
            val a = (engine.pLife[i] * engine.pInvMax[i]).coerceIn(0f, 1f)
            fillPaint.alpha = (a * 255f).toInt()
            val hs = engine.pSize[i] * 0.5f
            val px = engine.pX[i]
            val py = engine.pY[i]
            canvas.drawRect(px - hs, py - hs, px + hs, py + hs, fillPaint)
        }
        fillPaint.alpha = 255
    }

    private fun drawCallouts(canvas: Canvas, strokeColor: Int, pixelated: Boolean) {
        var anyActive = false
        for (c in engine.callouts) { if (c.active) { anyActive = true; break } }
        if (!anyActive) return

        val tf = if (pixelated) monoBold else sansBold
        calloutStrokePaint.typeface = tf
        calloutFillPaint.typeface = tf

        for (c in engine.callouts) {
            if (!c.active) continue
            val alpha = (((c.life / c.maxLife) * 1.4f).coerceIn(0f, 1f) * 255f).toInt()
            calloutStrokePaint.color = strokeColor; calloutStrokePaint.alpha = alpha
            calloutFillPaint.color = c.color; calloutFillPaint.alpha = alpha
            val baseY = c.y - (calloutFillPaint.descent() + calloutFillPaint.ascent()) * 0.5f
            canvas.drawText(c.text, c.x, baseY, calloutStrokePaint)
            canvas.drawText(c.text, c.x, baseY, calloutFillPaint)
        }
    }

    private fun drawCountdown(
        canvas: Canvas,
        sprites: SkinAssetCache.SkinSprites,
        serveTextColor: Int,
        pixelated: Boolean
    ) {
        val n = ceil(engine.countdown).toInt()
        if (n < 1 || n > 3) return
        val digitBmp = sprites.digits[n - 1]
        val frac = engine.countdown - floor(engine.countdown)
        val drawSize = SkinAssetCache.COUNTDOWN_SPRITE_SIZE * (0.8f + frac * 0.55f)
        val half = drawSize * 0.5f
        dstRect.set(
            GameConstants.W * 0.5f - half,
            GameConstants.H * 0.5f - half,
            GameConstants.W * 0.5f + half,
            GameConstants.H * 0.5f + half
        )
        bitmapPaint.alpha = ((frac * 1.4f).coerceIn(0f, 1f) * 255f).toInt()
        canvas.drawBitmap(digitBmp, null, dstRect, bitmapPaint)
        bitmapPaint.alpha = 255

        serveTextPaint.color = serveTextColor
        serveTextPaint.typeface = if (pixelated) monoBold else sansBold
        val rivalKey = when {
            engine.mode == GameMode.TWO_P -> if (engine.serveDir < 0) "J1" else "J2"
            engine.serveDir < 0 -> "TI"
            engine.mode == GameMode.SURVIVAL -> GameCatalog.SURVIVAL_RIVAL_NAME
            else -> engine.currentRivalName
        }
        if (rivalKey != lastServeKey) {
            lastServeKey = rivalKey
            cachedServeMsg = "SAQUE HACIA $rivalKey"
        }
        canvas.drawText(cachedServeMsg, GameConstants.W * 0.5f, GameConstants.H * 0.5f + 110f, serveTextPaint)
    }

    // ==========================================================
    //  Multi-touch nativo a PANTALLA COMPLETA (incluye márgenes laterales)
    // ==========================================================
    private val surfLoc = IntArray(2)
    private val rootLoc = IntArray(2)

    override fun onTouchEvent(event: MotionEvent): Boolean {
        // Dejamos subir los toques al FullScreenTouchRoot para cubrir toda la pantalla (márgenes + cancha)
        return false
    }

    private fun hasPointerInEvent(event: MotionEvent, pointerId: Int): Boolean {
        if (pointerId == -1) return false
        for (i in 0 until event.pointerCount) {
            if (event.getPointerId(i) == pointerId) return true
        }
        return false
    }

    fun handleScreenTouch(event: MotionEvent, rootView: android.view.View): Boolean {
        val currentState = engine.state
        if (currentState != GameState.PLAYING && currentState != GameState.COUNTDOWN) {
            return false
        }

        val surfW = width.toFloat().coerceAtLeast(1f)
        val surfH = height.toFloat().coerceAtLeast(1f)
        getLocationInWindow(surfLoc)
        rootView.getLocationInWindow(rootLoc)
        val offsetX = (surfLoc[0] - rootLoc[0]).toFloat()
        val offsetY = (surfLoc[1] - rootLoc[1]).toFloat()

        // fieldX SIN recorte duro para que el gesto Smash hacia adelante funcione también desde los márgenes laterales
        fun mapFieldX(rootX: Float): Float = ((rootX - offsetX) / surfW) * GameConstants.W
        fun mapFieldY(rootY: Float): Float = (((rootY - offsetY) / surfH) * GameConstants.H).coerceIn(0f, GameConstants.H)

        val nowMs = event.eventTime
        val isTwoP = engine.mode == GameMode.TWO_P
        val splitX = rootView.width * 0.5f

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (!hasPointerInEvent(event, engine.controls[0].pointerId)) engine.endPointerGesture(0)
                if (isTwoP && !hasPointerInEvent(event, engine.controls[1].pointerId)) engine.endPointerGesture(1)

                val idx = event.actionIndex
                val pid = event.getPointerId(idx)
                val rx = event.getX(idx)
                val ry = event.getY(idx)
                if (!isTwoP) {
                    // En modo 1 Jugador: solo responde de la mitad de la pantalla hacia la izquierda (incluye margen izquierdo)
                    if (rx < splitX && engine.controls[0].pointerId == -1) {
                        engine.beginPointerGesture(0, mapFieldX(rx), mapFieldY(ry), pid, nowMs)
                    }
                } else {
                    val side = if (rx >= splitX) 1 else 0
                    if (engine.controls[side].pointerId == -1) {
                        engine.beginPointerGesture(side, mapFieldX(rx), mapFieldY(ry), pid, nowMs)
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (!isTwoP) {
                    var matched = false
                    for (i in 0 until event.pointerCount) {
                        if (event.getPointerId(i) == engine.controls[0].pointerId) {
                            engine.updatePointerGesture(0, mapFieldX(event.getX(i)), mapFieldY(event.getY(i)), nowMs)
                            matched = true
                            break
                        }
                    }
                    // Si el dedo izquierdo ya estaba apoyado al terminar la transición, engancha solo si está en la mitad izquierda
                    if (!matched && engine.controls[0].pointerId == -1) {
                        for (i in 0 until event.pointerCount) {
                            val rx = event.getX(i)
                            if (rx < splitX) {
                                engine.beginPointerGesture(0, mapFieldX(rx), mapFieldY(event.getY(i)), event.getPointerId(i), nowMs)
                                break
                            }
                        }
                    }
                } else {
                    for (i in 0 until event.pointerCount) {
                        val pid = event.getPointerId(i)
                        if (pid == engine.controls[0].pointerId) {
                            engine.updatePointerGesture(0, mapFieldX(event.getX(i)), mapFieldY(event.getY(i)), nowMs)
                        } else if (pid == engine.controls[1].pointerId) {
                            engine.updatePointerGesture(1, mapFieldX(event.getX(i)), mapFieldY(event.getY(i)), nowMs)
                        }
                    }
                }
            }
            MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_UP -> {
                val upIdx = event.actionIndex
                val upPid = event.getPointerId(upIdx)
                for (side in 0..1) {
                    if (!isTwoP && side == 1) continue
                    if (engine.controls[side].pointerId == upPid) {
                        engine.endPointerGesture(side)
                        // Si queda otro dedo en la misma mitad de pantalla, toma el control sin saltos
                        for (i in 0 until event.pointerCount) {
                            if (i == upIdx) continue
                            val candPid = event.getPointerId(i)
                            if (candPid == engine.controls[0].pointerId || candPid == engine.controls[1].pointerId) continue
                            val candX = event.getX(i)
                            if (!isTwoP && candX >= splitX) continue
                            val candSide = if (isTwoP && candX >= splitX) 1 else 0
                            if (candSide == side) {
                                engine.beginPointerGesture(side, mapFieldX(candX), mapFieldY(event.getY(i)), candPid, nowMs)
                                break
                            }
                        }
                    }
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                engine.endPointerGesture(0)
                engine.endPointerGesture(1)
            }
        }
        return true
    }
}
