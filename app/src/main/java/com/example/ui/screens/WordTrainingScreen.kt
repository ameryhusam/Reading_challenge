package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.WordPracticeEntity
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MintLight
import com.example.ui.theme.OnMintContainer
import com.example.ui.viewmodel.BalloonUiState

@Composable
fun WordTrainingScreen(
    items: List<WordPracticeEntity>,
    uiState: BalloonUiState,
    onStartWord: (WordPracticeEntity) -> Unit,
    onStopTraining: () -> Unit,
    onSpeakWord: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val target = uiState.trainingWord ?: items.firstOrNull { !it.mastered }
    val nextWord = remember(items, target) {
        items.firstOrNull { !it.mastered && it.normalizedWord != target?.normalizedWord }
    }
    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && target != null) onStartWord(target)
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("تَدْرِيبُ الْكَلِمَاتِ", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "الكلمات التي فاتتك في التمارين تظهر هنا أولاً. لا تنتقل الكلمة إلى قائمة الإتقان إلا بعد ثلاث قراءات صحيحة متتالية.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TrainingCountCard("لِلْمُرَاجَعَةِ", "${items.count { !it.mastered }}", Modifier.weight(1f))
            TrainingCountCard("مُتْقَنَةٌ", "${items.count { it.mastered }}", Modifier.weight(1f))
        }

        if (target == null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MintLight),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = OnMintContainer)
                    Text("أَحْسَنْتَ! لَا تُوجَدُ كَلِمَاتٌ مُتَبَقِّيَةٌ لِلْمُرَاجَعَةِ.", color = OnMintContainer, textAlign = TextAlign.Center)
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("الْكَلِمَةُ ذَاتُ الْأَوْلَوِيَّةِ", style = MaterialTheme.typography.titleMedium)
                    Text(
                        target.vocalizedWord,
                        fontFamily = AmiriFontFamily,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("word_training_target"),
                    )
                    Text("تَكَرَّرَ فَوَاتُهَا ${target.missCount} مَرَّةً", style = MaterialTheme.typography.labelLarge)
                    LinearProgressIndicator(
                        progress = { (uiState.trainingStreak.coerceIn(0, 3) / 3f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                    )
                    Text("الْمُحَاوَلَاتُ الصَّحِيحَةُ: ${uiState.trainingStreak.coerceAtMost(3)} / 3", style = MaterialTheme.typography.bodyMedium)
                    uiState.trainingFeedback?.let {
                        Text(it, textAlign = TextAlign.Center, color = if (uiState.trainingMastered) EmeraldGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onSpeakWord(target.vocalizedWord) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                            Text(" اِسْمَعِ الْكَلِمَةَ")
                        }
                        Button(
                            onClick = {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                    onStartWord(target)
                                } else {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            enabled = !uiState.trainingMastered && !uiState.isTrainingListening,
                            modifier = Modifier.testTag("word_training_listen"),
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = null)
                            Text(if (uiState.isTrainingListening) "يَسْتَمِعُ الْآنَ" else "اِقْرَأْهَا")
                        }
                    }
                    if (uiState.trainingMastered) {
                        Button(
                            onClick = { if (nextWord != null) onStartWord(nextWord) else onStopTraining() },
                            modifier = Modifier.fillMaxWidth().testTag("word_training_next"),
                        ) {
                            Text(if (nextWord == null) "إِنْهَاءُ التَّدْرِيبِ" else "الْكَلِمَةُ التَّالِيَةُ")
                        }
                    }
                    if (uiState.trainingWord != null) {
                        OutlinedButton(onClick = onStopTraining) { Text("إِيقَافُ التَّدْرِيبِ") }
                    }
                }
            }
        }

        if (items.isNotEmpty()) {
            Text("قَائِمَةُ الْكَلِمَاتِ بِحَسَبِ الْأَوْلَوِيَّةِ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            items.filter { !it.mastered }.take(12).forEach { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (item.normalizedWord == target?.normalizedWord) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(item.vocalizedWord, fontFamily = AmiriFontFamily, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("${item.missCount} مرات", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrainingCountCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
