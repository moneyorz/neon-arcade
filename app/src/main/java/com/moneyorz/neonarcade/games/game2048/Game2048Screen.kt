package com.moneyorz.neonarcade.games.game2048

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneyorz.neonarcade.audio.FeedbackEngine
import com.moneyorz.neonarcade.data.ArcadeStorage
import com.moneyorz.neonarcade.ui.components.*
import com.moneyorz.neonarcade.ui.theme.*
import kotlin.math.abs
import kotlin.random.Random

enum class MoveDir { UP, DOWN, LEFT, RIGHT }

data class Board2048Snapshot(
    val grid: List<List<Int>>,
    val score: Int
)

object Game2048Logic {
    fun createInitialGrid(): List<List<Int>> {
        val board = MutableList(4) { MutableList(4) { 0 } }
        spawnTile(board)
        spawnTile(board)
        return board.map { it.toList() }
    }

    private fun spawnTile(board: MutableList<MutableList<Int>>): Pair<Int, Int>? {
        val empty = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until 4) {
            for (c in 0 until 4) {
                if (board[r][c] == 0) empty.add(r to c)
            }
        }
        if (empty.isEmpty()) return null
        val (r, c) = empty[Random.nextInt(empty.size)]
        board[r][c] = if (Random.nextFloat() < 0.9f) 2 else 4
        return r to c
    }

    data class MoveOutcome(
        val grid: List<List<Int>>,
        val gainedScore: Int,
        val moved: Boolean,
        val mergedCells: Set<Pair<Int, Int>>,
        val spawnedCell: Pair<Int, Int>?
    )

    fun move(grid: List<List<Int>>, dir: MoveDir): MoveOutcome {
        val mutable = grid.map { it.toMutableList() }.toMutableList()
        var gained = 0
        var moved = false
        val merged = mutableSetOf<Pair<Int, Int>>()

        fun slideLine(values: List<Int>): Triple<List<Int>, Int, List<Int>> {
            val nonZero = values.filter { it != 0 }
            val result = mutableListOf<Int>()
            val mergedIdx = mutableListOf<Int>()
            var lineGain = 0
            var i = 0
            while (i < nonZero.size) {
                if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
                    val v = nonZero[i] * 2
                    result.add(v)
                    mergedIdx.add(result.lastIndex)
                    lineGain += v
                    i += 2
                } else {
                    result.add(nonZero[i])
                    i += 1
                }
            }
            while (result.size < 4) result.add(0)
            return Triple(result, lineGain, mergedIdx)
        }

        when (dir) {
            MoveDir.LEFT -> {
                for (r in 0 until 4) {
                    val orig = mutable[r].toList()
                    val (res, g, mIdx) = slideLine(orig)
                    if (res != orig) moved = true
                    gained += g
                    for (c in 0 until 4) mutable[r][c] = res[c]
                    mIdx.forEach { merged.add(r to it) }
                }
            }
            MoveDir.RIGHT -> {
                for (r in 0 until 4) {
                    val orig = mutable[r].reversed()
                    val (res, g, mIdx) = slideLine(orig)
                    val restored = res.reversed()
                    if (restored != mutable[r]) moved = true
                    gained += g
                    for (c in 0 until 4) mutable[r][c] = restored[c]
                    mIdx.forEach { merged.add(r to (3 - it)) }
                }
            }
            MoveDir.UP -> {
                for (c in 0 until 4) {
                    val orig = (0 until 4).map { mutable[it][c] }
                    val (res, g, mIdx) = slideLine(orig)
                    if (res != orig) moved = true
                    gained += g
                    for (r in 0 until 4) mutable[r][c] = res[r]
                    mIdx.forEach { merged.add(it to c) }
                }
            }
            MoveDir.DOWN -> {
                for (c in 0 until 4) {
                    val orig = (3 downTo 0).map { mutable[it][c] }
                    val (res, g, mIdx) = slideLine(orig)
                    val restored = res.reversed()
                    val currentCol = (0 until 4).map { mutable[it][c] }
                    if (restored != currentCol) moved = true
                    gained += g
                    for (r in 0 until 4) mutable[r][c] = restored[r]
                    mIdx.forEach { merged.add((3 - it) to c) }
                }
            }
        }

        val spawned = if (moved) spawnTile(mutable) else null
        return MoveOutcome(
            grid = mutable.map { it.toList() },
            gainedScore = gained,
            moved = moved,
            mergedCells = merged,
            spawnedCell = spawned
        )
    }

    fun hasMovesAvailable(grid: List<List<Int>>): Boolean {
        for (r in 0 until 4) {
            for (c in 0 until 4) {
                val v = grid[r][c]
                if (v == 0) return true
                if (r + 1 < 4 && grid[r + 1][c] == v) return true
                if (c + 1 < 4 && grid[r][c + 1] == v) return true
            }
        }
        return false
    }

    fun maxTile(grid: List<List<Int>>): Int = grid.maxOf { row -> row.maxOrNull() ?: 0 }
}

