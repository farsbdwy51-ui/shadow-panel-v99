package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.DrillType
import com.example.data.ShadowPanelState
import com.example.data.TrainingRecord
import com.example.ui.AppStrings
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.MonoValueBadge
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.NeonSecondaryButton
import com.example.ui.components.NeonShadowCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.DemonCrimsonBright
import com.example.ui.theme.DemonCrimsonSubtle
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.EmeraldStatus
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ShadowCardElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun TrainingScreen(
    state: ShadowPanelState,
    strings: AppStrings,
    onRecordSession: (
        drillType: DrillType,
        score: Int,
        accuracyPercent: Int,
        hits: Int,
        attempts: Int,
        durationSeconds: Int,
        avgReactionMs: Int
    ) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDrill by remember { mutableStateOf(DrillType.DRAG_SHOT) }
    var selectedDuration by remember { mutableIntStateOf(30) }
    var isDrillRunning by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(30) }
    var tipsExpanded by remember { mutableStateOf(false) }

    // Live drill telemetry
    var score by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var attempts by remember { mutableIntStateOf(0) }
    var totalReactionMs by remember { mutableLongStateOf(0L) }
    var trackingTicksTotal by remember { mutableIntStateOf(0) }
    var trackingTicksHit by remember { mutableIntStateOf(0) }

    // Arena coordinates (normalized 0..1)
    var arenaSize by remember { mutableStateOf(IntSize(600, 420)) }
    var targetX by remember { mutableFloatStateOf(0.5f) }
    var targetY by remember { mutableFloatStateOf(0.32f) }
    var targetSpawnTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Drag reticle for Drag-Shot drill
    var dragActive by remember { mutableStateOf(false) }
    var reticleX by remember { mutableFloatStateOf(0.5f) }
    var reticleY by remember { mutableFloatStateOf(0.76f) }
    var lastHitFlash by remember { mutableStateOf<Boolean?>(null) }

    // Tracking finger position
    var fingerX by remember { mutableFloatStateOf(0.5f) }
    var fingerY by remember { mutableFloatStateOf(0.5f) }
    var fingerTouching by remember { mutableStateOf(false) }

    fun finishDrillAndSave() {
        isDrillRunning = false
        val finalAccuracy = if (selectedDrill == DrillType.DRAG_SHOT) {
            if (attempts > 0) ((hits.toFloat() / attempts) * 100f).roundToInt().coerceIn(0, 100) else 0
        } else {
            if (trackingTicksTotal > 0) ((trackingTicksHit.toFloat() / trackingTicksTotal) * 100f).roundToInt().coerceIn(0, 100) else 0
        }
        val avgReact = if (hits > 0) (totalReactionMs / hits).toInt() else 0
        if (attempts > 0 || trackingTicksTotal > 0) {
            onRecordSession(
                selectedDrill,
                score,
                finalAccuracy,
                if (selectedDrill == DrillType.DRAG_SHOT) hits else trackingTicksHit,
                if (selectedDrill == DrillType.DRAG_SHOT) attempts else trackingTicksTotal,
                selectedDuration,
                avgReact
            )
        }
    }

    fun startNewDrill() {
        score = 0
        hits = 0
        attempts = 0
        totalReactionMs = 0L
        trackingTicksTotal = 0
        trackingTicksHit = 0
        lastHitFlash = null
        reticleX = 0.5f
        reticleY = 0.76f
        targetX = 0.3f + Random.nextFloat() * 0.4f
        targetY = 0.22f + Random.nextFloat() * 0.22f
        targetSpawnTime = System.currentTimeMillis()
        remainingSeconds = selectedDuration
        isDrillRunning = true
    }

    // Countdown Timer
    LaunchedEffect(isDrillRunning, selectedDrill) {
        if (!isDrillRunning) return@LaunchedEffect
        var elapsedTicks = 0
        while (isDrillRunning && remainingSeconds > 0) {
            delay(50L)
            elapsedTicks++
            if (selectedDrill == DrillType.TARGET_TRACKING) {
                val t = elapsedTicks * 0.05f
                targetX = (0.5f + 0.34f * sin(t * 1.9f) * cos(t * 0.6f)).coerceIn(0.14f, 0.86f)
                targetY = (0.45f + 0.22f * cos(t * 1.4f)).coerceIn(0.18f, 0.76f)
                trackingTicksTotal++
                if (fingerTouching) {
                    val dx = (fingerX - targetX) * arenaSize.width
                    val dy = (fingerY - targetY) * arenaSize.height
                    val dist = hypot(dx, dy)
                    val hitRadiusPx = (arenaSize.width * 0.11f).coerceAtLeast(36f)
                    if (dist <= hitRadiusPx) {
                        trackingTicksHit++
                        score += 15
                        lastHitFlash = true
                    } else {
                        lastHitFlash = false
                    }
                }
            }
            if (elapsedTicks % 20 == 0) {
                remainingSeconds--
            }
        }
        if (isDrillRunning && remainingSeconds <= 0) {
            finishDrillAndSave()
        }
    }

    val history = state.trainingHistory
    val bestScoreVal = history.maxOfOrNull { it.score } ?: 0
    val avgAccVal = if (history.isNotEmpty()) history.map { it.accuracyPercent }.average().roundToInt() else 0
    val avgReactList = history.filter { it.avgReactionMs > 0 }.map { it.avgReactionMs }
    val avgReactVal = if (avgReactList.isNotEmpty()) avgReactList.average().roundToInt() else 0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("training_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = strings.trainingHeader, icon = Icons.Rounded.GpsFixed)
                DisclaimerBanner(text = strings.trainingDisclaimer, icon = Icons.Rounded.Security)
            }
        }

        // Drill & Duration Selector
        item {
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                highlighted = isDrillRunning
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DrillType.entries.forEach { drill ->
                        val selected = selectedDrill == drill
                        FilterChip(
                            selected = selected,
                            enabled = !isDrillRunning,
                            onClick = { selectedDrill = drill },
                            label = { Text(strings.drillLabel(drill)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DemonCrimsonSubtle,
                                selectedLabelColor = TextPrimary,
                                containerColor = ShadowCardElevated,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("drill_type_${drill.id}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (selectedDrill == DrillType.DRAG_SHOT) strings.drillDragDesc else strings.drillTrackDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Timer, null, tint = DemonCrimsonBright, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.durationLabel, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 60).forEach { sec ->
                            FilterChip(
                                selected = selectedDuration == sec,
                                enabled = !isDrillRunning,
                                onClick = {
                                    selectedDuration = sec
                                    remainingSeconds = sec
                                },
                                label = { Text("${sec}s") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DemonCrimsonSubtle,
                                    selectedLabelColor = DemonCrimsonBright,
                                    containerColor = ShadowCardElevated,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Live Telemetry Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveMetricBox(strings.durationLabel, "${remainingSeconds}s", Modifier.weight(1f))
                    LiveMetricBox(strings.scoreLabel, score.toString(), Modifier.weight(1f))
                    val liveAcc = if (selectedDrill == DrillType.DRAG_SHOT) {
                        if (attempts > 0) (hits * 100 / attempts) else 0
                    } else {
                        if (trackingTicksTotal > 0) (trackingTicksHit * 100 / trackingTicksTotal) else 0
                    }
                    LiveMetricBox(strings.accuracyLabel, "$liveAcc%", Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Interactive Training Arena Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianVoid)
                        .border(
                            width = 1.5.dp,
                            color = when (lastHitFlash) {
                                true -> EmeraldStatus
                                false -> DemonCrimsonBright
                                null -> BorderSubtle
                            },
                            shape = RoundedCornerShape(16.dp)
                        )
                        .onSizeChanged { arenaSize = it }
                        .pointerInput(isDrillRunning, selectedDrill) {
                            if (!isDrillRunning) return@pointerInput
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                    val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                    if (selectedDrill == DrillType.DRAG_SHOT) {
                                        dragActive = true
                                        reticleX = nx
                                        reticleY = ny
                                    } else {
                                        fingerTouching = true
                                        fingerX = nx
                                        fingerY = ny
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                    val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                    if (selectedDrill == DrillType.DRAG_SHOT) {
                                        reticleX = nx
                                        reticleY = ny
                                    } else {
                                        fingerX = nx
                                        fingerY = ny
                                    }
                                },
                                onDragEnd = {
                                    if (selectedDrill == DrillType.DRAG_SHOT && dragActive) {
                                        dragActive = false
                                        attempts++
                                        val dx = (reticleX - targetX) * size.width
                                        val dy = (reticleY - targetY) * size.height
                                        val dist = hypot(dx, dy)
                                        val headRadiusPx = (size.width * 0.095f).coerceAtLeast(34f)
                                        if (dist <= headRadiusPx) {
                                            hits++
                                            val reactMs = (System.currentTimeMillis() - targetSpawnTime).coerceIn(80L, 4000L)
                                            totalReactionMs += reactMs
                                            val speedBonus = ((1800L - reactMs).coerceAtLeast(0L) / 15L).toInt()
                                            score += 100 + speedBonus
                                            lastHitFlash = true
                                            targetX = 0.18f + Random.nextFloat() * 0.64f
                                            targetY = 0.16f + Random.nextFloat() * 0.34f
                                            targetSpawnTime = System.currentTimeMillis()
                                        } else {
                                            lastHitFlash = false
                                        }
                                        reticleX = 0.5f
                                        reticleY = 0.78f
                                    }
                                    fingerTouching = false
                                },
                                onDragCancel = {
                                    dragActive = false
                                    fingerTouching = false
                                }
                            )
                        }
                        .testTag("training_arena")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Subtle grid
                        val step = size.width / 8f
                        var gx = step
                        while (gx < size.width) {
                            drawLine(BorderSubtle.copy(alpha = 0.25f), Offset(gx, 0f), Offset(gx, size.height), 1f)
                            gx += step
                        }

                        val tx = targetX * size.width
                        val ty = targetY * size.height
                        val outerR = size.width * 0.075f
                        val headR = size.width * 0.042f

                        // Outer body silhouette ring
                        drawCircle(
                            color = DemonCrimson.copy(alpha = 0.28f),
                            radius = outerR,
                            center = Offset(tx, ty)
                        )
                        drawCircle(
                            color = DemonCrimsonBright,
                            radius = outerR,
                            center = Offset(tx, ty),
                            style = Stroke(width = 3f)
                        )
                        // Crimson Headshot Core
                        drawCircle(
                            color = if (selectedDrill == DrillType.TARGET_TRACKING && lastHitFlash == true) EmeraldStatus else DemonCrimson,
                            radius = headR,
                            center = Offset(tx, ty)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.85f),
                            radius = 4f,
                            center = Offset(tx, ty)
                        )

                        // Drag-Shot fire start zone & reticle
                        if (selectedDrill == DrillType.DRAG_SHOT) {
                            val rx = reticleX * size.width
                            val ry = reticleY * size.height
                            drawCircle(
                                color = EmberAmber.copy(alpha = 0.2f),
                                radius = 34f,
                                center = Offset(size.width * 0.5f, size.height * 0.78f)
                            )
                            if (dragActive) {
                                drawLine(
                                    color = DemonCrimsonBright.copy(alpha = 0.6f),
                                    start = Offset(size.width * 0.5f, size.height * 0.78f),
                                    end = Offset(rx, ry),
                                    strokeWidth = 3f
                                )
                            }
                            drawCircle(
                                color = EmeraldStatus,
                                radius = 16f,
                                center = Offset(rx, ry),
                                style = Stroke(width = 3f)
                            )
                        } else if (fingerTouching) {
                            val fx = fingerX * size.width
                            val fy = fingerY * size.height
                            drawCircle(
                                color = EmeraldStatus.copy(alpha = 0.45f),
                                radius = 24f,
                                center = Offset(fx, fy),
                                style = Stroke(width = 3f)
                            )
                        }
                    }

                    Text(
                        text = if (selectedDrill == DrillType.DRAG_SHOT) strings.dragHintOverlay else strings.trackHintOverlay,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                NeonPrimaryButton(
                    text = if (isDrillRunning) strings.stopDrill else strings.startDrill,
                    onClick = {
                        if (isDrillRunning) finishDrillAndSave() else startNewDrill()
                    },
                    icon = if (isDrillRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    containerColor = if (isDrillRunning) Color(0xFFB71C1C) else DemonCrimson,
                    testTag = "start_stop_drill_btn",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Progress Telemetry & Trend Chart
        item {
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            ) {
                SectionHeader(title = strings.progressStatsTitle, icon = Icons.Rounded.TrendingUp)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveMetricBox(strings.totalSessions, history.size.toString(), Modifier.weight(1f))
                    LiveMetricBox(strings.bestScore, bestScoreVal.toString(), Modifier.weight(1f))
                    LiveMetricBox(strings.avgAccuracy, "$avgAccVal%", Modifier.weight(1f))
                    LiveMetricBox(strings.avgReaction, "${avgReactVal}ms", Modifier.weight(1f))
                }

                if (history.size >= 2) {
                    Spacer(modifier = Modifier.height(12.dp))
                    AccuracyTrendChart(records = history.take(12).reversed())
                }
            }
        }

        // Expandable Aim Tips
        item {
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                onClick = { tipsExpanded = !tipsExpanded }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lightbulb, null, tint = EmberAmber, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.aimTipsTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Icon(
                        imageVector = if (tipsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = strings.aimTipsTitle,
                        tint = TextSecondary
                    )
                }

                AnimatedVisibility(visible = tipsExpanded) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        strings.aimTipsList.forEach { (title, body) ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ShadowCardElevated)
                                    .padding(12.dp)
                            ) {
                                Text(title, style = MaterialTheme.typography.labelLarge, color = DemonCrimsonBright)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Results History Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionHeader(
                    title = strings.recentHistoryTitle,
                    icon = Icons.Rounded.History,
                    modifier = Modifier.weight(1f)
                )
                if (history.isNotEmpty()) {
                    NeonSecondaryButton(
                        text = strings.clearHistory,
                        onClick = onClearHistory,
                        icon = Icons.Rounded.DeleteSweep,
                        testTag = "clear_training_history_btn"
                    )
                }
            }
        }

        if (history.isEmpty()) {
            item {
                NeonShadowCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                ) {
                    Text(
                        text = strings.noHistoryYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(history.take(20), key = { it.id }) { record ->
                NeonShadowCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.drillLabel(record.drillType),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${strings.hitsLabel}: ${record.hits}/${record.attempts} • ${record.durationSeconds}s",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(label = "${record.accuracyPercent}%", accentColor = EmeraldStatus)
                            MonoValueBadge(value = record.score.toString())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ShadowCardElevated)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1
        )
        Text(
            text = value,
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = DemonCrimsonBright
        )
    }
}

@Composable
private fun AccuracyTrendChart(records: List<TrainingRecord>) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(82.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianVoid)
            .padding(10.dp)
    ) {
        if (records.size < 2) return@Canvas
        val path = Path()
        val stepX = size.width / (records.size - 1).coerceAtLeast(1)
        records.forEachIndexed { idx, rec ->
            val x = idx * stepX
            val y = size.height - (rec.accuracyPercent.coerceIn(0, 100) / 100f) * size.height
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(DemonCrimsonBright, radius = 5f, center = Offset(x, y))
        }
        drawPath(
            path = path,
            color = DemonCrimson,
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
    }
}
