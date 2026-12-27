package com.example.data.model

enum class IntentionCategory(
    val id: String,
    val labelFa: String,
    val descriptionFa: String
) {
    LOVE("love", "عشق و احساس", "پیرامون محبت، دلبستگی و پیوند قلب‌ها"),
    MARRIAGE("marriage", "ازدواج", "درباره همسفر زندگی، آرامش و همدلی"),
    CAREER("career", "کار و موفقیت", "برای پیشرفت شغلی، تلاش و جایگاه"),
    WEALTH("wealth", "ثروت", "در مورد برکت، رزق، برنامه‌ریزی و فراوانی"),
    FAMILY("family", "خانواده", "پیرامون آرامش خانه، صلح و پیوند خویشاوندی"),
    FUTURE("future", "آینده", "برای روشن‌شدن افق پیش رو و امید به فردا"),
    DECISION("decision", "تصمیم‌گیری", "در هنگام انتخاب، تردید و یافتن راه درست"),
    OPEN("open", "نیت آزاد", "هر رازی که اکنون در دل داری");

    companion object {
        fun fromId(id: String): IntentionCategory =
            entries.firstOrNull { it.id == id } ?: OPEN
    }
}
