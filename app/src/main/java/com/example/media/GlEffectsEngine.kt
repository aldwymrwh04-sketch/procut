package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.opengl.GLES20
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.R
import com.example.data.model.ChromaKeyParams
import com.example.data.model.ColorGradingParams
import com.example.data.model.MaskType
import com.example.data.model.TextAnimationType
import com.example.data.model.TextOverlay
import com.example.data.model.TransitionType
import kotlin.math.cos
import kotlin.math.sin

/**
 * Real OpenGL ES 2.0 GlEffect executed inside Media3 Transformer export pipeline.
 * Applies:
 * - Exposure, Brightness, Contrast, Saturation, Warmth, Tint
 * - Vignette, Soft Blur, Glow/Bloom, Chromatic Shift distortion
 * - Chroma Key green/blue screen removal
 * - Geometric Masking (Circle, Rounded Rect, Horizontal Split)
 * - Opacity & Transition Fade-In / Zoom
 */
@UnstableApi
class ProCutShaderEffect(
    private val grading: ColorGradingParams,
    private val chromaKey: ChromaKeyParams,
    private val maskType: MaskType,
    private val transitionIn: TransitionType,
    private val transitionDurationMs: Long,
    private val opacity: Float = 1f
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return ProCutGlShaderProgram(
            useHdr = useHdr,
            grading = grading,
            chromaKey = chromaKey,
            maskType = maskType,
            transitionIn = transitionIn,
            transitionDurationMs = transitionDurationMs,
            opacity = opacity
        )
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return grading.isIdentity &&
            !chromaKey.enabled &&
            maskType == MaskType.NONE &&
            transitionIn == TransitionType.NONE &&
            opacity >= 0.999f
    }
}

