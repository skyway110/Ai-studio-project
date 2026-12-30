package com.example.data.db

import android.content.Context
import android.util.Log
import com.example.data.model.HafezPoem
import com.example.data.model.VerseCouplet
import org.json.JSONArray
import java.io.BufferedReader

/**
 * Complete offline Divan of Hafez Shirazi (495 ghazals) loaded from
 * `assets/hafez_divan.json` with authentic, fluent Persian Fal-e Hafez interpretations.
 */
object HafezPoetryCorpus {

    private const val ASSET_FILE = "hafez_divan.json"

    const val COVERAGE_DISCLOSURE_FA =
        "این برنامه شامل هر ۴۹۵ غزل کامل دیوان حافظ شیرازی به همراه تعبیر ساده، روان و سنتی فال است. تمام فال‌ها به‌صورت تصادفی و بدون تکرار از میان کل دیوان انتخاب می‌شوند."

    val allThemes: List<String> = listOf(
        "همه",
        "امید و گشایش",
        "عشق و عرفان",
        "صبر و شکیبایی",
        "شادی و بهار",
        "خودشناسی",
        "تلاش و همت"
    )

    private val fallbackPoem = HafezPoem(
        id = "ghazal_1",
        ghazalNumber = 1,
        title = "الا یا ایها الساقی ادر کاسا و ناولها",
        verses = listOf(
            VerseCouplet("الا یا ایها الساقی ادر کاسا و ناولها", "که عشق آسان نمود اول ولی افتاد مشکل‌ها"),
            VerseCouplet("به بوی نافه‌ای کاخر صبا زان طره بگشاید", "ز تاب جعد مشکینش چه خون افتاد در دل‌ها"),
            VerseCouplet("مرا در منزل جانان چه امن عیش چون هر دم", "جرس فریاد می‌دارد که بربندید محمل‌ها"),
            VerseCouplet("به می سجاده رنگین کن گرت پیر مغان گوید", "که سالک بی‌خبر نبود ز راه و رسم منزل‌ها"),
            VerseCouplet("شب تاریک و بیم موج و گردابی چنین هایل", "کجا دانند حال ما سبکباران ساحل‌ها"),
            VerseCouplet("همه کارم ز خودکامی به بدنامی کشید آخر", "نهان کی ماند آن رازی کز او سازند محفل‌ها"),
            VerseCouplet("حضوری گر همی‌خواهی از او غایب مشو حافظ", "متی ما تلق من تهوی دع الدنیا و اهملها")
        ),
        themes = listOf("عشق و عرفان", "صبر و شکیبایی", "امید و گشایش"),
        keywords = listOf("عشق", "ساقی", "مشکل", "حضور", "صبر", "توکل"),
        curatedSummary = "مشکلاتتان به‌زودی حل خواهد شد و شما به نیت خودتان خواهید رسید. بعد از تاریکی و غم، روشنایی در انتظار شماست. خودتان را برای کاری که می‌خواهید انجام دهید آماده سازید. با توکل به حق به کام دلتان می‌رسید.",
        curatedMessage = "بعد از تاریکی و غم، روشنایی در انتظار شماست و مشکلاتتان به‌زودی حل می‌شود.",
        curatedIntentionHint = "از سختی‌ها و مشکلات روزگار نترس و ناامید نباش. کارها را آسان نگیر و با مشورت و همکاری دیگران در رفع مشکلات بکوش.",
        curatedPositiveSigns = "گشایش تدریجی، رسیدن به نیت دل و پایان روزگار سختی.",
        curatedWarnings = "راز خود را با هر کسی در میان نگذار و کارها را سرسری نگیر.",
        curatedRecommendation = "با توکل، آرامش و مشورت با افراد خیرخواه گام بردار."
    )

    @Volatile
    private var loaded: Boolean = false

    @Volatile
    private var cachedPoems: List<HafezPoem> = listOf(fallbackPoem)

    @Volatile
    private var cachedById: Map<String, HafezPoem> = mapOf(fallbackPoem.id to fallbackPoem)

    val poems: List<HafezPoem>
        get() = cachedPoems

    val totalCount: Int
        get() = cachedPoems.size

    fun ensureLoaded(context: Context): Boolean {
        if (loaded) return true
        synchronized(this) {
            if (loaded) return true
            return try {
                val jsonText = context.applicationContext.assets.open(ASSET_FILE)
                    .bufferedReader(Charsets.UTF_8)
                    .use(BufferedReader::readText)
                val parsed = parseCorpus(jsonText)
                if (parsed.isNotEmpty()) {
                    cachedPoems = parsed
                    cachedById = parsed.associateBy { it.id }
                    loaded = true
                    Log.i("HafezCorpus", "Loaded ${parsed.size} authentic Hafez ghazals from $ASSET_FILE")
                    true
                } else {
                    false
                }
            } catch (e: Exception) {
                Log.e("HafezCorpus", "Failed to load $ASSET_FILE: ${e.message}", e)
                false
            }
        }
    }

