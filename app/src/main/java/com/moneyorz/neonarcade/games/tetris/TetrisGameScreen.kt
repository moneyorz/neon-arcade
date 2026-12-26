package com.moneyorz.neonarcade.games.tetris

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.drawscope.Stroke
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

private const val BOARD_W = 10
private const val BOARD_H = 20

enum class TetrominoType(val color: Color, val shapes: List<List<Pair<Int, Int>>>) {
    I(
        NeonCyan,
        listOf(
            listOf(0 to 1, 1 to 1, 2 to 1, 3 to 1),
            listOf(2 to 0, 2 to 1, 2 to 2, 2 to 3),
            listOf(0 to 2, 1 to 2, 2 to 2, 3 to 2),
            listOf(1 to 0, 1 to 1, 1 to 2, 1 to 3)
        )
    ),
    O(
        NeonAmber,
        listOf(
            listOf(1 to 0, 2 to 0, 1 to 1, 2 to 1),
            listOf(1 to 0, 2 to 0, 1 to 1, 2 to 1),
            listOf(1 to 0, 2 to 0, 1 to 1, 2 to 1),
            listOf(1 to 0, 2 to 0, 1 to 1, 2 to 1)
        )
    ),
    T(
        NeonPurple,
        listOf(
            listOf(1 to 0, 0 to 1, 1 to 1, 2 to 1),
            listOf(1 to 0, 1 to 1, 2 to 1, 1 to 2),
            listOf(0 to 1, 1 to 1, 2 to 1, 1 to 2),
            listOf(1 to 0, 0 to 1, 1 to 1, 1 to 2)
        )
    ),
    S(
        NeonLime,
        listOf(
            listOf(1 to 0, 2 to 0, 0 to 1, 1 to 1),
            listOf(1 to 0, 1 to 1, 2 to 1, 2 to 2),
            listOf(1 to 1, 2 to 1, 0 to 2, 1 to 2),
            listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2)
        )
    ),
    Z(
        NeonPink,
        listOf(
            listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1),
            listOf(2 to 0, 1 to 1, 2 to 1, 1 to 2),
            listOf(0 to 1, 1 to 1, 1 to 2, 2 to 2),
            listOf(1 to 0, 0 to 1, 1 to 1, 0 to 2)
        )
    ),
    J(
        NeonBlue,
        listOf(
            listOf(0 to 0, 0 to 1, 1 to 1, 2 to 1),
            listOf(1 to 0, 2 to 0, 1 to 1, 1 to 2),
            listOf(0 to 1, 1 to 1, 2 to 1, 2 to 2),
            listOf(1 to 0, 1 to 1, 0 to 2, 1 to 2)
        )
    ),
    L(
        NeonOrange,
        listOf(
            listOf(2 to 0, 0 to 1, 1 to 1, 2 to 1),
            listOf(1 to 0, 1 to 1, 1 to 2, 2 to 2),
            listOf(0 to 1, 1 to 1, 2 to 1, 0 to 2),
            listOf(0 to 0, 1 to 0, 1 to 1, 1 to 2)
        )
    )
}

data class ActivePiece(
    val type: TetrominoType,
    val rotation: Int = 0,
    val x: Int = 3,
    val y: Int = 0
) {
    fun cells(): List<Pair<Int, Int>> =
        type.shapes[rotation % 4].map { (dx, dy) -> (x + dx) to (y + dy) }
}

private class BagRandomizer {
    private val bag = mutableListOf<TetrominoType>()
    fun next(): TetrominoType {
        if (bag.isEmpty()) {
            bag.addAll(TetrominoType.entries.shuffled())
        }
        return bag.removeAt(bag.lastIndex)
    }
    fun reset() {
        bag.clear()
    }
}

