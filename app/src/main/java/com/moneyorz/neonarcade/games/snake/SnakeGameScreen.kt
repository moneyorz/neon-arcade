package com.moneyorz.neonarcade.games.snake

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneyorz.neonarcade.audio.FeedbackEngine
import com.moneyorz.neonarcade.data.ArcadeStorage
import com.moneyorz.neonarcade.ui.components.*
import com.moneyorz.neonarcade.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

private const val GRID_SIZE = 20

data class GridPoint(val x: Int, val y: Int)

enum class SnakeDir(val dx: Int, val dy: Int) {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    fun isOpposite(other: SnakeDir): Boolean = dx + other.dx == 0 && dy + other.dy == 0
}

@Composable
fun SnakeGameScreen(
    storage: ArcadeStorage,
    feedback: FeedbackEngine,
    onBack: () -> Unit
) {
    var snake by remember {
        mutableStateOf(
            listOf(GridPoint(10, 10), GridPoint(9, 10), GridPoint(8, 10), GridPoint(7, 10))
        )
    }
    var currentDir by remember { mutableStateOf(SnakeDir.RIGHT) }
    val dirQueue = remember { ArrayDeque<SnakeDir>() }

    fun randomFreePoint(occupied: Set<GridPoint>): GridPoint {
        val candidates = mutableListOf<GridPoint>()
        for (x in 0 until GRID_SIZE) {
            for (y in 0 until GRID_SIZE) {
                val p = GridPoint(x, y)
                if (p !in occupied) candidates.add(p)
            }
        }
        return if (candidates.isEmpty()) GridPoint(0, 0) else candidates[Random.nextInt(candidates.size)]
    }

    var food by remember { mutableStateOf(GridPoint(15, 10)) }
    var bonusFood by remember { mutableStateOf<GridPoint?>(null) }
    var bonusTicksLeft by remember { mutableIntStateOf(0) }
    var foodEatenCount by remember { mutableIntStateOf(0) }

    var score by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(storage.getBestSnakeScore()) }
    var isPaused by remember { mutableStateOf(false) }
    var isGameOver by remember { mutableStateOf(false) }
    var wrapWalls by remember { mutableStateOf(false) }
    var newBest by remember { mutableStateOf(false) }
    var pulsePhase by remember { mutableIntStateOf(0) }

    fun enqueueDir(next: SnakeDir) {
        if (isGameOver) return
        if (isPaused) isPaused = false
        val lastPlanned = dirQueue.lastOrNull() ?: currentDir
        if (next != lastPlanned && !next.isOpposite(lastPlanned) && dirQueue.size < 2) {
            dirQueue.addLast(next)
            feedback.playMove()
        }
    }

    fun restart() {
        feedback.playTap()
        val initSnake = listOf(GridPoint(10, 10), GridPoint(9, 10), GridPoint(8, 10), GridPoint(7, 10))
        snake = initSnake
        currentDir = SnakeDir.RIGHT
        dirQueue.clear()
        food = randomFreePoint(initSnake.toSet())
        bonusFood = null
        bonusTicksLeft = 0
        foodEatenCount = 0
        score = 0
        isPaused = false
        isGameOver = false
        newBest = false
    }

    // Main game loop
    LaunchedEffect(isPaused, isGameOver, wrapWalls) {
        while (!isPaused && !isGameOver) {
            val tickMs = (155L - (score / 15) * 4L).coerceAtLeast(68L)
            delay(tickMs)
            pulsePhase = (pulsePhase + 1) % 6

            val dir = if (dirQueue.isNotEmpty()) dirQueue.removeFirst() else currentDir
            currentDir = dir

            val head = snake.first()
            var nx = head.x + dir.dx
            var ny = head.y + dir.dy

            if (wrapWalls) {
                nx = (nx + GRID_SIZE) % GRID_SIZE
                ny = (ny + GRID_SIZE) % GRID_SIZE
            } else if (nx !in 0 until GRID_SIZE || ny !in 0 until GRID_SIZE) {
                isGameOver = true
                feedback.playGameOver()
                break
            }

            val nextHead = GridPoint(nx, ny)
            val willEatFood = nextHead == food
            val willEatBonus = bonusFood != null && nextHead == bonusFood

            val bodyCheck = if (willEatFood) snake else snake.dropLast(1)
            if (nextHead in bodyCheck) {
                isGameOver = true
                feedback.playGameOver()
                break
            }

            val newSnake = buildList {
                add(nextHead)
                addAll(if (willEatFood) snake else snake.dropLast(1))
            }
            snake = newSnake

            if (willEatFood) {
                score += 10
                foodEatenCount++
                feedback.playScore(foodEatenCount % 6)
                val occupied = newSnake.toMutableSet().apply { bonusFood?.let { add(it) } }
                food = randomFreePoint(occupied)

                // Spawn timed golden bonus orb every 5 apples
                if (foodEatenCount % 5 == 0 && bonusFood == null) {
                    occupied.add(food)
                    bonusFood = randomFreePoint(occupied)
                    bonusTicksLeft = 36
                }
            } else if (willEatBonus) {
                score += 30
                bonusFood = null
                bonusTicksLeft = 0
                feedback.playLineClear(2)
            }

            if (bonusFood != null) {
                bonusTicksLeft--
                if (bonusTicksLeft <= 0) {
                    bonusFood = null
                }
            }

            if (score > bestScore) {
                bestScore = score
                newBest = true
                storage.saveSnakeScore(score)
            }
        }
    }

    NeonBackground(accentTop = NeonLime, accentBottom = NeonCyan) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NeonTopBar(
                title = "霓虹貪食蛇",
                accentColor = NeonLime,
                onBack = onBack,
                actions = {
                    NeonIconButton(
                        icon = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = if (isPaused) "繼續" else "暫停",
                        accentColor = NeonAmber,
                        onClick = {
                            if (!isGameOver) {
                                feedback.playTap()
                                isPaused = !isPaused
                            }
                        }
                    )
                    NeonIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "重新開始",
                        accentColor = NeonLime,
                        onClick = { restart() }
                    )
                }
            )

            // Stats + Wall mode toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeonStatChip(
                    label = "分數",
                    value = score.toString(),
                    accentColor = NeonLime,
                    modifier = Modifier.weight(1f)
                )
                NeonStatChip(
                    label = "最高分",
                    value = bestScore.toString(),
                    accentColor = NeonAmber,
                    modifier = Modifier.weight(1f)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(NeonSurface.copy(alpha = 0.92f))
                        .border(
                            1.dp,
                            if (wrapWalls) NeonCyan.copy(alpha = 0.6f) else NeonPink.copy(alpha = 0.5f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            feedback.playTap()
                            wrapWalls = !wrapWalls
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "邊界模式",
                        color = NeonTextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (wrapWalls) "穿牆" else "經典",
                        color = if (wrapWalls) NeonCyan else NeonPink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Game Canvas
            var dragX by remember { mutableFloatStateOf(0f) }
            var dragY by remember { mutableFloatStateOf(0f) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF090C1C))
                    .border(
                        width = 2.dp,
                        color = if (wrapWalls) NeonCyan.copy(alpha = 0.6f) else NeonLime.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = {
                                dragX = 0f
                                dragY = 0f
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                dragX += amount.x
                                dragY += amount.y
                                val threshold = 32f
                                if (abs(dragX) > threshold || abs(dragY) > threshold) {
                                    if (abs(dragX) > abs(dragY)) {
                                        enqueueDir(if (dragX > 0) SnakeDir.RIGHT else SnakeDir.LEFT)
                                    } else {
                                        enqueueDir(if (dragY > 0) SnakeDir.DOWN else SnakeDir.UP)
                                    }
                                    dragX = 0f
                                    dragY = 0f
                                }
                            }
                        )
                    }
                    .padding(6.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cellW = size.width / GRID_SIZE
                    val cellH = size.height / GRID_SIZE

                    // Subtle neon grid
                    val gridColor = Color(0x1439FF14)
                    for (i in 1 until GRID_SIZE) {
                        drawLine(gridColor, Offset(i * cellW, 0f), Offset(i * cellW, size.height), 1f)
                        drawLine(gridColor, Offset(0f, i * cellH), Offset(size.width, i * cellH), 1f)
                    }

                    // Draw Food with glow
                    val fx = (food.x + 0.5f) * cellW
                    val fy = (food.y + 0.5f) * cellH
                    val pulse = 0.85f + (pulsePhase % 3) * 0.08f
                    drawCircle(
                        color = NeonPink.copy(alpha = 0.28f),
                        radius = cellW * 0.62f * pulse,
                        center = Offset(fx, fy)
                    )
                    drawCircle(
                        color = NeonPink,
                        radius = cellW * 0.38f,
                        center = Offset(fx, fy)
                    )

                    // Draw Bonus Orb
                    bonusFood?.let { bf ->
                        val bx = (bf.x + 0.5f) * cellW
                        val by = (bf.y + 0.5f) * cellH
                        drawCircle(
                            color = NeonAmber.copy(alpha = 0.35f),
                            radius = cellW * 0.7f * pulse,
                            center = Offset(bx, by)
                        )
                        drawCircle(
                            color = NeonAmber,
                            radius = cellW * 0.44f,
                            center = Offset(bx, by)
                        )
                    }

                    // Draw Snake segments from tail to head
                    val total = snake.size.coerceAtLeast(1)
                    snake.asReversed().forEachIndexed { revIdx, pt ->
                        val fraction = revIdx.toFloat() / total.toFloat()
                        val segColor = lerp(NeonCyan, NeonLime, fraction)
                        val pad = if (revIdx == total - 1) 1.2f else 2.2f
                        val r = CornerRadius(cellW * 0.28f, cellW * 0.28f)

                        // Soft glow on head
                        if (revIdx == total - 1) {
                            drawRoundRect(
                                color = NeonLime.copy(alpha = 0.3f),
                                topLeft = Offset(pt.x * cellW - 2f, pt.y * cellH - 2f),
                                size = Size(cellW + 4f, cellH + 4f),
                                cornerRadius = r
                            )
                        }

                        drawRoundRect(
                            color = segColor,
                            topLeft = Offset(pt.x * cellW + pad, pt.y * cellH + pad),
                            size = Size(cellW - pad * 2, cellH - pad * 2),
                            cornerRadius = r
                        )
                    }

                    // Eyes on snake head
                    val head = snake.first()
                    val cx = (head.x + 0.5f) * cellW
                    val cy = (head.y + 0.5f) * cellH
                    val eyeOffset = cellW * 0.18f
                    val eyeForward = cellW * 0.15f
                    val (e1, e2) = when (currentDir) {
                        SnakeDir.RIGHT -> Offset(cx + eyeForward, cy - eyeOffset) to Offset(cx + eyeForward, cy + eyeOffset)
                        SnakeDir.LEFT -> Offset(cx - eyeForward, cy - eyeOffset) to Offset(cx - eyeForward, cy + eyeOffset)
                        SnakeDir.UP -> Offset(cx - eyeOffset, cy - eyeForward) to Offset(cx + eyeOffset, cy - eyeForward)
                        SnakeDir.DOWN -> Offset(cx - eyeOffset, cy + eyeForward) to Offset(cx + eyeOffset, cy + eyeForward)
                    }
                    drawCircle(NeonBgDeep, radius = cellW * 0.09f, center = e1)
                    drawCircle(NeonBgDeep, radius = cellW * 0.09f, center = e2)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Tactile Neon D-Pad Controls
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 14.dp)
            ) {
                DPadButton(Icons.Rounded.KeyboardArrowUp, "上") { enqueueDir(SnakeDir.UP) }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DPadButton(Icons.Rounded.KeyboardArrowLeft, "左") { enqueueDir(SnakeDir.LEFT) }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(NeonSurface)
                            .border(1.dp, NeonLime.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🐍", fontSize = 18.sp)
                    }
                    DPadButton(Icons.Rounded.KeyboardArrowRight, "右") { enqueueDir(SnakeDir.RIGHT) }
                }
                Spacer(modifier = Modifier.height(6.dp))
                DPadButton(Icons.Rounded.KeyboardArrowDown, "下") { enqueueDir(SnakeDir.DOWN) }
            }
        }

        if (isPaused && !isGameOver) {
            NeonOverlayDialog(
                title = "遊戲暫停",
                subtitle = "目前分數：$score\n隨時可以繼續挑戰！",
                accentColor = NeonLime,
                primaryButtonText = "繼續遊戲",
                onPrimaryClick = {
                    feedback.playTap()
                    isPaused = false
                },
                secondaryButtonText = "重新開始",
                onSecondaryClick = { restart() }
            )
        }

        if (isGameOver) {
            NeonOverlayDialog(
                title = "撞到了！",
                subtitle = "本次分數：$score\n蛇身長度：${snake.size}",
                accentColor = NeonLime,
                highlightBadge = if (newBest) "NEW HIGH SCORE!" else null,
                primaryButtonText = "再玩一局",
                onPrimaryClick = { restart() },
                secondaryButtonText = "返回大廳",
                onSecondaryClick = onBack
            )
        }
    }
}

@Composable
private fun DPadButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(64.dp, 54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(NeonSurfaceElevated)
            .border(1.5.dp, NeonLime.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = NeonLime,
            modifier = Modifier.size(34.dp)
        )
    }
}