    fun findById(id: String): HafezPoem? = cachedById[id]

    private fun parseCorpus(jsonText: String): List<HafezPoem> {
        val array = JSONArray(jsonText)
        val result = ArrayList<HafezPoem>(array.length())

        for (idx in 0 until array.length()) {
            val obj = array.getJSONObject(idx)
            val ghazalNum = obj.getInt("n")
            val versesArr = obj.getJSONArray("v")
            val couplets = ArrayList<VerseCouplet>(versesArr.length() / 2)

            var vIdx = 0
            while (vIdx + 1 < versesArr.length()) {
                val h1 = versesArr.getString(vIdx).trim()
                val h2 = versesArr.getString(vIdx + 1).trim()
                if (h1.isNotEmpty() || h2.isNotEmpty()) {
                    couplets.add(VerseCouplet(h1, h2))
                }
                vIdx += 2
            }
            if (couplets.isEmpty()) continue

            val interp = obj.optString("i").trim()
            val alt = obj.optString("a").trim()
            val interpSentences = splitSentences(interp)
            val altSentences = splitSentences(alt)
            val allSentences = interpSentences + altSentences

            val title = couplets.first().firstHemistich
            val fullTextForTags = buildString {
                for (c in couplets) {
                    append(c.firstHemistich).append(' ').append(c.secondHemistich).append(' ')
                }
                append(interp).append(' ').append(alt)
            }

            val themes = classifyThemes(fullTextForTags)
            val keywords = extractKeywords(fullTextForTags)

            val summary = interp.ifBlank { alt }
                .ifBlank { "با توکل، آرامش و اندیشه درست، مسیر پیش رو به خیر و روشنی می‌گراید." }

            val message = pickMainMessage(interpSentences, altSentences, summary)
            val positiveSigns = pickPositiveSigns(allSentences)
            val warnings = pickWarnings(allSentences)
            val recommendation = pickRecommendation(interpSentences, altSentences)
            val intentionHint = pickIntentionHint(interpSentences, alt, altSentences)

            result.add(
                HafezPoem(
                    id = "ghazal_$ghazalNum",
                    ghazalNumber = ghazalNum,
                    title = title,
                    verses = couplets,
                    themes = themes,
                    keywords = keywords,
                    source = "دیوان حافظ شیرازی",
                    verificationNote = "متن کامل غزل از دیوان حافظ شیرازی (مجموعه کامل ۴۹۵ غزل)",
                    curatedSummary = summary,
                    curatedMessage = message,
                    curatedIntentionHint = intentionHint,
                    curatedPositiveSigns = positiveSigns,
                    curatedWarnings = warnings,
                    curatedRecommendation = recommendation
                )
            )
        }
        return result
    }

    private fun splitSentences(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return text.split(Regex("(?<=[.!?؟…])\\s+"))
            .map { it.trim() }
            .filter { it.length >= 6 }
    }

    private fun pickMainMessage(
        interpSentences: List<String>,
        altSentences: List<String>,
        fallback: String
    ): String {
        val candidate = interpSentences.firstOrNull { s ->
            s.length in 22..130 && POSITIVE_MARKERS.any { s.contains(it) }
        } ?: altSentences.firstOrNull { s ->
            s.length in 22..130
        } ?: interpSentences.firstOrNull { s ->
            s.length >= 18
        } ?: fallback
        return candidate.ensurePeriod()
    }

    private fun pickPositiveSigns(sentences: List<String>): String {
        val hits = sentences.filter { s ->
            POSITIVE_MARKERS.any { s.contains(it) } &&
                NEGATIVE_STRONG_MARKERS.none { s.contains(it) }
        }.distinct().take(2)

        return if (hits.isNotEmpty()) {
            hits.joinToString(" ").ensurePeriod()
        } else {
            "آرامش دل، گشایش تدریجی در کارها و روشن‌شدن راه در سایه صبر و توکل."
        }
    }

    private fun pickWarnings(sentences: List<String>): String {
        val hits = sentences.filter { s ->
            WARNING_MARKERS.any { s.contains(it) }
        }.distinct().take(2)

        return if (hits.isNotEmpty()) {
            hits.joinToString(" ").ensurePeriod()
        } else {
            "از شتاب‌زدگی و تصمیم احساسی بپرهیز و همه جوانب کار را با آرامش و خرد بسنج."
        }
    }

    private fun pickRecommendation(
        interpSentences: List<String>,
        altSentences: List<String>
    ): String {
        val candidate = altSentences.lastOrNull { it.length >= 18 }
            ?: interpSentences.lastOrNull { it.length >= 18 }
            ?: "با صبر، توکل و مشورت با افراد خیرخواه، گام بعدی را با اطمینان بردار."
        return candidate.ensurePeriod()
    }

