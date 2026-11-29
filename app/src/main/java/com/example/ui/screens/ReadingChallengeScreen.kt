package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.domain.model.CompetitionDuration
import com.example.domain.model.StoryToken
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.CoralRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MintLight
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.theme.OnRedContainer
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftRedBg
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.CompetitionUiState
import com.example.ui.viewmodel.ListeningEngineMode
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReadingChallengeScreen(
    uiState: CompetitionUiState,
    showWordNumbers: Boolean,
    fontSizeSp: Int,
    onToggleWordNumbers: (Boolean) -> Unit,
    onAdjustFontSize: (Int) -> Unit,
    onSelectDuration: (CompetitionDuration) -> Unit,
    onSelectEngineMode: (ListeningEngineMode) -> Unit,
    onTogglePreferOffline: (Boolean) -> Unit,
    onToggleLiveColoring: (Boolean) -> Unit,
    onStartChallenge: () -> Unit,
    onFinishChallenge: () -> Unit,
    onEvaluateManualText: (String) -> Unit,
    onResetSession: () -> Unit,
    onSpeakWord: (String, Int?) -> Unit,
    onSpeakFullStory: () -> Unit,
    onToggleWordAudit: (Int) -> Unit,
    onSelectAuditCategory: (com.example.domain.model.ErrorCategory) -> Unit,
    onSaveAuditedResult: () -> Unit,
    onToggleRecordingPlayback: () -> Unit,
    onNextStory: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showManualDialog by remember { mutableStateOf(false) }
    var manualInputText by remember { mutableStateOf("") }
    var permissionDeniedNotice by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            permissionDeniedNotice = false
            onStartChallenge()
        } else {
            permissionDeniedNotice = true
        }
    }

    fun requestMicAndStart() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            permissionDeniedNotice = false
            onStartChallenge()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val story = uiState.story
    val result = uiState.assessmentResult
    val evalMap = remember(result) {
        result?.wordEvaluations?.associateBy { it.token.index1Based }.orEmpty()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "${story.emoji} ${story.title}",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                        )
                        Text(
                            text = "${story.wordCount} كَلِمَةً • ${story.focus.labelAr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reader_back_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = { onToggleWordNumbers(!showWordNumbers) }) {
                        Icon(
                            imageVector = Icons.Filled.Numbers,
                            contentDescription = "ترقيم الكلمات",
                            tint = if (showWordNumbers) BrightBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onSpeakFullStory) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "استمع للقصة",
                            tint = BrightBlue,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        bottomBar = {
            Surface(
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (uiState.isReadingActive) {
                        Button(
                            onClick = onFinishChallenge,
                            colors = ButtonDefaults.buttonColors(containerColor = CoralRed),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("finish_reading_btn"),
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("أَنْهَيْتُ الْقِرَاءَةَ وَالتَّقْيِيمَ", style = MaterialTheme.typography.titleMedium)
                        }
                    } else {
                        Button(
                            onClick = { requestMicAndStart() },
                            colors = ButtonDefaults.buttonColors(containerColor = BrightBlue),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("start_reading_btn"),
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (result == null) "ابْدَأِ التَّحَدِّي" else "أَعِدِ التَّحَدِّي",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }

                        if (result != null) {
                            OutlinedButton(
                                onClick = onNextStory,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("next_story_btn"),
                            ) {
                                Text("التَّالِيَةُ")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { showManualDialog = true },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("open_manual_eval_btn"),
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "تجربة نصية")
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Timer & Engine Configuration Card
            item {
                val timerCardColor by animateColorAsState(
                    targetValue = if (uiState.isReadingActive) RoyalBlue else MaterialTheme.colorScheme.surface,
                    label = "timerCardColor",
                )
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = timerCardColor),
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
                            Column {
                                Text(
                                    text = if (uiState.isReadingActive) {
                                        "🔴 يَسْتَمِعُ الْآنَ بِدُونِ مُقَاطَعَةٍ..."
                                    } else {
                                        "الْمُؤَقِّتُ وَسُرْعَةُ الْقِرَاءَةِ"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (uiState.isReadingActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (uiState.selectedDuration.seconds > 0) {
                                        uiState.selectedDuration.targetWordsHint
                                    } else {
                                        "تَدْرِيبٌ حُرٌّ عَلَى التَّشْكِيلِ وَالْحَرَكَاتِ"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (uiState.isReadingActive) WarmAmber else EmeraldGreen,
                                )
                            }

                            val displaySec = if (uiState.selectedDuration.seconds > 0) {
                                uiState.remainingSeconds
                            } else {
                                uiState.elapsedSeconds
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (uiState.isReadingActive) WarmAmber else MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = formatSeconds(displaySec),
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (uiState.isReadingActive) Color(0xFF0F172A) else RoyalBlue,
                                    modifier = Modifier
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                        .testTag("timer_display"),
                                )
                            }
                        }

                        if (uiState.isReadingActive && uiState.selectedDuration.seconds > 0) {
                            val total = uiState.selectedDuration.seconds.toFloat().coerceAtLeast(1f)
                            LinearProgressIndicator(
                                progress = { uiState.remainingSeconds / total },
                                color = WarmAmber,
                                trackColor = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                            )
                        }

                        if (!uiState.isReadingActive) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                CompetitionDuration.entries.forEach { dur ->
                                    FilterChip(
                                        selected = uiState.selectedDuration == dur,
                                        onClick = { onSelectDuration(dur) },
                                        label = { Text(dur.labelAr) },
                                        modifier = Modifier.testTag("duration_chip_${dur.seconds}"),
                                    )
                                }
                            }

                            // Listening Engine Mode + Font controls
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ListeningEngineMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = uiState.engineMode == mode,
                                        onClick = { onSelectEngineMode(mode) },
                                        label = { Text(mode.labelAr) },
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (uiState.isOnDeviceSpeechSupported) "تَعَرُّفٌ مَحَلِّيٌّ (بِلَا إِنْتَرْنِت)" else "وُضْعُ دُونَ إِنْتَرْنِت",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Switch(
                                        checked = uiState.preferOfflineSpeech,
                                        onCheckedChange = onTogglePreferOffline,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("حَجْمُ الْخَطِّ:", style = MaterialTheme.typography.labelMedium)
                                    IconButton(onClick = { onAdjustFontSize(-2) }) {
                                        Text("-", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(onClick = { onAdjustFontSize(2) }) {
                                        Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (result != null) {
                                        IconButton(onClick = onResetSession) {
                                            Icon(Icons.Filled.Refresh, contentDescription = "إعادة")
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "تَلْوِينٌ مُبَاشِرٌ (أَخْضَرُ/أَحْمَرُ) أَثْنَاءَ الْقِرَاءَةِ",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                Switch(
                                    checked = uiState.liveColoringEnabled,
                                    onCheckedChange = onToggleLiveColoring,
                                    modifier = Modifier.testTag("live_coloring_switch"),
                                )
                            }
                        } else {
                            // Live transcript preview alongside optional live green/red word coloring
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val shown = listOf(uiState.liveTranscript, uiState.interimTranscript)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" ")
                                Text(
                                    text = shown.ifEmpty {
                                        if (uiState.engineMode == ListeningEngineMode.AUDIO_RECORD_ONLY) {
                                            "جَارِي التَّسْجِيلُ الصَّوْتِيُّ... اقْرَأْ بِوُضُوحٍ وَهُدُوءٍ!"
                                        } else {
                                            "تَحَدَّثِ الْآنَ... الْمُعَلِّمُ يَسْتَمِعُ لِكُلِّ كَلِمَةٍ!"
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        if (permissionDeniedNotice) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SoftRedBg,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "يَلْزَمُ إِذْنُ الْمِيكْرُوفُونِ لِلِاسْتِمَاعِ. يُمْكِنُكَ السَّمَاحُ أَوِ اسْتِخْدَامُ التَّقْيِيمِ النَّصِّيِّ أَسْفَلَ الشَّاشَةِ.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnRedContainer,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        uiState.speechStatusMessage?.let { msg ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AmberContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnAmberContainer,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Story Card with Word-by-Word Numbering (1..N) & Tashkeel
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(2.dp, WarmAmber.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (result != null) {
                                    "النَّصُّ الْمُرَقَّمُ (الْأَحْمَرُ = خَطَأٌ | اضْغَطْ لِلتَّدْقِيقِ):"
                                } else {
                                    "اقْرَأْ بِالتَّشْكِيلِ (اضْغَطْ عَلَى أَيِّ كَلِمَةٍ لِسَمَاعِهَا):"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = RoyalBlue,
                            )
                            if (story.dualWordsCount > 0) {
                                TagPill(
                                    text = "${story.dualWordsCount} مُثَنَّى",
                                    containerColor = AmberContainer,
                                    contentColor = OnAmberContainer,
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            story.tokens.forEach { token ->
                                val eval = evalMap[token.index1Based]
                                val wordStatusColor: Boolean? = when {
                                    eval != null -> eval.isCorrect
                                    uiState.isReadingActive && uiState.liveColoringEnabled ->
                                        uiState.liveWordColors[token.index1Based]
                                    else -> null
                                }
                                val isTtsActive = uiState.activeTtsWordIndex == token.index1Based
                                NumberedWordChip(
                                    token = token,
                                    showNumber = showWordNumbers,
                                    fontSizeSp = fontSizeSp,
                                    isCorrect = wordStatusColor,
                                    isTtsActive = isTtsActive,
                                    onClick = {
                                        if (result != null) {
                                            onToggleWordAudit(token.index1Based)
                                        } else if (!uiState.isReadingActive) {
                                            onSpeakWord(token.rawWord, token.index1Based)
                                        }
                                    },
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "💡 الْقِيمَةُ التَّرْبَوِيَّةُ: ${story.moral}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoyalBlue,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }

            // Post-Reading Detailed Report
            if (result != null) {
                item {
                    AssessmentReportSection(
                        result = result,
                        isPlayingRecording = uiState.isPlayingRecording,
                        selectedAuditCategory = uiState.selectedAuditCategory,
                        hasUnpersistedAuditChanges = uiState.hasUnpersistedAuditChanges,
                        isResultSaved = uiState.isResultSaved,
                        onToggleRecordingPlayback = onToggleRecordingPlayback,
                        onSelectAuditCategory = onSelectAuditCategory,
                        onSaveAuditedResult = onSaveAuditedResult,
                        onSpeakWrongWord = onSpeakWord,
                    )
                }
            }
        }
    }

    if (showManualDialog) {
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text("تَقْيِيمُ الْقِرَاءَةِ (إِدْخَالٌ تَجْرِيبِيٌّ)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "اكْتُبْ مَا قَرَأَهُ الطَّالِبُ أَوِ اضْغَطْ تَعْبِئَةً سَرِيعَةً لِتَجْرِبَةِ التَّصْحِيحِ وَحِسَابِ WPM:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = manualInputText,
                        onValueChange = { manualInputText = it },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_transcript_input"),
                    )
                    TextButton(
                        onClick = { manualInputText = story.vocalizedText },
                    ) {
                        Text("تَعْبِئَةُ نَصِّ الْقِصَّةِ لِلتَّجْرِبَةِ")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (manualInputText.isNotBlank()) {
                            onEvaluateManualText(manualInputText)
                            showManualDialog = false
                        }
                    },
                    modifier = Modifier.testTag("submit_manual_eval_btn"),
                ) {
                    Text("تَقْيِيمُ الْآنَ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualDialog = false }) {
                    Text("إِلْغَاءٌ")
                }
            },
        )
    }
}

@Composable
private fun NumberedWordChip(
    token: StoryToken,
    showNumber: Boolean,
    fontSizeSp: Int,
    isCorrect: Boolean?,
    isTtsActive: Boolean,
    onClick: () -> Unit,
) {
    val bgColor = when {
        isTtsActive -> AmberContainer
        isCorrect == true -> MintLight
        isCorrect == false -> SoftRedBg
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val textColor = when {
        isTtsActive -> OnAmberContainer
        isCorrect == true -> OnMintContainer
        isCorrect == false -> CoralRed
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderColor = when {
        isCorrect == false -> CoralRed
        isCorrect == true -> EmeraldGreen.copy(alpha = 0.5f)
        token.index1Based == 60 -> WarmAmber
        token.isDualForm -> WarmAmber.copy(alpha = 0.6f)
        else -> Color.Transparent
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = if (borderColor != Color.Transparent) BorderStroke(1.5.dp, borderColor) else null,
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("story_word_${token.index1Based}"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            if (showNumber) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (token.index1Based == 60) WarmAmber else Color.Black.copy(alpha = 0.08f),
                ) {
                    Text(
                        text = if (token.index1Based == 60) "60⚡" else "${token.index1Based}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (token.index1Based == 60) Color(0xFF0F172A) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
                text = token.rawWord,
                fontFamily = AmiriFontFamily,
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (fontSizeSp + 12).sp,
                color = textColor,
            )
        }
    }
}

private fun formatSeconds(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
