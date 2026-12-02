package com.arcade.pingpong.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import com.arcade.pingpong.model.GameConstants
import com.arcade.pingpong.model.SkinTheme
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Utilidades de UI 100% nativa en Kotlin para estilizar HUD, tarjetas, botones,
 * barras de poder y vistas previas de arenas/estelas adaptándose dinámicamente a las 10 skins.
 */
object NeonUi {

    fun dp(ctx: Context, value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, ctx.resources.displayMetrics).roundToInt()

    fun withAlpha(color: Int, alphaFraction: Float): Int {
        val a = (alphaFraction.coerceIn(0f, 1f) * 255f).roundToInt()
        return (color and 0x00FFFFFF) or (a shl 24)
    }

    fun roundedBg(
        fillColor: Int,
        strokeColor: Int = 0,
        strokePx: Int = 0,
        radiusPx: Float = 16f
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radiusPx
        setColor(fillColor)
        if (strokePx > 0 && strokeColor != 0) {
            setStroke(strokePx, strokeColor)
        }
    }

    fun gradientBg(
        colors: IntArray,
        orientation: GradientDrawable.Orientation = GradientDrawable.Orientation.LEFT_RIGHT,
        strokeColor: Int = 0,
        strokePx: Int = 0,
        radiusPx: Float = 16f
    ): GradientDrawable = GradientDrawable(orientation, colors).apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radiusPx
        if (strokePx > 0 && strokeColor != 0) {
            setStroke(strokePx, strokeColor)
        }
    }

    fun styledText(
        ctx: Context,
        text: String = "",
        sizeSp: Float = 12f,
        color: Int = 0xFFE2E8F0.toInt(),
        bold: Boolean = false,
        mono: Boolean = false,
        gravity: Int = Gravity.START or Gravity.CENTER_VERTICAL
    ): TextView = TextView(ctx).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setTextColor(color)
        typeface = Typeface.create(
            if (mono) Typeface.MONOSPACE else Typeface.SANS_SERIF,
            if (bold) Typeface.BOLD else Typeface.NORMAL
        )
        this.gravity = gravity
        includeFontPadding = false
    }

    fun primaryButton(
        ctx: Context,
        label: String,
        skin: SkinTheme,
        compact: Boolean = false,
        onClick: () -> Unit
    ): TextView {
        val r = dp(ctx, if (skin.pixelated) 4f else 10f).toFloat()
        return styledText(
            ctx,
            text = label,
            sizeSp = if (compact) 11.5f else 13f,
            color = skin.textDark,
            bold = true,
            mono = skin.pixelated,
            gravity = Gravity.CENTER
        ).apply {
            background = gradientBg(
                intArrayOf(skin.accent1, skin.accent1Bright),
                GradientDrawable.Orientation.LEFT_RIGHT,
                radiusPx = r
            )
            val padH = dp(ctx, if (compact) 14f else 22f)
            val padV = dp(ctx, if (compact) 7f else 10f)
            setPadding(padH, padV, padH, padV)
            letterSpacing = 0.08f
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
    }

    fun secondaryButton(
        ctx: Context,
        label: String,
        skin: SkinTheme,
        compact: Boolean = false,
        borderColor: Int = withAlpha(skin.accent1, 0.55f),
        textColor: Int = skin.textColor,
        fillColor: Int = skin.cardBgColor,
        onClick: () -> Unit
    ): TextView {
        val r = dp(ctx, if (skin.pixelated) 4f else 10f).toFloat()
        return styledText(
            ctx,
            text = label,
            sizeSp = if (compact) 11f else 12f,
            color = textColor,
            bold = true,
            mono = skin.pixelated,
            gravity = Gravity.CENTER
        ).apply {
            background = roundedBg(fillColor, borderColor, dp(ctx, 1.2f), r)
            val padH = dp(ctx, if (compact) 12f else 16f)
            val padV = dp(ctx, if (compact) 6f else 9f)
            setPadding(padH, padV, padH, padV)
            letterSpacing = 0.05f
            isClickable = true
            isFocusable = true
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setOnClickListener { onClick() }
        }
    }

    fun iconButton(
        ctx: Context,
        @DrawableRes iconRes: Int,
        sizeDp: Float,
        iconSizeDp: Float,
        contentDesc: String,
        onClick: () -> Unit
    ): ImageButton {
        val px = dp(ctx, sizeDp)
        val pad = ((px - dp(ctx, iconSizeDp)) / 2).coerceAtLeast(dp(ctx, 4f))
        return ImageButton(ctx).apply {
            setImageResource(iconRes)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(pad, pad, pad, pad)
            contentDescription = contentDesc
            layoutParams = LinearLayout.LayoutParams(px, px)
            setOnClickListener { onClick() }
        }
    }
}

