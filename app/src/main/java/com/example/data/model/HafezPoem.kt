package com.example.data.model

data class VerseCouplet(
    val firstHemistich: String,
    val secondHemistich: String
) {
    val fullLine: String get() = "$firstHemistich / $secondHemistich"
}

data class HafezPoem(
    val id: String,
    val ghazalNumber: Int,
    val title: String,
    val verses: List<VerseCouplet>,
    val themes: List<String>,
    val keywords: List<String>,
    val source: String = "دیوان حافظ (تصحیح قزوینی و غنی)",
    val verificationNote: String = "متن کامل غزل از دیوان حافظ شیرازی (مجموعه کامل ۴۹۵ غزل)",
    val curatedSummary: String,
    val curatedMessage: String,
    val curatedIntentionHint: String,
    val curatedPositiveSigns: String,
    val curatedWarnings: String,
    val curatedRecommendation: String
) {
    val firstVerse: String
        get() = verses.firstOrNull()?.firstHemistich.orEmpty()

    val fullPlainText: String
        get() = verses.joinToString("\n") { "${it.firstHemistich}\n${it.secondHemistich}" }
}
