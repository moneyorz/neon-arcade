package com.moneyorz.neonarcade.games.memory

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneyorz.neonarcade.audio.FeedbackEngine
import com.moneyorz.neonarcade.data.ArcadeStorage
import com.moneyorz.neonarcade.data.MemoryBenchmark
import com.moneyorz.neonarcade.ui.components.*
import com.moneyorz.neonarcade.ui.theme.*
import kotlinx.coroutines.delay

enum class MemoryDifficulty(
    val key: String,
    val label: String,
    val cols: Int,
    val rows: Int
) {
    EASY("easy", "入門 4×3", 3, 4),
    NORMAL("normal", "經典 4×4", 4, 4),
    HARD("hard", "挑戰 6×4", 4, 6);

    val pairs: Int get() = (cols * rows) / 2
}

private data class SymbolSpec(val symbol: String, val color: Color)

private val NEON_SYMBOLS = listOf(
    SymbolSpec("⚡", NeonAmber),
    SymbolSpec("💎", NeonCyan),
    SymbolSpec("🔥", NeonOrange),
    SymbolSpec("🚀", NeonPink),
    SymbolSpec("👾", NeonPurple),
    SymbolSpec("🍀", NeonLime),
    SymbolSpec("🌙", Color(0xFF818CF8)),
    SymbolSpec("🎵", Color(0xFF38BDF8)),
    SymbolSpec("⭐", NeonAmber),
    SymbolSpec("🎯", NeonRed),
    SymbolSpec("🦋", NeonCyan),
    SymbolSpec("👑", NeonPink)
)

data class MemoryCard(
    val id: Int,
    val pairId: Int,
    val symbol: String,
    val accent: Color,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false
)

private fun generateDeck(difficulty: MemoryDifficulty): List<MemoryCard> {
    val selected = NEON_SYMBOLS.shuffled().take(difficulty.pairs)
    val raw = buildList {
        selected.forEachIndexed { idx, spec ->
            add(MemoryCard(id = idx * 2, pairId = idx, symbol = spec.symbol, accent = spec.color))
            add(MemoryCard(id = idx * 2 + 1, pairId = idx, symbol = spec.symbol, accent = spec.color))
        }
    }
    return raw.shuffled()
}

