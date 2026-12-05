package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.di.AppContainer
import com.example.domain.model.BgmTrackId
import com.example.domain.model.CustomPlayMode
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.rememberAppStrings
import com.example.ui.screens.AssetManagerScreen
import com.example.ui.screens.AudioCreditsScreen
import com.example.ui.screens.CollectionScreen
import com.example.ui.screens.ContentUpdateHistoryScreen
import com.example.ui.screens.CosmeticShopScreen
import com.example.ui.screens.CustomPlayScreen
import com.example.ui.screens.FlashcardsScreen
import com.example.ui.screens.GameMenuScreen
import com.example.ui.screens.InventoryAndMascotScreen
import com.example.ui.screens.LevelProgressionScreen
import com.example.ui.screens.MissionsAndLedgerScreen
import com.example.ui.screens.PlayHubScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.PronunciationScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.ReviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SoundAcademyHubScreen
import com.example.ui.screens.SoundLessonScreen
import com.example.ui.screens.SoundModuleDetailScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.UpdatesScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.CollectionViewModel
import com.example.ui.viewmodel.CustomPlayViewModel
import com.example.ui.viewmodel.FlashcardsViewModel
import com.example.ui.viewmodel.GamificationAndContentViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ProgressViewModel
import com.example.ui.viewmodel.PronunciationViewModel
import com.example.ui.viewmodel.QuizViewModel
import com.example.ui.viewmodel.ReviewViewModel
import com.example.ui.viewmodel.SoundAcademyViewModel
import com.example.ui.viewmodel.UpdatesAndSettingsViewModel

object AppRoutes {
    const val SPLASH = "splash"
    const val MENU = "game_menu"
    const val COLLECTION = "collection"
    const val PLAY_HUB = "play_hub"
    const val PROGRESS = "progress"
    const val PROFILE = "profile"
    const val UPDATES = "updates"
    const val SETTINGS = "settings"
    const val CUSTOM_PLAY = "custom_play"
    const val FLASHCARDS = "flashcards"
    const val QUIZ = "quiz"
    const val PRONUNCIATION = "pronunciation"
    const val REVIEW = "review"
    const val SHOP = "cosmetic_shop"
    const val WARDROBE = "mascot_wardrobe"
    const val LEVELS = "level_progression"
    const val MISSIONS_LEDGER = "missions_and_ledger"
    const val AUDIO_CREDITS = "audio_credits"
    const val ASSET_MANAGER = "asset_manager"
    const val UPDATE_HISTORY = "content_update_history"
    const val SOUND_ACADEMY = "sound_academy"
    const val SOUND_ACADEMY_MODULE = "sound_academy_module"
    const val SOUND_ACADEMY_LESSON = "sound_academy_lesson"
}

