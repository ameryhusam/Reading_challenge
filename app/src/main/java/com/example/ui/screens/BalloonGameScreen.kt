package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.BalloonSessionEntity
import com.example.domain.model.ActiveBalloon
import com.example.domain.model.BalloonCategory
import com.example.domain.model.BalloonColorStyle
import com.example.domain.model.BalloonDuration
import com.example.domain.model.BalloonRoundSummary
import com.example.domain.model.BalloonSpeed
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.CoralRed
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MintLight
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.theme.OnRedContainer
import com.example.ui.theme.PlumAccent
import com.example.ui.theme.PlumContainer
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyTint
import com.example.ui.theme.SoftRedBg
import com.example.ui.theme.TealAccent
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.BalloonUiState
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BalloonGameScreen(
    uiState: BalloonUiState,
    balloonSessions: List<BalloonSessionEntity>,
    onSelectCategory: (BalloonCategory) -> Unit,
    onSelectSpeed: (BalloonSpeed) -> Unit,
    onSelectDuration: (BalloonDuration) -> Unit,
    onTogglePreferOffline: (Boolean) -> Unit,
    onStartGame: (enableSpeech: Boolean) -> Unit,
    onStopGame: () -> Unit,
    onSubmitManualWord: (String) -> Unit,
    onSpeakWord: (String) -> Unit,
    onDismissSummary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = uiState.isPlaying) {
        onStopGame()
    }

    val context = LocalContext.current
    var permissionDeniedNotice by remember { mutableStateOf(false) }
    var showManualWordDialog by remember { mutableStateOf(false) }
    var manualWordInput by remember { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            permissionDeniedNotice = false
            onStartGame(true)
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
            onStartGame(true)
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    when {
        uiState.isPlaying -> {
            ActiveBalloonArena(
                uiState = uiState,
                onStopGame = onStopGame,
                onOpenManualDialog = { showManualWordDialog = true },
                modifier = modifier,
            )
        }

        uiState.roundSummary != null -> {
            BalloonSummaryView(
                summary = uiState.roundSummary,
                isSaved = uiState.isSummarySaved,
                onSpeakWord = onSpeakWord,
                onPlayAgain = { requestMicAndStart() },
                onBackToSetup = onDismissSummary,
                modifier = modifier,
            )
        }

        else -> {
            BalloonSetupAndHistoryView(
                uiState = uiState,
                balloonSessions = balloonSessions,
                permissionDeniedNotice = permissionDeniedNotice,
                onSelectCategory = onSelectCategory,
                onSelectSpeed = onSelectSpeed,
                onSelectDuration = onSelectDuration,
                onTogglePreferOffline = onTogglePreferOffline,
                onStartWithMic = { requestMicAndStart() },
                onStartPracticeMode = { onStartGame(false) },
                modifier = modifier,
            )
        }
    }

    if (showManualWordDialog) {
        AlertDialog(
            onDismissRequest = { showManualWordDialog = false },
            title = { Text("نُطْقٌ تَجْرِيبِيٌّ (كِتَابَةُ الْكَلِمَةِ)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "اكْتُبِ الْكَلِمَةَ الظَّاهِرَةَ فِي البَالُونَةِ لِتَفْجِيرِهَا إِذَا كُنْتَ فِي وَضْعِ التَّجْرِبَةِ بِلَا مِيكْرُوفُون:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = manualWordInput,
                        onValueChange = { manualWordInput = it },
                        singleLine = true,
                        label = { Text("الْكَلِمَةُ") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("balloon_manual_word_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitManualWord(manualWordInput)
                        manualWordInput = ""
                        showManualWordDialog = false
                    },
                    modifier = Modifier.testTag("balloon_manual_word_submit"),
                ) {
                    Text("إِرْسَالٌ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualWordDialog = false }) {
                    Text("إِلْغَاءٌ")
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BalloonSetupAndHistoryView(
    uiState: BalloonUiState,
    balloonSessions: List<BalloonSessionEntity>,
    permissionDeniedNotice: Boolean,
    onSelectCategory: (BalloonCategory) -> Unit,
    onSelectSpeed: (BalloonSpeed) -> Unit,
    onSelectDuration: (BalloonDuration) -> Unit,
    onTogglePreferOffline: (Boolean) -> Unit,
    onStartWithMic: () -> Unit,
    onStartPracticeMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bestBalloonWpm = remember(balloonSessions) {
        balloonSessions.maxOfOrNull { it.wordsPerMinute } ?: 0
    }
    val totalPoppedAllTime = remember(balloonSessions) {
        balloonSessions.sumOf { it.poppedWordsCount }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = RoyalBlue),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🎈 تَدْرِيبُ الْبَالُونَاتِ النَّاطِقَةِ",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "انْطِقِ الْكَلِمَةَ دَاخِلَ الْبَالُونَةِ قَبْلَ أَنْ تَطِيرَ لِلْأَعْلَى لِتَخْتَفِيَ فَوْرًا وَتَرْفَعَ سُرْعَتَكَ!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }
                        Text("🎈", fontSize = 42.sp)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "أَعْلَى سُرْعَةٍ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmAmber,
                                )
                                Text(
                                    text = "$bestBalloonWpm كَلِمَةً/د",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "مَجْمُوعُ الْكَلِمَاتِ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmAmber,
                                )
                                Text(
                                    text = "$totalPoppedAllTime كَلِمَةً",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Settings Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "١. اخْتَرْ نَوْعَ الْكَلِمَاتِ:",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BalloonCategory.entries.forEach { category ->
                            FilterChip(
                                selected = uiState.selectedCategory == category,
                                onClick = { onSelectCategory(category) },
                                label = { Text(category.labelAr) },
                                modifier = Modifier.testTag("balloon_cat_${category.name}"),
                            )
                        }
                    }
                    Text(
                        text = uiState.selectedCategory.descriptionAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = BrightBlue,
                    )

                    Text(
                        text = "٢. سُرْعَةُ صُعُودِ الْبَالُونَاتِ:",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BalloonSpeed.entries.forEach { speed ->
                            FilterChip(
                                selected = uiState.selectedSpeed == speed,
                                onClick = { onSelectSpeed(speed) },
                                label = { Text("${speed.emoji} ${speed.labelAr}") },
                                modifier = Modifier.testTag("balloon_speed_${speed.name}"),
                            )
                        }
                    }

                    Text(
                        text = "٣. مُدَّةُ الْمُؤَقِّتِ:",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BalloonDuration.entries.forEach { duration ->
                            FilterChip(
                                selected = uiState.selectedDuration == duration,
                                onClick = { onSelectDuration(duration) },
                                label = { Text(duration.labelAr) },
                                modifier = Modifier.testTag("balloon_dur_${duration.seconds}"),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SkyTint.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "تَفْضِيلُ التَّعَرُّفِ الصَّوْتِيِّ بِلَا إِنْتَرْنِت",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = RoyalBlue,
                                )
                                Text(
                                    text = if (uiState.isOnDeviceSpeechSupported) {
                                        "مُحَرِّكُ الْجِهَازِ الْمَحَلِّيُّ مُتَاحٌ لِلسُّرْعَةِ"
                                    } else {
                                        "سَيَعْمَلُ التَّعَرُّفُ التِّلْقَائِيُّ عَبْرَ النِّظَامِ"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = uiState.preferOfflineSpeech,
                                onCheckedChange = onTogglePreferOffline,
                                modifier = Modifier.testTag("balloon_offline_switch"),
                            )
                        }
                    }

                    if (permissionDeniedNotice) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SoftRedBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "يَحْتَاجُ التَّطْبِيقُ إِلَى صَلَاحِيَةِ الْمِيكْرُوفُونِ لِسَمَاعِ نُطْقِكَ وَإِخْفَاءِ الْبَالُونَاتِ تِلْقَائِيًّا.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnRedContainer,
                                )
                                OutlinedButton(onClick = onStartPracticeMode) {
                                    Text("تَشْغِيلُ الْوَضْعِ التَّجْرِيبِيِّ بِدُونِ مِيكْرُوفُون")
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onStartWithMic,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_balloon_game_button"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ابْدَأْ تَدْرِيبَ الْبَالُونَاتِ",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }

        // Separate Balloon History
        if (balloonSessions.isNotEmpty()) {
            item {
                Text(
                    text = "سِجِلُّ تَدْرِيبَاتِ الْبَالُونَاتِ (مُنْفَصِلٌ عَنِ الْقِصَصِ)",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(balloonSessions.take(6), key = { it.id }) { session ->
                val catLabel = runCatching { BalloonCategory.valueOf(session.categoryName).labelAr }
                    .getOrDefault(session.categoryName)
                val speedLabel = runCatching { BalloonSpeed.valueOf(session.speedName).labelAr }
                    .getOrDefault(session.speedName)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🎈 $catLabel ($speedLabel)",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "${session.sessionDateIso} • ${session.poppedWordsCount} صَحِيحَةً • ${session.missedWordsCount} فَاتَتْ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MintLight,
                        ) {
                            Text(
                                text = "${session.wordsPerMinute} ك/د • +${session.pointsEarned}⭐",
                                style = MaterialTheme.typography.labelMedium,
                                color = OnMintContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveBalloonArena(
    uiState: BalloonUiState,
    onStopGame: () -> Unit,
    onOpenManualDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalSec = uiState.selectedDuration.seconds.coerceAtLeast(1)
    val timerProgress = (uiState.remainingSeconds.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
    val isLowTime = uiState.remainingSeconds <= 10
    val formattedTime = remember(uiState.remainingSeconds) {
        val m = uiState.remainingSeconds / 60
        val s = uiState.remainingSeconds % 60
        String.format(Locale.US, "%02d:%02d", m, s)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Top HUD: Timer + Word Counter + Speed + Points
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = RoyalBlue),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Timer Pill
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isLowTime) CoralRed else Color.White.copy(alpha = 0.18f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = "المؤقت",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                modifier = Modifier.testTag("balloon_timer_text"),
                            )
                        }
                    }

                    // Popped Word Counter Pill
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldGreen,
                    ) {
                        Text(
                            text = "🎈 ${uiState.poppedCount} كَلِمَةً",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("balloon_word_counter"),
                        )
                    }

                    // WPM + Points
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = null,
                                tint = OnAmberContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${uiState.currentWpm} ك/د • ⭐${uiState.livePoints}",
                                style = MaterialTheme.typography.labelLarge,
                                color = OnAmberContainer,
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { timerProgress },
                    color = if (isLowTime) CoralRed else WarmAmber,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
            }
        }

        // Sky Arena with Rising Balloons
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFBAE6FD),
                            SkyTint,
                            CreamBackground,
                        ),
                    ),
                )
                .testTag("balloon_sky_arena"),
        ) {
            // Subtle decorative clouds in the sky background
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cloudColor = Color.White.copy(alpha = 0.65f)
                drawCircle(cloudColor, radius = 46f, center = Offset(size.width * 0.18f, size.height * 0.18f))
                drawCircle(cloudColor, radius = 34f, center = Offset(size.width * 0.24f, size.height * 0.19f))
                drawCircle(cloudColor, radius = 36f, center = Offset(size.width * 0.12f, size.height * 0.20f))

                drawCircle(cloudColor, radius = 52f, center = Offset(size.width * 0.78f, size.height * 0.28f))
                drawCircle(cloudColor, radius = 38f, center = Offset(size.width * 0.85f, size.height * 0.30f))
                drawCircle(cloudColor, radius = 36f, center = Offset(size.width * 0.71f, size.height * 0.30f))
            }

            val density = LocalDensity.current
            val arenaWidthPx = with(density) { maxWidth.toPx() }
            val arenaHeightPx = with(density) { maxHeight.toPx() }
            val balloonWidthDp = 150.dp
            val balloonHeightDp = 164.dp
            val balloonWidthPx = with(density) { balloonWidthDp.toPx() }

            uiState.activeBalloons.forEach { balloon ->
                val swayPx = sin(balloon.yFraction * 6.5f + balloon.swayPhase) * 14f
                val rawX = (balloon.xFraction * arenaWidthPx) - (balloonWidthPx / 2f) + swayPx
                val clampedX = rawX.coerceIn(8f, (arenaWidthPx - balloonWidthPx - 8f).coerceAtLeast(8f))
                val yPx = balloon.yFraction * arenaHeightPx

                RisingBalloonNode(
                    balloon = balloon,
                    modifier = Modifier
                        .size(width = balloonWidthDp, height = balloonHeightDp)
                        .offset { IntOffset(clampedX.roundToInt(), yPx.roundToInt()) },
                )
            }

            // Last popped word floating celebration badge
            if (uiState.lastPoppedWord != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MintLight.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, EmeraldGreen),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp),
                ) {
                    Text(
                        text = "✅ أَحْسَنْتَ: ${uiState.lastPoppedWord}",
                        style = MaterialTheme.typography.labelLarge,
                        color = OnMintContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // Missed counter pill at top-end
            if (uiState.missedCount > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftRedBg.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "فَاتَتْ: ${uiState.missedCount}",
                        style = MaterialTheme.typography.labelMedium,
                        color = OnRedContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // Bottom Voice & Control Bar
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (uiState.speechStatusMessage != null) {
                    Text(
                        text = uiState.speechStatusMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = OnAmberContainer,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SkyTint,
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "الاستماع",
                                tint = BrightBlue,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val transcriptPreview = uiState.interimTranscript.ifBlank {
                                uiState.liveTranscript.split(Regex("\\s+")).takeLast(3).joinToString(" ")
                            }
                            Text(
                                text = transcriptPreview.ifBlank { "انْطِقِ الْكَلِمَةَ بِوُضُوحٍ..." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoyalBlue,
                                maxLines = 1,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenManualDialog,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("balloon_manual_btn"),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "نطق تجريبي", modifier = Modifier.size(18.dp))
                    }

                    Button(
                        onClick = onStopGame,
                        colors = ButtonDefaults.buttonColors(containerColor = CoralRed),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("stop_balloon_game_button"),
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إِنْهَاءٌ", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun RisingBalloonNode(
    balloon: ActiveBalloon,
    modifier: Modifier = Modifier,
) {
    val popScale by animateFloatAsState(
        targetValue = if (balloon.isPopped) 1.35f else 1f,
        animationSpec = tween(durationMillis = 280),
        label = "balloon_pop_scale",
    )
    val popAlpha by animateFloatAsState(
        targetValue = if (balloon.isPopped) 0f else 1f,
        animationSpec = tween(durationMillis = 320),
        label = "balloon_pop_alpha",
    )

    val (mainColor, highlightColor) = when (balloon.colorStyle) {
        BalloonColorStyle.ROYAL_BLUE -> BrightBlue to Color(0xFF93C5FD)
        BalloonColorStyle.EMERALD -> EmeraldGreen to Color(0xFF6EE7B7)
        BalloonColorStyle.WARM_AMBER -> Color(0xFFD97706) to Color(0xFFFDE68A)
        BalloonColorStyle.PLUM -> PlumAccent to Color(0xFFC4B5FD)
        BalloonColorStyle.TEAL -> TealAccent to Color(0xFF5EEAD4)
        BalloonColorStyle.CORAL -> Color(0xFFE11D48) to Color(0xFFFDA4AF)
    }

    Box(
        modifier = modifier
            .scale(popScale)
            .alpha(popAlpha)
            .testTag("active_balloon_${balloon.id}"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bodyWidth = size.width * 0.92f
            val bodyHeight = size.height * 0.72f
            val bodyLeft = (size.width - bodyWidth) / 2f

            // Balloon string (wavy tail)
            val stringStartY = bodyHeight + 8f
            val stringPath = Path().apply {
                moveTo(size.width / 2f, stringStartY)
                cubicTo(
                    size.width * 0.36f,
                    stringStartY + 18f,
                    size.width * 0.64f,
                    stringStartY + 34f,
                    size.width * 0.50f,
                    size.height * 0.98f,
                )
            }
            drawPath(
                path = stringPath,
                color = Color(0xFF64748B),
                style = Stroke(width = 3f, cap = StrokeCap.Round),
            )

            // Balloon body with subtle vertical gradient
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(highlightColor, mainColor),
                    center = Offset(bodyLeft + bodyWidth * 0.35f, bodyHeight * 0.32f),
                    radius = bodyWidth * 0.95f,
                ),
                topLeft = Offset(bodyLeft, 4f),
                size = Size(bodyWidth, bodyHeight),
            )

            // Glossy shine reflection
            drawOval(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(bodyLeft + bodyWidth * 0.16f, bodyHeight * 0.14f),
                size = Size(bodyWidth * 0.18f, bodyHeight * 0.28f),
            )

            // Knot triangle under balloon
            val knotPath = Path().apply {
                moveTo(size.width / 2f - 8f, bodyHeight + 10f)
                lineTo(size.width / 2f + 8f, bodyHeight + 10f)
                lineTo(size.width / 2f, bodyHeight + 1f)
                close()
            }
            drawPath(path = knotPath, color = mainColor)
        }

        // High-contrast word panel: never place white lettering directly on
        // a bright balloon gradient where tashkeel marks become difficult to see.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
                .padding(horizontal = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (balloon.isPopped) {
                Text(
                    text = "💥 ⭐",
                    fontSize = 28.sp,
                    textAlign = TextAlign.Center,
                )
            } else {
                val wordLen = balloon.word.normalizedWord.length
                val textSize = when {
                    wordLen >= 9 -> 21.sp
                    wordLen >= 7 -> 23.sp
                    wordLen >= 5 -> 25.sp
                    else -> 28.sp
                }
                Surface(
                    color = Color(0xFFF8FAFC).copy(alpha = 0.97f),
                    contentColor = Color(0xFF102A43),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFF102A43).copy(alpha = 0.16f)),
                ) {
                    Text(
                        text = balloon.word.vocalizedWord,
                        fontFamily = AmiriFontFamily,
                        fontSize = textSize,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF102A43),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BalloonSummaryView(
    summary: BalloonRoundSummary,
    isSaved: Boolean,
    onSpeakWord: (String) -> Unit,
    onPlayAgain: () -> Unit,
    onBackToSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = RoyalBlue),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (summary.poppedWordsCount >= 10) "🎉 أَدَاءٌ رَائِعٌ فِي الْبَالُونَاتِ!" else "🎈 أَحْسَنْتَ الْمُحَاوَلَةَ!",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                    Text(
                        text = "${summary.category.labelAr} • سُرْعَةُ ${summary.speed.labelAr}",
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmAmber,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SummaryMetricTile("كَلِمَاتٌ نُطِقَتْ", "${summary.poppedWordsCount}", EmeraldGreen, Modifier.weight(1f))
                        SummaryMetricTile("كَلِمَاتٌ/دَقِيقَةً", "${summary.wordsPerMinute}", BrightBlue, Modifier.weight(1f))
                        SummaryMetricTile("الدِّقَّةُ", "${summary.accuracyPercent}%", PlumAccent, Modifier.weight(1f))
                        SummaryMetricTile("النِّقَاطُ", "+${summary.pointsEarned}⭐", WarmAmber, Modifier.weight(1f))
                    }

                    if (isSaved) {
                        Text(
                            text = "✅ تَمَّ حِفْظُ نَتِيجَةِ التَّدْرِيبِ فِي مَلَفِّكَ الْمَحَلِّيِّ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MintLight,
                        )
                    }
                }
            }
        }

        if (summary.missedWords.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "كَلِمَاتٌ طَارَتْ قَبْلَ نُطْقِهَا (${summary.missedWords.size}) — اضْغَطْ لِسَمَاعِهَا:",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnRedContainer,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            summary.missedWords.forEach { word ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SoftRedBg,
                                    border = BorderStroke(1.dp, CoralRed.copy(alpha = 0.4f)),
                                    modifier = Modifier.clickable { onSpeakWord(word) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "استمع",
                                            tint = CoralRed,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = word,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = OnRedContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (summary.poppedWords.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "كَلِمَاتٌ نُطِقَتْ بِسُرْعَةٍ وَإِتْقَانٍ (${summary.poppedWords.size}):",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnMintContainer,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            summary.poppedWords.distinct().forEach { word ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MintLight,
                                ) {
                                    Text(
                                        text = word,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = OnMintContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onPlayAgain,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("balloon_play_again_btn"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("جَوْلَةٌ جَدِيدَةٌ")
                }

                OutlinedButton(
                    onClick = onBackToSetup,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("balloon_change_settings_btn"),
                ) {
                    Text("تَغْيِيرُ الْإِعْدَادَاتِ")
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.16f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent.copy(alpha = 0.95f),
                textAlign = TextAlign.Center,
            )
        }
    }
}
