package com.example.domain.model

import com.example.domain.arabic.ArabicTextAnalyzer
import kotlin.math.min

enum class BalloonCategory(
    val labelAr: String,
    val descriptionAr: String,
) {
    ALL("الْكُلُّ (مُخْتَلَطٌ)", "كَلِمَاتٌ مُتَنَوِّعَةٌ مِنَ الْمُثَنَّى وَالشَّدَّةِ وَالتَّنْوِينِ"),
    DUAL_FORM("كَلِمَاتُ الْمُثَنَّى", "تَرْكِيزٌ عَلَى (ـَانِ) وَ(ـَيْنِ) مِثْلُ كُرْسِيَّانِ وَصَدِيقَيْنِ"),
    SHADDAH_TANWEEN("الشَّدَّةُ وَالتَّنْوِينُ", "تَدْرِيبٌ عَلَى التَّضْعِيفِ وَالتَّنْوِينِ بِالْفَتْحِ وَالضَّمِّ وَالْكَسْرِ"),
    CHALLENGE_WORDS("مُفْرَدَاتُ التَّحَدِّي", "كَلِمَاتٌ شَائِعَةٌ فِي قِصَصِ تَحَدِّي الْقِرَاءَةِ"),
}

enum class BalloonDifficulty(
    val labelAr: String,
    val additionalBalloons: Int,
    val spawnIntervalAdjustmentMillis: Long,
) {
    RELAXED("سَهْلٌ", -1, -450L),
    BALANCED("مُتَوَازِنٌ", 0, 0L),
    CHALLENGE("تَحَدٍّ", 1, 250L),
}

enum class BalloonFontStyle(val labelAr: String) {
    AMIRI("أَمِيرِيّ"),
    SYSTEM("الْخَطُّ الْوَاضِحُ"),
}

enum class BalloonSpeed(
    val labelAr: String,
    val emoji: String,
    val minSpeedPerSec: Float,
    val maxSpeedPerSec: Float,
    val spawnIntervalMillis: Long,
    val maxConcurrent: Int,
) {
    SLOW("بَطِيءٌ", "🐢", 0.085f, 0.115f, 2200L, 3),
    MEDIUM("مُتَوَسِّطٌ", "🐇", 0.125f, 0.165f, 1650L, 4),
    FAST("سَرِيعٌ", "⚡", 0.175f, 0.225f, 1250L, 5),
}

enum class BalloonDuration(
    val seconds: Int,
    val labelAr: String,
) {
    THIRTY_SECONDS(30, "٣٠ ثَانِيَةً"),
    ONE_MINUTE(60, "دَقِيقَةٌ (٦٠ ث)"),
    TWO_MINUTES(120, "دَقِيقَتَانِ (١٢٠ ث)"),
}

enum class BalloonColorStyle {
    ROYAL_BLUE,
    EMERALD,
    WARM_AMBER,
    PLUM,
    TEAL,
    CORAL,
}

data class BalloonWordEntry(
    val vocalizedWord: String,
    val normalizedWord: String,
    val category: BalloonCategory,
    val isDualForm: Boolean,
    val difficulty: StoryDifficulty = StoryDifficulty.INTERMEDIATE,
)

data class ActiveBalloon(
    val id: Long,
    val word: BalloonWordEntry,
    val xFraction: Float, // 0.08f .. 0.92f horizontal center
    val yFraction: Float, // 1.05f (bottom) -> -0.20f (top)
    val speedPerSec: Float,
    val swayPhase: Float,
    val colorStyle: BalloonColorStyle,
    val isPopped: Boolean = false,
    val poppedAtMillis: Long = 0L,
)

data class BalloonRoundSummary(
    val category: BalloonCategory,
    val speed: BalloonSpeed,
    val durationSeconds: Int,
    val elapsedSeconds: Int,
    val poppedWordsCount: Int,
    val missedWordsCount: Int,
    val wordsPerMinute: Int,
    val accuracyPercent: Int,
    val pointsEarned: Int,
    val poppedWords: List<String>,
    val missedWords: List<String>,
)

object WordBalloonBank {

    private fun entry(word: String, category: BalloonCategory): BalloonWordEntry {
        val normalized = ArabicTextAnalyzer.normalizeWord(word)
        return BalloonWordEntry(
            vocalizedWord = word,
            normalizedWord = normalized,
            category = category,
            isDualForm = ArabicTextAnalyzer.detectDualForm(word, normalized),
            difficulty = when {
                category == BalloonCategory.CHALLENGE_WORDS -> StoryDifficulty.ADVANCED
                normalized.length <= 6 -> StoryDifficulty.BEGINNER
                normalized.length <= 8 -> StoryDifficulty.INTERMEDIATE
                else -> StoryDifficulty.ADVANCED
            },
        )
    }