private data class TopLevelTab(
    val route: String,
    val labelKey: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelTabs = listOf(
    TopLevelTab(AppRoutes.MENU, "nav_menu", Icons.Rounded.Home, Icons.Outlined.Home, "nav_menu"),
    TopLevelTab(AppRoutes.COLLECTION, "nav_collection", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories, "nav_collection"),
    TopLevelTab(AppRoutes.PLAY_HUB, "nav_play", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports, "nav_play"),
    TopLevelTab(AppRoutes.PROGRESS, "nav_progress", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_progress"),
    TopLevelTab(AppRoutes.PROFILE, "nav_profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun EnglishFlashcardApp(
    container: AppContainer,
    mainViewModel: MainViewModel
) {
    val homeState by mainViewModel.homeState.collectAsStateWithLifecycle()
    val c = ClayTheme.colors
    var splashCompleted by rememberSaveable { mutableStateOf(false) }

    val strings = rememberAppStrings(homeState.settings.language)

    CompositionLocalProvider(LocalAppStrings provides strings) {
        if (!homeState.isLoaded || !splashCompleted) {
            SplashScreen(
                isAppLoaded = homeState.isLoaded,
                hasCompletedOnboarding = homeState.settings.hasCompletedOnboarding,
                equippedCosmetics = homeState.equippedCosmetics,
                motionQuality = homeState.settings.motionQuality,
                onNavigateNext = { splashCompleted = true },
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            )
            return@CompositionLocalProvider
        }

        if (!homeState.settings.hasCompletedOnboarding) {
            WelcomeScreen(
                selectedLanguage = homeState.settings.language,
                trackWordCounts = homeState.courseTrackSummaries.associate { it.track.id to it.totalWords },
                onSelectLanguage = { mainViewModel.setLanguage(it) },
                onStartPlaying = { accent, goal, trackId ->
                    mainViewModel.completeOnboarding(accent, goal, trackId)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            )
            return@CompositionLocalProvider
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.MENU
        val showTopLevelNav = currentRoute in topLevelTabs.map { it.route }

        LaunchedEffect(currentRoute) {
            val routeBase = currentRoute.substringBefore("?")
            val track = when {
                routeBase == AppRoutes.FLASHCARDS -> BgmTrackId.FLASHCARDS
                routeBase == AppRoutes.QUIZ -> BgmTrackId.QUIZ
                routeBase == AppRoutes.PRONUNCIATION -> BgmTrackId.PRONUNCIATION
                routeBase == AppRoutes.REVIEW -> BgmTrackId.SRS_REVIEW
                routeBase == AppRoutes.CUSTOM_PLAY ||
                    routeBase == AppRoutes.PLAY_HUB ||
                    routeBase == AppRoutes.COLLECTION ||
                    routeBase == AppRoutes.SOUND_ACADEMY ||
                    routeBase.startsWith(AppRoutes.SOUND_ACADEMY_MODULE) ||
                    routeBase.startsWith(AppRoutes.SOUND_ACADEMY_LESSON) -> BgmTrackId.LEARNING
                routeBase == AppRoutes.SHOP || routeBase == AppRoutes.WARDROBE -> BgmTrackId.SHOP
                routeBase == AppRoutes.MISSIONS_LEDGER -> BgmTrackId.MISSIONS
                routeBase == AppRoutes.PROGRESS || routeBase == AppRoutes.LEVELS -> BgmTrackId.ACHIEVEMENTS
                routeBase == AppRoutes.PROFILE ||
                    routeBase == AppRoutes.AUDIO_CREDITS ||
                    routeBase == AppRoutes.ASSET_MANAGER ||
                    routeBase == AppRoutes.UPDATE_HISTORY -> BgmTrackId.PROFILE
                else -> BgmTrackId.HOME
            }
            container.gameAudioManager.setScreenBgm(track)
        }

        fun navigateToTab(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        fun launchLearningMode(
            route: String,
            custom: Boolean = false,
            cefr: String = "",
            nodeId: String = "",
            replay: Boolean = false
        ) {
            val clean = route.substringBefore("?")
            mainViewModel.recordContinueActivity(clean)
            navController.navigate("$clean?custom=$custom&cefr=$cefr&nodeId=$nodeId&replay=$replay")
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                containerColor = c.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (showTopLevelNav && !useRail) {
                        Column {
                            HorizontalDivider(
                                color = c.border,
                                thickness = if (c.isDark) 1.dp else 1.5.dp
                            )
                            NavigationBar(
                                containerColor = if (c.isDark) c.surfaceElevated else c.surface,
                                tonalElevation = 0.dp
                            ) {
                                topLevelTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    val label = strings.get(tab.labelKey)
                                    val showDot = tab.route == AppRoutes.PROFILE && homeState.hasUpdateAvailable
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = c.onPrimaryContainer,
                                            selectedTextColor = c.primary,
                                            indicatorColor = c.primaryContainer,
                                            unselectedIconColor = c.textSecondary,
                                            unselectedTextColor = c.textSecondary
                                        ),
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (showDot) {
                                                        Badge(containerColor = c.primary)
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = label
                                                )
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showTopLevelNav && useRail) {
                        NavigationRail(
                            containerColor = c.surfaceElevated
                        ) {
                            topLevelTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val label = strings.get(tab.labelKey)
                                val showDot = tab.route == AppRoutes.PROFILE && homeState.hasUpdateAvailable
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = c.onPrimaryContainer,
                                        selectedTextColor = c.primary,
                                        indicatorColor = c.primaryContainer,
                                        unselectedIconColor = c.textSecondary,
                                        unselectedTextColor = c.textSecondary
                                    ),
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (showDot) {
                                                    Badge(containerColor = c.primary)
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                        VerticalDivider(color = c.border, thickness = 1.dp)
                    }

                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.MENU,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(AppRoutes.MENU) {
                            GameMenuScreen(
                                state = homeState,
                                onLaunchJourneyNode = { route, cefr, nodeId ->
                                    when (route) {
                                        "quiz", AppRoutes.QUIZ -> launchLearningMode(AppRoutes.QUIZ, cefr = cefr, nodeId = nodeId)
                                        "pronunciation", AppRoutes.PRONUNCIATION -> launchLearningMode(AppRoutes.PRONUNCIATION, cefr = cefr, nodeId = nodeId)
                                        "review", AppRoutes.REVIEW -> launchLearningMode(AppRoutes.REVIEW, cefr = cefr, nodeId = nodeId)
                                        else -> launchLearningMode(AppRoutes.FLASHCARDS, cefr = cefr, nodeId = nodeId)
                                    }
                                },
                                onClaimJourneyChest = { mainViewModel.claimJourneyChest(it) },
                                onSelectCourseTrack = { mainViewModel.selectCourseTrack(it) },
                                onOpenCollection = { navigateToTab(AppRoutes.COLLECTION) },
                                onOpenProfile = { navigateToTab(AppRoutes.PROFILE) },
                                onOpenProgress = { navigateToTab(AppRoutes.PROGRESS) },
                                onClaimDailyReward = { mainViewModel.claimDailyReward() },
                                onDismissRewardPopup = { mainViewModel.dismissRewardPopup() },
                                onDismissLevelUp = { mainViewModel.dismissLevelUp() },
                                onMascotTap = { mainViewModel.playMascotTapReaction() }
                            )
                        }

                        composable(AppRoutes.PLAY_HUB) {
                            PlayHubScreen(
                                state = homeState,
                                onSelectCourseTrack = { mainViewModel.selectCourseTrack(it) },
                                onPlayContinue = { modeRoute, replay ->
                                    when (modeRoute) {
                                        "quiz", AppRoutes.QUIZ -> launchLearningMode(AppRoutes.QUIZ, replay = replay)
                                        "pronunciation", AppRoutes.PRONUNCIATION -> launchLearningMode(AppRoutes.PRONUNCIATION, replay = replay)
                                        "review", AppRoutes.REVIEW -> launchLearningMode(AppRoutes.REVIEW, replay = replay)
                                        else -> launchLearningMode(AppRoutes.FLASHCARDS, replay = replay)
                                    }
                                },
                                onPlayFlashcards = { replay -> launchLearningMode(AppRoutes.FLASHCARDS, replay = replay) },
                                onOpenQuiz = { replay -> launchLearningMode(AppRoutes.QUIZ, replay = replay) },
                                onOpenPronunciation = { replay -> launchLearningMode(AppRoutes.PRONUNCIATION, replay = replay) },
                                onOpenReview = { replay -> launchLearningMode(AppRoutes.REVIEW, replay = replay) },
                                onOpenSoundAcademy = { navController.navigate(AppRoutes.SOUND_ACADEMY) },
                                onOpenCustomPlay = { navController.navigate(AppRoutes.CUSTOM_PLAY) }
                            )
                        }

                        composable(AppRoutes.CUSTOM_PLAY) {
                            val vm: CustomPlayViewModel = viewModel(factory = CustomPlayViewModel.Factory(container))
                            CustomPlayScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                                onLaunchMode = { mode, replay ->
                                    when (mode) {
                                        CustomPlayMode.FLASHCARDS -> launchLearningMode(AppRoutes.FLASHCARDS, custom = true, replay = replay)
                                        CustomPlayMode.QUIZ -> launchLearningMode(AppRoutes.QUIZ, custom = true, replay = replay)
                                        CustomPlayMode.PRONUNCIATION -> launchLearningMode(AppRoutes.PRONUNCIATION, custom = true, replay = replay)
                                        CustomPlayMode.REVIEW -> launchLearningMode(AppRoutes.REVIEW, custom = true, replay = replay)
                                    }
                                }
                            )
                        }

                        composable(AppRoutes.COLLECTION) {
                            val vm: CollectionViewModel = viewModel(factory = CollectionViewModel.Factory(container))
                            CollectionScreen(
                                viewModel = vm,
                                preferredAccent = homeState.settings.preferredAccent
                            )
                        }

                        composable(AppRoutes.PROGRESS) {
                            val vm: ProgressViewModel = viewModel(factory = ProgressViewModel.Factory(container))
                            ProgressScreen(
                                viewModel = vm,
                                language = homeState.settings.language
                            )
                        }

                        composable(AppRoutes.PROFILE) {
                            ProfileScreen(
                                state = homeState,
                                onOpenUpdates = { navController.navigate(AppRoutes.UPDATES) },
                                onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) },
                                onOpenProgress = { navigateToTab(AppRoutes.PROGRESS) },
                                onOpenShop = { navController.navigate(AppRoutes.SHOP) },
                                onOpenWardrobe = { navController.navigate(AppRoutes.WARDROBE) },
                                onOpenLevels = { navController.navigate(AppRoutes.LEVELS) },
                                onOpenMissionsLedger = { navController.navigate(AppRoutes.MISSIONS_LEDGER) },
                                onOpenAudioCredits = { navController.navigate(AppRoutes.AUDIO_CREDITS) },
                                onOpenAssetManager = { navController.navigate(AppRoutes.ASSET_MANAGER) },
                                onOpenUpdateHistory = { navController.navigate(AppRoutes.UPDATE_HISTORY) },
                                onMascotTap = { mainViewModel.playMascotTapReaction() }
                            )
                        }

                        composable(AppRoutes.UPDATES) {
                            val vm: UpdatesAndSettingsViewModel = viewModel(
                                factory = UpdatesAndSettingsViewModel.Factory(container)
                            )
                            UpdatesScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                                onOpenUpdateHistory = { navController.navigate(AppRoutes.UPDATE_HISTORY) }
                            )
                        }

                        composable(AppRoutes.SETTINGS) {
                            val vm: UpdatesAndSettingsViewModel = viewModel(
                                factory = UpdatesAndSettingsViewModel.Factory(container)
                            )
                            SettingsScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoutes.SHOP) {
                            val vm: GamificationAndContentViewModel = viewModel(
                                factory = GamificationAndContentViewModel.Factory(container)
                            )
                            CosmeticShopScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoutes.WARDROBE) {
                            val vm: GamificationAndContentViewModel = viewModel(
                                factory = GamificationAndContentViewModel.Factory(container)
                            )
                            InventoryAndMascotScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoutes.LEVELS) {
                            val vm: GamificationAndContentViewModel = viewModel(
                                factory = GamificationAndContentViewModel.Factory(container)
                            )
                            LevelProgressionScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoutes.MISSIONS_LEDGER) {
                            val vm: GamificationAndContentViewModel = viewModel(
                                factory = GamificationAndContentViewModel.Factory(container)
                            )
                            MissionsAndLedgerScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoutes.AUDIO_CREDITS) {
                            val vm: GamificationAndContentViewModel = viewModel(
                                factory = GamificationAndContentViewModel.Factory(container)
                            )
                            AudioCreditsScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoutes.ASSET_MANAGER) {
                            val vm: GamificationAndContentViewModel = viewModel(
                                factory = GamificationAndContentViewModel.Factory(container)
                            )
                            AssetManagerScreen(
                                viewModel = vm,
                                onOpenUpdates = { navController.navigate(AppRoutes.UPDATES) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoutes.UPDATE_HISTORY) {
                            val vm: GamificationAndContentViewModel = viewModel(
                                factory = GamificationAndContentViewModel.Factory(container)
                            )
                            ContentUpdateHistoryScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = "${AppRoutes.FLASHCARDS}?custom={custom}&cefr={cefr}&nodeId={nodeId}&replay={replay}",
                            arguments = listOf(
                                navArgument("custom") { type = NavType.BoolType; defaultValue = false },
                                navArgument("cefr") { type = NavType.StringType; defaultValue = "" },
                                navArgument("nodeId") { type = NavType.StringType; defaultValue = "" },
                                navArgument("replay") { type = NavType.BoolType; defaultValue = false }
                            )
                        ) { backStack ->
                            val useCustom = backStack.arguments?.getBoolean("custom") ?: false
                            val cefr = backStack.arguments?.getString("cefr").orEmpty().ifBlank { null }
                            val nodeId = backStack.arguments?.getString("nodeId").orEmpty().ifBlank { null }
                            val replay = backStack.arguments?.getBoolean("replay") ?: false
                            val vm: FlashcardsViewModel = viewModel(
                                factory = FlashcardsViewModel.Factory(
                                    container = container,
                                    useCustomFilter = useCustom,
                                    initialCefr = cefr,
                                    journeyNodeId = nodeId,
                                    replayPreviousSet = replay
                                )
                            )
                            FlashcardsScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                                equippedCosmetics = homeState.equippedCosmetics,
                                motionQuality = homeState.settings.motionQuality
                            )
                        }

                        composable(
                            route = "${AppRoutes.QUIZ}?custom={custom}&cefr={cefr}&nodeId={nodeId}&replay={replay}",
                            arguments = listOf(
                                navArgument("custom") { type = NavType.BoolType; defaultValue = false },
                                navArgument("cefr") { type = NavType.StringType; defaultValue = "" },
                                navArgument("nodeId") { type = NavType.StringType; defaultValue = "" },
                                navArgument("replay") { type = NavType.BoolType; defaultValue = false }
                            )
                        ) { backStack ->
                            val useCustom = backStack.arguments?.getBoolean("custom") ?: false
                            val cefr = backStack.arguments?.getString("cefr").orEmpty().ifBlank { null }
                            val nodeId = backStack.arguments?.getString("nodeId").orEmpty().ifBlank { null }
                            val replay = backStack.arguments?.getBoolean("replay") ?: false
                            val vm: QuizViewModel = viewModel(
                                factory = QuizViewModel.Factory(
                                    container = container,
                                    useCustomFilter = useCustom,
                                    initialCefr = cefr,
                                    journeyNodeId = nodeId,
                                    replayPreviousSet = replay
                                )
                            )
                            QuizScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                                equippedCosmetics = homeState.equippedCosmetics,
                                motionQuality = homeState.settings.motionQuality
                            )
                        }

                        composable(
                            route = "${AppRoutes.PRONUNCIATION}?custom={custom}&cefr={cefr}&nodeId={nodeId}&replay={replay}",
                            arguments = listOf(
                                navArgument("custom") { type = NavType.BoolType; defaultValue = false },
                                navArgument("cefr") { type = NavType.StringType; defaultValue = "" },
                                navArgument("nodeId") { type = NavType.StringType; defaultValue = "" },
                                navArgument("replay") { type = NavType.BoolType; defaultValue = false }
                            )
                        ) { backStack ->
                            val useCustom = backStack.arguments?.getBoolean("custom") ?: false
                            val cefr = backStack.arguments?.getString("cefr").orEmpty().ifBlank { null }
                            val nodeId = backStack.arguments?.getString("nodeId").orEmpty().ifBlank { null }
                            val replay = backStack.arguments?.getBoolean("replay") ?: false
                            val vm: PronunciationViewModel = viewModel(
                                factory = PronunciationViewModel.Factory(
                                    container = container,
                                    useCustomFilter = useCustom,
                                    initialCefr = cefr,
                                    journeyNodeId = nodeId,
                                    replayPreviousSet = replay
                                )
                            )
                            PronunciationScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                                equippedCosmetics = homeState.equippedCosmetics,
                                motionQuality = homeState.settings.motionQuality
                            )
                        }

                        composable(
                            route = "${AppRoutes.REVIEW}?custom={custom}&cefr={cefr}&nodeId={nodeId}&replay={replay}",
                            arguments = listOf(
                                navArgument("custom") { type = NavType.BoolType; defaultValue = false },
                                navArgument("cefr") { type = NavType.StringType; defaultValue = "" },
                                navArgument("nodeId") { type = NavType.StringType; defaultValue = "" },
                                navArgument("replay") { type = NavType.BoolType; defaultValue = false }
                            )
                        ) { backStack ->
                            val useCustom = backStack.arguments?.getBoolean("custom") ?: false
                            val cefr = backStack.arguments?.getString("cefr").orEmpty().ifBlank { null }
                            val nodeId = backStack.arguments?.getString("nodeId").orEmpty().ifBlank { null }
                            val replay = backStack.arguments?.getBoolean("replay") ?: false
                            val vm: ReviewViewModel = viewModel(
                                factory = ReviewViewModel.Factory(
                                    container = container,
                                    useCustomFilter = useCustom,
                                    initialCefr = cefr,
                                    journeyNodeId = nodeId,
                                    replayPreviousSet = replay
                                )
                            )
                            ReviewScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                                onOpenFlashcards = {
                                    navController.popBackStack()
                                    launchLearningMode(AppRoutes.FLASHCARDS)
                                },
                                equippedCosmetics = homeState.equippedCosmetics,
                                motionQuality = homeState.settings.motionQuality
                            )
                        }

                        composable(AppRoutes.SOUND_ACADEMY) {
                            val vm: SoundAcademyViewModel = viewModel(
                                factory = SoundAcademyViewModel.Factory(container)
                            )
                            SoundAcademyHubScreen(
                                viewModel = vm,
                                onOpenModule = { moduleId ->
                                    navController.navigate("${AppRoutes.SOUND_ACADEMY_MODULE}/$moduleId")
                                },
                                onOpenUpdates = { navController.navigate(AppRoutes.UPDATES) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = "${AppRoutes.SOUND_ACADEMY_MODULE}/{moduleId}",
                            arguments = listOf(navArgument("moduleId") { type = NavType.StringType })
                        ) { backStack ->
                            val moduleId = backStack.arguments?.getString("moduleId").orEmpty()
                            val vm: SoundAcademyViewModel = viewModel(
                                factory = SoundAcademyViewModel.Factory(container)
                            )
                            SoundModuleDetailScreen(
                                moduleId = moduleId,
                                viewModel = vm,
                                onOpenLesson = { modId, lessonId ->
                                    navController.navigate("${AppRoutes.SOUND_ACADEMY_LESSON}/$modId/$lessonId")
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = "${AppRoutes.SOUND_ACADEMY_LESSON}/{moduleId}/{lessonId}",
                            arguments = listOf(
                                navArgument("moduleId") { type = NavType.StringType },
                                navArgument("lessonId") { type = NavType.StringType }
                            )
                        ) { backStack ->
                            val moduleId = backStack.arguments?.getString("moduleId").orEmpty()
                            val lessonId = backStack.arguments?.getString("lessonId").orEmpty()
                            val vm: SoundAcademyViewModel = viewModel(
                                factory = SoundAcademyViewModel.Factory(container)
                            )
                            SoundLessonScreen(
                                moduleId = moduleId,
                                lessonId = lessonId,
                                viewModel = vm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
