package com.moneyorz.neonarcade.games.number

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneyorz.neonarcade.audio.FeedbackEngine
import com.moneyorz.neonarcade.data.ArcadeStorage
import com.moneyorz.neonarcade.data.MemoryBenchmark
import com.moneyorz.neonarcade.ui.components.*
import com.moneyorz.neonarcade.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.random.Random

enum class NumberPhase {
    READY,
    MEMORIZE,
    RECALL,
    FEEDBACK_RIGHT,
    FEEDBACK_WRONG,
    GAME_OVER
}

object NumberMemoryLogic {
    fun generateNumber(digits: Int): String {
        if (digits <= 0) return ""
        return buildString {
            // First digit 1..9 so it looks natural
            append(Random.nextInt(1, 10))
            repeat(digits - 1) {
                append(Random.nextInt(0, 10))
            }
        }
    }

    fun memorizeDurationMs(digits: Int): Long {
        return (1300L + digits * 430L).coerceAtMost(5500L)
    }
}

@Composable
fun NumberMemoryScreen(
    storage: ArcadeStorage,
    feedback: FeedbackEngine,
    onBack: () -> Unit
) {
    var digits by remember { mutableIntStateOf(3) }
    var targetNumber by remember { mutableStateOf("") }
    var userInput by remember { mutableStateOf("") }
    var phase by remember { mutableStateOf(NumberPhase.READY) }
    var progress by remember { mutableFloatStateOf(1f) }

    var lives by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }
    var maxDigitsCleared by remember { mutableIntStateOf(0) }
    var bestDigits by remember { mutableIntStateOf(storage.getBestNumberDigits()) }
    var newBest by remember { mutableStateOf(false) }
    var roundTrigger by remember { mutableIntStateOf(0) }

    fun launchRound(nextDigits: Int) {
        digits = nextDigits
        targetNumber = NumberMemoryLogic.generateNumber(nextDigits)
        userInput = ""
        progress = 1f
        phase = NumberPhase.MEMORIZE
        roundTrigger++
    }

    fun startNewGame() {
        feedback.playTap()
        lives = 3
        score = 0
        maxDigitsCleared = 0
        newBest = false
        launchRound(3)
    }

    // Countdown progress bar during MEMORIZE phase
    LaunchedEffect(phase, roundTrigger) {
        if (phase != NumberPhase.MEMORIZE) return@LaunchedEffect
        val totalMs = NumberMemoryLogic.memorizeDurationMs(digits)
        val stepMs = 25L
        var elapsed = 0L
        while (elapsed < totalMs && phase == NumberPhase.MEMORIZE) {
            progress = 1f - (elapsed.toFloat() / totalMs.toFloat())
            delay(stepMs)
            elapsed += stepMs
        }
        if (phase == NumberPhase.MEMORIZE) {
            progress = 0f
            phase = NumberPhase.RECALL
        }
    }

    fun submitAnswer() {
        if (phase != NumberPhase.RECALL || userInput.isEmpty()) return
        if (userInput == targetNumber) {
            score += digits * 100
            if (digits > maxDigitsCleared) maxDigitsCleared = digits
            if (digits > bestDigits) {
                bestDigits = digits
                newBest = true
                storage.saveNumberDigits(digits)
            }
            feedback.playRoundClear()
            phase = NumberPhase.FEEDBACK_RIGHT
        } else {
            lives -= 1
            if (lives <= 0) {
                feedback.playGameOver()
                phase = NumberPhase.GAME_OVER
            } else {
                feedback.playMismatch()
                phase = NumberPhase.FEEDBACK_WRONG
            }
        }
    }

    fun appendDigit(d: Int) {
        if (phase != NumberPhase.RECALL) return
        if (userInput.length < digits + 2) {
            feedback.playKeyDigit(d)
            userInput += d.toString()
        }
    }

    fun backspace() {
        if (phase != NumberPhase.RECALL || userInput.isEmpty()) return
        feedback.playTap()
        userInput = userInput.dropLast(1)
    }

    NeonBackground(accentTop = NeonAmber, accentBottom = NeonPink) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NeonTopBar(
                title = "瞬間數字記憶",
                accentColor = NeonAmber,
                onBack = onBack,
                actions = {
                    NeonIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "重新開始",
                        accentColor = NeonAmber,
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
                    label = "目前位數",
                    value = "${digits} 位",
                    accentColor = NeonAmber,
                    modifier = Modifier.weight(1f)
                )
                NeonStatChip(
                    label = "生命值",
                    value = "♥".repeat(lives.coerceAtLeast(0)) + "♡".repeat((3 - lives).coerceAtLeast(0)),
                    accentColor = NeonPink,
                    modifier = Modifier.weight(1f)
                )
                NeonStatChip(
                    label = "最佳位數",
                    value = if (bestDigits > 0) "${bestDigits} 位" else "-",
                    accentColor = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main Neon Display Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .height(170.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(listOf(NeonSurfaceElevated, NeonSurface))
                    )
                    .border(
                        width = 1.8.dp,
                        color = when (phase) {
                            NumberPhase.FEEDBACK_RIGHT -> NeonLime
                            NumberPhase.FEEDBACK_WRONG, NumberPhase.GAME_OVER -> NeonRed
                            else -> NeonAmber.copy(alpha = 0.65f)
                        },
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                when (phase) {
                    NumberPhase.READY -> {
                        val age = storage.ageGroup
                        val passDigits = MemoryBenchmark.numberPassDigits(age)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "準備好考驗瞬間記憶了嗎？",
                                color = NeonTextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${age.label} 及格標準：$passDigits 位數（從 3 位開始）",
                                color = NeonAmber,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    NumberPhase.MEMORIZE -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "記住這組數字！",
                                color = NeonAmber,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            val numFontSize = when {
                                digits <= 5 -> 42.sp
                                digits <= 8 -> 34.sp
                                digits <= 11 -> 26.sp
                                else -> 22.sp
                            }
                            Text(
                                text = targetNumber,
                                color = NeonTextPrimary,
                                fontSize = numFontSize,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 4.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            // Shrinking neon timer bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0A0D1E))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(listOf(NeonAmber, NeonPink))
                                        )
                                )
                            }
                        }
                    }

                    NumberPhase.RECALL -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "請輸入剛剛看到的 $digits 位數字",
                                color = NeonCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            val numFontSize = when {
                                userInput.length <= 6 -> 38.sp
                                userInput.length <= 9 -> 30.sp
                                else -> 24.sp
                            }
                            Text(
                                text = if (userInput.isEmpty()) "·".repeat(digits) else userInput,
                                color = if (userInput.isEmpty()) NeonTextSecondary.copy(alpha = 0.45f) else NeonCyan,
                                fontSize = numFontSize,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 4.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    NumberPhase.FEEDBACK_RIGHT -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "完全正確！+${digits * 100}",
                                color = NeonLime,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = targetNumber,
                                color = NeonTextPrimary,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 3.sp
                            )
                        }
                    }

                    NumberPhase.FEEDBACK_WRONG, NumberPhase.GAME_OVER -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "差一點點！",
                                color = NeonRed,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "正確：$targetNumber",
                                color = NeonLime,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "你的：$userInput",
                                color = NeonPink,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Area: Start / Next / Custom Neon Keypad
            when (phase) {
                NumberPhase.READY -> {
                    Spacer(modifier = Modifier.weight(1f))
                    NeonActionButton(
                        text = "開始挑戰 ▶",
                        accentColor = NeonAmber,
                        onClick = { startNewGame() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp)
                    )
                }

                NumberPhase.FEEDBACK_RIGHT -> {
                    Spacer(modifier = Modifier.weight(1f))
                    NeonActionButton(
                        text = "挑戰下一關（${digits + 1} 位數）▶",
                        accentColor = NeonLime,
                        onClick = {
                            feedback.playTap()
                            launchRound(digits + 1)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp)
                    )
                }

                NumberPhase.FEEDBACK_WRONG -> {
                    Spacer(modifier = Modifier.weight(1f))
                    NeonActionButton(
                        text = "再試一次（$digits 位數，剩 $lives 顆心）",
                        accentColor = NeonAmber,
                        onClick = {
                            feedback.playTap()
                            launchRound(digits)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp)
                    )
                }

                else -> {
                    // Built-in Neon Keypad
                    val keypadEnabled = phase == NumberPhase.RECALL
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val rows = listOf(
                            listOf(1, 2, 3),
                            listOf(4, 5, 6),
                            listOf(7, 8, 9)
                        )
                        rows.forEach { r ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                r.forEach { digit ->
                                    KeypadDigitButton(
                                        text = digit.toString(),
                                        enabled = keypadEnabled,
                                        onClick = { appendDigit(digit) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                            }
                        }

                        // Bottom Row: Backspace | 0 | Submit
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(NeonSurface)
                                    .border(1.2.dp, NeonPink.copy(alpha = if (keypadEnabled) 0.55f else 0.2f), RoundedCornerShape(16.dp))
                                    .clickable(enabled = keypadEnabled) { backspace() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "刪除",
                                    tint = if (keypadEnabled) NeonPink else NeonTextSecondary.copy(alpha = 0.35f),
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            KeypadDigitButton(
                                text = "0",
                                enabled = keypadEnabled,
                                onClick = { appendDigit(0) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )

                            val canSubmit = keypadEnabled && userInput.isNotEmpty()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (canSubmit) NeonLime.copy(alpha = 0.9f) else NeonSurface
                                    )
                                    .border(
                                        1.5.dp,
                                        if (canSubmit) NeonLime else NeonBorderMuted,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable(enabled = canSubmit) { submitAnswer() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "確認",
                                    tint = if (canSubmit) NeonBgDeep else NeonTextSecondary.copy(alpha = 0.35f),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }

        if (phase == NumberPhase.GAME_OVER) {
            val eval = MemoryBenchmark.evaluateNumberDigits(storage.ageGroup, maxDigitsCleared)
            NeonEvaluationOverlay(
                title = "數字記憶評測完成",
                statsSummary = "本次最高記住：$maxDigitsCleared 位數 · 得分 $score 分（最佳 $bestDigits 位）",
                evaluation = eval,
                accentColor = NeonAmber,
                isNewBest = newBest,
                primaryButtonText = "再玩一局",
                onPrimaryClick = { startNewGame() },
                secondaryButtonText = "返回大廳",
                onSecondaryClick = onBack
            )
        }
    }
}

@Composable
private fun KeypadDigitButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) NeonSurfaceElevated else NeonSurface.copy(alpha = 0.6f))
            .border(
                width = 1.2.dp,
                color = if (enabled) NeonAmber.copy(alpha = 0.45f) else NeonBorderMuted.copy(alpha = 0.15f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) NeonTextPrimary else NeonTextSecondary.copy(alpha = 0.35f),
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