@Composable
fun MemoryGameScreen(
    storage: ArcadeStorage,
    feedback: FeedbackEngine,
    onBack: () -> Unit
) {
    var difficulty by remember { mutableStateOf(MemoryDifficulty.NORMAL) }
    var cards by remember { mutableStateOf(generateDeck(difficulty)) }
    var firstSelectedIdx by remember { mutableStateOf<Int?>(null) }
    var secondSelectedIdx by remember { mutableStateOf<Int?>(null) }
    var isBusyChecking by remember { mutableStateOf(false) }

    var moves by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var hasStarted by remember { mutableStateOf(false) }
    var isVictory by remember { mutableStateOf(false) }
    var newBest by remember { mutableStateOf(false) }

    val bestMoves = storage.getBestMemoryMoves(difficulty.key)

    fun startNewGame(newDiff: MemoryDifficulty = difficulty) {
        feedback.playTap()
        difficulty = newDiff
        cards = generateDeck(newDiff)
        firstSelectedIdx = null
        secondSelectedIdx = null
        isBusyChecking = false
        moves = 0
        combo = 0
        maxCombo = 0
        score = 0
        elapsedSeconds = 0
        hasStarted = false
        isVictory = false
        newBest = false
    }

    // Live timer
    LaunchedEffect(hasStarted, isVictory, difficulty) {
        while (hasStarted && !isVictory) {
            delay(1000)
            elapsedSeconds++
        }
    }

    // Evaluate pair when two cards are flipped
    LaunchedEffect(firstSelectedIdx, secondSelectedIdx) {
        val i1 = firstSelectedIdx
        val i2 = secondSelectedIdx
        if (i1 != null && i2 != null) {
            isBusyChecking = true
            moves++
            val c1 = cards[i1]
            val c2 = cards[i2]
            if (c1.pairId == c2.pairId) {
                delay(240)
                combo++
                if (combo > maxCombo) maxCombo = combo
                val points = 100 + (combo - 1) * 50
                score += points
                feedback.playMatch(combo)

                val updated = cards.mapIndexed { idx, card ->
                    if (idx == i1 || idx == i2) card.copy(isMatched = true, isFaceUp = true) else card
                }
                cards = updated
                firstSelectedIdx = null
                secondSelectedIdx = null
                isBusyChecking = false

                if (updated.all { it.isMatched }) {
                    // Time bonus on victory
                    val timeBonus = (difficulty.pairs * 35 - elapsedSeconds * 2).coerceAtLeast(0)
                    score += timeBonus
                    newBest = storage.saveMemoryRecord(difficulty.key, difficulty.pairs, moves, elapsedSeconds, score)
                    isVictory = true
                    feedback.playVictory()
                }
            } else {
                delay(720)
                combo = 0
                feedback.playMismatch()
                cards = cards.mapIndexed { idx, card ->
                    if (idx == i1 || idx == i2) card.copy(isFaceUp = false) else card
                }
                firstSelectedIdx = null
                secondSelectedIdx = null
                isBusyChecking = false
            }
        }
    }

    fun onCardClick(index: Int) {
        if (isBusyChecking || isVictory) return
        val target = cards[index]
        if (target.isFaceUp || target.isMatched) return

        if (!hasStarted) hasStarted = true
        feedback.playFlip()

        cards = cards.mapIndexed { idx, card ->
            if (idx == index) card.copy(isFaceUp = true) else card
        }

        if (firstSelectedIdx == null) {
            firstSelectedIdx = index
        } else if (secondSelectedIdx == null && firstSelectedIdx != index) {
            secondSelectedIdx = index
        }
    }

    fun formatTime(sec: Int): String {
        val m = sec / 60
        val s = sec % 60
        return "%02d:%02d".format(m, s)
    }

    NeonBackground(accentTop = NeonPurple, accentBottom = NeonPink) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NeonTopBar(
                title = "霓虹記憶配對",
                accentColor = NeonPurple,
                onBack = onBack,
                actions = {
                    NeonIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "重新洗牌",
                        accentColor = NeonPurple,
                        onClick = { startNewGame() }
                    )
                }
            )

            // Difficulty Selector Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MemoryDifficulty.entries.forEach { diff ->
                    val selected = diff == difficulty
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(
                                if (selected) NeonPurple.copy(alpha = 0.25f) else NeonSurface.copy(alpha = 0.85f)
                            )
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) NeonPurple else NeonBorderMuted,
                                shape = CircleShape
                            )
                            .clickable {
                                if (!selected) startNewGame(diff)
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = diff.label,
                            color = if (selected) NeonTextPrimary else NeonTextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // HUD Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeonStatChip(
                    label = "分數",
                    value = score.toString(),
                    accentColor = NeonPurple,
                    modifier = Modifier.weight(1f)
                )
                NeonStatChip(
                    label = "步數",
                    value = moves.toString(),
                    accentColor = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                NeonStatChip(
                    label = "時間",
                    value = formatTime(elapsedSeconds),
                    accentColor = NeonPink,
                    modifier = Modifier.weight(1f)
                )
            }

            // Combo / Best Banner
            val age = storage.ageGroup
            val passMoves = MemoryBenchmark.flipPassMoves(age, difficulty.pairs)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${age.shortLabel} 及格：$passMoves 步內" + if (bestMoves > 0) " · 最佳 $bestMoves 步" else "",
                    color = NeonTextSecondary,
                    fontSize = 12.sp
                )
                if (combo >= 2) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonAmber.copy(alpha = 0.2f))
                            .border(1.dp, NeonAmber, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "COMBO ×$combo 🔥",
                            color = NeonAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Card Grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(if (difficulty == MemoryDifficulty.HARD) 8.dp else 10.dp)
            ) {
                for (r in 0 until difficulty.rows) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(if (difficulty == MemoryDifficulty.HARD) 8.dp else 10.dp)
                    ) {
                        for (c in 0 until difficulty.cols) {
                            val idx = r * difficulty.cols + c
                            val card = cards[idx]
                            NeonFlipCard(
                                card = card,
                                compact = difficulty == MemoryDifficulty.HARD,
                                onClick = { onCardClick(idx) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }

        if (isVictory) {
            val eval = MemoryBenchmark.evaluateFlipMatch(
                age = storage.ageGroup,
                pairs = difficulty.pairs,
                moves = moves,
                seconds = elapsedSeconds
            )
            NeonEvaluationOverlay(
                title = "翻牌記憶評測完成",
                statsSummary = "步數：$moves 步 · 用時 ${formatTime(elapsedSeconds)} · 分數 $score",
                evaluation = eval,
                accentColor = NeonPurple,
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
private fun NeonFlipCard(
    card: MemoryCard,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (card.isFaceUp || card.isMatched) 180f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "cardFlip"
    )
    val showFront = rotation >= 90f
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clip(shape)
            .clickable(enabled = !card.isFaceUp && !card.isMatched, onClick = onClick)
            .then(
                if (showFront) {
                    Modifier
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    card.accent.copy(alpha = if (card.isMatched) 0.32f else 0.2f),
                                    NeonSurface.copy(alpha = 0.95f)
                                )
                            )
                        )
                        .border(
                            width = if (card.isMatched) 2.2.dp else 1.5.dp,
                            color = if (card.isMatched) card.accent else card.accent.copy(alpha = 0.75f),
                            shape = shape
                        )
                } else {
                    Modifier
                        .background(
                            Brush.verticalGradient(
                                listOf(NeonSurfaceElevated, NeonSurface)
                            )
                        )
                        .border(
                            width = 1.2.dp,
                            color = NeonPurple.copy(alpha = 0.45f),
                            shape = shape
                        )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (showFront) {
            Box(
                modifier = Modifier.graphicsLayer { rotationY = 180f },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = card.symbol,
                    fontSize = if (compact) 28.sp else 36.sp
                )
            }
        } else {
            // Card back neon diamond mark
            Box(
                modifier = Modifier
                    .size(if (compact) 24.dp else 30.dp)
                    .graphicsLayer { rotationZ = 45f }
                    .clip(RoundedCornerShape(6.dp))
                    .background(NeonPurple.copy(alpha = 0.14f))
                    .border(1.2.dp, NeonPurple.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
            )
        }
    }
}
