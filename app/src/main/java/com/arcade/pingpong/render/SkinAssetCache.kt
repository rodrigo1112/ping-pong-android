package com.arcade.pingpong.render

import android.graphics.*
import com.arcade.pingpong.model.GameCatalog
import com.arcade.pingpong.model.GameConstants
import com.arcade.pingpong.model.SkinTheme
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Caché lazy de Bitmaps pre-renderizados fuera del bucle de juego (cero BlurMaskFilter en tiempo real).
 * Todos los fondos estáticos, paletas con brillo neón concéntrico, pelotas, estelas y dígitos 1-2-3
 * se dibujan una sola vez por arena en Bitmaps offscreen.
 */
class SkinAssetCache {

    data class SkinSprites(
        val bg: Bitmap,
        val player: Bitmap,
        val playerFlash: Bitmap,
        val ai: Bitmap,
        val aiFlash: Bitmap,
        val paddleSmash: Bitmap,
        val paddleFreeze: Bitmap,
        val ball: Bitmap,
        val ballSmash: Bitmap,
        val trailDot: Bitmap,
        val trailDotSmash: Bitmap,
        val digits: Array<Bitmap> // index 0->'1', 1->'2', 2->'3'
    )

    private val skinCache = HashMap<String, SkinSprites>()
    private val customTrails = HashMap<String, Bitmap>()
    private val prismTrails = Array(4) { i ->
        val midColors = intArrayOf(0xA622D3EE.toInt(), 0xA6A78BFA.toInt(), 0xA6F472B6.toInt(), 0xA6FACC15.toInt())
        buildCustomTrailBitmap(0xE6FFFFFF.toInt(), midColors[i], midColors[i] and 0x00FFFFFF, "radial")
    }

    init {
        customTrails["gold"] = buildCustomTrailBitmap(0xFAFEF9C3.toInt(), 0x99FACC15.toInt(), 0x00F59E0B, "radial")
        customTrails["frost"] = buildCustomTrailBitmap(0xFAFFFFFF.toInt(), 0x9938BDF8.toInt(), 0x0038BDF8, "radial")
        customTrails["venom"] = buildCustomTrailBitmap(0xFAECFCCB.toInt(), 0x9E22C55E.toInt(), 0x0022C55E, "radial")
        customTrails["plasma"] = buildCustomTrailBitmap(0xFAFAE8FF.toInt(), 0x9EC084FC.toInt(), 0x00F472B6, "radial")
        customTrails["pixel"] = buildCustomTrailBitmap(0xFFFFFFFF.toInt(), 0xFF38BDF8.toInt(), 0x0038BDF8, "square")
        customTrails["eclipse"] = buildCustomTrailBitmap(0, 0, 0, "eclipse")
    }

    fun getSprites(skinId: String): SkinSprites {
        val id = if (GameCatalog.SKINS.containsKey(skinId)) skinId else "neon"
        skinCache[id]?.let { return it }

        val skin = GameCatalog.getSkin(id)
        val bundle = SkinSprites(
            bg = buildBackgroundBitmap(id),
            player = buildPaddleBitmap(skin.playerColor, false, 0xFFFFFFFF.toInt(), skin.pixelated, false),
            playerFlash = buildPaddleBitmap(skin.playerColor, true, if (skin.pixelated) 0xFF9BBC0F.toInt() else 0xFFFFFFFF.toInt(), skin.pixelated, false),
            ai = buildPaddleBitmap(skin.aiColor, false, 0xFFFFFFFF.toInt(), skin.pixelated, true),
            aiFlash = buildPaddleBitmap(skin.aiColor, true, if (skin.pixelated) 0xFF9BBC0F.toInt() else 0xFFFFFFFF.toInt(), skin.pixelated, true),
            paddleSmash = buildPaddleBitmap(0xFFEF4444.toInt(), true, 0xFFFED7AA.toInt(), skin.pixelated, false),
            paddleFreeze = buildPaddleBitmap(0xFF67E8F9.toInt(), true, 0xFFE0F2FE.toInt(), skin.pixelated, false),
            ball = buildBallBitmap(skin),
            ballSmash = buildSmashBallBitmap(skin.pixelated),
            trailDot = buildTrailDotBitmap(skin, false),
            trailDotSmash = buildTrailDotBitmap(skin, true),
            digits = arrayOf(
                buildCountdownDigitBitmap("1", skin),
                buildCountdownDigitBitmap("2", skin),
                buildCountdownDigitBitmap("3", skin)
            )
        )
        skinCache[id] = bundle
        return bundle
    }

