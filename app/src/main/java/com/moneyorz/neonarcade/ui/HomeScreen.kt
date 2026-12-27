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
import androidx.compose.material.icons.rounded.Vibration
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
import com.moneyorz.neonarcade.ui.components.NeonBackground
import com.moneyorz.neonarcade.ui.components.NeonIconButton
import com.moneyorz.neonarcade.ui.theme.*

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

    val bestFlipScore = storage.getBestMemoryScore()
    val bestSimon = storage.getBestSimonRound()
    val bestDigits = storage.getBestNumberDigits()
    val bestPattern = storage.getBestPatternLevel()

    NeonBackground(accentTop = NeonPurple, accentBottom = NeonCyan) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp)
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
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.8.sp
                    )
                    Text(
                        text = "霓虹記憶訓練",
                        color = NeonTextPrimary,
                        fontSize = 28.sp,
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

            // Subtitle badge
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(NeonSurface.copy(alpha = 0.88f))
                    .border(1.dp, NeonPurple.copy(alpha = 0.35f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "4 大記憶訓練模式 · 100% 離線 · 零廣告",
                    color = NeonTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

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
                        subtitle = "3D 翻牌找相同圖示\n三種難度 · 連擊加分",
                        recordText = if (bestFlipScore > 0) "最高 $bestFlipScore 分" else "點擊開始",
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
                        subtitle = "Simon Says 旋律燈\n記住順序 · 逐關加長",
                        recordText = if (bestSimon > 0) "最佳 $bestSimon 關" else "點擊開始",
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
                        subtitle = "閃現數字極速背誦\n挑戰最高位數極限",
                        recordText = if (bestDigits > 0) "最佳 $bestDigits 位數" else "點擊開始",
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
                        subtitle = "矩陣方塊閃爍定位\n空間記憶力全面升級",
                        recordText = if (bestPattern > 0) "最佳 Lv.$bestPattern" else "點擊開始",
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

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "NEON MEMORY LAB · v2.0",
                color = NeonTextSecondary.copy(alpha = 0.55f),
                fontSize = 11.sp,
                letterSpacing = 1.8.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun MemoryModeCard(
    title: String,
    subtitle: String,
    recordText: String,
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
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(2.dp))

        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(accentColor.copy(alpha = 0.13f))
                .border(1.2.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            emblem()
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                color = NeonTextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = subtitle,
                color = NeonTextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.16f))
                .border(1.dp, accentColor.copy(alpha = 0.55f), CircleShape)
                .padding(vertical = 6.dp),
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
    Canvas(modifier = Modifier.size(38.dp)) {
        val r = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        drawRoundRect(
            color = NeonPink.copy(alpha = 0.72f),
            topLeft = Offset(2.dp.toPx(), 6.dp.toPx()),
            size = Size(19.dp.toPx(), 25.dp.toPx()),
            cornerRadius = r
        )
        drawRoundRect(
            color = NeonPurple,
            topLeft = Offset(15.dp.toPx(), 4.dp.toPx()),
            size = Size(21.dp.toPx(), 27.dp.toPx()),
            cornerRadius = r
        )
        drawCircle(
            color = NeonCyan,
            radius = 4.dp.toPx(),
            center = Offset(25.5.dp.toPx(), 17.5.dp.toPx())
        )
    }
}

@Composable
private fun EmblemSimonPads() {
    Canvas(modifier = Modifier.size(38.dp)) {
        val gap = 4.dp.toPx()
        val cell = (size.width - gap) / 2f
        val r = CornerRadius(5.dp.toPx(), 5.dp.toPx())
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
        fontSize = 20.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.sp
    )
}

@Composable
private fun EmblemGridPattern() {
    Canvas(modifier = Modifier.size(38.dp)) {
        val gap = 3.dp.toPx()
        val cell = (size.width - gap * 2) / 3f
        val r = CornerRadius(3.dp.toPx(), 3.dp.toPx())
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
