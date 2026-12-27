package com.moneyorz.neonarcade.games.simon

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
import kotlin.random.Random

enum class SimonPhase {
    READY,
    SHOWING,
    WAITING_INPUT,
    ROUND_CLEAR,
    GAME_OVER
}

private data class SimonPadSpec(
    val index: Int,
    val label: String,
    val color: Color
)

private val SIMON_PADS = listOf(
    SimonPadSpec(0, "CY", NeonCyan),
    SimonPadSpec(1, "PK", NeonPink),
    SimonPadSpec(2, "LM", NeonLime),
    SimonPadSpec(3, "AM", NeonAmber)
)

@Composable
fun SimonGameScreen(
    storage: ArcadeStorage,
    feedback: FeedbackEngine,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var sequence by remember { mutableStateOf<List<Int>>(emptyList()) }
    var inputIndex by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(SimonPhase.READY) }
    var litPad by remember { mutableStateOf<Int?>(null) }
    var wrongPad by remember { mutableStateOf<Int?>(null) }

    var round by remember { mutableIntStateOf(0) }
    var bestRound by remember { mutableIntStateOf(storage.getBestSimonRound()) }
    var newBest by remember { mutableStateOf(false) }
    var runTrigger by remember { mutableIntStateOf(0) }

    fun startNewGame() {
        feedback.playTap()
        sequence = listOf(Random.nextInt(4))
        inputIndex = 0
        round = 1
        litPad = null
        wrongPad = null
        newBest = false
        phase = SimonPhase.SHOWING
        runTrigger++
    }

    // Play the light & sound sequence whenever entering SHOWING phase
    LaunchedEffect(phase, runTrigger) {
        if (phase != SimonPhase.SHOWING) return@LaunchedEffect
        delay(480)
        val stepLitMs = (440L - (round * 16L)).coerceAtLeast(190L)
        val gapMs = (170L - (round * 6L)).coerceAtLeast(85L)
        for (padIdx in sequence) {
            litPad = padIdx
            feedback.playSimonPad(padIdx, durationMs = stepLitMs.toInt().coerceAtMost(260))
            delay(stepLitMs)
            litPad = null
            delay(gapMs)
        }
        inputIndex = 0
        phase = SimonPhase.WAITING_INPUT
    }

    fun onPadTap(padIndex: Int) {
        if (phase != SimonPhase.WAITING_INPUT) return

        if (sequence.getOrNull(inputIndex) == padIndex) {
            // Correct tap!
            feedback.playSimonPad(padIndex, durationMs = 150)
            litPad = padIndex
            val nextIdx = inputIndex + 1
            inputIndex = nextIdx

            scope.launch {
                delay(150)
                if (litPad == padIndex) litPad = null
            }

            if (nextIdx >= sequence.size) {
                // Completed the entire sequence!
                val clearedRound = round
                if (clearedRound > bestRound) {
                    bestRound = clearedRound
                    newBest = true
                    storage.saveSimonRound(clearedRound)
                }
                phase = SimonPhase.ROUND_CLEAR
                scope.launch {
                    delay(260)
                    feedback.playRoundClear()
                    delay(560)
                    round += 1
                    sequence = sequence + Random.nextInt(4)
                    phase = SimonPhase.SHOWING
                    runTrigger++
                }
            }
        } else {
            // Wrong pad!
            wrongPad = padIndex
            phase = SimonPhase.GAME_OVER
            feedback.playGameOver()
        }
    }

    NeonBackground(accentTop = NeonCyan, accentBottom = NeonAmber) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NeonTopBar(
                title = "霓虹亮燈順序",
                accentColor = NeonCyan,
                onBack = onBack,
                actions = {
                    NeonIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "重新開始",
                        accentColor = NeonCyan,
                        onClick = { startNewGame() }
                    )
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // HUD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NeonStatChip(
                    label = "目前關卡",
                    value = if (round == 0) "-" else "第 $round 關",
                    accentColor = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                NeonStatChip(
                    label = "序列長度",
                    value = if (sequence.isEmpty()) "0" else "${sequence.size} 步",
                    accentColor = NeonPink,
                    modifier = Modifier.weight(1f)
                )
                NeonStatChip(
                    label = "最高紀錄",
                    value = "${bestRound} 關",
                    accentColor = NeonAmber,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Status Pill
            val (statusText, statusColor) = when (phase) {
                SimonPhase.READY -> "點擊下方按鈕開始記憶挑戰" to NeonTextSecondary
                SimonPhase.SHOWING -> "專心看燈光順序..." to NeonAmber
                SimonPhase.WAITING_INPUT -> "輪到你了！（$inputIndex / ${sequence.size}）" to NeonLime
                SimonPhase.ROUND_CLEAR -> "太棒了！準備進入下一關..." to NeonCyan
                SimonPhase.GAME_OVER -> "順序按錯了！" to NeonRed
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.14f))
                    .border(1.dp, statusColor.copy(alpha = 0.6f), CircleShape)
                    .padding(horizontal = 18.dp, vertical = 7.dp)
            ) {
                Text(
                    text = statusText,
                    color = statusColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // 2x2 Neon Simon Pads
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .aspectRatio(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                for (row in 0 until 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        for (col in 0 until 2) {
                            val spec = SIMON_PADS[row * 2 + col]
                            val isLit = litPad == spec.index
                            val isWrong = wrongPad == spec.index
                            SimonPadButton(
                                color = spec.color,
                                isLit = isLit,
                                isWrong = isWrong,
                                enabled = phase == SimonPhase.WAITING_INPUT,
                                onClick = { onPadTap(spec.index) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Sequence progress dots
            if (sequence.isNotEmpty() && phase != SimonPhase.READY) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val maxDots = sequence.size.coerceAtMost(14)
                    for (i in 0 until maxDots) {
                        val completed = phase == SimonPhase.ROUND_CLEAR || (phase == SimonPhase.WAITING_INPUT && i < inputIndex)
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(if (completed) 10.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (completed) NeonLime else NeonBorderMuted
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (phase == SimonPhase.READY) {
                val age = storage.ageGroup
                val passRound = MemoryBenchmark.simonPassRounds(age)
                Text(
                    text = "${age.label} 及格標準：記住 $passRound 關",
                    color = NeonAmber,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                NeonActionButton(
                    text = "開始挑戰 ▶",
                    accentColor = NeonCyan,
                    onClick = { startNewGame() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                )
            } else {
                val age = storage.ageGroup
                val passRound = MemoryBenchmark.simonPassRounds(age)
                Text(
                    text = "${age.shortLabel} 及格目標：$passRound 關 · 每過一關加長一步",
                    color = NeonTextSecondary,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(bottom = 18.dp)
                )
            }
        }

        if (phase == SimonPhase.GAME_OVER) {
            val cleared = (round - 1).coerceAtLeast(0)
            val eval = MemoryBenchmark.evaluateSimonRounds(storage.ageGroup, cleared)
            NeonEvaluationOverlay(
                title = "亮燈記憶評測完成",
                statsSummary = "成功記住 $cleared 關序列 · 歷史最佳：$bestRound 關",
                evaluation = eval,
                accentColor = NeonCyan,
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
private fun SimonPadButton(
    color: Color,
    isLit: Boolean,
    isWrong: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isLit) 1.05f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "padScale"
    )
    val displayColor = if (isWrong) NeonRed else color
    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(
                if (isLit || isWrong) {
                    Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.85f), displayColor, displayColor.copy(alpha = 0.6f))
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(displayColor.copy(alpha = 0.22f), displayColor.copy(alpha = 0.08f))
                    )
                }
            )
            .border(
                width = if (isLit || isWrong) 3.dp else 1.8.dp,
                color = if (isLit || isWrong) Color.White else displayColor.copy(alpha = 0.65f),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    if (isLit) Color.White.copy(alpha = 0.85f) else displayColor.copy(alpha = 0.3f)
                )
                .border(
                    width = 1.5.dp,
                    color = if (isLit) Color.White else displayColor,
                    shape = CircleShape
                )
        )
    }
}