@Composable
fun Game2048Screen(
    storage: ArcadeStorage,
    feedback: FeedbackEngine,
    onBack: () -> Unit
) {
    var grid by remember { mutableStateOf(Game2048Logic.createInitialGrid()) }
    var score by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(storage.getBest2048Score()) }
    var history by remember { mutableStateOf<List<Board2048Snapshot>>(emptyList()) }
    var mergedCells by remember { mutableStateOf<Set<Pair<Int, Int>>>(emptySet()) }
    var spawnedCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var moveCounter by remember { mutableIntStateOf(0) }
    var isGameOver by remember { mutableStateOf(false) }
    var hasWon2048 by remember { mutableStateOf(false) }
    var showWinDialog by remember { mutableStateOf(false) }
    var newBestAchieved by remember { mutableStateOf(false) }

    fun restart() {
        feedback.playTap()
        grid = Game2048Logic.createInitialGrid()
        score = 0
        history = emptyList()
        mergedCells = emptySet()
        spawnedCell = null
        isGameOver = false
        hasWon2048 = false
        showWinDialog = false
        newBestAchieved = false
    }

    fun undo() {
        val last = history.lastOrNull() ?: return
        feedback.playMove()
        grid = last.grid
        score = last.score
        history = history.dropLast(1)
        mergedCells = emptySet()
        spawnedCell = null
        isGameOver = false
    }

    fun applyMove(dir: MoveDir) {
        if (isGameOver || showWinDialog) return
        val outcome = Game2048Logic.move(grid, dir)
        if (!outcome.moved) return

        history = (history + Board2048Snapshot(grid, score)).takeLast(15)
        grid = outcome.grid
        score += outcome.gainedScore
        mergedCells = outcome.mergedCells
        spawnedCell = outcome.spawnedCell
        moveCounter++

        val maxTile = Game2048Logic.maxTile(grid)
        if (score > bestScore) {
            bestScore = score
            newBestAchieved = true
        }
        storage.save2048Record(score, maxTile)

        if (outcome.gainedScore > 0) {
            val boost = (outcome.gainedScore / 32).coerceAtMost(8)
            feedback.playScore(boost)
        } else {
            feedback.playMove()
        }

        if (!hasWon2048 && maxTile >= 2048) {
            hasWon2048 = true
            showWinDialog = true
            feedback.playVictory()
        } else if (!Game2048Logic.hasMovesAvailable(grid)) {
            isGameOver = true
            feedback.playGameOver()
        }
    }

    NeonBackground(accentTop = NeonCyan, accentBottom = NeonBlue) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NeonTopBar(
                title = "霓虹 2048",
                accentColor = NeonCyan,
                onBack = onBack,
                actions = {
                    NeonIconButton(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "復原一步",
                        accentColor = NeonAmber,
                        active = history.isNotEmpty(),
                        onClick = { undo() }
                    )
                    NeonIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "重新開始",
                        accentColor = NeonCyan,
                        onClick = { restart() }
                    )
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // HUD Score Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NeonStatChip(
                    label = "目前分數",
                    value = score.toString(),
                    accentColor = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                NeonStatChip(
                    label = "最高紀錄",
                    value = bestScore.toString(),
                    accentColor = NeonAmber,
                    modifier = Modifier.weight(1f)
                )
                NeonStatChip(
                    label = "最大方塊",
                    value = Game2048Logic.maxTile(grid).toString(),
                    accentColor = NeonPurple,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // 4x4 Swipeable Neon Board
            var dragX by remember { mutableFloatStateOf(0f) }
            var dragY by remember { mutableFloatStateOf(0f) }
            var handledDrag by remember { mutableStateOf(false) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(NeonSurface.copy(alpha = 0.94f))
                    .border(1.5.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = {
                                dragX = 0f
                                dragY = 0f
                                handledDrag = false
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (handledDrag) return@detectDragGestures
                                dragX += dragAmount.x
                                dragY += dragAmount.y
                                val threshold = 48f
                                if (abs(dragX) > threshold || abs(dragY) > threshold) {
                                    handledDrag = true
                                    if (abs(dragX) > abs(dragY)) {
                                        applyMove(if (dragX > 0) MoveDir.RIGHT else MoveDir.LEFT)
                                    } else {
                                        applyMove(if (dragY > 0) MoveDir.DOWN else MoveDir.UP)
                                    }
                                }
                            }
                        )
                    }
                    .padding(10.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (r in 0 until 4) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (c in 0 until 4) {
                                val value = grid[r][c]
                                val isMerged = (r to c) in mergedCells
                                val isSpawned = (r to c) == spawnedCell
                                Tile2048Cell(
                                    value = value,
                                    highlightKey = if (isMerged || isSpawned) moveCounter else 0,
                                    isMerged = isMerged,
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

            // Hint & Quick Undo bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "在棋盤上滑動合併相同數字",
                    color = NeonTextSecondary,
                    fontSize = 13.sp
                )
                Text(
                    text = "可復原 ${history.size} 步",
                    color = if (history.isNotEmpty()) NeonAmber else NeonTextSecondary.copy(alpha = 0.5f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (showWinDialog) {
            NeonOverlayDialog(
                title = "達成 2048！",
                subtitle = "太強了！目前分數 $score\n你要繼續挑戰 4096 嗎？",
                accentColor = NeonAmber,
                highlightBadge = "VICTORY · 2048",
                primaryButtonText = "繼續挑戰更高分",
                onPrimaryClick = {
                    feedback.playTap()
                    showWinDialog = false
                },
                secondaryButtonText = "重新開始",
                onSecondaryClick = { restart() }
            )
        } else if (isGameOver) {
            NeonOverlayDialog(
                title = "遊戲結束",
                subtitle = "本次分數：$score\n最高方塊：${Game2048Logic.maxTile(grid)}",
                accentColor = NeonCyan,
                highlightBadge = if (newBestAchieved) "NEW HIGH SCORE!" else null,
                primaryButtonText = "再玩一局",
                onPrimaryClick = { restart() },
                secondaryButtonText = "返回大廳",
                onSecondaryClick = onBack
            )
        }
    }
}

@Composable
private fun Tile2048Cell(
    value: Int,
    highlightKey: Int,
    isMerged: Boolean,
    modifier: Modifier = Modifier
) {
    var pulse by remember { mutableStateOf(false) }
    LaunchedEffect(highlightKey, value) {
        if (highlightKey > 0 && value > 0) {
            pulse = true
            kotlinx.coroutines.delay(90)
            pulse = false
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (pulse) (if (isMerged) 1.09f else 0.90f) else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tileScale"
    )

    val (bgColor, borderColor, textColor) = tileStyle(value)
    val fontSize = when {
        value < 100 -> 28.sp
        value < 1000 -> 24.sp
        value < 10000 -> 20.sp
        else -> 16.sp
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (value == 0) {
                    Brush.verticalGradient(listOf(Color(0xFF0B0E1F), Color(0xFF0E1228)))
                } else {
                    Brush.verticalGradient(listOf(bgColor.copy(alpha = 0.28f), bgColor.copy(alpha = 0.14f)))
                }
            )
            .border(
                width = if (value >= 128) 2.dp else 1.2.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (value > 0) {
            Text(
                text = value.toString(),
                color = textColor,
                fontSize = fontSize,
                fontWeight = FontWeight.Black
            )
        }
    }
}

private fun tileStyle(value: Int): Triple<Color, Color, Color> = when (value) {
    0 -> Triple(Color.Transparent, Color(0x22FFFFFF), Color.Transparent)
    2 -> Triple(Color(0xFF38BDF8), Color(0x8838BDF8), Color(0xFFE0F7FF))
    4 -> Triple(NeonCyan, Color(0xBB00F5FF), NeonCyan)
    8 -> Triple(NeonLime, Color(0xBB39FF14), NeonLime)
    16 -> Triple(Color(0xFF00E5A0), Color(0xCC00E5A0), Color(0xFF6EFFCE))
    32 -> Triple(NeonAmber, Color(0xCCFFB800), NeonAmber)
    64 -> Triple(NeonOrange, Color(0xDDFF6B00), Color(0xFFFF9A4D))
    128 -> Triple(NeonPink, Color(0xEEFF2A85), Color(0xFFFF70AE))
    256 -> Triple(NeonPurple, Color(0xEEB54BFF), Color(0xFFD599FF))
    512 -> Triple(Color(0xFF6366F1), Color(0xFF818CF8), Color(0xFFC7D2FE))
    1024 -> Triple(Color(0xFFEC4899), Color(0xFFF472B6), Color(0xFFFCE7F3))
    2048 -> Triple(NeonAmber, NeonAmber, Color(0xFFFFF7D6))
    else -> Triple(NeonCyan, NeonPink, NeonTextPrimary)
}