@Composable
fun TetrisGameScreen(
    storage: ArcadeStorage,
    feedback: FeedbackEngine,
    onBack: () -> Unit
) {
    val bag = remember { BagRandomizer() }

    var board by remember { mutableStateOf(List(BOARD_H) { List<Color?>(BOARD_W) { null } }) }
    var currentPiece by remember { mutableStateOf(ActivePiece(bag.next())) }
    var nextType by remember { mutableStateOf(bag.next()) }
    var holdType by remember { mutableStateOf<TetrominoType?>(null) }
    var holdUsedThisTurn by remember { mutableStateOf(false) }

    var score by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(storage.getBestTetrisScore()) }
    var linesCleared by remember { mutableIntStateOf(0) }
    var level by remember { mutableIntStateOf(1) }
    var isPaused by remember { mutableStateOf(false) }
    var isGameOver by remember { mutableStateOf(false) }
    var newBest by remember { mutableStateOf(false) }

    fun isValid(piece: ActivePiece, grid: List<List<Color?>> = board): Boolean {
        return piece.cells().all { (cx, cy) ->
            cx in 0 until BOARD_W && cy < BOARD_H && (cy < 0 || grid[cy][cx] == null)
        }
    }

    fun ghostPiece(piece: ActivePiece): ActivePiece {
        var ghost = piece
        while (isValid(ghost.copy(y = ghost.y + 1))) {
            ghost = ghost.copy(y = ghost.y + 1)
        }
        return ghost
    }

    fun updateRecords(newScore: Int, newLines: Int) {
        if (newScore > bestScore) {
            bestScore = newScore
            newBest = true
        }
        storage.saveTetrisRecord(newScore, newLines)
    }

    fun lockPiece(piece: ActivePiece) {
        val mutable = board.map { it.toMutableList() }.toMutableList()
        for ((cx, cy) in piece.cells()) {
            if (cy in 0 until BOARD_H && cx in 0 until BOARD_W) {
                mutable[cy][cx] = piece.type.color
            }
        }

        // Clear completed lines
        val remaining = mutable.filter { row -> row.any { it == null } }
        val cleared = BOARD_H - remaining.size
        val rebuilt = MutableList(cleared) { MutableList<Color?>(BOARD_W) { null } }
        rebuilt.addAll(remaining)
        board = rebuilt.map { it.toList() }

        if (cleared > 0) {
            val basePts = when (cleared) {
                1 -> 100
                2 -> 300
                3 -> 500
                else -> 800
            }
            score += basePts * level
            linesCleared += cleared
            level = 1 + (linesCleared / 10)
            feedback.playLineClear(cleared)
            updateRecords(score, linesCleared)
        } else {
            feedback.playMove()
        }

        val spawned = ActivePiece(nextType)
        nextType = bag.next()
        holdUsedThisTurn = false

        if (!isValid(spawned, board)) {
            isGameOver = true
            feedback.playGameOver()
        } else {
            currentPiece = spawned
        }
    }

    fun moveHorizontal(dx: Int) {
        if (isPaused || isGameOver) return
        val moved = currentPiece.copy(x = currentPiece.x + dx)
        if (isValid(moved)) {
            currentPiece = moved
            feedback.playMove()
        }
    }

    fun rotatePiece() {
        if (isPaused || isGameOver) return
        val nextRot = (currentPiece.rotation + 1) % 4
        val kicks = listOf(0 to 0, -1 to 0, 1 to 0, -2 to 0, 2 to 0, 0 to -1)
        for ((kx, ky) in kicks) {
            val candidate = currentPiece.copy(
                rotation = nextRot,
                x = currentPiece.x + kx,
                y = currentPiece.y + ky
            )
            if (isValid(candidate)) {
                currentPiece = candidate
                feedback.playTap()
                return
            }
        }
    }

    fun softDrop() {
        if (isPaused || isGameOver) return
        val down = currentPiece.copy(y = currentPiece.y + 1)
        if (isValid(down)) {
            currentPiece = down
            score += 1
            updateRecords(score, linesCleared)
        } else {
            lockPiece(currentPiece)
        }
    }

    fun hardDrop() {
        if (isPaused || isGameOver) return
        val ghost = ghostPiece(currentPiece)
        val dropDist = (ghost.y - currentPiece.y).coerceAtLeast(0)
        score += dropDist * 2
        updateRecords(score, linesCleared)
        feedback.playTap()
        lockPiece(ghost)
    }

    fun holdPiece() {
        if (isPaused || isGameOver || holdUsedThisTurn) return
        feedback.playTap()
        val existingHold = holdType
        holdType = currentPiece.type
        val nextActive = if (existingHold != null) {
            ActivePiece(existingHold)
        } else {
            val popped = nextType
            nextType = bag.next()
            ActivePiece(popped)
        }
        if (isValid(nextActive)) {
            currentPiece = nextActive
            holdUsedThisTurn = true
        }
    }

    fun restart() {
        feedback.playTap()
        bag.reset()
        board = List(BOARD_H) { List<Color?>(BOARD_W) { null } }
        currentPiece = ActivePiece(bag.next())
        nextType = bag.next()
        holdType = null
        holdUsedThisTurn = false
        score = 0
        linesCleared = 0
        level = 1
        isPaused = false
        isGameOver = false
        newBest = false
    }

    // Gravity loop
    LaunchedEffect(isPaused, isGameOver, level) {
        while (!isPaused && !isGameOver) {
            val fallMs = (680L - (level - 1) * 58L).coerceAtLeast(95L)
            delay(fallMs)
            val down = currentPiece.copy(y = currentPiece.y + 1)
            if (isValid(down)) {
                currentPiece = down
            } else {
                lockPiece(currentPiece)
            }
        }
    }

    NeonBackground(accentTop = NeonPink, accentBottom = NeonAmber) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NeonTopBar(
                title = "霓虹俄羅斯方塊",
                accentColor = NeonPink,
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
                        accentColor = NeonPink,
                        onClick = { restart() }
                    )
                }
            )

            // Main Playfield + Right Side Info Panel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Playfield Canvas (10 x 20 aspect ratio)
                var dragAccumX by remember { mutableFloatStateOf(0f) }
                var dragAccumY by remember { mutableFloatStateOf(0f) }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(BOARD_W.toFloat() / BOARD_H.toFloat())
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF090C1C))
                            .border(2.dp, NeonPink.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragAccumX = 0f
                                        dragAccumY = 0f
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragAccumX += amount.x
                                        dragAccumY += amount.y
                                        val stepX = 42f
                                        val stepY = 48f
                                        if (abs(dragAccumX) >= stepX && abs(dragAccumX) > abs(dragAccumY)) {
                                            moveHorizontal(if (dragAccumX > 0) 1 else -1)
                                            dragAccumX = 0f
                                            dragAccumY = 0f
                                        } else if (dragAccumY >= stepY) {
                                            softDrop()
                                            dragAccumY = 0f
                                        }
                                    }
                                )
                            }
                            .padding(4.dp)
                    ) {
                        val ghost = ghostPiece(currentPiece)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cellW = size.width / BOARD_W
                            val cellH = size.height / BOARD_H
                            val gridCol = Color(0x16FF2A85)

                            for (x in 1 until BOARD_W) {
                                drawLine(gridCol, Offset(x * cellW, 0f), Offset(x * cellW, size.height), 1f)
                            }
                            for (y in 1 until BOARD_H) {
                                drawLine(gridCol, Offset(0f, y * cellH), Offset(size.width, y * cellH), 1f)
                            }

                            fun drawCell(cx: Int, cy: Int, color: Color, ghostOnly: Boolean = false) {
                                if (cy < 0 || cy >= BOARD_H || cx < 0 || cx >= BOARD_W) return
                                val pad = 1.6f
                                val tl = Offset(cx * cellW + pad, cy * cellH + pad)
                                val sz = Size(cellW - pad * 2, cellH - pad * 2)
                                val r = CornerRadius(4f, 4f)
                                if (ghostOnly) {
                                    drawRoundRect(
                                        color = color.copy(alpha = 0.16f),
                                        topLeft = tl,
                                        size = sz,
                                        cornerRadius = r
                                    )
                                    drawRoundRect(
                                        color = color.copy(alpha = 0.5f),
                                        topLeft = tl,
                                        size = sz,
                                        cornerRadius = r,
                                        style = Stroke(width = 1.5f)
                                    )
                                } else {
                                    drawRoundRect(
                                        color = color.copy(alpha = 0.88f),
                                        topLeft = tl,
                                        size = sz,
                                        cornerRadius = r
                                    )
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.35f),
                                        topLeft = Offset(tl.x + 2f, tl.y + 2f),
                                        size = Size((sz.width - 4f).coerceAtLeast(1f), (sz.height * 0.28f).coerceAtLeast(1f)),
                                        cornerRadius = CornerRadius(2f, 2f)
                                    )
                                }
                            }

                            // Locked board blocks
                            for (r in 0 until BOARD_H) {
                                for (c in 0 until BOARD_W) {
                                    board[r][c]?.let { col -> drawCell(c, r, col) }
                                }
                            }

                            // Ghost preview
                            for ((gx, gy) in ghost.cells()) {
                                drawCell(gx, gy, currentPiece.type.color, ghostOnly = true)
                            }

                            // Active piece
                            for ((px, py) in currentPiece.cells()) {
                                drawCell(px, py, currentPiece.type.color)
                            }
                        }
                    }
                }

                // Right Side HUD Panel
                Column(
                    modifier = Modifier
                        .width(106.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniPieceBox(title = "下一個", type = nextType, accent = NeonCyan)
                    MiniPieceBox(
                        title = "暫存",
                        type = holdType,
                        accent = NeonPurple,
                        onClick = { holdPiece() }
                    )
                    NeonStatChip(
                        label = "分數",
                        value = score.toString(),
                        accentColor = NeonPink,
                        modifier = Modifier.fillMaxWidth()
                    )
                    NeonStatChip(
                        label = "最高",
                        value = bestScore.toString(),
                        accentColor = NeonAmber,
                        modifier = Modifier.fillMaxWidth()
                    )
                    NeonStatChip(
                        label = "Lv.$level",
                        value = "${linesCleared}行",
                        accentColor = NeonLime,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Arcade Controls Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TetrisControlButton(
                        icon = Icons.Rounded.KeyboardArrowLeft,
                        label = "左移",
                        accent = NeonCyan,
                        modifier = Modifier.weight(1f)
                    ) { moveHorizontal(-1) }

                    TetrisControlButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        label = "加速",
                        accent = NeonAmber,
                        modifier = Modifier.weight(1f)
                    ) { softDrop() }

                    TetrisControlButton(
                        icon = Icons.Rounded.KeyboardArrowRight,
                        label = "右移",
                        accent = NeonCyan,
                        modifier = Modifier.weight(1f)
                    ) { moveHorizontal(1) }

                    TetrisControlButton(
                        icon = Icons.Rounded.RotateRight,
                        label = "旋轉",
                        accent = NeonPink,
                        modifier = Modifier.weight(1.15f)
                    ) { rotatePiece() }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeonActionButton(
                        text = "暫存方塊",
                        accentColor = NeonPurple,
                        onClick = { holdPiece() },
                        modifier = Modifier.weight(1f),
                        filled = false
                    )
                    NeonActionButton(
                        text = "⤓ 瞬間落下",
                        accentColor = NeonPink,
                        onClick = { hardDrop() },
                        modifier = Modifier.weight(1.5f),
                        filled = true
                    )
                }
            }
        }

        if (isPaused && !isGameOver) {
            NeonOverlayDialog(
                title = "遊戲暫停",
                subtitle = "分數：$score · 已消除 $linesCleared 行",
                accentColor = NeonPink,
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
                title = "方塊堆滿了！",
                subtitle = "本次分數：$score\n消除行數：$linesCleared 行 (Lv.$level)",
                accentColor = NeonPink,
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
private fun MiniPieceBox(
    title: String,
    type: TetrominoType?,
    accent: Color,
    onClick: (() -> Unit)? = null
) {
    val mod = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(NeonSurface.copy(alpha = 0.92f))
        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(8.dp)

    Column(modifier = mod, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            color = NeonTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            contentAlignment = Alignment.Center
        ) {
            if (type != null) {
                Canvas(modifier = Modifier.size(64.dp, 36.dp)) {
                    val cells = type.shapes[0]
                    val minX = cells.minOf { it.first }
                    val maxX = cells.maxOf { it.first }
                    val minY = cells.minOf { it.second }
                    val maxY = cells.maxOf { it.second }
                    val cols = maxX - minX + 1
                    val rows = maxY - minY + 1
                    val unit = minOf(size.width / cols, size.height / rows).coerceAtMost(14.dp.toPx())
                    val offsetX = (size.width - cols * unit) / 2f
                    val offsetY = (size.height - rows * unit) / 2f
                    cells.forEach { (cx, cy) ->
                        drawRoundRect(
                            color = type.color,
                            topLeft = Offset(offsetX + (cx - minX) * unit + 1f, offsetY + (cy - minY) * unit + 1f),
                            size = Size(unit - 2f, unit - 2f),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    }
                }
            } else {
                Text(
                    text = "點擊暫存",
                    color = NeonTextSecondary.copy(alpha = 0.5f),
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun TetrisControlButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(NeonSurfaceElevated)
            .border(1.5.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(30.dp)
        )
    }
}