    val allWords: List<BalloonWordEntry> by lazy {
        listOf(
            // المثنى (20 كلمة)
            "كُرْسِيَّانِ", "كُرْسِيَّيْنِ", "صَدِيقَانِ", "صَدِيقَيْنِ",
            "مُتَحَابَّانِ", "مُتَحَابَّيْنِ", "كِتَابَانِ", "كِتَابَيْنِ",
            "قَلَمَانِ", "قَلَمَيْنِ", "شَجَرَتَانِ", "شَجَرَتَيْنِ",
            "نَهْرَانِ", "نَهْرَيْنِ", "عُصْفُورَانِ", "طَالِبَتَانِ",
            "دَفْتَرَيْنِ", "كَأْسَيْنِ", "نَافِذَتَيْنِ", "بَطَلَانِ",
        ).map { entry(it, BalloonCategory.DUAL_FORM) } +
            listOf(
                // الشدة والتنوين (22 كلمة)
                "تُفَّاحًا", "مُعَلِّمٌ", "سَعِيدًا", "نَشِيطَةٍ",
                "جَمِيلًا", "مُتَعَاوِنٌ", "عَسَلًا", "شَمْسًا",
                "قَمَرٌ", "صَبَاحًا", "كَبِيرَةً", "مُلَوَّنَةٍ",
                "رَائِعٌ", "مُثْمِرَةً", "صَافِيًا", "نَقِيًّا",
                "مُتَفَوِّقًا", "مُبْدِعٌ", "شُكْرًا", "مَرْحَبًا",
                "رَسَّامٌ", "بُنَيَّتِي",
            ).map { entry(it, BalloonCategory.SHADDAH_TANWEEN) } +
            listOf(
                // مفردات التحدي (21 كلمة)
                "حَدِيقَةٌ", "مَكْتَبَةٌ", "فَرَاشَةٌ", "غَيْمَةٌ",
                "مُسَابَقَةٌ", "أَمَانَةٌ", "تَعَاوُنٌ",
                "حِكْمَةٌ", "شَجَاعَةٌ", "نَظَافَةٌ", "طَبِيعَةٌ",
                "عُصْفُورٌ", "مَدْرَسَةٌ", "تِلْمِيذٌ", "شَهَادَةٌ",
                "جَائِزَةٌ", "إِبْدَاعٌ", "مَعْرِفَةٌ", "مُسْتَقْبَلٌ",
                "بُسْتَانٌ", "سَعَادَةٌ",
                // مفردات متقدمة ذات قيمة لغوية وتربوية
                "مُثَابَرَةٌ", "مَسْؤُولِيَّةٌ", "اسْتِكْشَافٌ", "مُبَادَرَةٌ",
                "مُتَفَائِلٌ", "مُتَخَصِّصٌ", "مُتَطَوِّعٌ", "تَجْرِبَةٌ",
                "اِحْتِرَامٌ", "مَوْهِبَةٌ", "تَفَاصِيلُ", "مُتَوَازِنٌ",
                "اسْتِقْلَالٌ", "مُتَأَلِّقٌ", "مُسْتَشْفًى",
            ).map { entry(it, BalloonCategory.CHALLENGE_WORDS) }
    }

    fun wordsForCategory(
        category: BalloonCategory,
        level: StoryDifficulty = StoryDifficulty.ADVANCED,
    ): List<BalloonWordEntry> {
        val categoryWords = if (category == BalloonCategory.ALL) {
            allWords
        } else {
            allWords.filter { it.category == category }
        }
        val levelWords = when (level) {
            StoryDifficulty.BEGINNER -> categoryWords.filter { it.normalizedWord.length <= 6 }
            StoryDifficulty.INTERMEDIATE -> categoryWords.filter { it.normalizedWord.length <= 8 }
            StoryDifficulty.ADVANCED -> categoryWords
        }
        // A selected category should never become empty at a lower level.
        return levelWords.ifEmpty { categoryWords }
    }
}

object BalloonWordMatcher {

    /**
     * Checks whether a spoken Arabic word matches a balloon's vocalized target word.
     * - Enforces Dual-form ending accuracy (rejects reading صديق or صديقان for صديقين).
     * - Uses strict equality for <= 3 normalized characters, and >= 0.82 similarity otherwise.
     * - If spoken text contains vocalization, enforces exact vocalized match.
     */
    fun matches(balloonWord: BalloonWordEntry, rawSpokenToken: String): Boolean {
        val spokenClean = ArabicTextAnalyzer.stripPunctuationOnly(rawSpokenToken)
        val spokenNorm = ArabicTextAnalyzer.normalizeWord(rawSpokenToken)
        if (spokenNorm.isEmpty()) return false
        if (balloonWord.normalizedWord.lastOrNull() != spokenNorm.lastOrNull()) return false

        if (balloonWord.isDualForm && ArabicTextAnalyzer.isDualEndingMismatch(balloonWord.normalizedWord, spokenNorm)) {
            return false
        }

        if (ArabicTextAnalyzer.containsAnyDiacritics(spokenClean)) {
            return balloonWord.vocalizedWord == spokenClean
        }

        if (balloonWord.normalizedWord == spokenNorm) return true
        if (min(balloonWord.normalizedWord.length, spokenNorm.length) <= 3) return false

        return ArabicTextAnalyzer.levenshteinSimilarity(balloonWord.normalizedWord, spokenNorm) >= 0.82
    }

    /**
     * Finds the lowest (or earliest) unpopped balloon matching any spoken token in [spokenTokens].
     * Returns matched balloon IDs paired with the matching token index.
     */
    fun findMatches(
        activeBalloons: List<ActiveBalloon>,
        spokenTokens: List<String>,
    ): List<Long> {
        if (activeBalloons.isEmpty() || spokenTokens.isEmpty()) return emptyList()

        val unpopped = activeBalloons.filter { !it.isPopped }
        val matchedIds = mutableListOf<Long>()

        for (token in spokenTokens) {
            // Prefer matching the highest-risen (lowest yFraction) balloon first
            val candidate = unpopped
                .filter { it.id !in matchedIds }
                .sortedBy { it.yFraction }
                .firstOrNull { balloon -> matches(balloon.word, token) }
            if (candidate != null) {
                matchedIds.add(candidate.id)
            }
        }
        return matchedIds
    }
}
