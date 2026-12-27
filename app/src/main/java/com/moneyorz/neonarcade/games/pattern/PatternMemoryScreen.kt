package com.moneyorz.neonarcade.games.pattern

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneyorz.neonarcade.audio.FeedbackEngine
import com.moneyorz.neonarcade.data.ArcadeStorage
import com.moneyorz.neonarcade.data.MemoryBenchmark
import com.moneyorz.neonarcade.ui.components.*
import com.moneyorz.neonarcade.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class PatternPhase {
    READY,
    PREVIEW,
    RECALL,
    LEVEL_CLEAR,
    GAME_OVER
}

data class PatternLevelConfig(
    val gridSize: Int,
    val tileCount: Int,
    val previewMs: Long
)

object PatternMemoryLogic {
    fun configForLevel(level: Int): PatternLevelConfig = when {
        level <= 2 -> PatternLevelConfig(gridSize = 3, tileCount = 2 + level, previewMs = 1150L)
        level <= 5 -> PatternLevelConfig(gridSize = 4, tileCount = 2 + level, previewMs = 1350L)
        level <= 9 -> PatternLevelConfig(gridSize = 5, tileCount = 2 + level, previewMs = 1550L)
        else -> PatternLevelConfig(
            gridSize = 6,
            tileCount = (level + 1).coerceAtMost(18),
            previewMs = 1750L
        )
    }

    fun generateTargets(gridSize: Int, count: Int): Set<Int> {
        val total = gridSize * gridSize
        return (0 until total).shuffled().take(count.coerceAtMost(total)).toSet()
    }
}

