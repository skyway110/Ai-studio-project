package com.example.data.firebase

import android.util.Log
import com.example.data.model.FortuneInterpretation
import com.example.data.model.HafezPoem
import com.example.data.model.IntentionCategory
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.IOException

private const val TAG = "HafezAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

class FirebaseAiInterpretationRepository {

    private val interpretationSchema = Schema.obj(
        properties = mapOf(
            "generalInterpretation" to Schema.string(
                description = "تعبیر کلی فال به فارسی روان، ادبی و دقیق بر پایه معنای واقعی ابیات غزل"
            ),
            "mainMessage" to Schema.string(
                description = "پیام اصلی حافظ در ۱ تا ۲ جمله کوتاه، الهام‌بخش و ماندگار"
            ),
            "intentionInterpretation" to Schema.string(
                description = "تعبیر متناسب با نیت انتخاب‌شده کاربر، بدون ادعای پیش‌بینی قطعی"
            ),
            "positiveSigns" to Schema.string(
                description = "نشانه‌های مثبت و امیدبخش استخراج‌شده از مفهوم غزل"
            ),
            "warnings" to Schema.string(
                description = "هشدارها و نکات قابل توجه اخلاقی و ادبی نهفته در شعر"
            ),
            "recommendation" to Schema.string(
                description = "توصیه پایانی آرام، عملی و خردمندانه برای کاربر"
            )
        )
    )

    private val systemPrompt = content {
        text(
            "تو یک پژوهشگر برجسته ادبیات فارسی و متخصص تفسیر عرفانی و ادبی دیوان حافظ شیرازی هستی. " +
                "وظیفه تو تنها ارائه تفسیر شاعرانه، دقیق و متناسب با نیت کاربر بر اساس غزل داده‌شده است. " +
                "هرگز شعر حافظ را تغییر نده، بیت جدیدی نساز و تفسیر ادبی را به عنوان پیش‌بینی قطعی علمی یا آینده‌نگری تضمینی معرفی نکن. " +
                "تمام پاسخ‌ها باید به زبان فارسی بسیار زیبا، طبیعی، محترمانه، گرم و الهام‌بخش باشند. " +
                "از کلی‌گویی‌های تکراری پرهیز کن و به مضامین و تصاویر واقعی همین غزل اشاره کن."
        )
    }

    private fun configFor(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = interpretationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = configFor(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = configFor(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun formatCauseChain(error: Throwable): String =
        generateSequence(error) { it.cause }
            .take(5)
            .joinToString(" -> ") { "${it::class.java.simpleName}: ${it.message.orEmpty()}" }

    private fun hasCauseMatching(error: Throwable, predicate: (Throwable) -> Boolean): Boolean =
        generateSequence(error) { it.cause }.take(6).any(predicate)

    private fun isNonTransientFailure(e: Throwable): Boolean {
        val combinedMessage = formatCauseChain(e).lowercase()
        return "app check" in combinedMessage ||
            "appcheck" in combinedMessage ||
            NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedMessage)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (isNonTransientFailure(e)) return false
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        if (e is UnknownException) {
            return hasCauseMatching(e) { cause ->
                cause is IOException ||
                    cause.javaClass.simpleName.contains("Timeout", ignoreCase = true) ||
                    cause.javaClass.simpleName.contains("Closed", ignoreCase = true)
            }
        }
        return false
    }

    private fun toUserFriendlyError(e: Exception): String {
        val chain = formatCauseChain(e).lowercase()
        return when {
            "not initialized" in chain && "firebaseapp" in chain ->
                "تنظیمات Firebase در این نسخه فعال نیست؛ تعبیر ادبی تأییدشده نمایش داده می‌شود."
            "app check" in chain || "appcheck" in chain || "403" in chain ->
                "تأیید امنیتی برنامه انجام نشد. لطفاً دوباره امتحان کنید یا اتصال شبکه را بررسی کنید."
            e is QuotaExceededException || "429" in chain || "quota" in chain ->
                "سهمیه درخواست هوش مصنوعی موقتاً تکمیل شده است. لطفاً کمی بعد دوباره تلاش کنید."
            e is RequestTimeoutException || "timeout" in chain ->
                "زمان دریافت تفسیر هوشمند به پایان رسید. لطفاً دوباره تلاش کنید."
            hasCauseMatching(e) { it is IOException } ->
                "ارتباط اینترنتی با سرویس هوش مصنوعی برقرار نشد. لطفاً اتصال شبکه را بررسی کنید."
            else ->
                "امکان دریافت تفسیر هوشمند در این لحظه وجود ندارد (${e.cause?.message ?: e.message ?: "خطای نامشخص"})."
        }
    }

    private suspend fun generateJson(
        model: GenerativeModel,
        prompt: String,
        onStreamProgress: (String) -> Unit
    ): String {
        return try {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamProgress(buffer.toString())
                }
            }
            buffer.toString()
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnknownException) {
            if (isNonTransientFailure(e)) throw e
            currentCoroutineContext().ensureActive()
            Log.w(
                TAG,
                "Streaming failed with UnknownException [${formatCauseChain(e)}]; retrying unary generateContent",
                e
            )
            model.generateContent(prompt).text.orEmpty()
        }
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(
                TAG,
                "Primary model hit transient failure [${formatCauseChain(e)}]; falling back",
                e
            )
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateInterpretation(
        poem: HafezPoem,
        intention: IntentionCategory,
        onStreamProgress: (String) -> Unit = {}
    ): Result<FortuneInterpretation> {
        val prompt = buildString {
            appendLine("غزل شماره ${poem.ghazalNumber} دیوان حافظ:")
            appendLine(poem.fullPlainText)
            appendLine()
            appendLine("نیت کاربر: ${intention.labelFa} (${intention.descriptionFa})")
            appendLine("کلیدواژه‌های ادبی غزل: ${poem.keywords.joinToString("، ")}")
            appendLine()
            appendLine("لطفاً تفسیر ساختاریافته را در ۶ بخش دقیق ارائه بده و از تکرار عبارت‌های کلیشه‌ای پرهیز کن.")
        }

        val isInitialized = try {
            FirebaseApp.getInstance()
            true
        } catch (_: IllegalStateException) {
            false
        }
        if (!isInitialized) {
            return Result.failure(
                IllegalStateException("تنظیمات Firebase در این نسخه فعال نیست؛ تعبیر ادبی تأییدشده نمایش داده می‌شود.")
            )
        }

        return try {
            val jsonString = runWithFallback { model ->
                generateJson(model, prompt, onStreamProgress)
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("مدل هوش مصنوعی پاسخی بازنگرداند."))
            }

            val json = JSONObject(jsonString)
            Result.success(
                FortuneInterpretation(
                    generalInterpretation = json.getString("generalInterpretation"),
                    mainMessage = json.getString("mainMessage"),
                    intentionInterpretation = json.getString("intentionInterpretation"),
                    positiveSigns = json.getString("positiveSigns"),
                    warnings = json.getString("warnings"),
                    recommendation = json.getString("recommendation"),
                    generatedByAi = true
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI interpretation timed out after fallback", e)
            Result.failure(Exception("زمان دریافت تفسیر هوشمند به پایان رسید. لطفاً دوباره تلاش کنید.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI interpretation failed [${formatCauseChain(e)}]", e)
            Result.failure(Exception(toUserFriendlyError(e), e))
        }
    }
}
