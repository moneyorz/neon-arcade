package com.moneyorz.neonarcade.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneyorz.neonarcade.audio.FeedbackEngine
import com.moneyorz.neonarcade.data.ArcadeStorage
import com.moneyorz.neonarcade.data.MemoryBenchmark
import com.moneyorz.neonarcade.data.MemoryEvaluation
import com.moneyorz.neonarcade.ui.components.NeonAgePickerDialog
import com.moneyorz.neonarcade.ui.components.NeonBackground
import com.moneyorz.neonarcade.ui.components.NeonBenchmarkInfoDialog
import com.moneyorz.neonarcade.ui.components.NeonIconButton
import com.moneyorz.neonarcade.ui.theme.*
import kotlin.math.roundToInt

enum class ArcadeDestination {
    HOME,
    MEMORY_FLIP,
    SIMON_SAYS,
    NUMBER_FLASH,
    GRID_PATTERN
}

@Composable
fun HomeScreen(
    storage: ArcadeStorage,
    feedback: FeedbackEngine,
    onSelectGame: (ArcadeDestination) -> Unit
) {
    var soundOn by remember { mutableStateOf(storage.soundEnabled) }
    var hapticsOn by remember { mutableStateOf(storage.hapticsEnabled) }
    var ageGroup by remember { mutableStateOf(storage.ageGroup) }
    var showAgePicker by remember { mutableStateOf(!storage.hasChosenAge) }
    var showBenchmarkInfo by remember { mutableStateOf(false) }

    // Fetch saved bests
    val bestFlipMoves = storage.getBestMemoryEvalMoves()
    val bestFlipPairs = storage.getBestMemoryEvalPairs()
    val bestFlipSec = storage.getBestMemoryEvalSeconds()
    val bestSimon = storage.getBestSimonRound()
    val bestDigits = storage.getBestNumberDigits()
    val bestPattern = storage.getBestPatternLevel()

    // Compute live evaluations for selected age group
    val evalFlip: MemoryEvaluation? = if (bestFlipMoves > 0) {
        MemoryBenchmark.evaluateFlipMatch(ageGroup, bestFlipPairs, bestFlipMoves, bestFlipSec)
    } else null

    val evalSimon: MemoryEvaluation? = if (bestSimon > 0) {
        MemoryBenchmark.evaluateSimonRounds(ageGroup, bestSimon)
    } else null

    val evalNumber: MemoryEvaluation? = if (bestDigits > 0) {
        MemoryBenchmark.evaluateNumberDigits(ageGroup, bestDigits)
    } else null

    val evalPattern: MemoryEvaluation? = if (bestPattern > 0) {
        MemoryBenchmark.evaluatePatternLevels(ageGroup, bestPattern)
    } else null

    val allEvals = listOfNotNull(evalFlip, evalSimon, evalNumber, evalPattern)
    val passedCount = allEvals.count { it.passed }
    val avgPercentile = if (allEvals.isNotEmpty()) {
        allEvals.map { it.percentile }.average().roundToInt().coerceIn(1, 99)
    } else null

    NeonBackground(accentTop = NeonPurple, accentBottom = NeonCyan) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NEON MEMORY LAB",
                        color = NeonPurple,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.6.sp
                    )
                    Text(
                        text = "霓虹記憶訓練",
                        color = NeonTextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                }
                NeonIconButton(
                    icon = if (soundOn) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = "音效開關",
                    accentColor = NeonCyan,
                    active = soundOn,
                    onClick = {
                        soundOn = !soundOn
                        storage.soundEnabled = soundOn
                        if (soundOn) feedback.playTap()
                    }
                )
                Spacer(modifier = Modifier.width(8.dp))
                NeonIconButton(
                    icon = Icons.Rounded.Vibration,
                    contentDescription = "震動開關",
                    accentColor = NeonPurple,
                    active = hapticsOn,
                    onClick = {
                        hapticsOn = !hapticsOn
                        storage.hapticsEnabled = hapticsOn
                        if (hapticsOn) feedback.playTap()
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Age selector + Overall Rank Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(NeonSurface.copy(alpha = 0.92f))
                    .border(1.2.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Age Picker Pill
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(NeonCyan.copy(alpha = 0.16f))
                        .border(1.dp, NeonCyan, CircleShape)
                        .clickable {
                            feedback.playTap()
                            showAgePicker = true
                        }
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "年齡：${ageGroup.shortLabel} ▾",
                        color = NeonCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Overall Pass & Same-Age Rank Summary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (avgPercentile != null) {
                        val avgTop = (100 - avgPercentile).coerceIn(1, 99)
                        Text(
                            text = "已及格 $passedCount/4 · 同齡前 $avgTop%",
                            color = if (passedCount >= 3) NeonLime else NeonAmber,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = "完成測驗查看同齡排名",
                            color = NeonTextSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1
                        )
                    }
                }

                // Benchmark Info Button
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(NeonPurple.copy(alpha = 0.16f))
                        .border(1.dp, NeonPurple.copy(alpha = 0.7f), CircleShape)
                        .clickable {
                            feedback.playTap()
                            showBenchmarkInfo = true
                        }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "標準依據",
                            tint = NeonPurple,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "標準",
                            color = NeonTextPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2x2 Grid so ALL 4 memory games are visible immediately without scrolling!
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MemoryModeCard(
                        title = "翻牌配對",
                        subtitle = "及格：${MemoryBenchmark.flipPassMoves(ageGroup, 8)}步內(4×4)",
                        recordText = if (bestFlipMoves > 0) "最佳 $bestFlipMoves 步" else "點擊開始測驗",
                        evaluation = evalFlip,
                        accentColor = NeonPurple,
                        secondaryColor = NeonPink,
                        emblem = { EmblemFlipCards() },
                        onClick = {
                            feedback.playTap()
                            onSelectGame(ArcadeDestination.MEMORY_FLIP)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    MemoryModeCard(
                        title = "霓虹亮燈順序",
                        subtitle = "及格：記住 ${MemoryBenchmark.simonPassRounds(ageGroup)} 關",
                        recordText = if (bestSimon > 0) "最佳 $bestSimon 關" else "點擊開始測驗",
                        evaluation = evalSimon,
                        accentColor = NeonCyan,
                        secondaryColor = NeonBlue,
                        emblem = { EmblemSimonPads() },
                        onClick = {
                            feedback.playTap()
                            onSelectGame(ArcadeDestination.SIMON_SAYS)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MemoryModeCard(
                        title = "瞬間數字記憶",
                        subtitle = "及格：記住 ${MemoryBenchmark.numberPassDigits(ageGroup)} 位數",
                        recordText = if (bestDigits > 0) "最佳 $bestDigits 位數" else "點擊開始測驗",
                        evaluation = evalNumber,
                        accentColor = NeonAmber,
                        secondaryColor = NeonOrange,
                        emblem = { EmblemNumberFlash() },
                        onClick = {
                            feedback.playTap()
                            onSelectGame(ArcadeDestination.NUMBER_FLASH)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    MemoryModeCard(
                        title = "方塊位置記憶",
                        subtitle = "及格：Lv.${MemoryBenchmark.patternPassLevels(ageGroup)}（${MemoryBenchmark.patternPassLevels(ageGroup) + 2}塊）",
                        recordText = if (bestPattern > 0) "最佳 Lv.$bestPattern" else "點擊開始測驗",
                        evaluation = evalPattern,
                        accentColor = NeonLime,
                        secondaryColor = NeonCyan,
                        emblem = { EmblemGridPattern() },
                        onClick = {
                            feedback.playTap()
                            onSelectGame(ArcadeDestination.GRID_PATTERN)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "NEON MEMORY LAB · v2.1 · 同齡記憶力常模評測",
                color = NeonTextSecondary.copy(alpha = 0.55f),
                fontSize = 10.5.sp,
                letterSpacing = 1.2.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(2.dp))
        }

        if (showAgePicker) {
            NeonAgePickerDialog(
                currentAge = ageGroup,
                onSelect = { selected ->
                    feedback.playTap()
                    ageGroup = selected
                    storage.ageGroup = selected
                    storage.hasChosenAge = true
                    showAgePicker = false
                },
                onDismiss = {
                    storage.hasChosenAge = true
                    showAgePicker = false
                }
            )
        }

        if (showBenchmarkInfo) {
            NeonBenchmarkInfoDialog(
                currentAge = ageGroup,
                onDismiss = {
                    feedback.playTap()
                    showBenchmarkInfo = false
                }
            )
        }
    }
}

@Composable
private fun MemoryModeCard(
    title: String,
    subtitle: String,
    recordText: String,
    evaluation: MemoryEvaluation?,
    accentColor: Color,
    secondaryColor: Color,
    emblem: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        NeonSurfaceElevated.copy(alpha = 0.96f),
                        NeonSurface.copy(alpha = 0.94f)
                    )
                )
            )
            .border(
                width = 1.6.dp,
                brush = Brush.verticalGradient(
                    listOf(accentColor.copy(alpha = 0.85f), secondaryColor.copy(alpha = 0.25f))
                ),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top mini status pill if already evaluated
        if (evaluation != null) {
            val badgeCol = if (evaluation.passed) NeonLime else NeonRed
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(badgeCol.copy(alpha = 0.16f))
                    .border(1.dp, badgeCol.copy(alpha = 0.7f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (evaluation.passed) "✓ 及格 · 前${evaluation.topPercent}%" else "✗ 未及格 · 前${evaluation.topPercent}%",
                    color = badgeCol,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        } else {
            Spacer(modifier = Modifier.height(6.dp))
        }

        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(accentColor.copy(alpha = 0.13f))
                .border(1.2.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            emblem()
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                color = NeonTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = NeonTextSecondary,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.16f))
                .border(1.dp, accentColor.copy(alpha = 0.55f), CircleShape)
                .padding(vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = recordText,
                color = accentColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun EmblemFlipCards() {
    Canvas(modifier = Modifier.size(34.dp)) {
        val r = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        drawRoundRect(
            color = NeonPink.copy(alpha = 0.72f),
            topLeft = Offset(2.dp.toPx(), 5.dp.toPx()),
            size = Size(17.dp.toPx(), 23.dp.toPx()),
            cornerRadius = r
        )
        drawRoundRect(
            color = NeonPurple,
            topLeft = Offset(13.dp.toPx(), 3.dp.toPx()),
            size = Size(19.dp.toPx(), 25.dp.toPx()),
            cornerRadius = r
        )
        drawCircle(
            color = NeonCyan,
            radius = 3.5.dp.toPx(),
            center = Offset(22.5.dp.toPx(), 15.5.dp.toPx())
        )
    }
}

@Composable
private fun EmblemSimonPads() {
    Canvas(modifier = Modifier.size(34.dp)) {
        val gap = 3.5.dp.toPx()
        val cell = (size.width - gap) / 2f
        val r = CornerRadius(4.5.dp.toPx(), 4.5.dp.toPx())
        drawRoundRect(NeonCyan, Offset(0f, 0f), Size(cell, cell), r)
        drawRoundRect(NeonPink.copy(alpha = 0.75f), Offset(cell + gap, 0f), Size(cell, cell), r)
        drawRoundRect(NeonLime.copy(alpha = 0.75f), Offset(0f, cell + gap), Size(cell, cell), r)
        drawRoundRect(NeonAmber.copy(alpha = 0.75f), Offset(cell + gap, cell + gap), Size(cell, cell), r)
    }
}

@Composable
private fun EmblemNumberFlash() {
    Text(
        text = "739",
        color = NeonAmber,
        fontSize = 18.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.sp
    )
}

@Composable
private fun EmblemGridPattern() {
    Canvas(modifier = Modifier.size(34.dp)) {
        val gap = 2.5.dp.toPx()
        val cell = (size.width - gap * 2) / 3f
        val r = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
        val lit = setOf(0 to 0, 2 to 0, 1 to 1, 0 to 2, 2 to 2)
        for (y in 0 until 3) {
            for (x in 0 until 3) {
                val active = (x to y) in lit
                drawRoundRect(
                    color = if (active) NeonLime else NeonLime.copy(alpha = 0.2f),
                    topLeft = Offset(x * (cell + gap), y * (cell + gap)),
                    size = Size(cell, cell),
                    cornerRadius = r
                )
            }
        }
    }
}
