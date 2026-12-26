package com.moneyorz.neonarcade.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneyorz.neonarcade.audio.FeedbackEngine
import com.moneyorz.neonarcade.data.ArcadeStorage
import com.moneyorz.neonarcade.ui.components.NeonBackground
import com.moneyorz.neonarcade.ui.components.NeonIconButton
import com.moneyorz.neonarcade.ui.theme.*

enum class ArcadeDestination {
    HOME,
    GAME_2048,
    SNAKE,
    TETRIS,
    MEMORY
}

@Composable
fun HomeScreen(
    storage: ArcadeStorage,
    feedback: FeedbackEngine,
    onSelectGame: (ArcadeDestination) -> Unit
) {
    var soundOn by remember { mutableStateOf(storage.soundEnabled) }
    var hapticsOn by remember { mutableStateOf(storage.hapticsEnabled) }

    val best2048 = storage.getBest2048Score()
    val bestSnake = storage.getBestSnakeScore()
    val bestTetris = storage.getBestTetrisScore()
    val bestMemoryScore = storage.getBestMemoryScore()

    NeonBackground(accentTop = NeonCyan, accentBottom = NeonPink) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NEON ARCADE",
                        color = NeonCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    )
                    Text(
                        text = "霓虹遊樂場",
                        color = NeonTextPrimary,
                        fontSize = 30.sp,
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

            // Glowing subtitle pill
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(NeonSurface.copy(alpha = 0.85f))
                    .border(1.dp, NeonCyan.copy(alpha = 0.3f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "4 款經典離線小遊戲 · 無廣告 · 隨時開玩",
                    color = NeonTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Game Card 1: 2048
            NeonGameCard(
                title = "霓虹 2048",
                subtitle = "滑動合併數字，挑戰 2048 與無限高分",
                badgeText = if (best2048 > 0) "最高分 $best2048" else "尚未挑戰",
                accentColor = NeonCyan,
                secondaryColor = NeonBlue,
                emblem = { Emblem2048() },
                onClick = {
                    feedback.playTap()
                    onSelectGame(ArcadeDestination.GAME_2048)
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Game Card 2: Snake
            NeonGameCard(
                title = "霓虹貪食蛇",
                subtitle = "經典 / 穿牆雙模式，支援滑動與方向鍵",
                badgeText = if (bestSnake > 0) "最高分 $bestSnake" else "尚未挑戰",
                accentColor = NeonLime,
                secondaryColor = NeonCyan,
                emblem = { EmblemSnake() },
                onClick = {
                    feedback.playTap()
                    onSelectGame(ArcadeDestination.SNAKE)
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Game Card 3: Tetris
            NeonGameCard(
                title = "霓虹俄羅斯方塊",
                subtitle = "落點預覽、暫存方塊、消行連擊加速",
                badgeText = if (bestTetris > 0) "最高分 $bestTetris" else "尚未挑戰",
                accentColor = NeonPink,
                secondaryColor = NeonAmber,
                emblem = { EmblemTetris() },
                onClick = {
                    feedback.playTap()
                    onSelectGame(ArcadeDestination.TETRIS)
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Game Card 4: Memory Match
            NeonGameCard(
                title = "霓虹記憶配對",
                subtitle = "翻牌配對大考驗，三種難度與連擊加分",
                badgeText = if (bestMemoryScore > 0) "最高分 $bestMemoryScore" else "尚未挑戰",
                accentColor = NeonPurple,
                secondaryColor = NeonPink,
                emblem = { EmblemMemory() },
                onClick = {
                    feedback.playTap()
                    onSelectGame(ArcadeDestination.MEMORY)
                }
            )

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "PURE KOTLIN · OFFLINE ARCADE v1.0",
                color = NeonTextSecondary.copy(alpha = 0.55f),
                fontSize = 11.sp,
                letterSpacing = 1.6.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun NeonGameCard(
    title: String,
    subtitle: String,
    badgeText: String,
    accentColor: Color,
    secondaryColor: Color,
    emblem: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        NeonSurfaceElevated.copy(alpha = 0.95f),
                        NeonSurface.copy(alpha = 0.92f)
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.horizontalGradient(
                    listOf(accentColor.copy(alpha = 0.8f), secondaryColor.copy(alpha = 0.25f))
                ),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Neon Icon Box
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(accentColor.copy(alpha = 0.12f))
                .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            emblem()
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    color = NeonTextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = NeonTextSecondary,
                fontSize = 12.5.sp,
                lineHeight = 17.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "PLAY ▶",
                    color = accentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun Emblem2048() {
    Canvas(modifier = Modifier.size(40.dp)) {
        val gap = 4.dp.toPx()
        val cell = (size.width - gap) / 2f
        val r = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        drawRoundRect(NeonCyan.copy(alpha = 0.35f), Offset(0f, 0f), Size(cell, cell), r)
        drawRoundRect(NeonCyan.copy(alpha = 0.7f), Offset(cell + gap, 0f), Size(cell, cell), r)
        drawRoundRect(NeonBlue.copy(alpha = 0.8f), Offset(0f, cell + gap), Size(cell, cell), r)
        drawRoundRect(NeonCyan, Offset(cell + gap, cell + gap), Size(cell, cell), r)
    }
}

@Composable
private fun EmblemSnake() {
    Canvas(modifier = Modifier.size(40.dp)) {
        val cell = size.width / 4f
        val r = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        val pts = listOf(
            0 to 2, 1 to 2, 1 to 1, 2 to 1, 3 to 1
        )
        pts.forEachIndexed { idx, (gx, gy) ->
            val alpha = 0.45f + idx * 0.13f
            drawRoundRect(
                color = NeonLime.copy(alpha = alpha.coerceAtMost(1f)),
                topLeft = Offset(gx * cell + 1f, gy * cell + 1f),
                size = Size(cell - 2f, cell - 2f),
                cornerRadius = r
            )
        }
        drawCircle(
            color = NeonPink,
            radius = cell * 0.42f,
            center = Offset(3.5f * cell, 3.2f * cell)
        )
    }
}

@Composable
private fun EmblemTetris() {
    Canvas(modifier = Modifier.size(40.dp)) {
        val cell = size.width / 4f
        val r = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
        // T-piece in neon pink
        val tBlocks = listOf(1 to 0, 0 to 1, 1 to 1, 2 to 1)
        tBlocks.forEach { (gx, gy) ->
            drawRoundRect(
                color = NeonPink,
                topLeft = Offset(gx * cell + 1.5f, gy * cell + 1.5f),
                size = Size(cell - 3f, cell - 3f),
                cornerRadius = r
            )
        }
        // Bottom L blocks in amber
        val bBlocks = listOf(1 to 3, 2 to 3, 3 to 3, 3 to 2)
        bBlocks.forEach { (gx, gy) ->
            drawRoundRect(
                color = NeonAmber,
                topLeft = Offset(gx * cell + 1.5f, gy * cell + 1.5f),
                size = Size(cell - 3f, cell - 3f),
                cornerRadius = r
            )
        }
    }
}

@Composable
private fun EmblemMemory() {
    Canvas(modifier = Modifier.size(40.dp)) {
        val r = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        // Back card
        drawRoundRect(
            color = NeonPink.copy(alpha = 0.7f),
            topLeft = Offset(2.dp.toPx(), 6.dp.toPx()),
            size = Size(20.dp.toPx(), 26.dp.toPx()),
            cornerRadius = r
        )
        // Front card
        drawRoundRect(
            color = NeonPurple,
            topLeft = Offset(16.dp.toPx(), 4.dp.toPx()),
            size = Size(22.dp.toPx(), 28.dp.toPx()),
            cornerRadius = r
        )
        // Star dot on front card
        drawCircle(
            color = NeonCyan,
            radius = 4.dp.toPx(),
            center = Offset(27.dp.toPx(), 18.dp.toPx())
        )
    }
}