@UnstableApi
private class ProCutGlShaderProgram(
    useHdr: Boolean,
    private val grading: ColorGradingParams,
    private val chromaKey: ChromaKeyParams,
    private val maskType: MaskType,
    private val transitionIn: TransitionType,
    private val transitionDurationMs: Long,
    private val opacity: Float
) : BaseGlShaderProgram(useHdr, 1) {

    private val glProgram: GlProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER).apply {
        setBufferAttribute(
            "aFramePosition",
            GlUtil.getNormalizedCoordinateBounds(),
            GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
        )
        val identity = GlUtil.create4x4IdentityMatrix()
        setFloatsUniform("uTransformationMatrix", identity)
        setFloatsUniform("uTexTransformationMatrix", identity)
    }

    private var texWidth = 1280f
    private var texHeight = 720f

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        texWidth = inputWidth.coerceAtLeast(1).toFloat()
        texHeight = inputHeight.coerceAtLeast(1).toFloat()
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)

            val timeMs = presentationTimeUs / 1000f
            val transDur = transitionDurationMs.coerceAtLeast(100L).toFloat()
            val transProgress = (timeMs / transDur).coerceIn(0f, 1f)

            glProgram.setFloatUniform("uBrightness", grading.brightness)
            glProgram.setFloatUniform("uContrast", grading.contrast)
            glProgram.setFloatUniform("uSaturation", grading.saturation)
            glProgram.setFloatUniform("uWarmth", grading.warmth)
            glProgram.setFloatUniform("uTint", grading.tint)
            glProgram.setFloatUniform("uExposure", grading.exposure)
            glProgram.setFloatUniform("uVignette", grading.vignette)
            glProgram.setFloatUniform("uBlur", grading.blur)
            glProgram.setFloatUniform("uGlow", grading.glow)
            glProgram.setFloatUniform("uDistortion", grading.distortion)
            glProgram.setFloatUniform("uOpacity", opacity.coerceIn(0f, 1f))
            glProgram.setFloatsUniform("uTexSize", floatArrayOf(texWidth, texHeight))

            // Chroma Key
            val keyColor = try {
                Color.parseColor(chromaKey.keyColorHex)
            } catch (_: Exception) {
                Color.GREEN
            }
            glProgram.setIntUniform("uChromaEnabled", if (chromaKey.enabled) 1 else 0)
            glProgram.setFloatsUniform(
                "uKeyColor",
                floatArrayOf(
                    Color.red(keyColor) / 255f,
                    Color.green(keyColor) / 255f,
                    Color.blue(keyColor) / 255f
                )
            )
            glProgram.setFloatUniform("uChromaSim", chromaKey.similarity)
            glProgram.setFloatUniform("uChromaSmooth", chromaKey.smoothness)

            // Mask: 0=none, 1=circle, 2=rounded, 3=split, 4=vignette_frame
            val maskId = when (maskType) {
                MaskType.NONE -> 0
                MaskType.CIRCLE -> 1
                MaskType.ROUNDED_RECT -> 2
                MaskType.SPLIT_HORIZONTAL -> 3
                MaskType.VIGNETTE_FRAME -> 4
            }
            glProgram.setIntUniform("uMaskType", maskId)

            // Transitions: 0=none, 1=fade_black, 2=dissolve, 3=slide_left, 4=zoom_in
            val transId = when (transitionIn) {
                TransitionType.NONE -> 0
                TransitionType.FADE_BLACK -> 1
                TransitionType.CROSS_DISSOLVE -> 2
                TransitionType.SLIDE_LEFT -> 3
                TransitionType.ZOOM_IN -> 4
            }
            glProgram.setIntUniform("uTransitionType", transId)
            glProgram.setFloatUniform("uTransitionProgress", transProgress)

            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        } catch (e: GlUtil.GlException) {
            throw androidx.media3.common.VideoFrameProcessingException(e)
        }
    }

    override fun release() {
        super.release()
        try {
            glProgram.delete()
        } catch (_: Exception) {
        }
    }

    companion object {
        private val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            uniform mat4 uTransformationMatrix;
            uniform mat4 uTexTransformationMatrix;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = uTransformationMatrix * aFramePosition;
                vec4 texCoord = vec4(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5, 0.0, 1.0);
                vTexSamplingCoord = (uTexTransformationMatrix * texCoord).xy;
            }
        """.trimIndent()

        private val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            varying vec2 vTexSamplingCoord;

            uniform float uBrightness;
            uniform float uContrast;
            uniform float uSaturation;
            uniform float uWarmth;
            uniform float uTint;
            uniform float uExposure;
            uniform float uVignette;
            uniform float uBlur;
            uniform float uGlow;
            uniform float uDistortion;
            uniform float uOpacity;
            uniform vec2 uTexSize;

            uniform int uChromaEnabled;
            uniform vec3 uKeyColor;
            uniform float uChromaSim;
            uniform float uChromaSmooth;

            uniform int uMaskType;
            uniform int uTransitionType;
            uniform float uTransitionProgress;

            void main() {
                vec2 uv = vTexSamplingCoord;

                // Zoom / Slide transitions
                if (uTransitionType == 4 && uTransitionProgress < 1.0) {
                    float scale = mix(1.35, 1.0, uTransitionProgress);
                    uv = (uv - 0.5) / scale + 0.5;
                } else if (uTransitionType == 3 && uTransitionProgress < 1.0) {
                    float offset = (1.0 - uTransitionProgress) * 0.6;
                    uv.x = uv.x + offset;
                    if (uv.x > 1.0) {
                        gl_FragColor = vec4(0.0, 0.0, 0.0, 1.0);
                        return;
                    }
                }

                vec2 texel = 1.0 / max(uTexSize, vec2(1.0));
                vec4 baseColor = texture2D(uTexSampler, uv);

                // Chromatic aberration distortion
                if (uDistortion > 0.005) {
                    float shift = uDistortion * 0.012;
                    float r = texture2D(uTexSampler, uv + vec2(shift, 0.0)).r;
                    float b = texture2D(uTexSampler, uv - vec2(shift, 0.0)).b;
                    baseColor.rgb = vec3(r, baseColor.g, b);
                }

                // Soft box blur
                if (uBlur > 0.01) {
                    float radius = uBlur * 5.0;
                    vec3 acc = vec3(0.0);
                    acc += texture2D(uTexSampler, uv + vec2(-radius, -radius) * texel).rgb;
                    acc += texture2D(uTexSampler, uv + vec2(0.0, -radius) * texel).rgb;
                    acc += texture2D(uTexSampler, uv + vec2(radius, -radius) * texel).rgb;
                    acc += texture2D(uTexSampler, uv + vec2(-radius, 0.0) * texel).rgb;
                    acc += baseColor.rgb * 2.0;
                    acc += texture2D(uTexSampler, uv + vec2(radius, 0.0) * texel).rgb;
                    acc += texture2D(uTexSampler, uv + vec2(-radius, radius) * texel).rgb;
                    acc += texture2D(uTexSampler, uv + vec2(0.0, radius) * texel).rgb;
                    acc += texture2D(uTexSampler, uv + vec2(radius, radius) * texel).rgb;
                    baseColor.rgb = acc / 10.0;
                }

                // Simple bloom/glow
                if (uGlow > 0.01) {
                    float g = uGlow * 6.0;
                    vec3 blurSample = (
                        texture2D(uTexSampler, uv + vec2(g, 0.0) * texel).rgb +
                        texture2D(uTexSampler, uv - vec2(g, 0.0) * texel).rgb +
                        texture2D(uTexSampler, uv + vec2(0.0, g) * texel).rgb +
                        texture2D(uTexSampler, uv - vec2(0.0, g) * texel).rgb
                    ) * 0.25;
                    float lumG = dot(blurSample, vec3(0.299, 0.587, 0.114));
                    baseColor.rgb += blurSample * smoothstep(0.45, 1.0, lumG) * uGlow * 0.85;
                }

                vec3 rgb = baseColor.rgb;

                // Exposure
                rgb *= pow(2.0, uExposure);
                // Brightness
                rgb += vec3(uBrightness);
                // Contrast
                rgb = (rgb - 0.5) * uContrast + 0.5;
                // Warmth & Tint
                rgb.r += uWarmth * 0.14;
                rgb.b -= uWarmth * 0.14;
                rgb.g -= uTint * 0.12;
                // Saturation
                float luma = dot(rgb, vec3(0.299, 0.587, 0.114));
                rgb = mix(vec3(luma), rgb, uSaturation);

                // Vignette
                float dist = distance(uv, vec2(0.5));
                if (uVignette > 0.01 || uMaskType == 4) {
                    float vAmt = max(uVignette, uMaskType == 4 ? 0.72 : 0.0);
                    float vig = smoothstep(0.85, 0.25, dist * (1.0 + vAmt * 0.65));
                    rgb *= mix(1.0, vig, vAmt);
                }

                // Chroma Key
                if (uChromaEnabled == 1) {
                    float d = distance(baseColor.rgb, uKeyColor);
                    float alphaMask = smoothstep(uChromaSim, uChromaSim + max(uChromaSmooth, 0.02), d);
                    rgb = mix(vec3(0.035, 0.035, 0.055), rgb, alphaMask);
                }

                // Masks
                if (uMaskType == 1) {
                    vec2 centered = (uv - 0.5) * vec2(uTexSize.x / max(uTexSize.y, 1.0), 1.0);
                    float m = smoothstep(0.46, 0.44, length(centered));
                    rgb *= m;
                } else if (uMaskType == 2) {
                    vec2 p = abs(uv - 0.5) - vec2(0.36, 0.36);
                    float d = length(max(p, 0.0)) - 0.08;
                    float m = smoothstep(0.01, -0.01, d);
                    rgb *= m;
                } else if (uMaskType == 3) {
                    if (uv.y < 0.2 || uv.y > 0.8) {
                        rgb = vec3(0.0);
                    }
                }

                // Fade transitions & Opacity
                float fadeFactor = uOpacity;
                if ((uTransitionType == 1 || uTransitionType == 2 || uTransitionType == 4) && uTransitionProgress < 1.0) {
                    fadeFactor *= uTransitionProgress;
                }
                rgb *= fadeFactor;

                gl_FragColor = vec4(clamp(rgb, 0.0, 1.0), 1.0);
            }
        """.trimIndent()
    }
}

