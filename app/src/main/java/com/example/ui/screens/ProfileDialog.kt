package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.StudentProfileEntity

private val AVATAR_CHOICES = listOf("🦁", "🐰", "🦋", "🦉", "🌟", "🐼", "🦊")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocalProfileDialog(
    students: List<StudentProfileEntity>,
    activeStudentId: Long?,
    onSelectStudent: (Long) -> Unit,
    onCreateStudent: (name: String, avatarEmoji: String, age: Int) -> Unit,
    onDismiss: () -> Unit,
    initialCreateMode: Boolean = false,
    requireName: Boolean = false,
) {
    var showCreateForm by remember { mutableStateOf(initialCreateMode) }
    var newName by remember { mutableStateOf("") }
    var selectedAvatar by remember { mutableStateOf(AVATAR_CHOICES.first()) }
    var selectedAge by remember { mutableIntStateOf(9) }

    AlertDialog(
        onDismissRequest = { if (!requireName) onDismiss() },
        title = {
            Text(
                text = if (showCreateForm) "مَلَفُّ قَارِئٍ جَدِيدٍ" else "اخْتَرِ اسْمَكَ (مَحَلِّيٌّ)",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "تُحْفَظُ النِّقَاطُ وَالسِّجِلَّاتُ مَحَلِّيًّا عَلَى الْجِهَازِ دُونَ حِسَابَاتٍ أَوْ إِنْتَرْنِت.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (!showCreateForm) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(students, key = { it.id }) { student ->
                            val isSelected = student.id == activeStudentId
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = if (isSelected) {
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectStudent(student.id)
                                        onDismiss()
                                    }
                                    .testTag("profile_item_${student.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(text = student.avatarEmoji, fontSize = 28.sp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = student.name,
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            Text(
                                                text = "${student.totalPoints} نُقْطَة • أَفْضَلُ سُرْعَةٍ: ${student.bestWpm} ك/د",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "الملف النشط",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    OutlinedButton(
                        onClick = { showCreateForm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_local_profile_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إِضَافَةُ اسْمٍ جَدِيدٍ")
                    }
                } else {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("اسْمُ الطَّالِبَةِ أَوِ الطَّالِبِ") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_profile_name_input"),
                    )

                    Text("اخْتَرْ رَمْزًا:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AVATAR_CHOICES.forEach { emoji ->
                            FilterChip(
                                selected = selectedAvatar == emoji,
                                onClick = { selectedAvatar = emoji },
                                label = { Text(emoji, fontSize = 20.sp) },
                            )
                        }
                    }

                    Text("الْعُمْرُ:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(8, 9, 10).forEach { age ->
                            FilterChip(
                                selected = selectedAge == age,
                                onClick = { selectedAge = age },
                                label = { Text("$age سَنَوَاتٍ", fontWeight = FontWeight.Bold) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (showCreateForm) {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onCreateStudent(newName.trim(), selectedAvatar, selectedAge)
                            onDismiss()
                        }
                    },
                    enabled = newName.isNotBlank(),
                    modifier = Modifier.testTag("confirm_create_profile_button"),
                ) {
                    Text("حَفْظُ وَابْدَأ")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("إِغْلَاقٌ")
                }
            }
        },
        dismissButton = {
            if (showCreateForm && !requireName) {
                TextButton(onClick = { showCreateForm = false }) {
                    Text("رُجُوعٌ")
                }
            }
        },
    )
}
