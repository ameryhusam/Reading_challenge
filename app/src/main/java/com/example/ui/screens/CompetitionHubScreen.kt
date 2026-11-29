package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.StudentProfileEntity
import com.example.domain.model.CompetitionDuration
import com.example.domain.model.Story
import com.example.domain.model.StoryFocus
import com.example.domain.model.StoryLength
import com.example.domain.model.StudentRankHelper
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MintLight
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.theme.PlumAccent
import com.example.ui.theme.PlumContainer
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.WarmAmber

@Composable
fun CompetitionHubScreen(
    activeStudent: StudentProfileEntity?,
    allStories: List<Story>,
    onStartChallenge: (storyId: Int, durationSeconds: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedDuration by remember { mutableStateOf(CompetitionDuration.ONE_MINUTE) }
    val dualStories = remember { allStories.filter { it.focus == StoryFocus.DUAL_FORM } }
    val shaddahStories = remember { allStories.filter { it.focus == StoryFocus.SHADDAH_TANWEEN } }
    val longStories = remember { allStories.filter { it.length == StoryLength.LONG } }
    val shortStories = remember { allStories.filter { it.length == StoryLength.SHORT } }

    val bestWpm = activeStudent?.bestWpm ?: 0
    val goalProgress = (bestWpm / 60f).coerceIn(0f, 1f)
    val (rankTitle, rankEmoji) = StudentRankHelper.rankTitleForPoints(activeStudent?.totalPoints ?: 0)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Competition Banner & 60 WPM Goal Gauge
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = RoyalBlue),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "سَاحَةُ مُسَابَقَةِ الْقِرَاءَةِ",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                            )
                            Text(
                                text = "$rankEmoji $rankTitle • ${activeStudent?.totalPoints ?: 0} نُقْطَةً",
                                style = MaterialTheme.typography.labelLarge,
                                color = WarmAmber,
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = WarmAmber,
                            modifier = Modifier.size(40.dp),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "هَدَفُ السُّرْعَةِ: ٦٠ كَلِمَةً صَحِيحَةً / دَقِيقَةً",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
                                Text(
                                    text = "$bestWpm / 60",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = WarmAmber,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { goalProgress },
                                color = WarmAmber,
                                trackColor = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (bestWpm >= 60) {
                                    "أَحْسَنْتَ! حَقَّقْتَ هَدَفَ الـ ٦٠ كَلِمَةً — تَحَدَّ نَفْسَكَ فِي ٧٥ كَلِمَةً!"
                                } else {
                                    "تَدَرَّبْ يَوْمِيًّا لِتَصِلَ إِلَى ٦٠ كَلِمَةً مُشَكَّلَةً فِي الدَّقِيقَةِ!"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                    }
                }
            }
        }

        // Timer Selection for Competition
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = BrightBlue,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "اخْتَرْ مُدَّةَ الْمُسَابَقَةِ:",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            CompetitionDuration.ONE_MINUTE,
                            CompetitionDuration.TWO_MINUTES,
                            CompetitionDuration.THREE_MINUTES,
                        ).forEach { duration ->
                            FilterChip(
                                selected = selectedDuration == duration,
                                onClick = { selectedDuration = duration },
                                label = { Text(duration.labelAr) },
                                modifier = Modifier.testTag("hub_duration_${duration.seconds}"),
                            )
                        }
                    }

                    Text(
                        text = selectedDuration.targetWordsHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldGreen,
                    )
                }
            }
        }

        // 4 Competition Arena Tracks
        item {
            CompetitionTrackCard(
                title = "١. مُسَابَقَةُ الْمُثَنَّى السَّرِيعَةِ 🤝",
                subtitle = "رَكِّزْ عَلَى كَلِمَاتِ الْمُثَنَّى: كُرْسِيَّانِ، صَدِيقَيْنِ، مُتَحَابَّيْنِ، كِتَابَانِ.",
                badgeText = "تَرْكِيزٌ خَاصٌّ",
                containerColor = AmberContainer,
                accentColor = OnAmberContainer,
                stories = dualStories,
                onPickStory = { story -> onStartChallenge(story.id, selectedDuration.seconds) },
            )
        }

        item {
            CompetitionTrackCard(
                title = "٢. تَحَدِّي الشَّدَّةِ وَالتَّنْوِينِ ✨",
                subtitle = "انْتَبِهْ لِكُلِّ حَرْفٍ مُشَدَّدٍ وَتَنْوِينٍ؛ فَالْخَطَأُ فِي حَرَكَةٍ وَاحِدَةٍ يُحْسَبُ خَطَأً!",
                badgeText = "إِتْقَانُ التَّشْكِيلِ",
                containerColor = PlumContainer,
                accentColor = PlumAccent,
                stories = shaddahStories,
                onPickStory = { story -> onStartChallenge(story.id, selectedDuration.seconds) },
            )
        }

        item {
            CompetitionTrackCard(
                title = "٣. سِبَاقُ الدَّقِيقَةِ (قِصَصٌ قَصِيرَةٌ) ⚡",
                subtitle = "اقْرَأْ بِسُرْعَةٍ وَوُضُوحٍ لِتَحْقِيقِ ٦٠ كَلِمَةً صَحِيحَةً فِي الدَّقِيقَةِ.",
                badgeText = "٦٠ كَلِمَةً/د",
                containerColor = MintLight,
                accentColor = OnMintContainer,
                stories = shortStories.take(4),
                onPickStory = { story -> onStartChallenge(story.id, CompetitionDuration.ONE_MINUTE.seconds) },
            )
        }

        item {
            CompetitionTrackCard(
                title = "٤. تَحَدِّي الْقِرَاءَةِ (قِصَصٌ طَوِيلَةٌ) 🏆",
                subtitle = "قِصَصٌ طَوِيلَةٌ لِمُسَابَقَاتِ الدَّقِيقَتَيْنِ وَتَأْهِيلِ تَحَدِّي الْقِرَاءَةِ.",
                badgeText = "مُسْتَوَى الْأَبْطَالِ",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                accentColor = RoyalBlue,
                stories = longStories.take(4),
                onPickStory = { story -> onStartChallenge(story.id, CompetitionDuration.TWO_MINUTES.seconds) },
            )
        }
    }
}

@Composable
private fun CompetitionTrackCard(
    title: String,
    subtitle: String,
    badgeText: String,
    containerColor: Color,
    accentColor: Color,
    stories: List<Story>,
    onPickStory: (Story) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                TagPill(text = badgeText, containerColor = containerColor, contentColor = accentColor)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            stories.forEach { story ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPickStory(story) }
                        .testTag("competition_story_${story.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(story.emoji, fontSize = 22.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(story.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${story.wordCount} كَلِمَةً • ${story.difficulty.labelAr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Button(
                            onClick = { onPickStory(story) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrightBlue),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ابْدَأْ", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TagPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}
