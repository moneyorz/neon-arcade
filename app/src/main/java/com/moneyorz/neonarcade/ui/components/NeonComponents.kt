package com.moneyorz.neonarcade.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneyorz.neonarcade.data.AgeGroup
import com.moneyorz.neonarcade.data.MemoryEvaluation
import com.moneyorz.neonarcade.ui.theme.*

@Composable
fun NeonBackground(
    accentTop: Color = NeonCyan,
    accentBottom: Color = NeonPink,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NeonBgDeep, NeonBgMid, NeonBgDeep)
                )
            )
    ) {
        // Subtle ambient neon glows + fine arcade grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentTop.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.08f),
                    radius = size.width * 0.75f
                ),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.15f, size.height * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentBottom.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.86f),
                    radius = size.width * 0.7f
                ),
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.88f, size.height * 0.86f)
            )
            val step = 42.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = NeonGridLine,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = NeonGridLine,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += step
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            content = content
        )
    }
}

@Composable
fun NeonTopBar(
    title: String,
    accentColor: Color,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NeonIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "返回大廳",
            accentColor = accentColor,
            onClick = onBack
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = NeonTextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Box(
                modifier = Modifier
                    .padding(top = 3.dp)
                    .width(36.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions
        )
    }
}

@Composable
fun NeonIconButton(
    icon: ImageVector,
    contentDescription: String,
    accentColor: Color,
    onClick: () -> Unit,
    size: Dp = 42.dp,
    active: Boolean = true
) {
    val tint = if (active) accentColor else NeonTextSecondary
    val border = if (active) accentColor.copy(alpha = 0.5f) else NeonBorderMuted
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(NeonSurface.copy(alpha = 0.9f))
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun NeonStatChip(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(NeonSurface.copy(alpha = 0.92f))
            .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = NeonTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = accentColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
fun NeonActionButton(
    text: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (filled) {
                    Brush.horizontalGradient(
                        listOf(accentColor.copy(alpha = 0.95f), accentColor.copy(alpha = 0.72f))
                    )
                } else {
                    Brush.horizontalGradient(
                        listOf(NeonSurfaceElevated, NeonSurface)
                    )
                }
            )
            .border(
                width = 1.5.dp,
                color = if (filled) accentColor else accentColor.copy(alpha = 0.55f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (filled) NeonBgDeep else NeonTextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
fun NeonOverlayDialog(
    title: String,
    subtitle: String,
    accentColor: Color,
    highlightBadge: String? = null,
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    secondaryButtonText: String? = null,
    onSecondaryClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC805060F))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(NeonSurfaceElevated, NeonSurface)
                    )
                )
                .border(1.5.dp, accentColor.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (highlightBadge != null) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(NeonAmber.copy(alpha = 0.18f))
                        .border(1.dp, NeonAmber, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = highlightBadge,
                        color = NeonAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Text(
                text = title,
                color = accentColor,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                color = NeonTextPrimary,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))

            NeonActionButton(
                text = primaryButtonText,
                accentColor = accentColor,
                onClick = onPrimaryClick,
                modifier = Modifier.fillMaxWidth(),
                filled = true
            )

            if (secondaryButtonText != null && onSecondaryClick != null) {
                Spacer(modifier = Modifier.height(10.dp))
                NeonActionButton(
                    text = secondaryButtonText,
                    accentColor = accentColor,
                    onClick = onSecondaryClick,
                    modifier = Modifier.fillMaxWidth(),
                    filled = false
                )
            }
        }
    }
}