    fun getCustomTrailBitmap(trailId: String, slotIdx: Int, fallback: Bitmap): Bitmap {
        if (trailId == "prism") return prismTrails[slotIdx and 3]
        return customTrails[trailId] ?: fallback
    }

    fun release() {
        for (bundle in skinCache.values) {
            bundle.bg.recycle()
            bundle.player.recycle(); bundle.playerFlash.recycle()
            bundle.ai.recycle(); bundle.aiFlash.recycle()
            bundle.paddleSmash.recycle(); bundle.paddleFreeze.recycle()
            bundle.ball.recycle(); bundle.ballSmash.recycle()
            bundle.trailDot.recycle(); bundle.trailDotSmash.recycle()
            for (d in bundle.digits) d.recycle()
        }
        skinCache.clear()
        for (b in customTrails.values) b.recycle()
        customTrails.clear()
        for (b in prismTrails) b.recycle()
    }

    private fun createOffscreen(logicalW: Float, logicalH: Float): Pair<Bitmap, Canvas> {
        val w = ceil(logicalW * SPRITE_SCALE).toInt().coerceAtLeast(1)
        val h = ceil(logicalH * SPRITE_SCALE).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(SPRITE_SCALE, SPRITE_SCALE)
        return bmp to c
    }

    private fun buildBackgroundBitmap(skinId: String): Bitmap {
        val W = GameConstants.W
        val H = GameConstants.H
        val (bmp, g) = createOffscreen(W + BG_PAD * 2f, H + BG_PAD * 2f)
        g.translate(BG_PAD, BG_PAD)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        when (skinId) {
            "retro89" -> {
                fillPaint.isAntiAlias = false; strokePaint.isAntiAlias = false
                fillPaint.color = 0xFF9BBC0F.toInt()
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)
                strokePaint.color = 0x8C8BAC0F.toInt(); strokePaint.strokeWidth = 1f
                var x = 0f; while (x <= W) { g.drawLine(x + 0.5f, 0f, x + 0.5f, H, strokePaint); x += 20f }
                var y = 0f; while (y <= H) { g.drawLine(0f, y + 0.5f, W, y + 0.5f, strokePaint); y += 20f }
                fillPaint.color = 0xFF8BAC0F.toInt()
                g.drawRect(0f, 0f, W, 10f, fillPaint); g.drawRect(0f, H - 10f, W, H, fillPaint)
                fillPaint.color = 0xFF306230.toInt()
                g.drawRect(0f, 0f, W, 4f, fillPaint); g.drawRect(0f, H - 4f, W, H, fillPaint)
                strokePaint.color = 0xFF8BAC0F.toInt(); strokePaint.strokeWidth = 6f
                g.drawRect(W / 2f - 64f, H / 2f - 64f, W / 2f + 64f, H / 2f + 64f, strokePaint)
                strokePaint.color = 0xFF306230.toInt(); strokePaint.strokeWidth = 3f
                g.drawRect(W / 2f - 52f, H / 2f - 52f, W / 2f + 52f, H / 2f + 52f, strokePaint)
                fillPaint.color = 0xFF306230.toInt()
                var dy = 14f; while (dy < H - 14f) { g.drawRect(W / 2f - 4f, dy, W / 2f + 4f, dy + 16f, fillPaint); dy += 28f }
                fillPaint.color = 0xFF0F380F.toInt()
                g.drawRect(12f, 12f, 20f, 20f, fillPaint)
                g.drawRect(W - 20f, 12f, W - 12f, 20f, fillPaint)
                g.drawRect(12f, H - 20f, 20f, H - 12f, fillPaint)
                g.drawRect(W - 20f, H - 20f, W - 12f, H - 12f, fillPaint)
            }
            "fireice" -> {
                fillPaint.shader = LinearGradient(
                    0f, 0f, W / 2f, H,
                    intArrayOf(0xFF230906.toInt(), 0xFF190809.toInt(), 0xFF14080E.toInt()),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                )
                g.drawRect(-BG_PAD, -BG_PAD, W / 2f, H + BG_PAD, fillPaint)

                fillPaint.shader = LinearGradient(
                    W / 2f, 0f, W, H,
                    intArrayOf(0xFF0B1424.toInt(), 0xFF071C30.toInt(), 0xFF062238.toInt()),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                )
                g.drawRect(W / 2f, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)

                fillPaint.shader = RadialGradient(0f, H / 2f, 340f, 0x29F97316, 0x00F97316, Shader.TileMode.CLAMP)
                g.drawRect(0f, 0f, W / 2f, H, fillPaint)

                fillPaint.shader = RadialGradient(W, H / 2f, 340f, 0x2938BDF8, 0x0038BDF8, Shader.TileMode.CLAMP)
                g.drawRect(W / 2f, 0f, W, H, fillPaint)
                fillPaint.shader = null

                strokePaint.color = 0x11FB923C; strokePaint.strokeWidth = 1f
                var i = -H
                while (i < W / 2f) {
                    val endX = min(W / 2f, i + H)
                    g.drawLine(max(0f, i), max(0f, -i), endX, endX - i, strokePaint)
                    i += 44f
                }
                strokePaint.color = 0x1238BDF8
                var j = W / 2f
                while (j < W + H) {
                    val startX = min(W, j); val startY = max(0f, j - W)
                    val endX = max(W / 2f, j - H)
                    g.drawLine(startX, startY, endX, startY + (startX - endX), strokePaint)
                    j += 44f
                }

                val arcRect = RectF(W / 2f - 72f, H / 2f - 72f, W / 2f + 72f, H / 2f + 72f)
                strokePaint.strokeWidth = 3f
                strokePaint.color = 0x6BF97316; g.drawArc(arcRect, 90f, 180f, false, strokePaint)
                strokePaint.color = 0x6B38BDF8; g.drawArc(arcRect, -90f, 180f, false, strokePaint)

                var dy = 8f
                while (dy < H) {
                    fillPaint.color = 0x6BF97316; g.drawRect(W / 2f - 3f, dy, W / 2f, dy + 18f, fillPaint)
                    fillPaint.color = 0x6B38BDF8; g.drawRect(W / 2f, dy, W / 2f + 3f, dy + 18f, fillPaint)
                    dy += 34f
                }
                fillPaint.color = 0x73F97316; g.drawRect(0f, 0f, W / 2f, 3f, fillPaint); g.drawRect(0f, H - 3f, W / 2f, H, fillPaint)
                fillPaint.color = 0x7338BDF8; g.drawRect(W / 2f, 0f, W, 3f, fillPaint); g.drawRect(W / 2f, H - 3f, W, H, fillPaint)
            }
            "voltcity" -> {
                fillPaint.shader = LinearGradient(
                    0f, 0f, 0f, H,
                    intArrayOf(0xFF14082A.toInt(), 0xFF0E061D.toInt(), 0xFF170A2E.toInt()),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                )
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)
                fillPaint.shader = null

                strokePaint.color = 0x1106B6D4; strokePaint.strokeWidth = 1f
                var x = 0f; while (x <= W) { g.drawLine(x + 0.5f, 0f, x + 0.5f, H, strokePaint); x += 48f }
                var y = 0f; while (y <= H) { g.drawLine(0f, y + 0.5f, W, y + 0.5f, strokePaint); y += 48f }

                val p = Path()
                strokePaint.color = 0x0CFACC15
                var dx = 48f
                while (dx < W) {
                    var dy = 48f
                    while (dy < H) {
                        p.moveTo(dx, dy - 16f); p.lineTo(dx + 16f, dy); p.lineTo(dx, dy + 16f); p.lineTo(dx - 16f, dy); p.close()
                        dy += 96f
                    }
                    dx += 96f
                }
                g.drawPath(p, strokePaint)

                drawDiamond(g, W / 2f, H / 2f, 78f, strokePaint.apply { color = 0x3DFACC15; strokeWidth = 2f })
                drawDiamond(g, W / 2f, H / 2f, 52f, strokePaint.apply { color = 0x4706B6D4; strokeWidth = 2f })
                drawDashedCenter(g, W, H, 0x57FACC15, 3f, 16f, 14f)

                strokePaint.color = 0x6BFACC15; strokePaint.strokeWidth = 2.5f
                g.drawLine(14f, 42f, 14f, 14f, strokePaint); g.drawLine(14f, 14f, 42f, 14f, strokePaint)
                g.drawLine(14f, H - 42f, 14f, H - 14f, strokePaint); g.drawLine(14f, H - 14f, 42f, H - 14f, strokePaint)
                strokePaint.color = 0x6B06B6D4
                g.drawLine(W - 42f, 14f, W - 14f, 14f, strokePaint); g.drawLine(W - 14f, 14f, W - 14f, 42f, strokePaint)
                g.drawLine(W - 42f, H - 14f, W - 14f, H - 14f, strokePaint); g.drawLine(W - 14f, H - 14f, W - 14f, H - 42f, strokePaint)

                fillPaint.color = 0x73FACC15; g.drawRect(0f, 0f, W, 3f, fillPaint)
                fillPaint.color = 0x7306B6D4; g.drawRect(0f, H - 3f, W, H, fillPaint)
            }
            "synthsunset" -> {
                fillPaint.shader = LinearGradient(
                    0f, 0f, 0f, H,
                    intArrayOf(0xFF180624.toInt(), 0xFF2B0B38.toInt(), 0xFF3D1035.toInt()),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                )
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)

