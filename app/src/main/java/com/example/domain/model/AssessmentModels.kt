package com.example.domain.model

enum class AssessmentAccuracyMode(val labelAr: String) {
    HIGH("دِقَّةٌ عَالِيَةٌ"),
    BASE_WORDS_ONLY("تَقْيِيمُ الْكَلِمَةِ دُونَ الْحَرَكَاتِ"),
}

enum class ErrorCategory(
    val labelAr: String,
    val guidanceAr: String,
) {
    DUAL_FORM(
        labelAr = "أَخْطَاءُ الْمُثَنَّى",
        guidanceAr = "انْتَبِهْ إِلَى نِهَايَةِ الْمُثَنَّى: (انِ) فِي الرَّفْعِ مِثْلُ كُرْسِيَّانِ، وَ(يْنِ) فِي النَّصْبِ وَالْجَرِّ مِثْلُ صَدِيقَيْنِ.",
    ),
    SHADDAH(
        labelAr = "مُلَاحَظَاتُ الشَّدَّةِ",
        guidanceAr = "الشَّدَّةُ تَعْنِي نُطْقَ الْحَرْفِ مَرَّتَيْنِ: سَاكِنًا ثُمَّ مُتَحَرِّكًا مِثْلُ (مُتَحَابَّيْنِ، تُفَّاحٌ).",
    ),
    TANWEEN(
        labelAr = "مُلَاحَظَاتُ التَّنْوِينِ",
        guidanceAr = "التَّنْوِينُ نُونٌ سَاكِنَةٌ تُنْطَقُ وَلَا تُكْتَبُ فِي آخِرِ الِاسْمِ (ـًا، ـٌ، ـٍ) مِثْلُ (عَسَلًا، سَعِيدًا).",
    ),
    HARAKAT(
        labelAr = "مُلَاحَظَاتُ الْحَرَكَاتِ",
        guidanceAr = "رَاجِعِ الْفَتْحَةَ وَالضَّمَّةَ وَالْكَسْرَةَ وَالسُّكُونَ؛ هَذِهِ مُلَاحَظَةٌ عَلَى التَّشْكِيلِ وَلَيْسَتْ خَطَأً فِي حُرُوفِ الْكَلِمَةِ.",
    ),
    WORD_READING(
        labelAr = "خَطَأٌ فِي قِرَاءَةِ الْكَلِمَةِ",
        guidanceAr = "أَعِدْ قِرَاءَةَ الْكَلِمَةِ كَمَا هِيَ فِي النَّصِّ، وَانْتَبِهْ إِلَى حُرُوفِهَا وَتَرْتِيبِهَا.",
    ),
    MINOR_TASHKEEL(
        labelAr = "مُلَاحَظَةٌ بَسِيطَةٌ فِي التَّشْكِيلِ",
        guidanceAr = "الْكَلِمَةُ قُرِئَتْ بِحُرُوفِهَا الصَّحِيحَةِ، وَلَكِنْ تَحْتَاجُ إِلَى مُرَاجَعَةِ حَرَكَةٍ أَوْ شَدَّةٍ أَوْ تَنْوِينٍ.",
    ),
    SKIPPED_OR_MISREAD(
        labelAr = "كَلِمَةٌ مَتْرُوكَةٌ أَوْ لَمْ تُلْتَقَطْ",
        guidanceAr = "تَتَبَّعِ الْكَلِمَاتِ بِالتَّرْتِيبِ، وَتَأَكَّدْ مِنْ قِرَاءَةِ كُلِّ كَلِمَةٍ.",
    ),
}

data class WordEvaluation(
    val token: StoryToken,
    val isCorrect: Boolean,
    val spokenWord: String? = null,
    val errorCategory: ErrorCategory? = null,
    val correctionTipAr: String = "",
    val isManuallyMarked: Boolean = false,
    val isMinorError: Boolean = false,
)

data class ReadingAssessmentResult(
    val storyId: Int,
    val storyTitle: String,
    val durationModeSeconds: Int,
    val elapsedSeconds: Int,
    val totalStoryWords: Int,
    val evaluatedWordCount: Int,
    val correctWordsCount: Int,
    val wrongWordsCount: Int,
    val wpm: Int,
    val accuracyPercent: Int,
    val pointsEarned: Int,
    val improvementBonus: Int,
    val speedBonus: Int,
    val starsEarned: Int,
    val improvedOverPrevious: Boolean,
    val unlockedBadges: List<RewardBadge>,
    val wordEvaluations: List<WordEvaluation>,
    val errorCountsByCategory: Map<ErrorCategory, Int>,
    val spokenTranscript: String,
    val recordingFilePath: String? = null,
    val analyzerSource: String,
)

data class RewardBadge(
    val id: String,
    val titleAr: String,
    val descriptionAr: String,
    val emoji: String,
)

object BadgesCatalog {
    val ALL_BADGES = listOf(
        RewardBadge(
            id = "speed_60_wpm",
            titleAr = "بَطَلُ الـ ٦٠ كَلِمَةً",
            descriptionAr = "قَرَأْتَ ٦٠ كَلِمَةً صَحِيحَةً فِي الدَّقِيقَةِ أَوْ أَكْثَرَ!",
            emoji = "⚡",
        ),
        RewardBadge(
            id = "dual_master",
            titleAr = "فَارِسُ الْمُثَنَّى",
            descriptionAr = "أَتْقَنْتَ قِصَّةَ الْمُثَنَّى بِدِقَّةِ ٨٥٪ فَأَكْثَرَ!",
            emoji = "🤝",
        ),
        RewardBadge(
            id = "shaddah_tanween_star",
            titleAr = "نَجْمُ الشَّدَّةِ وَالتَّنْوِينِ",
            descriptionAr = "تَفَوَّقْتَ فِي قِرَاءَةِ كَلِمَاتِ الشَّدَّةِ وَالتَّنْوِينِ!",
            emoji = "✨",
        ),
        RewardBadge(
            id = "improvement_leap",
            titleAr = "قَفْزَةُ التَّحَسُّنِ",
            descriptionAr = "حَسَّنْتَ سُرْعَتَكَ أَوْ دِقَّتَكَ مُقَارَنَةً بِمُحَاوَلَتِكَ السَّابِقَةِ!",
            emoji = "📈",
        ),
        RewardBadge(
            id = "perfect_tashkeel",
            titleAr = "إِتْقَانُ التَّشْكِيلِ",
            descriptionAr = "حَقَّقْتَ دِقَّةَ ١٠٠٪ فِي قِرَاءَةِ قِصَّةٍ مُشَكَّلَةٍ!",
            emoji = "👑",
        ),
        RewardBadge(
            id = "reading_streak_3",
            titleAr = "مُثَابِرُ التَّحَدِّي",
            descriptionAr = "أَتْمَمْتَ ٣ تَحَدِّيَاتِ قِرَاءَةٍ مُتَتَالِيَةٍ!",
            emoji = "🔥",
        ),
    )

    fun byId(id: String): RewardBadge? = ALL_BADGES.firstOrNull { it.id == id }
}

object StudentRankHelper {
    fun rankTitleForPoints(points: Int): Pair<String, String> = when {
        points >= 2000 -> "بَطَلُ تَحَدِّي الْقِرَاءَةِ" to "👑"
        points >= 1200 -> "فَارِسُ الْفَصَاحَةِ" to "🏆"
        points >= 700 -> "نَجْمُ التَّشْكِيلِ" to "🌟"
        points >= 300 -> "قَارِئٌ مُجْتَهِدٌ" to "🌟"
        else -> "قَارِئٌ نَاشِئٌ" to "🌱"
    }
}