/**
 * Contenedor raíz a pantalla completa que recibe todos los toques táctiles no consumidos
 * por botones del HUD u overlays visibles (incluye márgenes laterales y zona inferior).
 */
class FullScreenTouchRoot(context: Context) : LinearLayout(context) {
    var onScreenTouch: ((MotionEvent) -> Boolean)? = null

    override fun onTouchEvent(event: MotionEvent): Boolean {
        return onScreenTouch?.invoke(event) ?: super.onTouchEvent(event)
    }
}

/**
 * Contenedor del campo de juego que conserva exactamente la proporción 16:10 (960x600)
 * centrada dentro del espacio disponible entre el HUD superior y la barra inferior.
 */
class AspectStageLayout(context: Context) : FrameLayout(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxW = MeasureSpec.getSize(widthMeasureSpec)
        val maxH = MeasureSpec.getSize(heightMeasureSpec)
        val targetAspect = GameConstants.W / GameConstants.H // 1.6f
        val finalW: Int
        val finalH: Int
        if (maxW > 0 && maxH > 0) {
            if (maxW / targetAspect <= maxH) {
                finalW = maxW
                finalH = (maxW / targetAspect).roundToInt()
            } else {
                finalH = maxH
                finalW = (maxH * targetAspect).roundToInt()
            }
        } else {
            finalW = maxW
            finalH = maxH
        }
        super.onMeasure(
            MeasureSpec.makeMeasureSpec(finalW, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(finalH, MeasureSpec.EXACTLY)
        )
    }
}

/**
 * Barra horizontal ligera para Poder (0-100%), XP y progreso de Misiones.
 */
class NeonProgressBar(context: Context) : View(context) {
    var progress: Float = 0f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (field != clamped) {
                field = clamped
                invalidate()
            }
        }
    var trackColor: Int = 0x3394A3B8
    var borderColor: Int = 0x5994A3B8
    var fillColor: Int = 0xFF22D3EE.toInt()
    var cornerRadiusPx: Float = 999f

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val r = min(cornerRadiusPx, h * 0.5f)

        paint.style = Paint.Style.FILL
        paint.color = trackColor
        rect.set(0f, 0f, w, h)
        canvas.drawRoundRect(rect, r, r, paint)

        if (progress > 0f) {
            paint.color = fillColor
            rect.set(0f, 0f, w * progress, h)
            canvas.drawRoundRect(rect, r, r, paint)
        }

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        paint.color = borderColor
        rect.set(0.75f, 0.75f, w - 0.75f, h - 0.75f)
        canvas.drawRoundRect(rect, r, r, paint)
    }
}

/**
 * Vista previa miniatura de una Arena (gradiente + 2 paletas mini + pelota) o Estela en la Tienda.
 */
class ShopPreviewView(
    context: Context,
    private val startColor: Int,
    private val midColor: Int,
    private val endColor: Int,
    private val leftPaddleColor: Int? = null,
    private val ballColor: Int? = null,
    private val rightPaddleColor: Int? = null,
    private val pixelated: Boolean = false
) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    init {
        background = NeonUi.gradientBg(
            intArrayOf(startColor, midColor, endColor),
            GradientDrawable.Orientation.LEFT_RIGHT,
            radiusPx = NeonUi.dp(context, if (pixelated) 2f else 6f).toFloat()
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (leftPaddleColor == null || ballColor == null || rightPaddleColor == null) return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val pw = (w * 0.032f).coerceAtLeast(3.5f)
        val ph = h * 0.54f
        val margin = w * 0.09f
        val r = if (pixelated) 0f else pw * 0.5f

        paint.isAntiAlias = !pixelated
        paint.style = Paint.Style.FILL

        paint.color = leftPaddleColor
        rect.set(margin, (h - ph) * 0.5f, margin + pw, (h + ph) * 0.5f)
        canvas.drawRoundRect(rect, r, r, paint)

        paint.color = rightPaddleColor
        rect.set(w - margin - pw, (h - ph) * 0.5f, w - margin, (h + ph) * 0.5f)
        canvas.drawRoundRect(rect, r, r, paint)

        val br = (h * 0.14f).coerceAtLeast(3f)
        paint.color = ballColor
        if (pixelated) {
            canvas.drawRect(w * 0.5f - br, h * 0.5f - br, w * 0.5f + br, h * 0.5f + br, paint)
        } else {
            canvas.drawCircle(w * 0.5f, h * 0.5f, br, paint)
        }
    }
}