/**
 * Real BitmapOverlay for burning crisp Arabic RTL & English titles/subtitles
 * directly into the exported MP4 video using Media3 OverlayEffect.
 */
@UnstableApi
class ProCutTextOverlayEffect(
    private val context: Context,
    private val overlays: List<TextOverlay>,
    private val outputWidth: Int,
    private val outputHeight: Int
) : BitmapOverlay() {

    private val cairoTypeface: Typeface? = try {
        ResourcesCompat.getFont(context, R.font.cairo)
    } catch (_: Exception) {
        Typeface.DEFAULT_BOLD
    }

    private var cachedBitmap: Bitmap? = null
    private var lastSignature: String = ""

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val timeMs = presentationTimeUs / 1000L
        val active = overlays.filter { timeMs in it.startMs..it.endMs }
        val sig = if (active.isEmpty()) "EMPTY" else active.joinToString("|") { ov ->
            val animBucket = ((timeMs - ov.startMs) / 60L)
            "${ov.id}:$animBucket"
        }

        val current = cachedBitmap
        if (current != null && !current.isRecycled && sig == lastSignature) {
            return current
        }

        val bmp = Bitmap.createBitmap(
            outputWidth.coerceIn(320, 1920),
            outputHeight.coerceIn(240, 1920),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bmp)

        for (ov in active) {
            drawOverlayOnCanvas(canvas, bmp.width, bmp.height, ov, timeMs)
        }

        cachedBitmap?.let { old -> if (!old.isRecycled) old.recycle() }
        cachedBitmap = bmp
        lastSignature = sig
        return bmp
    }

    private fun drawOverlayOnCanvas(
        canvas: Canvas,
        width: Int,
        height: Int,
        ov: TextOverlay,
        timeMs: Long
    ) {
        val elapsed = (timeMs - ov.startMs).coerceAtLeast(0L).toFloat()
        val animDur = 450f.coerceAtMost(ov.durationMs * 0.4f)
        val p = (elapsed / animDur.coerceAtLeast(1f)).coerceIn(0f, 1f)

        var alpha = ov.opacity.coerceIn(0f, 1f)
        var dy = 0f
        var scale = ov.scale.coerceIn(0.4f, 3f)

        when (ov.animation) {
            TextAnimationType.NONE -> Unit
            TextAnimationType.FADE -> alpha *= p
            TextAnimationType.SLIDE_UP -> {
                alpha *= p
                dy = (1f - p) * (height * 0.08f)
            }
            TextAnimationType.ZOOM_POP -> {
                alpha *= p
                scale *= (0.65f + 0.35f * sin(p * Math.PI.toFloat() / 2f))
            }
            TextAnimationType.PULSE -> {
                scale *= (1f + 0.04f * sin(elapsed / 220f))
            }
        }

        val textSizePx = (ov.fontSizeSp / 100f * height.coerceAtLeast(360) * 0.19f) * scale
        val textColor = try {
            Color.parseColor(ov.textColorHex)
        } catch (_: Exception) {
            Color.WHITE
        }
        val bgColor = try {
            Color.parseColor(ov.bgColorHex)
        } catch (_: Exception) {
            Color.parseColor("#AA09090E")
        }

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            this.alpha = (Color.alpha(textColor) * alpha).toInt().coerceIn(0, 255)
            textSize = textSizePx.coerceIn(18f, 180f)
            typeface = if (ov.isBold) Typeface.create(cairoTypeface, Typeface.BOLD) else cairoTypeface
            setShadowLayer(8f, 0f, 3f, Color.argb((180 * alpha).toInt(), 0, 0, 0))
        }

        val maxWidth = (width * 0.82f).toInt().coerceAtLeast(100)
        val layout = StaticLayout.Builder.obtain(ov.text, 0, ov.text.length, textPaint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(true)
            .build()

        val textW = (0 until layout.lineCount).maxOfOrNull { layout.getLineWidth(it) } ?: maxWidth.toFloat()
        val textH = layout.height.toFloat()

        val centerX = width * 0.5f + ov.posX * (width * 0.42f)
        val centerY = height * 0.5f + ov.posY * (height * 0.40f) + dy

        canvas.save()
        canvas.translate(centerX, centerY)
        canvas.rotate(ov.rotation)

        if (ov.showBg) {
            val padX = textSizePx * 0.55f
            val padY = textSizePx * 0.30f
            val rect = RectF(
                -textW / 2f - padX,
                -textH / 2f - padY,
                textW / 2f + padX,
                textH / 2f + padY
            )
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bgColor
                this.alpha = (Color.alpha(bgColor) * alpha).toInt().coerceIn(0, 255)
            }
            canvas.drawRoundRect(rect, padY * 0.9f, padY * 0.9f, bgPaint)
        }

        canvas.translate(-maxWidth / 2f, -textH / 2f)
        layout.draw(canvas)
        canvas.restore()
    }

    override fun release() {
        cachedBitmap?.let { if (!it.isRecycled) it.recycle() }
        cachedBitmap = null
        super.release()
    }
}
