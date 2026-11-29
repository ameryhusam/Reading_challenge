package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.data.local.ReadingSessionEntity
import com.example.data.local.StudentProfileEntity
import com.example.domain.model.BadgesCatalog
import com.example.domain.model.ErrorCategory
import com.example.domain.model.StudentRankHelper
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.CoralRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MintLight
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftRedBg
import com.example.ui.theme.WarmAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressRewardsScreen(
    activeStudent: StudentProfileEntity?,
    sessions: List<ReadingSessionEntity>,
    errorBreakdown: Map<ErrorCategory, Int>,
    unlockedBadgeIds: Set<String>,
    modifier: Modifier = Modifier,
) {
    val points = activeStudent?.totalPoints ?: 0
    val (rankTitle, rankEmoji) = StudentRankHelper.rankTitleForPoints(points)
    val avgAccuracy = if (sessions.isEmpty()) 0 else sessions.map { it.accuracyPercent }.average().toInt()
    val maxErrorCount = (errorBreakdown.values.maxOrNull() ?: 1).coerceAtLeast(1)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("progress_rewards_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Student Rank & Trophy Summary
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = RoyalBlue),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_trophy_reward),
                        contentDescription = "إنجازات الطالب",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(18.dp)),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activeStudent?.avatarEmoji ?: "🦁"} ${activeStudent?.name ?: ""}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                        )
                        Text(
                            text = "$rankEmoji $rankTitle",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmAmber,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "$points نُقْطَةً • ${activeStudent?.totalStars ?: 0} نَجْمَةً • أَعْلَى سُرْعَةٍ ${activeStudent?.bestWpm ?: 0} ك/د",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                }
            }
        }

        // Quick Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SummaryBox(
                    value = "${sessions.size}",
                    label = "مُحَاوَلَةً",
                    color = MaterialTheme.colorScheme.primaryContainer,
                    textColor = BrightBlue,
                    modifier = Modifier.weight(1f),
                )
                SummaryBox(
                    value = "${activeStudent?.bestWpm ?: 0}",
                    label = "أَفْضَلُ WPM",
                    color = AmberContainer,
                    textColor = OnAmberContainer,
                    modifier = Modifier.weight(1f),
                )
                SummaryBox(
                    value = "$avgAccuracy%",
                    label = "مُتَوَسِّطُ الدِّقَّةِ",
                    color = MintLight,
                    textColor = OnMintContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Linguistic Error Focus Section
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "خَرِيطَةُ التَّرْكِيزِ اللُّغَوِيِّ (لِتَحْسِينِ الْأَدَاءِ)",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    if (errorBreakdown.isEmpty()) {
                        Text(
                            text = "أَكْمِلْ أَوَّلَ تَحَدٍّ لِرُؤْيَةِ نِقَاطِ التَّرْكِيزِ فِي الْمُثَنَّى وَالشَّدَّةِ وَالتَّنْوِينِ وَالْحَرَكَاتِ.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        ErrorCategory.entries.forEach { cat ->
                            val count = errorBreakdown[cat] ?: 0
                            val isMinorCategory = cat in setOf(
                                ErrorCategory.HARAKAT,
                                ErrorCategory.SHADDAH,
                                ErrorCategory.TANWEEN,
                                ErrorCategory.MINOR_TASHKEEL,
                            )
                            val indicatorColor = when {
                                count == 0 -> EmeraldGreen
                                isMinorCategory -> WarmAmber
                                else -> CoralRed
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(cat.labelAr, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = if (isMinorCategory) "$count مُلَاحَظَة" else "$count خَطَأ",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = indicatorColor,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { count.toFloat() / maxErrorCount.toFloat() },
                                    color = indicatorColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Virtual Badges Showcase
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "أَوْسِمَةُ الْأَبْطَالِ (${unlockedBadgeIds.size} / ${BadgesCatalog.ALL_BADGES.size})",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BadgesCatalog.ALL_BADGES.forEach { badge ->
                            val unlocked = badge.id in unlockedBadgeIds
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (unlocked) AmberContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = if (unlocked) BorderStroke(1.5.dp, WarmAmber) else null,
                                modifier = Modifier.fillMaxWidth(0.47f),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = if (unlocked) badge.emoji else "🔒",
                                        fontSize = 28.sp,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = badge.titleAr,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (unlocked) OnAmberContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = badge.descriptionAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Session History Header
        item {
            Text(
                text = "سِجِلُّ الْأَدَاءِ وَالسُّرْعَةِ (WPM)",
                style = MaterialTheme.typography.titleLarge,
            )
        }

        if (sessions.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "لَمْ تَبْدَأْ أَيَّ مُسَابَقَةٍ بَعْدُ — اخْتَرْ قِصَّةً وَابْدَأْ تَحَدِّيَ الدَّقِيقَةِ!",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(sessions, key = { it.id }) { session ->
                SessionHistoryRow(session = session)
            }
        }
    }
}

@Composable
private fun SummaryBox(
    value: String,
    label: String,
    color: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = color,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = textColor)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = textColor)
        }
    }
}

@Composable
private fun SessionHistoryRow(session: ReadingSessionEntity) {
    val dateStr = SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date(session.timestamp))
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(session.storyTitle, style = MaterialTheme.typography.titleMedium)
                    if (session.improvedOverPrevious) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.TrendingUp,
                            contentDescription = "تحسن",
                            tint = EmeraldGreen,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    text = "صَحِيحَةٌ: ${session.correctWords} • خَاطِئَةٌ: ${session.wrongWords} • دِقَّةٌ ${session.accuracyPercent}% • $dateStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (session.wpm >= 60) MintLight else AmberContainer,
                ) {
                    Text(
                        text = "${session.wpm} ك/د",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (session.wpm >= 60) OnMintContainer else OnAmberContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = "+${session.pointsEarned} نُقْطَةً",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightBlue,
                )
            }
        }
    }
}
