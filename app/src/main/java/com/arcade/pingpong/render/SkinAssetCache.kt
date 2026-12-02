package com.arcade.pingpong.render

import android.graphics.*
import com.arcade.pingpong.model.GameCatalog
import com.arcade.pingpong.model.GameConstants
import com.arcade.pingpong.model.SkinTheme
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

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
    private val rainbowTrails = Array(6) { i ->
        val midColors = intArrayOf(
            0xB322D3EE.toInt(), 0xB3A3E635.toInt(), 0xB3FACC15.toInt(),
            0xB3FB923C.toInt(), 0xB3F472B6.toInt(), 0xB3A855F7.toInt()
        )
        buildCustomTrailBitmap(0xF2FFFFFF.toInt(), midColors[i], midColors[i] and 0x00FFFFFF, "radial")
    }

    init {
        customTrails["ember"] = buildCustomTrailBitmap(0xFAFEF08A.toInt(), 0xADF97316.toInt(), 0x00EF4444, "radial")
        customTrails["sakura_trail"] = buildCustomTrailBitmap(0xFAFFF1F2.toInt(), 0xB3F9A8D4.toInt(), 0x00F472B6, "petal")
        customTrails["cyber_ring"] = buildCustomTrailBitmap(0xFAA5F3FC.toInt(), 0xFF06B6D4.toInt(), 0x0006B6D4, "ring")
        customTrails["emerald_code"] = buildCustomTrailBitmap(0xFFDCFCE7.toInt(), 0xFF10B981.toInt(), 0x0010B981, "pixel_hollow")
        customTrails["ruby_flare"] = buildCustomTrailBitmap(0xFFFFE4E6.toInt(), 0xCCF43F5E.toInt(), 0x00DC2626, "diamond")
        customTrails["void_nova"] = buildCustomTrailBitmap(0xFF09061A.toInt(), 0xFF7C3AED.toInt(), 0xA838BDF8.toInt(), "void")
        customTrails["quantum_star"] = buildCustomTrailBitmap(0xFFFFFFFF.toInt(), 0xD92DD4BF.toInt(), 0x8C8B5CF6.toInt(), "star")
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
        if (trailId == "rainbow_flux") return rainbowTrails[(slotIdx and 0x7FFFFFFF) % rainbowTrails.size]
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
        for (b in rainbowTrails) b.recycle()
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
            "glacier" -> {
                fillPaint.shader = RadialGradient(
                    W / 2f, H / 2f, 540f,
                    intArrayOf(0xFF0D2E4B.toInt(), 0xFF081F36.toInt(), 0xFF051322.toInt()),
                    floatArrayOf(0f, 0.58f, 1f), Shader.TileMode.CLAMP
                )
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)
                fillPaint.shader = null

                strokePaint.color = 0x147DD3FC; strokePaint.strokeWidth = 1f
                var i = -H
                while (i < W) {
                    g.drawLine(i, 0f, i + H, H, strokePaint)
                    g.drawLine(i + H, 0f, i, H, strokePaint)
                    i += 80f
                }
                strokePaint.color = 0x4D7DD3FC; strokePaint.strokeWidth = 2f
                drawRegularPolygon(g, W / 2f, H / 2f, 84f, 6, 0f, strokePaint)
                strokePaint.color = 0x59E0F2FE; strokePaint.strokeWidth = 1.6f
                drawRegularPolygon(g, W / 2f, H / 2f, 50f, 6, (PI / 6.0).toFloat(), strokePaint)
                strokePaint.color = 0x33BAE6FD; strokePaint.strokeWidth = 1.5f
                for (k in 0 until 6) {
                    val a = k * (PI / 3.0)
                    g.drawLine(
                        W / 2f + cos(a).toFloat() * 18f, H / 2f + sin(a).toFloat() * 18f,
                        W / 2f + cos(a).toFloat() * 82f, H / 2f + sin(a).toFloat() * 82f, strokePaint
                    )
                }
                drawDashedCenter(g, W, H, 0x5CE0F2FE, 3f, 14f, 14f)
                fillPaint.color = 0x8C7DD3FC.toInt(); g.drawRect(0f, 0f, W, 3f, fillPaint)
                fillPaint.color = 0x8CA5B4FC.toInt(); g.drawRect(0f, H - 3f, W, H, fillPaint)
            }
            "toxic" -> {
                fillPaint.shader = RadialGradient(
                    W / 2f, H / 2f, 520f,
                    intArrayOf(0xFF152512.toInt(), 0xFF0C150A.toInt(), 0xFF070C06.toInt()),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                )
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)
                fillPaint.shader = null

                strokePaint.color = 0x16A3E635; strokePaint.strokeWidth = 1.2f
                val hexR = 38f
                val stepX = hexR * 3f
                val stepY = hexR * 1.732f
                var row = 0
                var hy = 0f
                while (hy <= H + hexR) {
                    var hx = if (row % 2 == 0) 0f else hexR * 1.5f
                    while (hx <= W + hexR) {
                        drawRegularPolygon(g, hx, hy, hexR, 6, 0f, strokePaint)
                        hx += stepX
                    }
                    hy += stepY
                    row++
                }
                val bioRect = RectF(W / 2f - 78f, H / 2f - 78f, W / 2f + 78f, H / 2f + 78f)
                strokePaint.color = 0x5CA3E635; strokePaint.strokeWidth = 4f
                for (seg in 0 until 3) {
                    g.drawArc(bioRect, seg * 120f + 16f, 82f, false, strokePaint)
                }
                strokePaint.color = 0x4FC084FC; strokePaint.strokeWidth = 2f
                g.drawCircle(W / 2f, H / 2f, 44f, strokePaint)
                drawDashedCenter(g, W, H, 0x5CA3E635, 3f, 16f, 14f)
                fillPaint.color = 0x94A3E635.toInt(); g.drawRect(0f, 0f, W, 3.5f, fillPaint)
                fillPaint.color = 0x8CC084FC.toInt(); g.drawRect(0f, H - 3.5f, W, H, fillPaint)
            }
            "nebula" -> {
                fillPaint.color = 0xFF09061A.toInt()
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)

                fillPaint.shader = RadialGradient(W * 0.28f, H * 0.36f, 360f, 0x389333EA, 0x009333EA, Shader.TileMode.CLAMP)
                g.drawRect(0f, 0f, W, H, fillPaint)
                fillPaint.shader = RadialGradient(W * 0.74f, H * 0.65f, 360f, 0x30EC4899, 0x00EC4899, Shader.TileMode.CLAMP)
                g.drawRect(0f, 0f, W, H, fillPaint)
                fillPaint.shader = null

                for (s in 0 until 54) {
                    val sx = ((s * 173 + 37) % (W.toInt() - 40)) + 20f
                    val sy = ((s * 97 + 29) % (H.toInt() - 40)) + 20f
                    val sr = if (s % 7 == 0) 2.2f else if (s % 3 == 0) 1.5f else 1.0f
                    fillPaint.color = when (s % 4) {
                        0 -> 0x99F3E8FF.toInt()
                        1 -> 0x7393C5FD
                        2 -> 0x73F9A8D4
                        else -> 0x59FFFFFF
                    }
                    g.drawCircle(sx, sy, sr, fillPaint)
                }

                val orbitRect = RectF(W / 2f - 110f, H / 2f - 48f, W / 2f + 110f, H / 2f + 48f)
                strokePaint.strokeWidth = 1.8f
                g.save()
                g.rotate(-24f, W / 2f, H / 2f)
                strokePaint.color = 0x4FC084FC; g.drawOval(orbitRect, strokePaint)
                g.rotate(48f, W / 2f, H / 2f)
                strokePaint.color = 0x47F472B6; g.drawOval(orbitRect, strokePaint)
                g.restore()
                strokePaint.color = 0x4060A5FA; strokePaint.strokeWidth = 2f
                g.drawCircle(W / 2f, H / 2f, 26f, strokePaint)

                drawDashedCenter(g, W, H, 0x4FD8B4FE, 3f, 12f, 16f)
                fillPaint.color = 0x8CC084FC.toInt(); g.drawRect(0f, 0f, W, 3f, fillPaint)
                fillPaint.color = 0x8CF472B6.toInt(); g.drawRect(0f, H - 3f, W, H, fillPaint)
            }
            "arcade84" -> {
                fillPaint.color = 0xFF060711.toInt()
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)

                // Líneas CRT sutiles
                strokePaint.color = 0x103B82F6; strokePaint.strokeWidth = 1f
                var sy = 4f
                while (sy < H) { g.drawLine(0f, sy, W, sy, strokePaint); sy += 8f }

                // Marco doble de cabina arcade
                strokePaint.color = 0x473B82F6; strokePaint.strokeWidth = 2f
                g.drawRect(14f, 14f, W - 14f, H - 14f, strokePaint)
                strokePaint.color = 0x38EF4444; strokePaint.strokeWidth = 1.5f
                g.drawRect(22f, 22f, W - 22f, H - 22f, strokePaint)

                // Octágono central y cheurones dorados
                strokePaint.color = 0x59FACC15; strokePaint.strokeWidth = 2.5f
                drawRegularPolygon(g, W / 2f, H / 2f, 76f, 8, (PI / 8.0).toFloat(), strokePaint)
                strokePaint.color = 0x473B82F6; strokePaint.strokeWidth = 2f
                drawRegularPolygon(g, W / 2f, H / 2f, 48f, 8, (PI / 8.0).toFloat(), strokePaint)

                strokePaint.color = 0x6BFACC15; strokePaint.strokeWidth = 3f
                g.drawLine(32f, 52f, 32f, 32f, strokePaint); g.drawLine(32f, 32f, 52f, 32f, strokePaint)
                g.drawLine(32f, H - 52f, 32f, H - 32f, strokePaint); g.drawLine(32f, H - 32f, 52f, H - 32f, strokePaint)
                g.drawLine(W - 52f, 32f, W - 32f, 32f, strokePaint); g.drawLine(W - 32f, 32f, W - 32f, 52f, strokePaint)
                g.drawLine(W - 52f, H - 32f, W - 32f, H - 32f, strokePaint); g.drawLine(W - 32f, H - 32f, W - 32f, H - 52f, strokePaint)

                drawDashedCenter(g, W, H, 0x66FACC15, 4f, 16f, 14f)
                fillPaint.color = 0x993B82F6.toInt(); g.drawRect(0f, 0f, W, 3.5f, fillPaint)
                fillPaint.color = 0x99EF4444.toInt(); g.drawRect(0f, H - 3.5f, W, H, fillPaint)
            }
            "bloodmoon" -> {
                fillPaint.shader = RadialGradient(
                    W / 2f, H / 2f, 520f,
                    intArrayOf(0xFF280610.toInt(), 0xFF17040A.toInt(), 0xFF0E0206.toInt()),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                )
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)

                strokePaint.color = 0x12F43F5E; strokePaint.strokeWidth = 1f
                var d = -H
                while (d < W) { g.drawLine(d, H, d + H, 0f, strokePaint); d += 56f }

                // Corona solar-lunar carmesí + disco de eclipse
                fillPaint.shader = RadialGradient(
                    W / 2f, H / 2f, 118f,
                    intArrayOf(0x73DC2626, 0x4FF43F5E, 0x1AF43F5E, 0x00F43F5E),
                    floatArrayOf(0.55f, 0.68f, 0.85f, 1f), Shader.TileMode.CLAMP
                )
                g.drawCircle(W / 2f, H / 2f, 118f, fillPaint)
                fillPaint.shader = null
                fillPaint.color = 0xFF130408.toInt()
                g.drawCircle(W / 2f, H / 2f, 70f, fillPaint)
                strokePaint.color = 0x8CF43F5E.toInt(); strokePaint.strokeWidth = 2.5f
                g.drawCircle(W / 2f, H / 2f, 71f, strokePaint)

                drawDashedCenter(g, W, H, 0x52FDA4AF, 3f, 14f, 16f)
                fillPaint.color = 0x99F43F5E.toInt(); g.drawRect(0f, 0f, W, 3f, fillPaint)
                fillPaint.color = 0x8CFDA4AF.toInt(); g.drawRect(0f, H - 3f, W, H, fillPaint)
            }
            "quantum" -> {
                fillPaint.shader = LinearGradient(
                    0f, 0f, W, H,
                    intArrayOf(0xFF050A1C.toInt(), 0xFF040714.toInt(), 0xFF110724.toInt()),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                )
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)
                fillPaint.shader = null

                // Ondas sinusoidales cuánticas entrelazadas
                val wave1 = Path()
                val wave2 = Path()
                var wx = 0f
                while (wx <= W) {
                    val phase = (wx / W) * (PI * 4.0)
                    val wy1 = H * 0.5f + sin(phase).toFloat() * 145f
                    val wy2 = H * 0.5f - sin(phase).toFloat() * 145f
                    if (wx == 0f) { wave1.moveTo(wx, wy1); wave2.moveTo(wx, wy2) }
                    else { wave1.lineTo(wx, wy1); wave2.lineTo(wx, wy2) }
                    wx += 12f
                }
                strokePaint.strokeWidth = 1.8f
                strokePaint.color = 0x262DD4BF; g.drawPath(wave1, strokePaint)
                strokePaint.color = 0x268B5CF6; g.drawPath(wave2, strokePaint)

                strokePaint.color = 0x452DD4BF; strokePaint.strokeWidth = 2f
                g.drawCircle(W / 2f, H / 2f, 92f, strokePaint)
                strokePaint.color = 0x4A8B5CF6; strokePaint.strokeWidth = 1.8f
                g.drawCircle(W / 2f, H / 2f, 56f, strokePaint)
                strokePaint.color = 0x5C99F6E4; strokePaint.strokeWidth = 2f
                drawDiamond(g, W / 2f, H / 2f, 38f, strokePaint)

                drawDashedCenter(g, W, H, 0x592DD4BF, 3f, 16f, 14f)
                fillPaint.color = 0x992DD4BF.toInt(); g.drawRect(0f, 0f, W, 3.5f, fillPaint)
                fillPaint.color = 0x998B5CF6.toInt(); g.drawRect(0f, H - 3.5f, W, H, fillPaint)
            }
            GameCatalog.SURVIVAL_SKIN_ID -> {
                // NÚCLEO MÁQUINA — Arena exclusiva de Supervivencia (reactor blindado + franjas de peligro)
                fillPaint.shader = RadialGradient(
                    W / 2f, H / 2f, 540f,
                    intArrayOf(0xFF1F1013.toInt(), 0xFF120C0E.toInt(), 0xFF0A080A.toInt()),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                )
                g.drawRect(-BG_PAD, -BG_PAD, W + BG_PAD, H + BG_PAD, fillPaint)

                // Resplandor lateral: azul acero (Jugador) vs rojo sobrecarga (MACHINE)
                fillPaint.shader = RadialGradient(0f, H / 2f, 280f, 0x2438BDF8, 0x0038BDF8, Shader.TileMode.CLAMP)
                g.drawRect(0f, 0f, W / 2f, H, fillPaint)
                fillPaint.shader = RadialGradient(W, H / 2f, 320f, 0x33EF4444, 0x00EF4444, Shader.TileMode.CLAMP)
                g.drawRect(W / 2f, 0f, W, H, fillPaint)
                fillPaint.shader = null

                // Paneles metálicos remachados
                strokePaint.color = 0x16F59E0B; strokePaint.strokeWidth = 1f
                var gx = 0f; while (gx <= W) { g.drawLine(gx + 0.5f, 10f, gx + 0.5f, H - 10f, strokePaint); gx += 60f }
                var gy = 60f; while (gy < H) { g.drawLine(0f, gy + 0.5f, W, gy + 0.5f, strokePaint); gy += 60f }
                fillPaint.color = 0x24F59E0B
                gx = 60f
                while (gx < W) {
                    gy = 60f
                    while (gy < H) {
                        g.drawCircle(gx, gy, 2.2f, fillPaint)
                        gy += 60f
                    }
                    gx += 60f
                }

                // Reactor central de MACHINE
                val outerCore = RectF(W / 2f - 96f, H / 2f - 96f, W / 2f + 96f, H / 2f + 96f)
                strokePaint.color = 0x6BF59E0B; strokePaint.strokeWidth = 4.5f
                for (seg in 0 until 4) {
                    g.drawArc(outerCore, seg * 90f + 14f, 62f, false, strokePaint)
                }
                strokePaint.color = 0x73EF4444; strokePaint.strokeWidth = 2.5f
                g.drawCircle(W / 2f, H / 2f, 62f, strokePaint)
                strokePaint.color = 0x4DF59E0B; strokePaint.strokeWidth = 2f
                for (t in 0 until 12) {
                    val a = t * (PI / 6.0)
                    g.drawLine(
                        W / 2f + cos(a).toFloat() * 68f, H / 2f + sin(a).toFloat() * 68f,
                        W / 2f + cos(a).toFloat() * 82f, H / 2f + sin(a).toFloat() * 82f, strokePaint
                    )
                }
                strokePaint.color = 0x40EF4444; strokePaint.strokeWidth = 1.5f
                g.drawLine(W / 2f - 118f, H / 2f, W / 2f - 36f, H / 2f, strokePaint)
                g.drawLine(W / 2f + 36f, H / 2f, W / 2f + 118f, H / 2f, strokePaint)
                drawDashedCenter(g, W, H, 0x6BF59E0B, 3.5f, 18f, 12f)

                // Escuadras tácticas en esquinas (azul izq / rojo MACHINE der)
                strokePaint.strokeWidth = 3f
                strokePaint.color = 0x8038BDF8.toInt()
                g.drawLine(18f, 56f, 18f, 22f, strokePaint); g.drawLine(18f, 22f, 56f, 22f, strokePaint)
                g.drawLine(18f, H - 56f, 18f, H - 22f, strokePaint); g.drawLine(18f, H - 22f, 56f, H - 22f, strokePaint)
                strokePaint.color = 0x99EF4444.toInt()
                g.drawLine(W - 56f, 22f, W - 18f, 22f, strokePaint); g.drawLine(W - 18f, 22f, W - 18f, 56f, strokePaint)
                g.drawLine(W - 56f, H - 22f, W - 18f, H - 22f, strokePaint); g.drawLine(W - 18f, H - 22f, W - 18f, H - 56f, strokePaint)

                // Franjas diagonales industriales de peligro en muros superior e inferior
                fillPaint.color = 0xFF141114.toInt()
                g.drawRect(0f, 0f, W, 10f, fillPaint)
                g.drawRect(0f, H - 10f, W, H, fillPaint)
                val stripePath = Path()
                fillPaint.color = 0xB8F59E0B.toInt()
                var sx = -16f
                while (sx < W + 16f) {
                    stripePath.reset()
                    stripePath.moveTo(sx, 0f); stripePath.lineTo(sx + 14f, 0f)
                    stripePath.lineTo(sx + 4f, 10f); stripePath.lineTo(sx - 10f, 10f); stripePath.close()
                    g.drawPath(stripePath, fillPaint)

                    stripePath.reset()
                    stripePath.moveTo(sx, H - 10f); stripePath.lineTo(sx + 14f, H - 10f)
                    stripePath.lineTo(sx + 4f, H); stripePath.lineTo(sx - 10f, H); stripePath.close()
                    g.drawPath(stripePath, fillPaint)
                    sx += 28f
                }
                fillPaint.color = 0xCCEF4444.toInt()
                g.drawRect(0f, 10f, W, 12f, fillPaint)
                g.drawRect(0f, H - 12f, W, H - 10f, fillPaint)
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

    private fun drawRegularPolygon(g: Canvas, cx: Float, cy: Float, r: Float, sides: Int, rotRad: Float, paint: Paint) {
        val path = Path()
        for (i in 0 until sides) {
            val a = rotRad + i * (2.0 * PI / sides)
            val px = cx + cos(a).toFloat() * r
            val py = cy + sin(a).toFloat() * r
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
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
        if (style == "pixel_hollow") {
            p.isAntiAlias = false
            p.style = Paint.Style.STROKE
            p.strokeWidth = 2.4f
            p.color = colorMid; g.drawRect(4f, 4f, 18f, 18f, p)
            p.style = Paint.Style.FILL
            p.color = colorInner; g.drawRect(8.5f, 8.5f, 13.5f, 13.5f, p)
            return bmp
        }
        if (style == "ring") {
            p.shader = RadialGradient(
                half, half, half,
                intArrayOf(0x0006B6D4, 0x5906B6D4, 0x0006B6D4),
                floatArrayOf(0.35f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
            g.drawCircle(half, half, half, p)
            p.shader = null
            p.style = Paint.Style.STROKE
            p.strokeWidth = 2.2f
            p.color = colorMid; g.drawCircle(half, half, 7.2f, p)
            p.style = Paint.Style.FILL
            p.color = colorInner; g.drawCircle(half, half, 2.2f, p)
            return bmp
        }
        if (style == "petal") {
            p.shader = RadialGradient(
                half, half, half,
                intArrayOf(colorMid, colorFade),
                floatArrayOf(0.25f, 1f),
                Shader.TileMode.CLAMP
            )
            g.drawCircle(half, half, half, p)
            p.shader = null
            g.save()
            g.rotate(-32f, half, half)
            p.color = colorInner
            g.drawOval(RectF(half - 7.5f, half - 3.8f, half + 7.5f, half + 3.8f), p)
            g.restore()
            return bmp
        }
        if (style == "diamond") {
            p.shader = RadialGradient(
                half, half, half,
                intArrayOf(colorMid, colorFade),
                floatArrayOf(0.2f, 1f),
                Shader.TileMode.CLAMP
            )
            g.drawCircle(half, half, half, p)
            p.shader = null
            val d = Path()
            d.moveTo(half, 3f); d.lineTo(size - 3f, half); d.lineTo(half, size - 3f); d.lineTo(3f, half); d.close()
            p.color = colorMid; g.drawPath(d, p)
            val core = Path()
            core.moveTo(half, 6.5f); core.lineTo(size - 6.5f, half); core.lineTo(half, size - 6.5f); core.lineTo(6.5f, half); core.close()
            p.color = colorInner; g.drawPath(core, p)
            return bmp
        }
        if (style == "star") {
            p.shader = RadialGradient(
                half, half, half,
                intArrayOf(colorMid, colorFade, 0x008B5CF6),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
            g.drawCircle(half, half, half, p)
            p.shader = null
            val star = Path()
            val outer = 9.2f
            val inner = 2.8f
            for (k in 0 until 8) {
                val r = if (k % 2 == 0) outer else inner
                val a = k * (PI / 4.0)
                val sx = half + cos(a).toFloat() * r
                val sy = half + sin(a).toFloat() * r
                if (k == 0) star.moveTo(sx, sy) else star.lineTo(sx, sy)
            }
            star.close()
            p.color = colorInner
            g.drawPath(star, p)
            return bmp
        }
        if (style == "void") {
            p.shader = RadialGradient(
                half, half, half,
                intArrayOf(colorInner, colorMid, colorFade, 0x0038BDF8),
                floatArrayOf(0f, 0.50f, 0.76f, 1f),
                Shader.TileMode.CLAMP
            )
            g.drawCircle(half, half, half, p)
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