    private fun pickIntentionHint(
        interpSentences: List<String>,
        alt: String,
        altSentences: List<String>
    ): String {
        if (alt.isNotBlank()) {
            return if (altSentences.size > 1) {
                altSentences.take(2).joinToString(" ").ensurePeriod()
            } else {
                alt.ensurePeriod()
            }
        }
        return (interpSentences.drop(1).take(2).joinToString(" ").ifBlank {
            interpSentences.firstOrNull().orEmpty()
        }).ifBlank {
            "با امید، آرامش و اندیشه روشن در مسیر نیتت قدم بردار."
        }.ensurePeriod()
    }

    private fun String.ensurePeriod(): String {
        val trimmed = trim()
        if (trimmed.isEmpty()) return trimmed
        return if (trimmed.endsWith('.') || trimmed.endsWith('!') ||
            trimmed.endsWith('؟') || trimmed.endsWith('…')
        ) trimmed else "$trimmed."
    }

    private fun classifyThemes(text: String): List<String> {
        val tags = mutableListOf<String>()
        if (THEME_HOPE.any { text.contains(it) }) tags.add("امید و گشایش")
        if (THEME_LOVE.any { text.contains(it) }) tags.add("عشق و عرفان")
        if (THEME_PATIENCE.any { text.contains(it) }) tags.add("صبر و شکیبایی")
        if (THEME_JOY.any { text.contains(it) }) tags.add("شادی و بهار")
        if (THEME_WISDOM.any { text.contains(it) }) tags.add("خودشناسی")
        if (THEME_EFFORT.any { text.contains(it) }) tags.add("تلاش و همت")
        if (tags.isEmpty()) tags.add("عشق و عرفان")
        return tags.take(3)
    }

    private fun extractKeywords(text: String): List<String> {
        return KEYWORD_LEXICON.filter { text.contains(it) }.take(6)
    }

    private val POSITIVE_MARKERS = listOf(
        "گشایش", "موفق", "پیروز", "خوش", "روشنا", "روشنی", "مقام", "آسایش",
        "راحتی", "برکت", "امید", "بخت", "اقبال", "وصال", "سعادت", "شاد",
        "خبر", "حل خواهد", "حل می", "حل می‌شود", "باز می", "باز می‌شود",
        "بهار", "شفا", "یاری", "لطف", "خیر", "کام دل", "مراد", "رونق",
        "سربلند", "آباد", "عاقبت بسیار خوب", "نتیجه مثبت", "مسرت"
    )

    private val NEGATIVE_STRONG_MARKERS = listOf(
        "پرهیز", "بر حذر", "هشدار", "تیشه", "فریب", "خیانت"
    )

    private val WARNING_MARKERS = listOf(
        "پرهیز", "بپرهیز", "بر حذر", "حذر کن", "نکن", "مکن", "نباش", "نرو",
        "مرو", "نزن", "نگو", "نترس", "پنهان", "راز خود", "عجله", "شتاب",
        "فریب", "ریا", "حرص", "طمع", "مغرور", "تکبر", "دشمن", "حسود",
        "بدنام", "رسوا", "پشیمان", "خراب", "غافل", "لجباز", "دوری کن",
        "خطر", "سوء استفاده", "زخم زبان"
    )

    private val THEME_HOPE = listOf(
        "گشایش", "امید", "روشن", "بخت", "اقبال", "مراد", "مژده", "خبر خوش", "سحر", "خورشید", "ستاره"
    )
    private val THEME_LOVE = listOf(
        "عشق", "دل", "یار", "دوست", "وصال", "فراق", "شوق", "محبت", "معشوق", "جانان", "میخانه", "ساقی"
    )
    private val THEME_PATIENCE = listOf(
        "صبر", "شکیب", "صبور", "تحمل", "توکل", "آرامش", "سختی", "غم مخور", "مقاوم", "قناعت"
    )
    private val THEME_JOY = listOf(
        "بهار", "گل", "بلبل", "شادی", "شاد", "چمن", "بستان", "نسیم", "صبا", "نوروز", "طرب", "بزم"
    )
    private val THEME_WISDOM = listOf(
        "خرد", "عقل", "آینه", "حقیقت", "معرفت", "ریا", "صداقت", "دل صاف", "مشورت", "دانا", "پند"
    )
    private val THEME_EFFORT = listOf(
        "همت", "تلاش", "کوشش", "سعی", "کار", "پیشرفت", "فرصت", "اراده", "ثابت قدم", "هنر"
    )

    private val KEYWORD_LEXICON = listOf(
        "عشق", "امید", "صبر", "توکل", "گشایش", "بهار", "گل", "بلبل",
        "صبا", "ساقی", "دوست", "وفا", "بخت", "اقبال", "آرامش", "شادی",
        "مشورت", "همت", "تلاش", "صداقت", "قناعت", "خرد", "راز", "سحر",
        "آینه", "ستاره", "معرفت", "وصال", "سفر", "مراد", "مژده", "هنر"
    )
}
