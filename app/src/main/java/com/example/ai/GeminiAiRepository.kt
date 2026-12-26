package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.ColorGradingParams
import com.example.data.model.ColorPreset
import com.example.data.model.TextOverlay
import com.example.localization.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiFrameAnalysisResult(
    val preset: ColorPreset,
    val grading: ColorGradingParams,
    val summary: String,
    val editingTips: List<String>
)

class GeminiAiRepository {

    private val subtitlesSchema = Schema.obj(
        properties = mapOf(
            "captions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string(description = "Short punchy subtitle text"),
                        "startMs" to Schema.integer(description = "Start timestamp in milliseconds"),
                        "durationMs" to Schema.integer(description = "Duration in milliseconds")
                    )
                ),
                description = "Timed subtitle captions covering the requested video duration"
            )
        )
    )

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "preset" to Schema.enumeration(
                values = ColorPreset.entries.map { it.name },
                description = "Best matching cinema preset"
            ),
            "brightness" to Schema.double(description = "Brightness adjustment between -0.35 and 0.35"),
            "contrast" to Schema.double(description = "Contrast between 0.7 and 1.6"),
            "saturation" to Schema.double(description = "Saturation between 0.0 and 1.6"),
            "warmth" to Schema.double(description = "Warmth between -0.5 and 0.5"),
            "vignette" to Schema.double(description = "Vignette between 0.0 and 0.7"),
            "summary" to Schema.string(description = "Concise visual analysis and color grading rationale"),
            "tips" to Schema.array(
                items = Schema.string(),
                description = "3 practical editing, pacing, or lighting improvement tips"
            )
        )
    )

    private fun subtitleConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = subtitlesSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun analysisConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primarySubtitlesModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = subtitleConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackSubtitlesModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = subtitleConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryAnalysisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = analysisConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackAnalysisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = analysisConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val nanoBananaModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateSubtitles(
        scriptOrTopic: String,
        totalDurationMs: Long,
        language: AppLanguage
    ): List<TextOverlay> {
        val safeDuration = totalDurationMs.coerceIn(3_000L, 600_000L)
        val langLabel = if (language == AppLanguage.AR) "Arabic" else "English"
        val prompt = """
            You are a professional video editor and subtitle writer.
            Create crisp, readable timed subtitles in $langLabel strictly aligned within 0 ms to $safeDuration ms.
            Keep each caption short (3 to 8 words), evenly spaced without overlapping.
            Input script or topic:
            $scriptOrTopic
        """.trimIndent()

        val jsonString = runWithFallback(
            primary = primarySubtitlesModel,
            fallback = fallbackSubtitlesModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Empty response from AI subtitle model.")
        }

        val root = JSONObject(jsonString)
        val arr = root.getJSONArray("captions")
        val results = mutableListOf<TextOverlay>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val text = obj.getString("text").trim()
            if (text.isBlank()) continue
            val startMs = obj.optLong("startMs", i * 2500L).coerceAtLeast(0L)
            val durationMs = obj.optLong("durationMs", 2400L).coerceIn(800L, 10_000L)
            results.add(
                TextOverlay(
                    text = text,
                    startMs = startMs,
                    durationMs = durationMs,
                    posX = 0f,
                    posY = 0.68f,
                    fontSizeSp = 22f,
                    showBg = true,
                    isBold = true,
                    isSubtitle = true
                )
            )
        }
        return results
    }

    suspend fun analyzeVideoFrame(
        frameBitmap: Bitmap,
        language: AppLanguage
    ): AiFrameAnalysisResult {
        val langLabel = if (language == AppLanguage.AR) "Arabic" else "English"
        val prompt = content {
            image(frameBitmap)
            text(
                """
                Analyze this video frame as a senior Hollywood colorist and editor.
                Recommend a cinematic color preset and precise grading adjustments.
                Write the summary and all 3 editing tips in $langLabel.
                """.trimIndent()
            )
        }

        val jsonString = runWithFallback(
            primary = primaryAnalysisModel,
            fallback = fallbackAnalysisModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Empty response from AI analysis model.")
        }

        val root = JSONObject(jsonString)
        val presetName = root.optString("preset", ColorPreset.CINEMA_TEAL.name)
        val preset = ColorPreset.entries.firstOrNull { it.name == presetName } ?: ColorPreset.CINEMA_TEAL
        val grading = ColorGradingParams(
            preset = preset,
            brightness = root.optDouble("brightness", 0.0).toFloat().coerceIn(-0.4f, 0.4f),
            contrast = root.optDouble("contrast", 1.15).toFloat().coerceIn(0.6f, 1.8f),
            saturation = root.optDouble("saturation", 1.1).toFloat().coerceIn(0.0f, 1.8f),
            warmth = root.optDouble("warmth", 0.0).toFloat().coerceIn(-0.6f, 0.6f),
            vignette = root.optDouble("vignette", 0.2).toFloat().coerceIn(0.0f, 0.8f)
        )
        val summary = root.optString("summary", "")
        val tipsArr = root.optJSONArray("tips")
        val tips = mutableListOf<String>()
        if (tipsArr != null) {
            for (i in 0 until tipsArr.length()) {
                tips.add(tipsArr.getString(i))
            }
        }
        return AiFrameAnalysisResult(
            preset = preset,
            grading = grading,
            summary = summary,
            editingTips = tips
        )
    }

    suspend fun generateVisualAsset(promptText: String): Bitmap {
        val enhancedPrompt = "$promptText, high resolution cinematic 16:9 background for video editing, clean composition, no text watermark"
        val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
            val response = nanoBananaModel.generateContent(enhancedPrompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image
        }
        return bitmap ?: throw IllegalStateException("Nano Banana returned no image.")
    }
}
