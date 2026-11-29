package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BalloonWordEntity

private val wordCategories = listOf(
    "DUAL_FORM" to "الْمُثَنَّى",
    "SHADDAH_TANWEEN" to "الشَّدَّةُ وَالتَّنْوِينُ",
    "CHALLENGE_WORDS" to "مُفْرَدَاتُ التَّحَدِّي",
)
private val wordDifficulties = listOf(
    "BEGINNER" to "سَهْلٌ",
    "INTERMEDIATE" to "مُتَوَسِّطٌ",
    "ADVANCED" to "مُتَقَدِّمٌ",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BalloonWordBankScreen(
    words: List<BalloonWordEntity>,
    errorMessage: String?,
    onClearError: () -> Unit,
    onSave: (String, String, String, Boolean, Long?) -> Unit,
    onDelete: (Long) -> Unit,
    onToggleEnabled: (Long, Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf<BalloonWordEntity?>(null) }
    var word by remember(editing?.id) { mutableStateOf(editing?.vocalizedWord.orEmpty()) }
    var category by remember(editing?.id) { mutableStateOf(editing?.category ?: "CHALLENGE_WORDS") }
    var difficulty by remember(editing?.id) { mutableStateOf(editing?.difficulty ?: "INTERMEDIATE") }
    var enabled by remember(editing?.id) { mutableStateOf(editing?.enabled ?: true) }
    var pendingDelete by remember { mutableStateOf<BalloonWordEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إِدَارَةُ قَامُوسِ الْبَالُونَاتِ", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("أَضِفْ كَلِمَاتٍ، وَحَدِّثْهَا، أَوْ أَوْقِفْ ظُهُورَهَا فِي اللُّعْبَةِ دُونَ حَذْفِهَا.", style = MaterialTheme.typography.bodyMedium)
                    Text("الكلمات النشطة: ${words.count { it.enabled }} من ${words.size}", style = MaterialTheme.typography.labelLarge)
                    if (errorMessage != null) { Text(errorMessage, color = MaterialTheme.colorScheme.error); TextButton(onClick = onClearError) { Text("إغلاق") } }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (editing == null) "إِضَافَةُ كَلِمَةٍ" else "تَعْدِيلُ الْكَلِمَةِ", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = word,
                        onValueChange = { word = it },
                        label = { Text("الْكَلِمَةُ بِالتَّشْكِيلِ") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("balloon_word_input"),
                    )
                    Text("التَّصْنِيفُ", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        wordCategories.forEach { (key, label) ->
                            FilterChip(selected = category == key, onClick = { category = key }, label = { Text(label) })
                        }
                    }
                    Text("مُسْتَوَى الصُّعُوبَةِ", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        wordDifficulties.forEach { (key, label) ->
                            FilterChip(selected = difficulty == key, onClick = { difficulty = key }, label = { Text(label) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("إِظْهَارُ الْكَلِمَةِ فِي اللُّعْبَةِ")
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onSave(word.trim(), category, difficulty, enabled, editing?.id)
                                word = ""
                                editing = null
                                category = "CHALLENGE_WORDS"
                                difficulty = "INTERMEDIATE"
                                enabled = true
                            },
                            enabled = word.isNotBlank(),
                            modifier = Modifier.weight(1f).testTag("save_balloon_word"),
                        ) { Text(if (editing == null) "إِضَافَةُ الْكَلِمَةِ" else "حِفْظُ التَّعْدِيلَاتِ") }
                        TextButton(onClick = { editing = null; word = ""; category = "CHALLENGE_WORDS"; difficulty = "INTERMEDIATE"; enabled = true }) {
                            Text("إِلْغَاء")
                        }
                    }
                }
            }
        }
        item { Text("قَامُوسُ اللُّعْبَةِ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        items(words, key = { it.id }) { item ->
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.vocalizedWord, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            (wordCategories.firstOrNull { it.first == item.category }?.second ?: item.category) +
                                " • " + (wordDifficulties.firstOrNull { it.first == item.difficulty }?.second ?: item.difficulty),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = item.enabled, onCheckedChange = { onToggleEnabled(item.id, it) })
                    IconButton(onClick = {
                        editing = item
                        word = item.vocalizedWord
                        category = item.category
                        difficulty = item.difficulty
                        enabled = item.enabled
                    }) { Icon(Icons.Filled.Edit, contentDescription = "تعديل") }
                    IconButton(onClick = { pendingDelete = item }) { Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error) }
                }
            }
        }
        item { TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("الْعَوْدَةُ إِلَى اللُّعْبَةِ") } }
    }
    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف الكلمة؟") },
            text = { Text("سيتم حذف «" + item.vocalizedWord + "» نهائياً من القاموس.") },
            confirmButton = { TextButton(onClick = { onDelete(item.id); pendingDelete = null }) { Text("حذف") } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("إلغاء") } },
        )
    }
}
