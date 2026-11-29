package com.example.domain.model

enum class StoryDifficulty(val labelAr: String, val levelNumber: Int) {
    BEGINNER("المُسْتَوَى ١: مُبْتَدِئ", 1),
    INTERMEDIATE("المُسْتَوَى ٢: مُتَوَسِّط (٦٠+ كَلِمَة)", 2),
    ADVANCED("المُسْتَوَى ٣: مُتَقَدِّم", 3),
}

enum class StoryLength(val labelAr: String) {
    SHORT("قِصَّة قَصِيرَة"),
    LONG("قِصَّة طَوِيلَة"),
}

enum class StoryFocus(val labelAr: String, val badgeEmoji: String) {
    DUAL_FORM("تَدْرِيبُ الْمُثَنَّى", "🤝"),
    SHADDAH_TANWEEN("الشَّدَّةُ وَالتَّنْوِينُ", "✨"),
    GENERAL_FLUENCY("الطَّلَاقَةُ وَالْحَرَكَاتُ", "📖"),
    CHALLENGE_PREP("تَحَدِّي الْقِرَاءَةِ", "🏆"),
}

enum class CompetitionDuration(val seconds: Int, val labelAr: String, val targetWordsHint: String) {
    ONE_MINUTE(60, "دَقِيقَةٌ وَاحِدَةٌ", "الْهَدَفُ: ٦٠ كَلِمَةً فِي الدَّقِيقَةِ"),
    TWO_MINUTES(120, "دَقِيقَتَانِ", "الْهَدَفُ: ١٢٠ كَلِمَةً فِي دَقِيقَتَيْنِ"),
    THREE_MINUTES(180, "٣ دَقَائِقَ", "قِرَاءَةُ الْقِصَصِ الطَّوِيلَةِ بِإِتْقَانٍ"),
    FREE_PRACTICE(0, "تَدْرِيبٌ حُرٌّ", "بِدُونِ مُؤَقِّتٍ — تَرْكِيزٌ عَلَى التَّشْكِيلِ"),
}

data class StoryToken(
    val index1Based: Int,
    val rawWord: String,
    val normalizedWord: String,
    val isDualForm: Boolean,
    val hasShaddah: Boolean,
    val hasTanween: Boolean,
    val hasHarakat: Boolean,
) {
    val linguisticTags: List<String>
        get() = buildList {
            if (isDualForm) add("مُثَنَّى")
            if (hasShaddah) add("شَدَّة")
            if (hasTanween) add("تَنْوِين")
        }
}

data class Story(
    val id: Int,
    val title: String,
    val emoji: String,
    val difficulty: StoryDifficulty,
    val length: StoryLength,
    val focus: StoryFocus,
    val moral: String,
    val vocalizedText: String,
    val tokens: List<StoryToken>,
) {
    val wordCount: Int get() = tokens.size
    val dualWordsCount: Int get() = tokens.count { it.isDualForm }
    val shaddahWordsCount: Int get() = tokens.count { it.hasShaddah }
    val tanweenWordsCount: Int get() = tokens.count { it.hasTanween }
}
