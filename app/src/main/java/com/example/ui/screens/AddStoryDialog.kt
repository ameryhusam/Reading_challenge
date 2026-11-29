package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.arabic.ArabicTextAnalyzer
import com.example.domain.model.StoryDifficulty
import com.example.domain.model.StoryFocus
import com.example.domain.model.Story

@Composable
fun AddStoryDialog(
    initialStory: Story? = null,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        emoji: String,
        vocalizedText: String,
        difficulty: StoryDifficulty,
        focus: StoryFocus,
        moral: String,
    ) -> Unit,
) {
    var title by remember(initialStory?.id) { mutableStateOf(initialStory?.title.orEmpty()) }
    var emoji by remember(initialStory?.id) { mutableStateOf(initialStory?.emoji ?: "📖") }
    var vocalizedText by remember(initialStory?.id) { mutableStateOf(initialStory?.vocalizedText.orEmpty()) }
    var moral by remember(initialStory?.id) { mutableStateOf(initialStory?.moral.orEmpty()) }
    var difficulty by remember(initialStory?.id) { mutableStateOf(initialStory?.difficulty ?: StoryDifficulty.BEGINNER) }
    var focus by remember(initialStory?.id) { mutableStateOf(initialStory?.focus ?: StoryFocus.GENERAL_FLUENCY) }
    val hasDiacritics = ArabicTextAnalyzer.containsAnyDiacritics(vocalizedText)
    val canSave = title.isNotBlank() && vocalizedText.isNotBlank() && hasDiacritics

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialStory == null) "إِضَافَةُ قِصَّةٍ جَدِيدَةٍ" else "تَحْدِيثُ الْقِصَّةِ") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عُنْوَانُ الْقِصَّةِ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_story_title"),
                )
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it.take(4) },
                    label = { Text("رَمْزٌ (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = vocalizedText,
                    onValueChange = { vocalizedText = it },
                    label = { Text("نَصُّ الْقِصَّةِ بِالتَّشْكِيلِ") },
                    minLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("new_story_text"),
                )
                if (vocalizedText.isNotBlank() && !hasDiacritics) {
                    Text(
                        "أَضِفِ الْحَرَكَاتِ وَالشَّدَّةَ أَوِ التَّنْوِينَ إِلَى النَّصِّ قَبْلَ الْحِفْظِ.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Text(
                        "تَأَكَّدْ مِنْ مُرَاجَعَةِ تَشْكِيلِ جَمِيعِ الْكَلِمَاتِ؛ يَتَحَقَّقُ التَّطْبِيقُ مِنْ وُجُودِ عَلَامَاتِ تَشْكِيلٍ فَقَطْ.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                OutlinedTextField(
                    value = moral,
                    onValueChange = { moral = it },
                    label = { Text("الْعِبْرَةُ (اختياري)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("مُسْتَوَى الْقِرَاءَةِ", style = MaterialTheme.typography.titleSmall)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StoryDifficulty.entries.forEach { option ->
                        FilterChip(selected = difficulty == option, onClick = { difficulty = option }, label = { Text(option.labelAr) })
                    }
                }
                Text("الْمَسَارُ التَّعْلِيمِيُّ", style = MaterialTheme.typography.titleSmall)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StoryFocus.entries.forEach { option ->
                        FilterChip(
                            selected = focus == option,
                            onClick = { focus = option },
                            label = { Text("${option.badgeEmoji} ${option.labelAr}") },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title.trim(), emoji.ifBlank { "📖" }, vocalizedText.trim(), difficulty, focus, moral.trim()) },
                enabled = canSave,
                modifier = Modifier.testTag("save_new_story"),
            ) { Text(if (initialStory == null) "حِفْظُ الْقِصَّةِ" else "حِفْظُ التَّعْدِيلَاتِ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إِلْغَاء") } },
    )
}
