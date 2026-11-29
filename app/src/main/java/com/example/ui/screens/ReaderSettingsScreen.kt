package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.example.domain.model.BalloonCategory
import com.example.domain.model.AssessmentAccuracyMode
import com.example.domain.model.BalloonDifficulty
import com.example.domain.model.BalloonDuration
import com.example.domain.model.BalloonFontStyle
import com.example.domain.model.BalloonSpeed
import com.example.domain.model.StoryDifficulty
import com.example.ui.viewmodel.ListeningEngineMode
import com.example.ui.viewmodel.BalloonUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderSettingsScreen(
    showWordNumbers: Boolean,
    fontSizeSp: Int,
    defaultDurationSeconds: Int,
    engineMode: ListeningEngineMode,
    preferOfflineSpeech: Boolean,
    liveColoringEnabled: Boolean,
    balloonUiState: BalloonUiState,
    assessmentAccuracyMode: AssessmentAccuracyMode,
    onToggleWordNumbers: (Boolean) -> Unit,
    onAdjustFontSize: (Int) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSelectEngineMode: (ListeningEngineMode) -> Unit,
    onTogglePreferOffline: (Boolean) -> Unit,
    onToggleLiveColoring: (Boolean) -> Unit,
    onSelectBalloonCategory: (BalloonCategory) -> Unit,
    onSelectBalloonSpeed: (BalloonSpeed) -> Unit,
    onSelectBalloonDuration: (BalloonDuration) -> Unit,
    onSelectBalloonDifficulty: (BalloonDifficulty) -> Unit,
    onSelectBalloonLevel: (StoryDifficulty) -> Unit,
    onSelectBalloonFontStyle: (BalloonFontStyle) -> Unit,
    onAdjustBalloonFontSize: (Int) -> Unit,
    onToggleBalloonOffline: (Boolean) -> Unit,
    onSelectAssessmentAccuracyMode: (AssessmentAccuracyMode) -> Unit,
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

        SettingsCard(title = "دقة تقييم التشكيل") {
            Text(
                "اختر مقدار التدقيق في الحركات عند تقييم القراءة. الوضع الدقيق هو الإعداد الافتراضي.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssessmentAccuracyMode.entries.forEach { mode ->
                    FilterChip(
                        selected = assessmentAccuracyMode == mode,
                        onClick = { onSelectAssessmentAccuracyMode(mode) },
                        label = { Text(if (mode == AssessmentAccuracyMode.HIGH) "دقة عالية" else "تقييم الحروف فقط") },
                        modifier = Modifier.testTag("setting_assessment_accuracy_${mode.name}"),
                    )
                }
            }
            Text(
                if (assessmentAccuracyMode == AssessmentAccuracyMode.HIGH)
                    "يدقق في الحركات والتنوين والشدة عند توفر نص صوتي مشكول أو عند المراجعة اليدوية. تبقى أخطاء الحروف منفصلة."
                else
                    "يتجاوز اختلاف الحركات القصيرة إذا كانت حروف الكلمة ونطقها الأساسي صحيحين، ولا يسجل ملاحظات تشكيل تلقائية.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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

        SettingsCard(title = "إعدادات لعبة البالونات") {
            Text("مستوى الكلمات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("يحدد طول الكلمات التي تظهر في اللعبة.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StoryDifficulty.entries.forEach { level ->
                    FilterChip(
                        selected = balloonUiState.selectedLevel == level,
                        onClick = { onSelectBalloonLevel(level) },
                        label = { Text(level.labelAr) },
                        modifier = Modifier.testTag("balloon_setting_level_${level.name}"),
                    )
                }
            }

            Text("درجة التحدي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("تتحكم في عدد البالونات وتتابع ظهورها، ولا تغيّر سرعة صعودها.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BalloonDifficulty.entries.forEach { difficulty ->
                    FilterChip(
                        selected = balloonUiState.selectedDifficulty == difficulty,
                        onClick = { onSelectBalloonDifficulty(difficulty) },
                        label = { Text(difficulty.labelAr) },
                        modifier = Modifier.testTag("balloon_setting_difficulty_${difficulty.name}"),
                    )
                }
            }

            Text("نوع الكلمات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BalloonCategory.entries.forEach { category ->
                    FilterChip(
                        selected = balloonUiState.selectedCategory == category,
                        onClick = { onSelectBalloonCategory(category) },
                        label = { Text(category.labelAr) },
                        modifier = Modifier.testTag("balloon_setting_category_${category.name}"),
                    )
                }
            }
            Text(balloonUiState.selectedCategory.descriptionAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Text("سرعة صعود البالونات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BalloonSpeed.entries.forEach { speed ->
                    FilterChip(
                        selected = balloonUiState.selectedSpeed == speed,
                        onClick = { onSelectBalloonSpeed(speed) },
                        label = { Text("${speed.emoji} ${speed.labelAr}") },
                        modifier = Modifier.testTag("balloon_setting_speed_${speed.name}"),
                    )
                }
            }

            Text("مدة الجولة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BalloonDuration.entries.forEach { duration ->
                    FilterChip(
                        selected = balloonUiState.selectedDuration == duration,
                        onClick = { onSelectBalloonDuration(duration) },
                        label = { Text(duration.labelAr) },
                        modifier = Modifier.testTag("balloon_setting_duration_${duration.seconds}"),
                    )
                }
            }

            Text("نوع الخط", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BalloonFontStyle.entries.forEach { style ->
                    FilterChip(
                        selected = balloonUiState.balloonFontStyle == style,
                        onClick = { onSelectBalloonFontStyle(style) },
                        label = { Text(style.labelAr) },
                        modifier = Modifier.testTag("balloon_setting_font_${style.name}"),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("حجم خط الكلمات", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                IconButton(onClick = { onAdjustBalloonFontSize(-2) }, modifier = Modifier.testTag("balloon_setting_font_decrease")) {
                    Text("−", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                Text("${balloonUiState.balloonFontSizeSp} sp", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = { onAdjustBalloonFontSize(2) }, modifier = Modifier.testTag("balloon_setting_font_increase")) {
                    Text("+", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
            }

            SettingSwitchRow(
                title = "استخدام التعرف الصوتي دون إنترنت في اللعبة",
                checked = balloonUiState.preferOfflineSpeech,
                onCheckedChange = onToggleBalloonOffline,
                tag = "balloon_setting_offline",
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
