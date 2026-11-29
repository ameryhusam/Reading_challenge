package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CompetitionDuration
import com.example.ui.viewmodel.ListeningEngineMode

@Composable
fun ReaderSettingsScreen(
    showWordNumbers: Boolean,
    fontSizeSp: Int,
    defaultDurationSeconds: Int,
    engineMode: ListeningEngineMode,
    preferOfflineSpeech: Boolean,
    liveColoringEnabled: Boolean,
    onToggleWordNumbers: (Boolean) -> Unit,
    onAdjustFontSize: (Int) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSelectEngineMode: (ListeningEngineMode) -> Unit,
    onTogglePreferOffline: (Boolean) -> Unit,
    onToggleLiveColoring: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("إعدادات القراءة", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "تُطبَّق هذه الخيارات على القصص وجلسات القراءة، ولا تظهر أدوات الإعداد أثناء القراءة.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SettingsCard(title = "مدة القراءة الافتراضية") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompetitionDuration.entries.forEach { duration ->
                    FilterChip(
                        selected = defaultDurationSeconds == duration.seconds,
                        onClick = { onSelectDuration(duration.seconds) },
                        label = { Text(duration.labelAr) },
                        modifier = Modifier.testTag("setting_duration_${duration.seconds}"),
                    )
                }
            }
        }

        SettingsCard(title = "مظهر النص") {
            SettingSwitchRow(
                title = "إظهار أرقام الكلمات",
                checked = showWordNumbers,
                onCheckedChange = onToggleWordNumbers,
                tag = "setting_word_numbers",
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("حجم خط القراءة", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                IconButton(onClick = { onAdjustFontSize(-2) }, modifier = Modifier.testTag("setting_font_decrease")) {
                    Text("−", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                Text("$fontSizeSp", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = { onAdjustFontSize(2) }, modifier = Modifier.testTag("setting_font_increase")) {
                    Text("+", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        SettingsCard(title = "التعرّف على القراءة") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ListeningEngineMode.entries.forEach { mode ->
                    FilterChip(
                        selected = engineMode == mode,
                        onClick = { onSelectEngineMode(mode) },
                        label = { Text(mode.labelAr) },
                        modifier = Modifier.testTag("setting_engine_${mode.name}"),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            SettingSwitchRow(
                title = "تفضيل التعرف الصوتي دون إنترنت",
                checked = preferOfflineSpeech,
                onCheckedChange = onTogglePreferOffline,
                tag = "setting_offline_speech",
            )
            SettingSwitchRow(
                title = "تلوين الكلمات أثناء القراءة",
                checked = liveColoringEnabled,
                onCheckedChange = onToggleLiveColoring,
                tag = "setting_live_coloring",
            )
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(tag))
    }
}
