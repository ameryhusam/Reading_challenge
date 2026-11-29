package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.StoryDifficulty

@Composable
fun ReadingLevelSelectionScreen(
    selectedLevel: StoryDifficulty,
    storyCounts: Map<StoryDifficulty, Int>,
    onSelectLevel: (StoryDifficulty) -> Unit,
    onBrowseAllStories: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("📚", style = MaterialTheme.typography.displayMedium)
                    Text("اخْتَرْ مُسْتَوَى الْقِرَاءَةِ", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "اخْتَرِ الْمُسْتَوَى الْمُنَاسِبَ، وَيُمْكِنُكَ تَغْيِيرُهُ فِي أَيِّ وَقْتٍ.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                LevelCard(
                    level = StoryDifficulty.BEGINNER,
                    description = "كَلِمَاتٌ وَجُمَلٌ قَصِيرَةٌ، وَتَدْرِيبٌ عَلَى الْحَرَكَاتِ وَالتَّعَرُّفِ عَلَى الشَّدَّةِ وَالتَّنْوِينِ.",
                    count = storyCounts[StoryDifficulty.BEGINNER] ?: 0,
                    selected = selectedLevel == StoryDifficulty.BEGINNER,
                    onClick = { onSelectLevel(StoryDifficulty.BEGINNER) },
                )
            }
            item {
                LevelCard(
                    level = StoryDifficulty.INTERMEDIATE,
                    description = "نُصُوصٌ أَطْوَلُ وَتَدْرِيبٌ مُتَكَرِّرٌ عَلَى الشَّدَّةِ وَأَنْوَاعِ التَّنْوِينِ وَالْمُثَنَّى.",
                    count = storyCounts[StoryDifficulty.INTERMEDIATE] ?: 0,
                    selected = selectedLevel == StoryDifficulty.INTERMEDIATE,
                    onClick = { onSelectLevel(StoryDifficulty.INTERMEDIATE) },
                )
            }
            item {
                LevelCard(
                    level = StoryDifficulty.ADVANCED,
                    description = "قِصَصٌ أَطْوَلُ وَمُفْرَدَاتٌ أَوْسَعُ وَتَرَاكِيبُ لُغَوِيَّةٌ أَكْثَرُ تَنَوُّعًا.",
                    count = storyCounts[StoryDifficulty.ADVANCED] ?: 0,
                    selected = selectedLevel == StoryDifficulty.ADVANCED,
                    onClick = { onSelectLevel(StoryDifficulty.ADVANCED) },
                )
            }
            item {
                OutlinedButton(
                    onClick = onBrowseAllStories,
                    modifier = Modifier.fillMaxWidth().testTag("browse_all_stories"),
                ) { Text("عَرْضُ جَمِيعِ الْقِصَصِ") }
            }
        }
    }
}

@Composable
private fun LevelCard(
    level: StoryDifficulty,
    description: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("reading_level_${level.name}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        ),
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 3.dp else 1.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(level.labelAr, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (selected) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = "المستوى المحدد", tint = MaterialTheme.colorScheme.primary)
                }
            }
            Text(description, style = MaterialTheme.typography.bodyMedium)
            Text("$count قِصَصٍ مُتَاحَةٍ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}
