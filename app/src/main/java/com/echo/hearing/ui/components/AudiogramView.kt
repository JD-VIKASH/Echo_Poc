package com.echo.hearing.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echo.hearing.domain.model.Ear
import com.echo.hearing.domain.model.ThresholdResult
import com.echo.hearing.ui.theme.*
import kotlin.math.log2

/**
 * Enhanced Clinical Audiogram Visualizer Composable.
 *
 * Implements clinical audiogram conventions:
 * - Octave logarithmic frequency spacing on X-axis (250Hz - 8000Hz).
 * - Inverted vertical axis: 0 dBFS at the top, 80 dBFS at the bottom.
 * - Right ear: Red 'O' glyphs, solid line (ASHA / ANSI standard).
 * - Left ear: Blue 'X' glyphs, dashed line (ASHA / ANSI standard).
 * - Shaded region for normal screening range (0 to 25 dBFS).
 * - Conversational speech region overlay watermark (Speech Banana).
 * - Threshold table breakdown and Pure Tone Average (PTA).
 */
@Composable
fun AudiogramView(
    thresholdResults: List<ThresholdResult>,
    modifier: Modifier = Modifier,
    frequencies: List<Int> = listOf(250, 500, 1000, 2000, 4000, 8000),
    minLevelDb: Int = 0,
    maxLevelDb: Int = 80
) {
    val leftEarResults = thresholdResults.filter { it.ear == Ear.LEFT }
    val rightEarResults = thresholdResults.filter { it.ear == Ear.RIGHT }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Slate900)
            .border(1.dp, Slate800, RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        // Chart Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Cyan400)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CLINICAL AUDIOGRAM",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = Slate300,
                            letterSpacing = 1.2.sp
                        )
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Pure-Tone Attenuation Profile (dBFS)",
                    style = MaterialTheme.typography.bodySmall.copy(color = Slate500)
                )
            }

            // Interactive Clinical Legend
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Right Ear Legend (ASHA Standard: Red O)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(EarRightRed.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .border(2.dp, EarRightRed, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Right (O)", color = EarRightRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // Left Ear Legend (ASHA Standard: Blue X)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(EarLeftBlue.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("✕", color = EarLeftBlue, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Left (X)", color = EarLeftBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Audiogram Canvas Container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Slate950)
                .border(1.dp, Slate850, RoundedCornerShape(12.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val paddingLeft = 46.dp.toPx()
                val paddingRight = 24.dp.toPx()
                val paddingTop = 26.dp.toPx()
                val paddingBottom = 32.dp.toPx()

                val chartWidth = size.width - paddingLeft - paddingRight
                val chartHeight = size.height - paddingTop - paddingBottom

                // Frequency X coordinate mapping (log2 scale)
                val minFreqLog = log2(frequencies.first().toFloat())
                val maxFreqLog = log2(frequencies.last().toFloat())

                fun freqToX(freq: Int): Float {
                    val log = log2(freq.toFloat())
                    val ratio = (log - minFreqLog) / (maxFreqLog - minFreqLog)
                    return paddingLeft + ratio * chartWidth
                }

                // Level Y coordinate mapping: INVERTED (0 at top, 80 at bottom)
                fun levelToY(levelDb: Int): Float {
                    val clamped = levelDb.coerceIn(minLevelDb, maxLevelDb)
                    val ratio = (clamped - minLevelDb).toFloat() / (maxLevelDb - minLevelDb)
                    return paddingTop + ratio * chartHeight
                }

                // 1. Shaded Normal Screening Range (0 - 25 dBFS)
                val normalThresholdDb = 25
                val normalY = levelToY(normalThresholdDb)
                drawRect(
                    color = Color(0xFF10B981).copy(alpha = 0.09f),
                    topLeft = Offset(paddingLeft, paddingTop),
                    size = Size(chartWidth, normalY - paddingTop)
                )

                // 2. Speech Banana / Conversational Region watermark overlay
                // Approx 250 Hz - 4000 Hz and 20 dBFS - 50 dBFS
                val speechLeft = freqToX(250)
                val speechRight = freqToX(4000)
                val speechTop = levelToY(20)
                val speechBottom = levelToY(50)
                drawRoundRect(
                    color = Color(0xFF38BDF8).copy(alpha = 0.04f),
                    topLeft = Offset(speechLeft, speechTop),
                    size = Size(speechRight - speechLeft, speechBottom - speechTop),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f)
                )

                // 3. Draw Horizontal Grid Lines (Levels 0, 10, 20, 30, 40, 50, 60, 70, 80 dBFS)
                val levelSteps = listOf(0, 10, 20, 25, 30, 40, 50, 60, 70, 80)
                levelSteps.forEach { level ->
                    val y = levelToY(level)
                    val isBoundary = level == 25
                    val isMajor = level % 20 == 0 || level == 0

                    if (isMajor || isBoundary) {
                        drawLine(
                            color = when {
                                isBoundary -> Color(0xFF10B981).copy(alpha = 0.45f)
                                level == 0 -> Slate600
                                else -> Slate800
                            },
                            start = Offset(paddingLeft, y),
                            end = Offset(paddingLeft + chartWidth, y),
                            strokeWidth = if (level == 0 || isBoundary) 1.5.dp.toPx() else 1.dp.toPx(),
                            pathEffect = if (isBoundary) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null
                        )

                        // Y-axis label text
                        drawContext.canvas.nativeCanvas.apply {
                            val paint = android.graphics.Paint().apply {
                                color = if (isBoundary) android.graphics.Color.parseColor("#34D399")
                                else android.graphics.Color.parseColor("#94A3B8")
                                textSize = if (isBoundary) 20f else 22f
                                textAlign = android.graphics.Paint.Align.RIGHT
                                isAntiAlias = true
                                isFakeBoldText = isBoundary
                            }
                            drawText("$level", paddingLeft - 8.dp.toPx(), y + 7f, paint)
                        }
                    }
                }

                // 4. Draw Vertical Grid Lines (Frequencies)
                frequencies.forEach { freq ->
                    val x = freqToX(freq)
                    drawLine(
                        color = Slate800,
                        start = Offset(x, paddingTop),
                        end = Offset(x, paddingTop + chartHeight),
                        strokeWidth = 1.dp.toPx()
                    )

                    // X-axis frequency labels
                    drawContext.canvas.nativeCanvas.apply {
                        val paint = android.graphics.Paint().apply {
                            color = android.graphics.Color.parseColor("#94A3B8")
                            textSize = 22f
                            textAlign = android.graphics.Paint.Align.CENTER
                            isAntiAlias = true
                            isFakeBoldText = (freq == 1000)
                        }
                        val label = if (freq >= 1000) "${freq / 1000}k" else "$freq"
                        drawText(label, x, size.height - 10.dp.toPx(), paint)
                    }
                }

                // 5. Draw Right Ear Data (Red 'O' circles and solid red line)
                if (rightEarResults.isNotEmpty()) {
                    val sortedRight = rightEarResults.sortedBy { it.frequencyHz }
                    val rightPath = Path()
                    var first = true

                    sortedRight.forEach { res ->
                        val x = freqToX(res.frequencyHz)
                        val y = levelToY(res.thresholdDb)
                        if (first) {
                            rightPath.moveTo(x, y)
                            first = false
                        } else {
                            rightPath.lineTo(x, y)
                        }
                    }

                    // Connecting solid line
                    drawPath(
                        path = rightPath,
                        color = EarRightRed,
                        style = Stroke(width = 2.5.dp.toPx())
                    )

                    // Points (Red 'O' Circles)
                    sortedRight.forEach { res ->
                        val x = freqToX(res.frequencyHz)
                        val y = levelToY(res.thresholdDb)

                        // Outer ring background mask
                        drawCircle(
                            color = Slate950,
                            radius = 7.dp.toPx(),
                            center = Offset(x, y)
                        )
                        // Red border circle
                        drawCircle(
                            color = EarRightRed,
                            radius = 6.dp.toPx(),
                            center = Offset(x, y),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }
                }

                // 6. Draw Left Ear Data (Blue 'X' glyphs and dashed blue line)
                if (leftEarResults.isNotEmpty()) {
                    val sortedLeft = leftEarResults.sortedBy { it.frequencyHz }
                    val leftPath = Path()
                    var first = true

                    sortedLeft.forEach { res ->
                        val x = freqToX(res.frequencyHz)
                        val y = levelToY(res.thresholdDb)
                        if (first) {
                            leftPath.moveTo(x, y)
                            first = false
                        } else {
                            leftPath.lineTo(x, y)
                        }
                    }

                    // Dashed connecting line
                    drawPath(
                        path = leftPath,
                        color = EarLeftBlue,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                        )
                    )

                    // Points (Blue 'X' Glyphs)
                    sortedLeft.forEach { res ->
                        val x = freqToX(res.frequencyHz)
                        val y = levelToY(res.thresholdDb)
                        val halfSize = 5.5.dp.toPx()

                        // Background mask
                        drawCircle(
                            color = Slate950,
                            radius = 8.dp.toPx(),
                            center = Offset(x, y)
                        )

                        // Draw X arms
                        drawLine(
                            color = EarLeftBlue,
                            start = Offset(x - halfSize, y - halfSize),
                            end = Offset(x + halfSize, y + halfSize),
                            strokeWidth = 2.8.dp.toPx()
                        )
                        drawLine(
                            color = EarLeftBlue,
                            start = Offset(x - halfSize, y + halfSize),
                            end = Offset(x + halfSize, y - halfSize),
                            strokeWidth = 2.8.dp.toPx()
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Chart Footer Legend / Guidelines
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(Color(0xFF10B981), RoundedCornerShape(2.dp))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    "≤ 25 dBFS: Normal Screening Pass Zone",
                    color = Emerald400,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Text(
                "X-axis: Hz (Octave) • Y-axis: dBFS",
                color = Slate500,
                fontSize = 10.sp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Detailed Tabular Breakdown Chips
        ThresholdSummaryGrid(
            leftResults = leftEarResults,
            rightResults = rightEarResults
        )
    }
}

@Composable
private fun ThresholdSummaryGrid(
    leftResults: List<ThresholdResult>,
    rightResults: List<ThresholdResult>
) {
    val speechFrequencies = listOf(500, 1000, 2000, 4000)

    // Calculate PTA (Pure Tone Average for 500, 1000, 2000, 4000 Hz)
    val leftPta = leftResults
        .filter { it.frequencyHz in speechFrequencies }
        .map { it.thresholdDb }
        .let { if (it.isNotEmpty()) it.average() else null }

    val rightPta = rightResults
        .filter { it.frequencyHz in speechFrequencies }
        .map { it.thresholdDb }
        .let { if (it.isNotEmpty()) it.average() else null }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Slate950)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Table Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("FREQUENCY BREAKDOWN", color = Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("PTA (500–4k Hz)", color = Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }

        // Left Ear Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Text(
                    "LEFT (AS)",
                    color = EarLeftBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.width(64.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    speechFrequencies.forEach { freq ->
                        val res = leftResults.find { it.frequencyHz == freq }
                        val db = res?.thresholdDb
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when {
                                        db == null -> Slate850
                                        db <= 25 -> Emerald500.copy(alpha = 0.15f)
                                        db <= 40 -> Amber500.copy(alpha = 0.15f)
                                        else -> Rose500.copy(alpha = 0.15f)
                                    }
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (db != null) "${db}dB" else "—",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = when {
                                    db == null -> Slate500
                                    db <= 25 -> Emerald400
                                    db <= 40 -> Amber400
                                    else -> Rose400
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = if (leftPta != null) String.format("%.1f dBFS", leftPta) else "—",
                color = if (leftPta != null && leftPta <= 25) Emerald400 else Amber400,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Right Ear Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Text(
                    "RIGHT (AD)",
                    color = EarRightRed,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.width(64.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    speechFrequencies.forEach { freq ->
                        val res = rightResults.find { it.frequencyHz == freq }
                        val db = res?.thresholdDb
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when {
                                        db == null -> Slate850
                                        db <= 25 -> Emerald500.copy(alpha = 0.15f)
                                        db <= 40 -> Amber500.copy(alpha = 0.15f)
                                        else -> Rose500.copy(alpha = 0.15f)
                                    }
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (db != null) "${db}dB" else "—",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = when {
                                    db == null -> Slate500
                                    db <= 25 -> Emerald400
                                    db <= 40 -> Amber400
                                    else -> Rose400
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = if (rightPta != null) String.format("%.1f dBFS", rightPta) else "—",
                color = if (rightPta != null && rightPta <= 25) Emerald400 else Amber400,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