@Composable
fun NeonEvaluationOverlay(
    title: String,
    statsSummary: String,
    evaluation: MemoryEvaluation,
    accentColor: Color,
    isNewBest: Boolean = false,
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    secondaryButtonText: String,
    onSecondaryClick: () -> Unit
) {
    val passColor = if (evaluation.passed) NeonLime else NeonRed
    val passLabel = if (evaluation.passed) "✓ 及格" else "✗ 未及格"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD405060F))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(listOf(NeonSurfaceElevated, NeonSurface))
                )
                .border(1.8.dp, passColor.copy(alpha = 0.85f), RoundedCornerShape(26.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top badges row: Pass/Fail + optional New Record
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(passColor.copy(alpha = 0.2f))
                        .border(1.5.dp, passColor, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = passLabel,
                        color = passColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                if (isNewBest) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NeonAmber.copy(alpha = 0.2f))
                            .border(1.dp, NeonAmber, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "NEW BEST!",
                            color = NeonAmber,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                color = NeonTextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = statsSummary,
                color = NeonTextSecondary,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Same-Age Ranking & Percentile Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0A0D1E))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${evaluation.ageGroupLabel} 評測",
                        color = NeonTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = evaluation.passTargetText,
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(passColor.copy(alpha = 0.18f))
                            .border(1.2.dp, passColor, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${evaluation.grade} 級",
                            color = passColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "同齡前 ${evaluation.topPercent}%",
                            color = NeonTextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "勝過 ${evaluation.percentile}% 同齡人 · ${evaluation.title}",
                            color = NeonAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Percentile progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(NeonSurface)
                ) {
                    val fill = (evaluation.percentile / 100f).coerceIn(0.05f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fill)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    if (evaluation.passed) listOf(NeonCyan, NeonLime)
                                    else listOf(NeonPink, NeonAmber)
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("0%", color = NeonTextSecondary.copy(alpha = 0.6f), fontSize = 10.sp)
                    Text("同齡平均 50%", color = NeonTextSecondary.copy(alpha = 0.7f), fontSize = 10.sp)
                    Text("頂尖 99%", color = NeonTextSecondary.copy(alpha = 0.6f), fontSize = 10.sp)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "※ 依認知記憶訓練常模推算，僅供自我訓練參考",
                color = NeonTextSecondary.copy(alpha = 0.55f),
                fontSize = 10.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            NeonActionButton(
                text = primaryButtonText,
                accentColor = accentColor,
                onClick = onPrimaryClick,
                modifier = Modifier.fillMaxWidth(),
                filled = true
            )
            Spacer(modifier = Modifier.height(9.dp))
            NeonActionButton(
                text = secondaryButtonText,
                accentColor = accentColor,
                onClick = onSecondaryClick,
                modifier = Modifier.fillMaxWidth(),
                filled = false
            )
        }
    }
}

@Composable
fun NeonAgePickerDialog(
    currentAge: AgeGroup,
    onSelect: (AgeGroup) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD005060F))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(NeonSurfaceElevated, NeonSurface)))
                .border(1.5.dp, NeonCyan.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "選擇你的年齡層",
                color = NeonCyan,
                fontSize = 21.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "將依你的年齡自動計算及格標準與同齡排名",
                color = NeonTextSecondary,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))

            AgeGroup.entries.forEach { group ->
                val selected = group == currentAge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) NeonCyan.copy(alpha = 0.22f) else Color(0xFF0C1023)
                        )
                        .border(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = if (selected) NeonCyan else NeonBorderMuted,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelect(group) }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = group.label,
                        color = if (selected) NeonCyan else NeonTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                    )
                    if (selected) {
                        Text(
                            text = "✓ 目前選擇",
                            color = NeonLime,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NeonBenchmarkInfoDialog(
    currentAge: AgeGroup,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD405060F))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(NeonSurfaceElevated, NeonSurface)))
                .border(1.5.dp, NeonPurple.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "同齡標準與科學依據",
                color = NeonCyan,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "目前年齡組：${currentAge.label}",
                color = NeonAmber,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Current age pass targets summary
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0A0D1E))
                    .border(1.dp, NeonBorderMuted, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val flipPass = com.moneyorz.neonarcade.data.MemoryBenchmark.flipPassMoves(currentAge, 8)
                val simonPass = com.moneyorz.neonarcade.data.MemoryBenchmark.simonPassRounds(currentAge)
                val numPass = com.moneyorz.neonarcade.data.MemoryBenchmark.numberPassDigits(currentAge)
                val patPass = com.moneyorz.neonarcade.data.MemoryBenchmark.patternPassLevels(currentAge)

                BenchmarkRow("翻牌配對 (4×4)", "$flipPass 步內及格", NeonPurple)
                BenchmarkRow("霓虹亮燈順序", "通過 $simonPass 關及格", NeonCyan)
                BenchmarkRow("瞬間數字記憶", "記住 $numPass 位數及格", NeonAmber)
                BenchmarkRow("方塊位置記憶", "通過 Lv.$patPass（${patPass + 2}塊）及格", NeonLime)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "• 本版採用「嚴格實測玩家標準」，針對手機視覺同時顯示與 3 命機制重新校正\n" +
                    "• 參考 Human Benchmark 視覺／數字／序列記憶實測分佈，並結合工作記憶年齡曲線\n" +
                    "• 20–29 歲需達 10 位數 / Lv.10+ / 11 關+ 才進入同齡前 10%\n" +
                    "• 同齡排名以常態分佈百分位推算，僅供日常腦力訓練參考。",
                color = NeonTextSecondary,
                fontSize = 11.5.sp,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            NeonActionButton(
                text = "我知道了",
                accentColor = NeonCyan,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                filled = true
            )
        }
    }
}

@Composable
private fun BenchmarkRow(label: String, target: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = NeonTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(text = target, color = accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
    }
}


