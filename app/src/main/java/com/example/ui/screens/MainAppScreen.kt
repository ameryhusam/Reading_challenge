package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.BubbleChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.OnAmberContainer
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.BalloonViewModel
import com.example.ui.viewmodel.CompetitionViewModel

const val ROUTE_LEVEL_SELECTION = "reading-level"
const val ROUTE_LIBRARY = "library"
const val ROUTE_COMPETITION = "competition"
const val ROUTE_BALLOONS = "balloons"
const val ROUTE_PROGRESS = "progress"
const val ROUTE_WORD_TRAINING = "word-training"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_WORD_BANK = "balloon-word-bank"
const val ROUTE_READER = "reader/{storyId}?duration={duration}"

private data class TopTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val TOP_TABS = listOf(
    TopTabItem(
        route = ROUTE_LIBRARY,
        label = "الْمَكْتَبَةُ",
        selectedIcon = Icons.Filled.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        testTag = "nav_library",
    ),
    TopTabItem(
        route = ROUTE_COMPETITION,
        label = "الْمُسَابَقَةُ",
        selectedIcon = Icons.Filled.Speed,
        unselectedIcon = Icons.Outlined.Speed,
        testTag = "nav_competition",
    ),
    TopTabItem(
        route = ROUTE_BALLOONS,
        label = "الْبَالُونَاتُ",
        selectedIcon = Icons.Filled.BubbleChart,
        unselectedIcon = Icons.Outlined.BubbleChart,
        testTag = "nav_balloons",
    ),
    TopTabItem(
        route = ROUTE_PROGRESS,
        label = "إِنْجَازَاتِي",
        selectedIcon = Icons.Filled.EmojiEvents,
        unselectedIcon = Icons.Outlined.EmojiEvents,
        testTag = "nav_progress",
    ),
    TopTabItem(
        route = ROUTE_WORD_TRAINING,
        label = "تَدْرِيبٌ",
        selectedIcon = Icons.Filled.CheckCircle,
        unselectedIcon = Icons.Outlined.CheckCircle,
        testTag = "nav_word_training",
    ),
    TopTabItem(
        route = ROUTE_SETTINGS,
        label = "الإعدادات",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    appViewModel: AppViewModel = viewModel(),
    balloonViewModel: BalloonViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_LIBRARY
    val balloonUiState by balloonViewModel.uiState.collectAsStateWithLifecycle()
    val wordPracticeItems by balloonViewModel.wordPracticeItems.collectAsStateWithLifecycle()
    val isInReader = currentRoute.startsWith("reader/")
    val hideChrome = isInReader || (currentRoute == ROUTE_BALLOONS && balloonUiState.isPlaying)

    LaunchedEffect(currentRoute) {
        if (currentRoute != ROUTE_BALLOONS && balloonUiState.isPlaying) {
            balloonViewModel.stopGame()
        }
        if (currentRoute != ROUTE_WORD_TRAINING && balloonUiState.trainingWord != null) {
            balloonViewModel.stopWordTraining()
        }
    }

    val activeStudent by appViewModel.activeStudent.collectAsStateWithLifecycle()
    val allStudents by appViewModel.allStudents.collectAsStateWithLifecycle()
    val activeStudentId by appViewModel.activeStudentId.collectAsStateWithLifecycle()
    val sessions by appViewModel.sessions.collectAsStateWithLifecycle()
    val balloonSessions by appViewModel.balloonSessions.collectAsStateWithLifecycle()
    val errorBreakdown by appViewModel.errorBreakdown.collectAsStateWithLifecycle()
    val unlockedBadgeIds by appViewModel.unlockedBadgeIds.collectAsStateWithLifecycle()
    val showWordNumbers by appViewModel.showWordNumbers.collectAsStateWithLifecycle()
    val fontSizeSp by appViewModel.fontSizeSp.collectAsStateWithLifecycle()
    val defaultDurationSeconds by appViewModel.defaultDurationSeconds.collectAsStateWithLifecycle()
    val engineMode by appViewModel.engineMode.collectAsStateWithLifecycle()
    val preferOfflineSpeech by appViewModel.preferOfflineSpeech.collectAsStateWithLifecycle()
    val liveColoringEnabled by appViewModel.liveColoringEnabled.collectAsStateWithLifecycle()
    val assessmentAccuracyMode by appViewModel.assessmentAccuracyMode.collectAsStateWithLifecycle()
    val allStories by appViewModel.allStories.collectAsStateWithLifecycle()
    val customStories by appViewModel.customStories.collectAsStateWithLifecycle()
    val balloonWordBank by appViewModel.balloonWordBank.collectAsStateWithLifecycle()
    val wordBankError by appViewModel.wordBankError.collectAsStateWithLifecycle()
    val selectedReadingLevel = runCatching { com.example.domain.model.StoryDifficulty.valueOf(activeStudent?.readingLevel ?: "BEGINNER") }
        .getOrDefault(com.example.domain.model.StoryDifficulty.BEGINNER)

    var showProfileDialog by remember { mutableStateOf(false) }
    var showAddStoryDialog by remember { mutableStateOf(false) }
    var storyToEdit by remember { mutableStateOf<com.example.domain.model.Story?>(null) }

    val requiresInitialStudentName = activeStudent?.name == "بَطَلُ الْقِرَاءَةِ" ||
        activeStudent?.name == "قَارِئٌ جَدِيدٌ"

    LaunchedEffect(activeStudent?.id, activeStudent?.name) {
        if (requiresInitialStudentName) showProfileDialog = true
    }

    fun openReader(storyId: Int, durationSec: Int?) {
        val durArg = durationSec ?: -1
        navController.navigate("reader/$storyId?duration=$durArg")
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (!hideChrome) {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = "تَحَدِّي الْقِرَاءَةِ",
                                    style = MaterialTheme.typography.headlineSmall,
                                )
                                Text(
                                    text = "تَدْرِيبٌ ذَكِيٌّ بِالتَّشْكِيلِ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        actions = {
                            // Local Student Profile Chip
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .clickable { showProfileDialog = true }
                                    .testTag("profile_switcher_chip"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(activeStudent?.avatarEmoji ?: "🦁", fontSize = 18.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = activeStudent?.name ?: "اخْتَرِ اسْمًا",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BrightBlue,
                                    )
                                }
                            }

                            // Points Chip
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AmberContainer,
                                modifier = Modifier.padding(end = 12.dp),
                            ) {
                                Text(
                                    text = "⭐ ${activeStudent?.totalPoints ?: 0}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OnAmberContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                    )
                }
            },
            bottomBar = {
                if (!hideChrome && !useRail) {
                    NavigationBar {
                        TOP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(ROUTE_LIBRARY) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (!hideChrome && useRail) {
                    NavigationRail {
                        TOP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(ROUTE_LIBRARY) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        NavigationRailItem(
                            selected = false,
                            onClick = { showProfileDialog = true },
                            icon = { Icon(Icons.Filled.Person, contentDescription = "الملف") },
                            label = { Text("الْمَلَفُّ") },
                        )
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_LEVEL_SELECTION,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 860.dp),
                    ) {
                        composable(ROUTE_LEVEL_SELECTION) {
                            ReadingLevelSelectionScreen(
                                selectedLevel = selectedReadingLevel,
                                storyCounts = allStories.groupingBy { it.difficulty }.eachCount(),
                                onSelectLevel = { difficulty ->
                                    appViewModel.selectReadingLevel(difficulty)
                                    navController.navigate(ROUTE_LIBRARY) {
                                        popUpTo(ROUTE_LEVEL_SELECTION) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                                onBrowseAllStories = {
                                    appViewModel.clearFilters()
                                    navController.navigate(ROUTE_LIBRARY) {
                                        popUpTo(ROUTE_LEVEL_SELECTION) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                            )
                        }

                        composable(ROUTE_LIBRARY) {
                            LibraryScreen(
                                customStories = customStories,
                                onAddStory = { storyToEdit = null; showAddStoryDialog = true },
                                onEditStory = { story -> storyToEdit = story; showAddStoryDialog = true },
                                onDeleteStory = { story -> appViewModel.deleteCustomStory(story.id) {} },
                            )
                        }

                        composable(ROUTE_COMPETITION) {
                            CompetitionHubScreen(
                                activeStudent = activeStudent,
                                allStories = allStories,
                                onStartChallenge = { storyId, durationSec ->
                                    openReader(storyId, durationSec)
                                },
                            )
                        }

                        composable(ROUTE_BALLOONS) {
                            BalloonGameScreen(
                                uiState = balloonUiState,
                                balloonSessions = balloonSessions,
                                onStartGame = balloonViewModel::startGame,
                                onStopGame = balloonViewModel::stopGame,
                                onSubmitManualWord = balloonViewModel::submitManualWord,
                                onSpeakWord = balloonViewModel::speakWord,
                                onDismissSummary = balloonViewModel::dismissSummary,
                                onOpenWordTraining = { navController.navigate(ROUTE_WORD_TRAINING) },
                                onManageWords = { navController.navigate(ROUTE_WORD_BANK) },
                            )
                        }

                        composable(ROUTE_WORD_BANK) {
                            BalloonWordBankScreen(
                                words = balloonWordBank,
                                errorMessage = wordBankError,
                                onClearError = appViewModel::clearWordBankError,
                                onSave = { word, category, difficulty, enabled, id, onSaved -> appViewModel.saveBalloonWord(word, category, difficulty, enabled, id, onSaved) },
                                onDelete = appViewModel::deleteBalloonWord,
                                onToggleEnabled = appViewModel::setBalloonWordEnabled,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(ROUTE_PROGRESS) {
                            ProgressRewardsScreen(
                                activeStudent = activeStudent,
                                sessions = sessions,
                                errorBreakdown = errorBreakdown,
                                unlockedBadgeIds = unlockedBadgeIds,
                            )
                        }

                        composable(ROUTE_WORD_TRAINING) {
                            WordTrainingScreen(
                                items = wordPracticeItems,
                                uiState = balloonUiState,
                                onStartWord = balloonViewModel::startWordTraining,
                                onStopTraining = balloonViewModel::stopWordTraining,
                                onSpeakWord = balloonViewModel::speakWord,
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            ReaderSettingsScreen(
                                showWordNumbers = showWordNumbers,
                                fontSizeSp = fontSizeSp,
                                defaultDurationSeconds = defaultDurationSeconds,
                                engineMode = engineMode,
                                preferOfflineSpeech = preferOfflineSpeech,
                                liveColoringEnabled = liveColoringEnabled,
                                balloonUiState = balloonUiState,
                                assessmentAccuracyMode = assessmentAccuracyMode,
                                onToggleWordNumbers = appViewModel::setShowWordNumbers,
                                onAdjustFontSize = appViewModel::adjustFontSize,
                                onSelectDuration = appViewModel::setDefaultDurationSeconds,
                                onSelectEngineMode = appViewModel::setEngineMode,
                                onTogglePreferOffline = appViewModel::setPreferOfflineSpeech,
                                onToggleLiveColoring = appViewModel::setLiveColoringEnabled,
                                onSelectBalloonCategory = balloonViewModel::selectCategory,
                                onSelectBalloonSpeed = balloonViewModel::selectSpeed,
                                onSelectBalloonDuration = balloonViewModel::selectDuration,
                                onSelectBalloonDifficulty = balloonViewModel::selectDifficulty,
                                onSelectBalloonLevel = balloonViewModel::selectLevel,
                                onSelectBalloonFontStyle = balloonViewModel::selectBalloonFontStyle,
                                onAdjustBalloonFontSize = balloonViewModel::adjustBalloonFontSize,
                                onSelectAssessmentAccuracyMode = appViewModel::setAssessmentAccuracyMode,
                            )
                        }

                        composable(
                            route = ROUTE_READER,
                            arguments = listOf(
                                navArgument("storyId") { type = NavType.IntType },
                                navArgument("duration") {
                                    type = NavType.IntType
                                    defaultValue = -1
                                },
                            ),
                        ) { entry ->
                            val storyId = entry.arguments?.getInt("storyId") ?: 1
                            val durationArg = entry.arguments?.getInt("duration")?.takeIf { it >= 0 }
                            val competitionViewModel: CompetitionViewModel = viewModel()

                            LaunchedEffect(storyId, durationArg) {
                                competitionViewModel.loadStory(storyId, durationArg)
                            }

                            val compState by competitionViewModel.uiState.collectAsStateWithLifecycle()

                            ReadingChallengeScreen(
                                uiState = compState,
                                showWordNumbers = showWordNumbers,
                                fontSizeSp = fontSizeSp,
                                onStartChallenge = competitionViewModel::startReadingChallenge,
                                onFinishChallenge = competitionViewModel::finishAndEvaluateReading,
                                onEvaluateManualText = { text -> competitionViewModel.evaluateManualTranscript(text) },
                                onSpeakWord = competitionViewModel::speakWord,
                                onSpeakFullStory = competitionViewModel::speakFullStory,
                                onToggleWordAudit = competitionViewModel::toggleWordHarakahAudit,
                                onSelectAuditCategory = competitionViewModel::setAuditCategory,
                                onSaveAuditedResult = competitionViewModel::saveAuditedResult,
                                onToggleRecordingPlayback = competitionViewModel::toggleRecordingPlayback,
                                onNextStory = {
                                    val nextId = appViewModel.nextStoryId(compState.story.id)
                                    competitionViewModel.loadStory(nextId, compState.selectedDuration.seconds)
                                },
                                onBack = { navController.popBackStack() },
                                onOpenWordTraining = { navController.navigate(ROUTE_WORD_TRAINING) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddStoryDialog) {
        AddStoryDialog(
            initialStory = storyToEdit,
            onDismiss = { showAddStoryDialog = false; storyToEdit = null },
            onSave = { title, emoji, text, difficulty, focus, moral ->
                val editing = storyToEdit
                if (editing == null) {
                    appViewModel.addCustomStory(title, emoji, text, difficulty, focus, moral) {
                        showAddStoryDialog = false
                    }
                } else {
                    appViewModel.updateCustomStory(editing, title, emoji, text, difficulty, focus, moral) {
                        showAddStoryDialog = false
                        storyToEdit = null
                    }
                }
            },
        )
    }

    if (showProfileDialog) {
        LocalProfileDialog(
            students = allStudents,
            activeStudentId = activeStudentId,
            onSelectStudent = appViewModel::selectStudent,
            onCreateStudent = { name, avatar, age ->
                val currentId = activeStudentId
                if (requiresInitialStudentName && currentId != null) {
                    appViewModel.updateStudentProfile(currentId, name, avatar, age)
                    showProfileDialog = false
                } else {
                    appViewModel.createStudent(name, avatar, age)
                }
            },
            onDismiss = { if (!requiresInitialStudentName) showProfileDialog = false },
            initialCreateMode = requiresInitialStudentName,
            requireName = requiresInitialStudentName,
        )
    }
}
