package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.Accent
import com.example.domain.model.AppLanguage
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MinimalPairItem
import com.example.domain.model.SoundModule
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClayProgressBar
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.components.clay.ClayTopBar
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.SoundAcademyViewModel

@Composable
fun SoundAcademyHubScreen(
    viewModel: SoundAcademyViewModel,
    onOpenModule: (String) -> Unit,
    onOpenUpdates: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    val isThai = state.settings.language == AppLanguage.THAI
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Course, 1=IPA Chart, 2=Minimal Pairs

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            ClayTopBar(
                title = s.get("sa_hub_title"),
                onBack = onBack,
                backTestTag = "sound_academy_back_button",
                backContentDescription = s.get("common_back"),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )

            val course = state.course
            if (state.isLoading || course == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.primary)
                }
                return@Column
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("sa_hub_list"),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    ClayElevatedCard(
                        containerColor = c.surfaceElevated,
                        borderColor = c.success.copy(alpha = 0.55f),
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VocabloomAnimatedMascot(
                                    animationState = MascotAnimationState.HAPPY,
                                    equippedCosmetics = state.equippedCosmetics,
                                    motionQuality = state.settings.motionQuality,
                                    size = 76.dp,
                                    onTap = { viewModel.onMascotTap() },
                                    listenToReactionBus = true,
                                    showStateBadge = false,
                                    modifier = Modifier.testTag("sa_mascot")
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ClayStatPill(
                                        text = s.get("sa_recommended_badge"),
                                        accentColor = c.success,
                                        containerColor = c.successContainer,
                                        modifier = Modifier.testTag("sa_hub_recommended_badge")
                                    )
                                    Text(
                                        text = if (isThai) course.titleTh else course.titleEn,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = c.textPrimary
                                    )
                                    Text(
                                        text = s.format(
                                            "sa_progress_summary",
                                            "done" to state.completedLessonsCount,
                                            "total" to state.totalLessonsCount,
                                            "mods" to state.completedModulesCount
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.textSecondary
                                    )
                                }
                            }
                            val frac = if (state.totalLessonsCount > 0) {
                                state.completedLessonsCount.toFloat() / state.totalLessonsCount.toFloat()
                            } else 0f
                            ClayProgressBar(
                                progress = frac,
                                height = 10.dp,
                                fillColor = c.success,
                                trackColor = c.surfaceSecondary
                            )
                        }
                    }
                }

                item {
                    AccentReferenceBanner(
                        activeAccent = state.activeAccent,
                        onSelectAccent = { viewModel.setAccent(it) },
                        ukStudioInstalled = state.ukStudioInstalled,
                        usStudioInstalled = state.usStudioInstalled,
                        isThai = isThai,
                        playbackSpeed = state.playbackSpeed,
                        onSelectSpeed = { viewModel.setPlaybackSpeed(it) }
                    )
                }

                item {
                    ThaiHotspotsQuickStrip(
                        isThai = isThai,
                        selectedPhonemeId = state.selectedChartPhoneme?.id,
                        onJumpToPhoneme = { phId ->
                            selectedTab = 1
                            viewModel.selectChartPhonemeById(phId)
                        }
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClayFilterChip(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            label = s.get("sa_tab_course"),
                            modifier = Modifier.weight(1f).testTag("sa_tab_course")
                        )
                        ClayFilterChip(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            label = s.get("sa_tab_ipa_chart"),
                            modifier = Modifier.weight(1f).testTag("sa_tab_ipa_chart")
                        )
                        ClayFilterChip(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            label = s.get("sa_tab_minimal_pairs"),
                            modifier = Modifier.weight(1f).testTag("sa_tab_minimal_pairs")
                        )
                    }
                }

                when (selectedTab) {
                    0 -> {
                        items(course.modules, key = { it.moduleId }) { module ->
                            val doneInMod = module.lessons.count { state.lessonProgress[it.lessonId]?.isCompleted == true }
                            SoundModuleCard(
                                module = module,
                                completedCount = doneInMod,
                                isThai = isThai,
                                onClick = {
                                    viewModel.openModule(module.moduleId)
                                    onOpenModule(module.moduleId)
                                }
                            )
                        }
                        item {
                            ClayCard(
                                containerColor = c.surface,
                                cornerRadius = 18.dp,
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = c.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.get("sa_offline_packs_title"),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = c.textPrimary
                                        )
                                        Text(
                                            text = s.get("sa_offline_packs_sub"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.textSecondary
                                        )
                                    }
                                    ClayButton(
                                        text = s.get("sa_open_updates_cta"),
                                        onClick = onOpenUpdates,
                                        style = ClayButtonStyle.OUTLINE,
                                        minHeight = 44.dp
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            state.selectedChartPhoneme?.let { selected ->
                                ArticulatoryMouthDiagram(
                                    phoneme = selected,
                                    accent = state.activeAccent,
                                    isThai = isThai,
                                    onPlayNormal = { viewModel.playPhoneme(selected, slowSpeed = false) },
                                    onPlaySlow = { viewModel.playPhoneme(selected, slowSpeed = true) }
                                )
                            }
                        }
                        item {
                            InteractiveIpaExplorerCard(
                                phonemes = course.phonemes,
                                accent = state.activeAccent,
                                selectedPhoneme = state.selectedChartPhoneme,
                                onSelectPhoneme = { viewModel.selectChartPhoneme(it) },
                                isThai = isThai
                            )
                        }
                    }

                    2 -> {
                        if (course.minimalPairs.isNotEmpty()) {
                            item {
                                MinimalPairEarTestCard(
                                    pairs = course.minimalPairs,
                                    accent = state.activeAccent,
                                    isThai = isThai,
                                    onPlayWord = { pair, isWordA ->
                                        viewModel.playMinimalPairWord(pair, isWordA = isWordA)
                                    }
                                )
                            }
                        }
                        items(course.minimalPairs, key = { it.id }) { pair ->
                            MinimalPairLabCard(
                                pair = pair,
                                accent = state.activeAccent,
                                isThai = isThai,
                                onPlayA = { viewModel.playMinimalPairWord(pair, isWordA = true) },
                                onPlayB = { viewModel.playMinimalPairWord(pair, isWordA = false) }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun ThaiHotspotsQuickStrip(
    isThai: Boolean,
    selectedPhonemeId: String?,
    onJumpToPhoneme: (String) -> Unit
) {
    val c = ClayTheme.colors
    val hotspots = remember(isThai) {
        listOf(
            "c_theta" to (if (isThai) "/θ/ think" else "/θ/ think"),
            "c_eth" to (if (isThai) "/ð/ this" else "/ð/ this"),
            "c_v" to (if (isThai) "/v/ ฟัน-ปาก" else "/v/ very"),
            "c_z" to (if (isThai) "/z/ สั่นคอ" else "/z/ zoo"),
            "c_r" to (if (isThai) "/r/ ห่อลิ้น" else "/r/ red"),
            "c_l" to (if (isThai) "/l/ แตะเหงือก" else "/l/ led"),
            "v_i_long" to (if (isThai) "/iː/ ยาว" else "/iː/ sheep"),
            "v_i_short" to (if (isThai) "/ɪ/ สั้น" else "/ɪ/ ship")
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = if (isThai) "เสียงปราบเซียนของคนไทย (แตะเพื่อดูรูปปากทันที)" else "Thai-L1 Sound Hotspots (Tap for Mouth Studio)",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = c.textSecondary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            hotspots.forEach { (id, label) ->
                ClayFilterChip(
                    selected = selectedPhonemeId == id,
                    onClick = { onJumpToPhoneme(id) },
                    label = label,
                    modifier = Modifier.testTag("sa_hotspot_$id")
                )
            }
        }
    }
}

@Composable
private fun MinimalPairEarTestCard(
    pairs: List<MinimalPairItem>,
    accent: Accent,
    isThai: Boolean,
    onPlayWord: (MinimalPairItem, Boolean) -> Unit
) {
    val c = ClayTheme.colors
    var pairIdx by remember(pairs) { mutableIntStateOf(0) }
    var targetIsA by remember { mutableStateOf(true) }
    var selectedIsA by remember { mutableStateOf<Boolean?>(null) }
    var streak by remember { mutableIntStateOf(0) }

    val pair = pairs[pairIdx.coerceIn(0, pairs.lastIndex)]
    val answered = selectedIsA != null
    val isCorrect = answered && selectedIsA == targetIsA

    ClayElevatedCard(
        containerColor = c.surfaceElevated,
        borderColor = c.primary.copy(alpha = 0.45f),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sa_minimal_pair_ear_test")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Hearing, contentDescription = null, tint = c.primary)
                    Text(
                        text = if (isThai) "ทายเสียงแยกคู่ (Ear Self-Test)" else "Minimal Pair Ear Self-Test",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary
                    )
                }
                ClayStatPill(
                    text = if (isThai) "ต่อเนื่อง $streak" else "Streak $streak",
                    accentColor = c.success,
                    containerColor = c.successContainer
                )
            }
            Text(
                text = if (isThai) "คู่เทียบ: ${pair.contrastLabel} • กดฟังเสียงปริศนาแล้วเลือกคำที่ได้ยิน" else "Contrast: ${pair.contrastLabel} • Listen & identify the spoken word",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
            ClayButton(
                text = if (isThai) "เล่นเสียงปริศนา" else "Play Mystery Word",
                onClick = { onPlayWord(pair, targetIsA) },
                style = ClayButtonStyle.SECONDARY,
                minHeight = 46.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sa_mp_quiz_play"),
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = c.onSecondary) }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(true to pair.wordA, false to pair.wordB).forEach { (choiceIsA, word) ->
                    val chosen = selectedIsA == choiceIsA
                    val right = answered && targetIsA == choiceIsA
                    val bg = when {
                        right -> c.successContainer
                        chosen && !isCorrect -> c.warningContainer
                        else -> c.surfaceSecondary
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(if (chosen || right) 2.dp else 1.dp, if (right) c.success else c.border),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                if (!answered) {
                                    selectedIsA = choiceIsA
                                    if (choiceIsA == targetIsA) streak++ else streak = 0
                                }
                            }
                            .testTag(if (choiceIsA) "sa_mp_quiz_opt_a" else "sa_mp_quiz_opt_b")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = word,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = c.textPrimary
                            )
                            IpaText(
                                text = if (choiceIsA) {
                                    if (accent == Accent.UK) pair.ipaAUk else pair.ipaAUs
                                } else {
                                    if (accent == Accent.UK) pair.ipaBUk else pair.ipaBUs
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = c.primary
                            )
                        }
                    }
                }
            }
            if (answered) {
                Text(
                    text = if (isCorrect) {
                        if (isThai) "ถูกต้อง! ${pair.tipTh}" else "Correct! ${pair.tipEn}"
                    } else {
                        val expectedWord = if (targetIsA) pair.wordA else pair.wordB
                        if (isThai) "เฉลยคือ '$expectedWord' — ${pair.tipTh}" else "Spoken word was '$expectedWord' — ${pair.tipEn}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isCorrect) c.success else c.warning
                )
                ClayButton(
                    text = if (isThai) "ข้อถัดไป" else "Next Pair",
                    onClick = {
                        pairIdx = (pairIdx + 1) % pairs.size
                        targetIsA = (pairIdx + streak) % 2 == 0
                        selectedIsA = null
                    },
                    style = ClayButtonStyle.PRIMARY,
                    minHeight = 44.dp,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = c.onPrimary) }
                )
            }
        }
    }
}