                fillPaint.shader = LinearGradient(
                    W / 2f, H / 2f - 90f, W / 2f, H / 2f + 90f,
                    intArrayOf(0x3DFBBF24, 0x33FB7185, 0x24C026D3),
                    floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP
                )
                g.drawCircle(W / 2f, H / 2f, 92f, fillPaint)
                fillPaint.shader = null
                fillPaint.color = 0xFF260A34.toInt()
                var sy = H / 2f + 12f
                while (sy < H / 2f + 90f) { g.drawRect(W / 2f - 96f, sy, W / 2f + 96f, sy + 5f, fillPaint); sy += 16f }

                strokePaint.color = 0x14FB7185; strokePaint.strokeWidth = 1f
                var x = 0f; while (x <= W) { g.drawLine(x + 0.5f, 0f, x + 0.5f, H, strokePaint); x += 48f }
                var y = 0f; while (y <= H) { g.drawLine(0f, y + 0.5f, W, y + 0.5f, strokePaint); y += 48f }
                drawDashedCenter(g, W, H, 0x57FBBF24, 3f, 16f, 14f)
                fillPaint.color = 0x80FB7185.toInt(); g.drawRect(0f, 0f, W, 3f, fillPaint)
                fillPaint.color = 0x80FBBF24.toInt(); g.drawRect(0f, H - 3f, W, H, fillPaint)
            }
            "codegrid" -> {
                fillPaint.color = 0xFF031008.toInt()
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)
                strokePaint.color = 0x1422C55E; strokePaint.strokeWidth = 1f
                var x = 0f; while (x <= W) { g.drawLine(x + 0.5f, 0f, x + 0.5f, H, strokePaint); x += 32f }
                var y = 0f; while (y <= H) { g.drawLine(0f, y + 0.5f, W, y + 0.5f, strokePaint); y += 32f }
                fillPaint.color = 0x1722C55E
                var cx = 64f
                while (cx < W) {
                    val top = ((cx.toInt() * 7) % 180) + 24f
                    for (k in 0 until 5) g.drawRect(cx - 3f, top + k * 22f, cx + 3f, top + k * 22f + 12f, fillPaint)
                    cx += 96f
                }
                strokePaint.color = 0x4022C55E; strokePaint.strokeWidth = 2f
                g.drawCircle(W / 2f, H / 2f, 72f, strokePaint)
                drawDashedCenter(g, W, H, 0x5784CC16, 3f, 12f, 12f)
                fillPaint.color = 0x8022C55E.toInt(); g.drawRect(0f, 0f, W, 3f, fillPaint)
                fillPaint.color = 0x8084CC16.toInt(); g.drawRect(0f, H - 3f, W, H, fillPaint)
            }
            "abyss" -> {
                fillPaint.shader = RadialGradient(
                    W / 2f, H / 2f, 540f,
                    intArrayOf(0xFF072A40.toInt(), 0xFF051C30.toInt(), 0xFF03111F.toInt()),
                    floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP
                )
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)
                fillPaint.shader = null
                strokePaint.color = 0x1414B8A6; strokePaint.strokeWidth = 1.5f
                var r = 70f; while (r <= 420f) { g.drawCircle(W / 2f, H / 2f, r, strokePaint); r += 70f }
                drawDashedCenter(g, W, H, 0x4738BDF8, 3f, 14f, 18f)
                fillPaint.color = 0x7314B8A6; g.drawRect(0f, 0f, W, 3f, fillPaint)
                fillPaint.color = 0x7338BDF8; g.drawRect(0f, H - 3f, W, H, fillPaint)
            }
            "volcano" -> {
                fillPaint.shader = RadialGradient(
                    W / 2f, H / 2f, 520f,
                    intArrayOf(0xFF361108.toInt(), 0xFF1E0805.toInt(), 0xFF120504.toInt()),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                )
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)
                fillPaint.shader = null
                strokePaint.color = 0x1CF97316; strokePaint.strokeWidth = 2f; g.drawCircle(W / 2f, H / 2f, 84f, strokePaint)
                strokePaint.color = 0x14FACC15; g.drawCircle(W / 2f, H / 2f, 168f, strokePaint)
                drawDashedCenter(g, W, H, 0x5CF97316, 4f, 20f, 14f)
                fillPaint.color = 0x80F97316.toInt(); g.drawRect(0f, 0f, W, 3f, fillPaint)
                fillPaint.color = 0x73FACC15; g.drawRect(0f, H - 3f, W, H, fillPaint)
            }
            "sakura" -> {
                fillPaint.shader = LinearGradient(
                    0f, 0f, W, H,
                    intArrayOf(0xFF1E1129.toInt(), 0xFF261433.toInt(), 0xFF180D22.toInt()),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                )
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)
                fillPaint.shader = null
                fillPaint.color = 0x17F9A8D4
                val oval = RectF()
                for (i in 0 until 24) {
                    val px = ((i * 137) % (W.toInt() - 80)) + 40f
                    val py = ((i * 89) % (H.toInt() - 60)) + 30f
                    g.save()
                    g.rotate((i * 40f) % 360f, px, py)
                    oval.set(px - 8f, py - 4f, px + 8f, py + 4f)
                    g.drawOval(oval, fillPaint)
                    g.restore()
                }
                strokePaint.color = 0x40F9A8D4; strokePaint.strokeWidth = 2f
                g.drawCircle(W / 2f, H / 2f, 74f, strokePaint)
                drawDashedCenter(g, W, H, 0x47FDE68A, 3f, 12f, 16f)
                fillPaint.color = 0x7AF9A8D4; g.drawRect(0f, 0f, W, 3f, fillPaint)
                fillPaint.color = 0x7AFDE68A; g.drawRect(0f, H - 3f, W, H, fillPaint)
            }
            "royal" -> {
                fillPaint.color = 0xFF0D0B08.toInt()
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)
                strokePaint.color = 0x14F59E0B; strokePaint.strokeWidth = 1f
                g.drawRect(18f, 18f, W - 18f, H - 18f, strokePaint)
                g.drawRect(26f, 26f, W - 26f, H - 26f, strokePaint)
                strokePaint.color = 0x40F59E0B; strokePaint.strokeWidth = 2f
                g.drawCircle(W / 2f, H / 2f, 76f, strokePaint)
                drawDiamond(g, W / 2f, H / 2f, 58f, strokePaint)
                drawDashedCenter(g, W, H, 0x57FEF08A, 3f, 18f, 14f)
                fillPaint.color = 0x8CF59E0B.toInt(); g.drawRect(0f, 0f, W, 3f, fillPaint)
                fillPaint.color = 0x80FEF08A.toInt(); g.drawRect(0f, H - 3f, W, H, fillPaint)
            }
            else -> { // neon
                fillPaint.color = 0xFF0B0F19.toInt()
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)
                strokePaint.color = 0x0A22D3EE; strokePaint.strokeWidth = 1f
                var x = 0f; while (x <= W) { g.drawLine(x + 0.5f, 0f, x + 0.5f, H, strokePaint); x += 40f }
                var y = 0f; while (y <= H) { g.drawLine(0f, y + 0.5f, W, y + 0.5f, strokePaint); y += 40f }
                drawDashedCenter(g, W, H, 0x3894A3B8, 4f, 18f, 16f)
                strokePaint.color = 0x1794A3B8; strokePaint.strokeWidth = 2f
                g.drawCircle(W / 2f, H / 2f, 70f, strokePaint)
                fillPaint.color = 0x2922D3EE; g.drawRect(0f, 0f, W, 2f, fillPaint)
                fillPaint.color = 0x29F472B6; g.drawRect(0f, H - 2f, W, H, fillPaint)
            }
        }
        return bmp
    }

    private fun drawDiamond(g: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        val path = Path()
        path.moveTo(cx, cy - r)
        path.lineTo(cx + r, cy)
        path.lineTo(cx, cy + r)
        path.lineTo(cx - r, cy)
        path.close()
        g.drawPath(path, paint)
    }

    private fun drawDashedCenter(g: Canvas, W: Float, H: Float, color: Int, width: Float, dash: Float, gap: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.color = color
            strokeWidth = width
            pathEffect = DashPathEffect(floatArrayOf(dash, gap), 0f)
        }
        g.drawLine(W / 2f, 0f, W / 2f, H, paint)
    }

    private fun buildPaddleBitmap(
        color: Int,
        isFlash: Boolean,
        coreColor: Int,
        pixelated: Boolean,
        isRightRetro: Boolean
    ): Bitmap {
        val (bmp, g) = createOffscreen(PADDLE_SPRITE_W, PADDLE_SPRITE_H)
        val x = PADDLE_PAD
        val y = PADDLE_PAD
        val pw = GameConstants.PADDLE_W
        val ph = GameConstants.PADDLE_H
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        if (pixelated) {
            p.isAntiAlias = false
            if (!isFlash) {
                p.color = 0xFF8BAC0F.toInt(); g.drawRect(x + 3f, y + 3f, x + 3f + pw, y + 3f + ph, p)
                p.color = 0xFF0F380F.toInt(); g.drawRect(x, y, x + pw, y + ph, p)
                p.color = color; g.drawRect(x + 2f, y + 2f, x + pw - 2f, y + ph - 2f, p)
                if (isRightRetro) {
                    p.color = 0xFF8BAC0F.toInt()
                    var py = y + 8f; while (py < y + ph - 8f) { g.drawRect(x + 4f, py, x + pw - 4f, py + 4f, p); py += 12f }
                } else {
                    p.color = 0xFF306230.toInt(); g.drawRect(x + 4f, y + 6f, x + pw - 4f, y + ph - 6f, p)
                }
            } else {
                p.color = coreColor; p.alpha = 216
                g.drawRect(x - 2f, y - 2f, x + pw + 2f, y + ph + 2f, p)
            }
            return bmp
        }

        // Brillo neón concéntrico sin BlurMaskFilter
        val pads = if (isFlash) floatArrayOf(15f, 10f, 5f) else floatArrayOf(11f, 7f, 3.5f)
        val alphas = if (isFlash) intArrayOf(28, 51, 89) else intArrayOf(15, 33, 71)
        val radii = if (isFlash) floatArrayOf(16f, 13f, 9f) else floatArrayOf(14f, 11f, 8f)
        val rect = RectF()

        for (i in pads.indices) {
            p.color = color
            p.alpha = alphas[i]
            rect.set(x - pads[i], y - pads[i], x + pw + pads[i], y + ph + pads[i])
            g.drawRoundRect(rect, radii[i], radii[i], p)
        }

        if (!isFlash) {
            p.color = color; p.alpha = 255
            rect.set(x, y, x + pw, y + ph)
            g.drawRoundRect(rect, 6f, 6f, p)
            p.color = 0x5CFFFFFF
            rect.set(x + 3.5f, y + 6f, x + pw - 3.5f, y + ph - 6f)
            g.drawRoundRect(rect, 3f, 3f, p)
        } else {
            p.color = coreColor; p.alpha = 184
            rect.set(x + 2f, y + 3f, x + pw - 2f, y + ph - 3f)
            g.drawRoundRect(rect, 4f, 4f, p)
        }
        return bmp
    }

    private fun buildBallBitmap(skin: SkinTheme): Bitmap {
        val (bmp, g) = createOffscreen(BALL_SPRITE_SIZE, BALL_SPRITE_SIZE)
        val cx = BALL_SPRITE_HALF
        val cy = BALL_SPRITE_HALF
        val r = GameConstants.BALL_R
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        if (skin.pixelated) {
            p.isAntiAlias = false
            p.color = 0xFF306230.toInt(); g.drawRect(cx - r - 2f, cy - r - 2f, cx + r + 2f, cy + r + 2f, p)
            p.color = 0xFF0F380F.toInt(); g.drawRect(cx - r, cy - r, cx + r, cy + r, p)
            p.color = 0xFF8BAC0F.toInt(); g.drawRect(cx - r + 3f, cy - r + 3f, cx - r + 7f, cy - r + 7f, p)
            return bmp
        }

        p.shader = RadialGradient(
            cx, cy, BALL_SPRITE_HALF - 2f,
            intArrayOf(0xFFFFFFFF.toInt(), skin.ballGlowInner, skin.ballGlowMid, skin.ballGlowOuter, skin.ballGlowOuter and 0x00FFFFFF),
            floatArrayOf(0f, 0.28f, 0.45f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        g.drawCircle(cx, cy, BALL_SPRITE_HALF - 2f, p)
        p.shader = null
        p.color = skin.ballColor
        g.drawCircle(cx, cy, r, p)
        return bmp
    }

    private fun buildSmashBallBitmap(pixelated: Boolean): Bitmap {
        val (bmp, g) = createOffscreen(BALL_SMASH_SPRITE_SIZE, BALL_SMASH_SPRITE_SIZE)
        val cx = BALL_SMASH_SPRITE_HALF
        val cy = BALL_SMASH_SPRITE_HALF
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        if (pixelated) {
            p.isAntiAlias = false
            p.color = 0x59EF4444; g.drawRect(cx - 15f, cy - 15f, cx + 15f, cy + 15f, p)
            p.color = 0xFF0F380F.toInt(); g.drawRect(cx - 11f, cy - 11f, cx + 11f, cy + 11f, p)
            p.color = 0xFFEF4444.toInt(); g.drawRect(cx - 9f, cy - 9f, cx + 9f, cy + 9f, p)
            p.color = 0xFFFB923C.toInt(); g.drawRect(cx - 6f, cy - 6f, cx + 6f, cy + 6f, p)
            p.color = 0xFFFEF08A.toInt(); g.drawRect(cx - 3f, cy - 3f, cx + 3f, cy + 3f, p)
            return bmp
        }

        p.shader = RadialGradient(
            cx, cy, BALL_SMASH_SPRITE_HALF - 2f,
            intArrayOf(0xFFFFF7ED.toInt(), 0xFFFB923C.toInt(), 0xB8EF4444.toInt(), 0x3DEF4444, 0x00EF4444),
            floatArrayOf(0f, 0.24f, 0.46f, 0.74f, 1f),
            Shader.TileMode.CLAMP
        )
        g.drawCircle(cx, cy, BALL_SMASH_SPRITE_HALF - 2f, p)
        p.shader = RadialGradient(
            cx, cy, GameConstants.BALL_R + 1.5f,
            intArrayOf(0xFFFEF08A.toInt(), 0xFFFB923C.toInt(), 0xFFEF4444.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        g.drawCircle(cx, cy, GameConstants.BALL_R + 1f, p)
        return bmp
    }

    private fun buildTrailDotBitmap(skin: SkinTheme, isSmash: Boolean): Bitmap {
        val size = if (isSmash) 24f else 20f
        val half = size / 2f
        val (bmp, g) = createOffscreen(size, size)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        if (skin.pixelated) {
            p.isAntiAlias = false
            p.color = if (isSmash) 0xFFEF4444.toInt() else 0xFF306230.toInt()
            val box = if (isSmash) 14f else 11f
            g.drawRect(half - box / 2f, half - box / 2f, half + box / 2f, half + box / 2f, p)
            return bmp
        }

        p.shader = if (isSmash) {
            RadialGradient(
                half, half, half,
                intArrayOf(0xF5FDBA74.toInt(), 0xA6F97316.toInt(), 0x59EF4444, 0x00EF4444),
                floatArrayOf(0f, 0.45f, 0.75f, 1f),
                Shader.TileMode.CLAMP
            )
        } else {
            RadialGradient(
                half, half, half,
                intArrayOf(skin.trailInner, skin.trailMid, skin.trailMid and 0x00FFFFFF),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        g.drawCircle(half, half, half, p)
        return bmp
    }

    private fun buildCustomTrailBitmap(colorInner: Int, colorMid: Int, colorFade: Int, style: String): Bitmap {
        val size = 22f
        val half = size / 2f
        val (bmp, g) = createOffscreen(size, size)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.FILL }

        if (style == "square") {
            p.isAntiAlias = false
            p.color = colorMid; g.drawRect(4f, 4f, 18f, 18f, p)
            p.color = colorInner; g.drawRect(7f, 7f, 15f, 15f, p)
            return bmp
        }
        if (style == "eclipse") {
            p.shader = RadialGradient(
                half, half, half,
                intArrayOf(0xFF09090B.toInt(), 0xFFF59E0B.toInt(), 0xA6FEF08A.toInt(), 0x00F59E0B),
                floatArrayOf(0f, 0.52f, 0.76f, 1f),
                Shader.TileMode.CLAMP
            )
            g.drawCircle(half, half, half, p)
            return bmp
        }
        p.shader = RadialGradient(
            half, half, half,
            intArrayOf(colorInner, colorMid, colorFade),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        g.drawCircle(half, half, half, p)
        return bmp
    }

    private fun buildCountdownDigitBitmap(digit: String, skin: SkinTheme): Bitmap {
        val (bmp, g) = createOffscreen(COUNTDOWN_SPRITE_SIZE, COUNTDOWN_SPRITE_SIZE)
        val cx = COUNTDOWN_SPRITE_HALF
        val cy = COUNTDOWN_SPRITE_HALF
        val tf = if (skin.pixelated) Typeface.MONOSPACE else Typeface.SANS_SERIF
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 132f
            typeface = Typeface.create(tf, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            strokeJoin = Paint.Join.ROUND
        }
        val baseline = cy - (paint.descent() + paint.ascent()) * 0.5f

        paint.style = Paint.Style.STROKE
        paint.color = skin.digitStrokeOuter; paint.strokeWidth = 20f; g.drawText(digit, cx, baseline, paint)
        paint.color = skin.digitStrokeMid; paint.strokeWidth = 9f; g.drawText(digit, cx, baseline, paint)
        paint.style = Paint.Style.FILL
        paint.color = skin.digitFill; g.drawText(digit, cx, baseline, paint)
        paint.style = Paint.Style.STROKE
        paint.color = skin.digitStrokeInner; paint.strokeWidth = 2f; g.drawText(digit, cx, baseline, paint)
        return bmp
    }

    companion object {
        const val SPRITE_SCALE = 1.5f
        const val BG_PAD = 16f
        const val PADDLE_PAD = 18f
        const val PADDLE_SPRITE_W = GameConstants.PADDLE_W + PADDLE_PAD * 2f
        const val PADDLE_SPRITE_H = GameConstants.PADDLE_H + PADDLE_PAD * 2f
        const val BALL_SPRITE_SIZE = 52f
        const val BALL_SPRITE_HALF = BALL_SPRITE_SIZE / 2f
        const val BALL_SMASH_SPRITE_SIZE = 62f
        const val BALL_SMASH_SPRITE_HALF = BALL_SMASH_SPRITE_SIZE / 2f
        const val COUNTDOWN_SPRITE_SIZE = 200f
        const val COUNTDOWN_SPRITE_HALF = COUNTDOWN_SPRITE_SIZE / 2f
    }
}
