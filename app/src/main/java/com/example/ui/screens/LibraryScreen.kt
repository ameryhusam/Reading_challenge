package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Story
import com.example.domain.model.StoryDifficulty

@Composable
fun LibraryScreen(
    customStories: List<Story>,
    onAddStory: () -> Unit,
    onEditStory: (Story) -> Unit,
    onDeleteStory: (Story) -> Unit,
    modifier: Modifier = Modifier,
 ) {
    var pendingDelete by remember { mutableStateOf<Story?>(null) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("مَكْتَبَةُ قِصَصِكَ", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "مَكَانُ إِدَارَةِ قِصَصِكَ: أَضِفْ قِصَّةً، وَحَدِّثْ نَصَّهَا وَمُسْتَوَاهَا، أَوِ احْذِفْهَا. بَعْدَ حِفْظِهَا تُصْبِحُ مُتَاحَةً فِي الْمُسَابَقَةِ.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Button(
                        onClick = onAddStory,
                        modifier = Modifier.fillMaxWidth().testTag("add_story_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text("إِضَافَةُ قِصَّةٍ جَدِيدَةٍ")
                    }
                    Text(
                        "عَدَدُ الْقِصَصِ الْمُضَافَةِ: ${customStories.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        if (customStories.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.AutoStories, contentDescription = null, modifier = Modifier.padding(4.dp))
                        Text("لَمْ تُضِفْ قِصَصًا بَعْدُ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "اِضْغَطْ عَلَى «إِضَافَةِ قِصَّةٍ جَدِيدَةٍ» لِبَدْءِ بِنَاءِ مَكْتَبَتِكَ.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(customStories, key = { it.id }) { story ->
                val difficultyColor = when (story.difficulty) {
                    StoryDifficulty.BEGINNER -> MaterialTheme.colorScheme.tertiaryContainer
                    StoryDifficulty.INTERMEDIATE -> MaterialTheme.colorScheme.secondaryContainer
                    StoryDifficulty.ADVANCED -> MaterialTheme.colorScheme.primaryContainer
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().testTag("custom_story_card_${story.id}"),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(story.emoji + " " + story.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onEditStory(story) }, modifier = Modifier.testTag("edit_story_" + story.id)) {
                                Icon(Icons.Filled.Edit, contentDescription = "تعديل القصة")
                            }
                            IconButton(onClick = { pendingDelete = story }, modifier = Modifier.testTag("delete_story_" + story.id)) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف القصة", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        Text(
                            story.vocalizedText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(shape = RoundedCornerShape(8.dp), color = difficultyColor) {
                            Text(
                                "${story.difficulty.labelAr} • ${story.wordCount} كَلِمَةً • ${story.focus.labelAr}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
    pendingDelete?.let { story ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف القصة؟") },
            text = { Text("سيتم حذف «" + story.title + "» من مكتبتك. لا يمكن التراجع عن هذا الإجراء.") },
            confirmButton = { TextButton(onClick = { onDeleteStory(story); pendingDelete = null }) { Text("حذف") } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("إلغاء") } },
        )
    }
}