@Composable
private fun SoundModuleCard(
    module: SoundModule,
    completedCount: Int,
    isThai: Boolean,
    onClick: () -> Unit
) {
    val c = ClayTheme.colors
    val total = module.lessons.size.coerceAtLeast(1)
    val allDone = completedCount >= total

    ClayCard(
        onClick = onClick,
        containerColor = c.surface,
        borderColor = if (allDone) c.success else c.border,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sa_module_card_${module.moduleId}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (allDone) c.successContainer else c.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (allDone) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.onSuccessContainer)
                            } else {
                                Text(
                                    text = "${module.moduleNumber}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.onPrimaryContainer
                                )
                            }
                        }
                    }
                    ClayStatPill(
                        text = module.badgeTag,
                        accentColor = c.secondary,
                        containerColor = c.secondaryContainer
                    )
                }
                ClayStatPill(
                    text = "$completedCount / $total",
                    accentColor = if (allDone) c.success else c.primary,
                    containerColor = if (allDone) c.successContainer else c.primaryContainer
                )
            }
            Text(
                text = if (isThai) module.titleTh else module.titleEn,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary
            )
            Text(
                text = if (isThai) module.subtitleTh else module.subtitleEn,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            ClayProgressBar(
                progress = completedCount.toFloat() / total.toFloat(),
                height = 7.dp,
                fillColor = if (allDone) c.success else c.primary,
                trackColor = c.surfaceSecondary
            )
        }
    }
}

