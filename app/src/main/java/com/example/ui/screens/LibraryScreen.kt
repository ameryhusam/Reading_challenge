package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.StoryBestProgress
import com.example.domain.model.Story
import com.example.domain.model.StoryDifficulty
import com.example.domain.model.StoryFocus
import com.example.domain.model.StoryLength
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
import com.example.ui.viewmodel.LibraryFilterState

@Composable
fun LibraryScreen(
    stories: List<Story>,
    filterState: LibraryFilterState,
    storyBestMap: Map<Int, StoryBestProgress>,
    onFocusSelected: (StoryFocus?) -> Unit,
    onDifficultySelected: (StoryDifficulty?) -> Unit,
    onLengthSelected: (StoryLength?) -> Unit,
    onOpenStory: (storyId: Int, defaultDurationSec: Int?) -> Unit,
    onOpenCompetitionHub: () -> Unit,
    onAddStory: () -> Unit,
    onChooseLevel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Banner Card
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_challenge),
                        contentDescription = "مكتبة تحدي القراءة",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        RoyalBlue.copy(alpha = 0.88f),
                                        RoyalBlue.copy(alpha = 0.55f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Surface(
                                color = WarmAmber,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = "هَدَفُ التَّحَدِّي: ٦٠ كَلِمَةً / دَقِيقَةً ⚡",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "مَكْتَبَةُ الْقِصَصِ الْمُشَكَّلَةِ (${stories.size} قِصَّةً)",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Text(
                                text = "المُسْتَوَى ١ ثُمَّ المُسْتَوَى ٢ (أَكْثَرُ مِنْ ٦٠ كَلِمَةً لِقِيَاسِ WPM)!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }
                        Button(
                            onClick = onOpenCompetitionHub,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WarmAmber,
                                contentColor = Color(0xFF0F172A),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("hero_start_competition_btn"),
                        ) {
                            Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ادْخُلْ سَاحَةَ الْمُسَابَقَةِ", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onChooseLevel,
                    modifier = Modifier.weight(1f).testTag("choose_reading_level"),
                ) {
                    Text("اخْتِيَارُ الْمُسْتَوَى")
                }
                Button(
                    onClick = onAddStory,
                    modifier = Modifier.weight(1f).testTag("add_story_button"),
                ) {
                    Text("إِضَافَةُ قِصَّةٍ")
                }
            }
        }

        // Focus Track Filter Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "الْمَسَارُ التَّدْرِيبِيُّ:",
                    style = MaterialTheme.typography.titleMedium,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = filterState.selectedFocus == null,
                            onClick = { onFocusSelected(null) },
                            label = { Text("الْكُلُّ (${stories.size})") },
                            modifier = Modifier.testTag("filter_focus_all"),
                        )
                    }
                    items(StoryFocus.entries) { focus ->
                        FilterChip(
                            selected = filterState.selectedFocus == focus,
                            onClick = {
                                onFocusSelected(if (filterState.selectedFocus == focus) null else focus)
                            },
                            label = { Text("${focus.badgeEmoji} ${focus.labelAr}") },
                            modifier = Modifier.testTag("filter_focus_${focus.name}"),
                        )
                    }
                }

                // Length & Difficulty Filter Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(StoryLength.entries) { length ->
                        FilterChip(
                            selected = filterState.selectedLength == length,
                            onClick = {
                                onLengthSelected(if (filterState.selectedLength == length) null else length)
                            },
                            label = { Text(length.labelAr) },
                        )
                    }
                    items(StoryDifficulty.entries) { diff ->
                        FilterChip(
                            selected = filterState.selectedDifficulty == diff,
                            onClick = {
                                onDifficultySelected(if (filterState.selectedDifficulty == diff) null else diff)
                            },
                            label = { Text(diff.labelAr) },
                        )
                    }
                }
            }
        }

        if (stories.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("📚", fontSize = 36.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "لَا تُوجَدُ قِصَصٌ مُطَابِقَةٌ لِهَذَا التَّصْنِيفِ.",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        } else {
            items(stories, key = { it.id }) { story ->
                StoryLibraryCard(
                    story = story,
                    progress = storyBestMap[story.id],
                    onClick = { onOpenStory(story.id, null) },
                )
            }
        }
    }
}

@Composable
private fun StoryLibraryCard(
    story: Story,
    progress: StoryBestProgress?,
    onClick: () -> Unit,
) {
    val diffContainer = when (story.difficulty) {
        StoryDifficulty.BEGINNER -> MintLight to OnMintContainer
        StoryDifficulty.INTERMEDIATE -> AmberContainer to OnAmberContainer
        StoryDifficulty.ADVANCED -> PlumContainer to PlumAccent
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("story_card_${story.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(54.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = story.emoji, fontSize = 28.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = story.title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TagPill(
                                text = story.difficulty.labelAr,
                                containerColor = diffContainer.first,
                                contentColor = diffContainer.second,
                            )
                            TagPill(
                                text = "${story.wordCount} كَلِمَةً",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = BrightBlue,
                            )
                            if (story.dualWordsCount > 0) {
                                TagPill(
                                    text = "${story.dualWordsCount} مُثَنَّى",
                                    containerColor = AmberContainer,
                                    contentColor = OnAmberContainer,
                                )
                            }
                        }
                    }
                }

                // Earned Stars
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val stars = progress?.bestStars ?: 0
                    for (i in 1..3) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (i <= stars) WarmAmber else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = story.vocalizedText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (progress != null) {
                    Text(
                        text = "أَفْضَلُ: ${progress.bestWpm} ك/د • دِقَّةٌ ${progress.bestAccuracy}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldGreen,
                    )
                } else {
                    Text(
                        text = "${story.focus.badgeEmoji} ${story.focus.labelAr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    color = BrightBlue,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (progress != null) "تَحَدٍّ جَدِيدٌ" else "اقْرَأِ الْآنَ",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TagPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