@Composable
fun PatternMemoryScreen(
    storage: ArcadeStorage,
    feedback: FeedbackEngine,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var level by remember { mutableIntStateOf(1) }
    var config by remember { mutableStateOf(PatternMemoryLogic.configForLevel(1)) }
    var targets by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var found by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var wrongTaps by remember { mutableStateOf<Set<Int>>(emptySet()) }

    var phase by remember { mutableStateOf(PatternPhase.READY) }
    var previewProgress by remember { mutableFloatStateOf(1f) }
    var lives by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }
    var bestLevel by remember { mutableIntStateOf(storage.getBestPatternLevel()) }
    var newBest by remember { mutableStateOf(false) }
    var roundTrigger by remember { mutableIntStateOf(0) }

    fun startLevel(lvl: Int) {
        val cfg = PatternMemoryLogic.configForLevel(lvl)
        level = lvl
        config = cfg
        targets = PatternMemoryLogic.generateTargets(cfg.gridSize, cfg.tileCount)
        found = emptySet()
        wrongTaps = emptySet()
        previewProgress = 1f
        phase = PatternPhase.PREVIEW
        roundTrigger++
    }

    fun startNewGame() {
        feedback.playTap()
        lives = 3
        score = 0
        newBest = false
        startLevel(1)
    }

    // Preview countdown
    LaunchedEffect(phase, roundTrigger) {
        if (phase != PatternPhase.PREVIEW) return@LaunchedEffect
        val totalMs = config.previewMs
        val step = 25L
        var elapsed = 0L
        while (elapsed < totalMs && phase == PatternPhase.PREVIEW) {
            previewProgress = 1f - (elapsed.toFloat() / totalMs.toFloat())
            delay(step)
            elapsed += step
        }
        if (phase == PatternPhase.PREVIEW) {
            previewProgress = 0f
            phase = PatternPhase.RECALL
        }
    }

    fun onTileClick(idx: Int) {
        if (phase != PatternPhase.RECALL) return
        if (idx in found || idx in wrongTaps) return

        if (idx in targets) {
            val nextFound = found + idx
            found = nextFound
            score += 50
            feedback.playTileHit(nextFound.size)

            if (nextFound.size == targets.size) {
                score += level * 100
                if (level > bestLevel) {
                    bestLevel = level
                    newBest = true
                    storage.savePatternLevel(level)
                }
                phase = PatternPhase.LEVEL_CLEAR
                scope.launch {
                    delay(200)
                    feedback.playRoundClear()
                    delay(750)
                    startLevel(level + 1)
                }
            }
        } else {
            wrongTaps = wrongTaps + idx
            lives -= 1
            if (lives <= 0) {
                phase = PatternPhase.GAME_OVER
                feedback.playGameOver()
            } else {
                feedback.playMismatch()
            }
        }
    }

    NeonBackground(accentTop = NeonLime, accentBottom = NeonCyan) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NeonTopBar(
                title = "方塊位置記憶",
                accentColor = NeonLime,
                onBack = onBack,
                actions = {
                    NeonIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "重新開始",
                        accentColor = NeonLime,
                        onClick = { startNewGame() }
                    )
                }
            )

            // HUD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeonStatChip(
                    label = "目前關卡",
                    value = "Lv.$level",
                    accentColor = NeonLime,
                    modifier = Modifier.weight(1f)
                )
                NeonStatChip(
                    label = "生命值",
                    value = "♥".repeat(lives.coerceAtLeast(0)) + "♡".repeat((3 - lives).coerceAtLeast(0)),
                    accentColor = NeonPink,
                    modifier = Modifier.weight(1f)
                )
                NeonStatChip(
                    label = "最高紀錄",
                    value = "Lv.$bestLevel",
                    accentColor = NeonAmber,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Status & Timer Bar
            val (statusText, statusColor) = when (phase) {
                PatternPhase.READY -> "準備記憶發光方塊的位置" to NeonTextSecondary
                PatternPhase.PREVIEW -> "快記住 ${targets.size} 個發光方塊的位置！" to NeonLime
                PatternPhase.RECALL -> "點出剛剛亮起的方塊（${found.size} / ${targets.size}）" to NeonCyan
                PatternPhase.LEVEL_CLEAR -> "過關！矩陣升級中..." to NeonAmber
                PatternPhase.GAME_OVER -> "生命耗盡！顯示正確位置" to NeonRed
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.14f))
                    .border(1.dp, statusColor.copy(alpha = 0.55f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = statusText,
                    color = statusColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Thin countdown bar during preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(NeonSurface)
            ) {
                val barFraction = when (phase) {
                    PatternPhase.PREVIEW -> previewProgress.coerceIn(0f, 1f)
                    PatternPhase.RECALL -> if (targets.isEmpty()) 0f else found.size.toFloat() / targets.size.toFloat()
                    PatternPhase.LEVEL_CLEAR -> 1f
                    else -> 0f
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            if (phase == PatternPhase.PREVIEW) NeonLime else NeonCyan
                        )
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Neon Matrix Grid
            val gridSize = config.gridSize
            val spacing = if (gridSize >= 6) 6.dp else 9.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(NeonSurface.copy(alpha = 0.94f))
                    .border(1.5.dp, NeonLime.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    for (r in 0 until gridSize) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(spacing)
                        ) {
                            for (c in 0 until gridSize) {
                                val idx = r * gridSize + c
                                val isTarget = idx in targets
                                val isFound = idx in found
                                val isWrong = idx in wrongTaps
                                val isLit = (phase == PatternPhase.PREVIEW && isTarget) ||
                                    isFound ||
                                    (phase == PatternPhase.GAME_OVER && isTarget)

                                PatternTileCell(
                                    isLit = isLit,
                                    isMissedReveal = phase == PatternPhase.GAME_OVER && isTarget && !isFound,
                                    isWrong = isWrong,
                                    enabled = phase == PatternPhase.RECALL && !isFound && !isWrong,
                                    onClick = { onTileClick(idx) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (phase == PatternPhase.READY) {
                val age = storage.ageGroup
                val passLv = MemoryBenchmark.patternPassLevels(age)
                Text(
                    text = "${age.label} 及格標準：通過 Lv.$passLv（${passLv + 2} 塊）",
                    color = NeonAmber,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                NeonActionButton(
                    text = "開始挑戰 ▶",
                    accentColor = NeonLime,
                    onClick = { startNewGame() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                )
            } else {
                val age = storage.ageGroup
                val passLv = MemoryBenchmark.patternPassLevels(age)
                Text(
                    text = "${age.shortLabel} 及格：Lv.$passLv · 得分 $score · ${gridSize}×${gridSize}",
                    color = NeonTextSecondary,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(bottom = 18.dp)
                )
            }
        }

        if (phase == PatternPhase.GAME_OVER) {
            val cleared = (level - 1).coerceAtLeast(0)
            val eval = MemoryBenchmark.evaluatePatternLevels(storage.ageGroup, cleared)
            NeonEvaluationOverlay(
                title = "空間記憶評測完成",
                statsSummary = "成功通過 Lv.$cleared · 得分 $score 分（歷史最佳 Lv.$bestLevel）",
                evaluation = eval,
                accentColor = NeonLime,
                isNewBest = newBest,
                primaryButtonText = "再挑戰一次",
                onPrimaryClick = { startNewGame() },
                secondaryButtonText = "返回大廳",
                onSecondaryClick = onBack
            )
        }
    }
}

@Composable
private fun PatternTileCell(
    isLit: Boolean,
    isMissedReveal: Boolean,
    isWrong: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isLit) 1.03f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "patternTileScale"
    )
    val shape = RoundedCornerShape(12.dp)

    val (bgBrush, borderColor) = when {
        isWrong -> Brush.verticalGradient(listOf(NeonRed.copy(alpha = 0.7f), NeonRed.copy(alpha = 0.35f))) to NeonRed
        isMissedReveal -> Brush.verticalGradient(listOf(NeonAmber.copy(alpha = 0.65f), NeonAmber.copy(alpha = 0.25f))) to NeonAmber
        isLit -> Brush.verticalGradient(listOf(NeonLime, NeonCyan)) to Color.White
        else -> Brush.verticalGradient(listOf(Color(0xFF0E132B), Color(0xFF0A0D1E))) to Color(0x2800F5FF)
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = if (isLit || isWrong) 2.dp else 1.dp,
                color = borderColor,
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
    )
}
