package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.ErrorCategory
import com.example.domain.arabic.ArabicTextAnalyzer
import com.example.domain.model.ReadingAssessmentResult
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.CoralRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MintLight
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.theme.OnRedContainer
import com.example.ui.theme.SoftRedBg
import com.example.ui.theme.WarmAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssessmentReportSection(
    result: ReadingAssessmentResult,
    isPlayingRecording: Boolean,
    selectedAuditCategory: ErrorCategory,
    hasUnpersistedAuditChanges: Boolean,
    isResultSaved: Boolean,
    onToggleRecordingPlayback: () -> Unit,
    onSelectAuditCategory: (ErrorCategory) -> Unit,
    onSaveAuditedResult: () -> Unit,
    onSpeakWrongWord: (word: String, index: Int) -> Unit,
    onOpenWordTraining: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val wrongEvaluations = result.wordEvaluations.filter { !it.isCorrect }
    val minorTashkeelEvaluations = result.wordEvaluations.filter { it.isMinorError }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Celebration & Points Banner
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (result.accuracyPercent >= 80) MintLight else AmberContainer,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("assessment_report_card"),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_trophy_reward),
                            contentDescription = "كأس التقييم",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(16.dp)),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = when {
                                    result.wpm >= 60 && result.accuracyPercent >= 85 -> "مُذْهِلٌ يَا بَطَلَ الـ ٦٠ كَلِمَةً!"
                                    result.accuracyPercent >= 80 -> "قِرَاءَةٌ مُمْتَازَةٌ وَمُتْقَنَةٌ!"
                                    result.accuracyPercent >= 55 -> "أَحْسَنْتَ! تَدَرَّبْ عَلَى الْكَلِمَاتِ الْحَمْرَاءِ"
                                    else -> "بِدَايَةٌ طَيِّبَةٌ — كَرِّرِ الْمُحَاوَلَةَ وَسَتَتَقَدَّمُ!"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = if (result.accuracyPercent >= 80) OnMintContainer else OnAmberContainer,
                            )
                            Text(
                                text = "+${result.pointsEarned} نُقْطَةً مُكْتَسَبَةً (${result.analyzerSource})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row {
                        for (i in 1..3) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (i <= result.starsEarned) WarmAmber else Color.Gray.copy(alpha = 0.35f),
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }

                if (result.improvedOverPrevious) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldGreen,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TrendingUp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "مُبَارَكٌ! تَحَسَّنَ مُسْتَوَاكَ عَنِ الْمُحَاوَلَةِ السَّابِقَةِ (+${result.improvementBonus} مُكَافَأَةُ تَحَسُّنٍ!)",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                            )
                        }
                    }
                }

                if (result.unlockedBadges.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        result.unlockedBadges.forEach { badge ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.5.dp, WarmAmber),
                            ) {
                                Text(
                                    text = "${badge.emoji} وِسَامٌ جَدِيدٌ: ${badge.titleAr}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OnAmberContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4 Metrics Grid: WPM, Correct, Wrong, Accuracy
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile(
                label = "كَلِمَة/دَقِيقَة",
                value = "${result.wpm}",
                sub = if (result.wpm >= 60) "حَقَّقْتَ ٦٠+ ⚡" else "الْهَدَفُ ٦٠",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                valueColor = BrightBlue,
                modifier = Modifier
                    .weight(1f)
                    .testTag("metric_wpm"),
            )
            StatTile(
                label = "صَحِيحَةٌ ✅",
                value = "${result.correctWordsCount}",
                sub = "مِنْ ${result.evaluatedWordCount}",
                containerColor = MintLight,
                valueColor = EmeraldGreen,
                modifier = Modifier
                    .weight(1f)
                    .testTag("metric_correct"),
            )
            StatTile(
                label = "خَاطِئَةٌ ❌",
                value = "${result.wrongWordsCount}",
                sub = "بِالْأَحْمَرِ",
                containerColor = SoftRedBg,
                valueColor = CoralRed,
                modifier = Modifier
                    .weight(1f)
                    .testTag("metric_wrong"),
            )
            StatTile(
                label = "الدِّقَّةُ",
                value = "${result.accuracyPercent}%",
                sub = "${result.elapsedSeconds} ث",
                containerColor = AmberContainer,
                valueColor = OnAmberContainer,
                modifier = Modifier
                    .weight(1f)
                    .testTag("metric_accuracy"),
            )
        }

        // Audio Recording Playback (when recording file exists)
        if (result.recordingFilePath != null) {
            OutlinedButton(
                onClick = onToggleRecordingPlayback,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("play_recording_btn"),
            ) {
                Icon(
                    imageVector = if (isPlayingRecording) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (isPlayingRecording) "إِيقَافُ التَّسْجِيلِ الصَّوْتِيِّ" else "اسْتَمِعْ إِلَى تَسْجِيلِكَ لِلتَّأَكُّدِ مِنَ التَّشْكِيلِ",
                )
            }
        }

        // Post-Reading Single-Harakah Audit Helper
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "مُرَاجَعَةُ التَّشْكِيلِ (مُلَاحَظَةٌ بَسِيطَةٌ لَا تَعْنِي خَطَأً فِي حُرُوفِ الْكَلِمَةِ)",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "اضْغَطْ عَلَى الْكَلِمَةِ الَّتِي قُرِئَتْ بِحُرُوفِهَا صَحِيحَةً مَعَ وُجُودِ خَلَلٍ فِي الْحَرَكَاتِ أَوِ الشَّدَّةِ أَوِ التَّنْوِينِ، وَسَتُسَجَّلُ كَمُلَاحَظَةٍ بَسِيطَةٍ لَا كَخَطَأٍ فِي قِرَاءَةِ الْكَلِمَةِ:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        ErrorCategory.HARAKAT,
                        ErrorCategory.SHADDAH,
                        ErrorCategory.TANWEEN,
                        ErrorCategory.DUAL_FORM,
                    ).forEach { cat ->
                        FilterChip(
                            selected = selectedAuditCategory == cat,
                            onClick = { onSelectAuditCategory(cat) },
                            label = { Text(cat.labelAr) },
                        )
                    }
                }
                if (hasUnpersistedAuditChanges) {
                    Button(
                        onClick = onSaveAuditedResult,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_audit_btn"),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حَفْظُ التَّقْيِيمِ الْمُعَدَّلِ")
                    }
                } else if (isResultSaved) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldGreen,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تَمَّ حَفْظُ النَّتِيجَةِ فِي سِجِلِّ الْأَدَاءِ الْمَحَلِّيِّ.",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldGreen,
                        )
                    }
                }
            }
        }

        // Detailed Linguistic Error Report
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "التَّقْرِيرُ التَّفْصِيلِيُّ لِلْأَخْطَاءِ اللُّغَوِيَّةِ",
                    style = MaterialTheme.typography.titleLarge,
                )

                if (wrongEvaluations.isEmpty() && minorTashkeelEvaluations.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MintLight,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "لَمْ تُرْصَدْ أَخْطَاءٌ فِي حُرُوفِ الْكَلِمَاتِ فِي هَذِهِ الْمُحَاوَلَةِ 🏆",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnMintContainer,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                } else {
                    // Category breakdown badges
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        result.errorCountsByCategory.forEach { (cat, count) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (cat in setOf(ErrorCategory.HARAKAT, ErrorCategory.SHADDAH, ErrorCategory.TANWEEN, ErrorCategory.MINOR_TASHKEEL)) AmberContainer else SoftRedBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (cat in setOf(ErrorCategory.HARAKAT, ErrorCategory.SHADDAH, ErrorCategory.TANWEEN, ErrorCategory.MINOR_TASHKEEL)) WarmAmber.copy(alpha = 0.55f) else CoralRed.copy(alpha = 0.4f),
                                ),
                            ) {
                                Text(
                                    text = "${cat.labelAr}: $count",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (cat in setOf(ErrorCategory.HARAKAT, ErrorCategory.SHADDAH, ErrorCategory.TANWEEN, ErrorCategory.MINOR_TASHKEEL)) OnAmberContainer else OnRedContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                    if (minorTashkeelEvaluations.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AmberContainer,
                            border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "مُلَاحَظَاتُ التَّشْكِيلِ الْبَسِيطَةُ: ${minorTashkeelEvaluations.size}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnAmberContainer,
                                )
                                Text(
                                    text = "قُرِئَتِ الْكَلِمَاتُ بِحُرُوفِهَا الصَّحِيحَةِ، وَتَبْقَى مُرَاجَعَةُ الْحَرَكَاتِ أَوِ الشَّدَّةِ أَوِ التَّنْوِينِ. لَا تُحْسَبُ هَذِهِ الْمُلَاحَظَاتُ كَأَخْطَاءٍ فِي قِرَاءَةِ الْكَلِمَةِ.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnAmberContainer,
                                )
                                minorTashkeelEvaluations.take(8).forEach { eval ->
                                    Text(
                                        text = "${eval.token.index1Based}. ${eval.token.rawWord} — ${eval.errorCategory?.labelAr.orEmpty()}",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        color = OnAmberContainer,
                                    )
                                }
                            }
                        }
                    }

                    if (wrongEvaluations.isNotEmpty()) {
                    // Wrong words practice buttons
                    Text(
                        text = "كَلِمَاتٌ تَحْتَاجُ تَرْكِيزًا وَتَدْرِيبًا (اضْغَطْ لِسَمَاعِ النُّطْقِ الصَّحِيحِ):",
                        style = MaterialTheme.typography.titleMedium,
                        color = CoralRed,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        wrongEvaluations.forEach { eval ->
                            Surface(
                                onClick = { onSpeakWrongWord(eval.token.rawWord, eval.token.index1Based) },
                                shape = RoundedCornerShape(14.dp),
                                color = SoftRedBg,
                                border = BorderStroke(1.5.dp, CoralRed),
                                modifier = Modifier.testTag("wrong_word_chip_${eval.token.index1Based}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "نطق الكلمة",
                                        tint = CoralRed,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "(${eval.token.index1Based}) ${eval.token.rawWord}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OnRedContainer,
                                    )
                                }
                            }
                        }
                    }

                    // Actionable coaching tips for up to 5 errors
                    wrongEvaluations.take(5).forEach { eval ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "• الكلمة #${eval.token.index1Based} (${eval.token.rawWord}) — ${eval.errorCategory?.labelAr.orEmpty()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OnRedContainer,
                                )
                                Text(
                                    text = eval.correctionTipAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onOpenWordTraining,
                        modifier = Modifier.fillMaxWidth().testTag("assessment_open_word_training"),
                        colors = ButtonDefaults.buttonColors(containerColor = BrightBlue),
                    ) {
                        Text("اِنْتَقِلْ إِلَى تَدْرِيبِ الْكَلِمَاتِ الَّتِي أَخْطَأْتَ فِيهَا")
                    }
                    }
                }
                if (!ArabicTextAnalyzer.containsAnyDiacritics(result.spokenTranscript)) {
                    Text(
                        text = "تنبيه دقة التقييم: التعرف الصوتي الآلي لا ينقل الحركات القصيرة غالباً؛ لذلك يقيس هذا التقرير صحة حروف الكلمة وترتيبها، ولا يجزم بصحة كل حركة إلا عند المراجعة اليدوية أو توفر نص منطوق مشكول.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    sub: String,
    containerColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