@Composable
private fun MinimalPairLabCard(
    pair: MinimalPairItem,
    accent: Accent,
    isThai: Boolean,
    onPlayA: () -> Unit,
    onPlayB: () -> Unit
) {
    val c = ClayTheme.colors
    ClayCard(
        containerColor = c.surface,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            IpaText(
                text = pair.contrastLabel,
                style = MaterialTheme.typography.labelLarge,
                color = c.primary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = c.surfaceSecondary,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onPlayA)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pair.wordA, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                            IpaText(text = if (accent == Accent.UK) pair.ipaAUk else pair.ipaAUs, style = MaterialTheme.typography.labelMedium, color = c.primary)
                            Text(pair.meaningATh, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        }
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Play ${pair.wordA}", tint = c.secondary)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = c.surfaceSecondary,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onPlayB)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pair.wordB, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                            IpaText(text = if (accent == Accent.UK) pair.ipaBUk else pair.ipaBUs, style = MaterialTheme.typography.labelMedium, color = c.primary)
                            Text(pair.meaningBTh, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        }
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Play ${pair.wordB}", tint = c.secondary)
                    }
                }
            }
            Text(
                text = if (isThai) pair.tipTh else pair.tipEn,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundModuleDetailScreen(
    moduleId: String,
    viewModel: SoundAcademyViewModel,
    onOpenLesson: (String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    val isThai = state.settings.language == AppLanguage.THAI
    val course = state.course
    val module = course?.moduleById?.get(moduleId)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            ClayTopBar(
                title = module?.let { if (isThai) it.titleTh else it.titleEn } ?: s.get("sa_hub_title"),
                onBack = onBack,
                backTestTag = "sa_module_back_button",
                backContentDescription = s.get("common_back"),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )
            if (course == null || module == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.primary)
                }
                return@Column
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("sa_module_lessons_list"),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ClayElevatedCard(
                        containerColor = c.surfaceElevated,
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.School, contentDescription = null, tint = c.primary)
                                Text(
                                    text = if (isThai) "โมดูลที่ ${module.moduleNumber} • +${module.completionXpBonus} XP เมื่อเรียนครบ" else "Module ${module.moduleNumber} • +${module.completionXpBonus} XP bonus",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = c.primary
                                )
                            }
                            Text(
                                text = if (isThai) module.subtitleTh else module.subtitleEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textPrimary
                            )
                            Text(
                                text = if (isThai) "เทียบสำเนียง UK/US: ${module.accentFocusNoteTh}" else "UK/US Note: ${module.accentFocusNoteEn}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                            if (module.phonemeIds.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    module.phonemeIds.mapNotNull { course.phonemeById[it] }.forEach { ph ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = c.primaryContainer,
                                            modifier = Modifier.clickable { viewModel.playPhoneme(ph) }
                                        ) {
                                            IpaText(
                                                text = ph.displayIpa(state.activeAccent),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = c.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                items(module.lessons, key = { it.lessonId }) { lesson ->
                    val prog = state.lessonProgress[lesson.lessonId]
                    val done = prog?.isCompleted == true
                    ClayCard(
                        onClick = { onOpenLesson(module.moduleId, lesson.lessonId) },
                        containerColor = c.surface,
                        borderColor = if (done) c.success else c.border,
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_lesson_card_${lesson.lessonId}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isThai) "บทที่ ${lesson.orderIndex}: ${lesson.titleTh}" else "Lesson ${lesson.orderIndex}: ${lesson.titleEn}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (done && prog != null) {
                                    ClayStatPill(
                                        text = "${prog.bestScorePercent}%",
                                        accentColor = c.success,
                                        containerColor = c.successContainer
                                    )
                                }
                            }
                            Text(
                                text = if (isThai) lesson.objectiveTh else lesson.objectiveEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "~${lesson.estimatedMinutes} min • +${lesson.xpReward} XP",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.primary
                                )
                                ClayButton(
                                    text = if (done) s.get("sa_replay_lesson_cta") else s.get("sa_start_lesson_cta"),
                                    onClick = { onOpenLesson(module.moduleId, lesson.lessonId) },
                                    style = if (done) ClayButtonStyle.OUTLINE else ClayButtonStyle.PRIMARY,
                                    minHeight = 44.dp,
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = if (done) c.primary else c.onPrimary
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
