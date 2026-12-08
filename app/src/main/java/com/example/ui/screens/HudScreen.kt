package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.FingerLayout
import com.example.data.HudPreset
import com.example.data.ScreenPreset
import com.example.data.ShadowPanelState
import com.example.ui.AppStrings
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.MonoValueBadge
import com.example.ui.components.NeonSecondaryButton
import com.example.ui.components.NeonShadowCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TextInputDialog
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.DemonCrimsonBright
import com.example.ui.theme.DemonCrimsonSubtle
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.EmeraldStatus
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ShadowCardElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun HudScreen(
    state: ShadowPanelState,
    strings: AppStrings,
    onSelectHud: (String) -> Unit,
    onCreateHud: (String) -> Unit,
    onUpdateHud: ((HudPreset) -> HudPreset) -> Unit,
    onFingerLayoutChange: (FingerLayout) -> Unit,
    onScreenPresetChange: (ScreenPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val active = state.activeHud

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("hud_screen"),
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
                SectionHeader(
                    title = strings.hudHeader,
                    icon = Icons.Rounded.Layers,
                    trailing = {
                        NeonSecondaryButton(
                            text = strings.newProfile,
                            onClick = { showCreateDialog = true },
                            icon = Icons.Rounded.Add,
                            testTag = "create_hud_btn"
                        )
                    }
                )
                DisclaimerBanner(
                    text = strings.hudDisclaimer,
                    icon = Icons.Rounded.Info
                )
            }
        }

        // HUD Presets selector
        item {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.hudPresets, key = { it.id }) { preset ->
                    val selected = preset.id == active.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectHud(preset.id) },
                        label = { Text(preset.name, style = MaterialTheme.typography.labelLarge) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DemonCrimsonSubtle,
                            selectedLabelColor = TextPrimary,
                            selectedLeadingIconColor = DemonCrimsonBright,
                            containerColor = ShadowCardElevated,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = BorderSubtle,
                            selectedBorderColor = DemonCrimson
                        )
                    )
                }
            }
        }

        // Interactive Screen Layout Preview
        item {
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                highlighted = true
            ) {
                Text(
                    text = strings.hudPreviewTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.dragPreviewHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                InteractiveHudCanvas(
                    hud = active,
                    strings = strings,
                    onFireMoved = { fx, fy ->
                        onUpdateHud { it.copy(firePosX = fx, firePosY = fy) }
                    },
                    onGlooMoved = { gx, gy ->
                        onUpdateHud { it.copy(glooPosX = gx, glooPosY = gy) }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.recommendedSizesGuide,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DemonCrimsonBright
                )
            }
        }

        // Finger Layout & Screen Size Selectors
        item {
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            ) {
                Text(
                    text = strings.fingerLayoutTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FingerLayout.entries) { layout ->
                        val selected = layout == active.fingerLayout
                        FilterChip(
                            selected = selected,
                            onClick = { onFingerLayoutChange(layout) },
                            label = { Text(strings.fingerLayoutLabel(layout)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DemonCrimsonSubtle,
                                selectedLabelColor = TextPrimary,
                                containerColor = ShadowCardElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.screenSizeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ScreenPreset.entries) { preset ->
                        val selected = preset == active.screenPreset
                        FilterChip(
                            selected = selected,
                            onClick = { onScreenPresetChange(preset) },
                            label = { Text(strings.screenPresetLabel(preset)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DemonCrimsonSubtle,
                                selectedLabelColor = TextPrimary,
                                containerColor = ShadowCardElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
            }
        }

        // Button Size Sliders
        item {
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            ) {
                Text(
                    text = strings.buttonSizesTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                HudSizeSlider(
                    label = strings.fireButton,
                    value = active.fireButtonSize,
                    range = 30f..100f,
                    unit = "%",
                    onChange = { v -> onUpdateHud { it.copy(fireButtonSize = v) } }
                )
                HudSizeSlider(
                    label = strings.glooButton,
                    value = active.glooWallSize,
                    range = 30f..100f,
                    unit = "%",
                    onChange = { v -> onUpdateHud { it.copy(glooWallSize = v) } }
                )
                HudSizeSlider(
                    label = strings.jumpButton,
                    value = active.jumpButtonSize,
                    range = 30f..100f,
                    unit = "%",
                    onChange = { v -> onUpdateHud { it.copy(jumpButtonSize = v) } }
                )
                HudSizeSlider(
                    label = strings.crouchButton,
                    value = active.crouchButtonSize,
                    range = 30f..100f,
                    unit = "%",
                    onChange = { v -> onUpdateHud { it.copy(crouchButtonSize = v) } }
                )
                HudSizeSlider(
                    label = strings.scopeButton,
                    value = active.scopeButtonSize,
                    range = 30f..100f,
                    unit = "%",
                    onChange = { v -> onUpdateHud { it.copy(scopeButtonSize = v) } }
                )
                HudSizeSlider(
                    label = strings.hudOpacity,
                    value = active.opacityPercent,
                    range = 20f..100f,
                    unit = "%",
                    onChange = { v -> onUpdateHud { it.copy(opacityPercent = v) } }
                )
            }
        }
    }

    if (showCreateDialog) {
        TextInputDialog(
            title = strings.newProfile,
            initialValue = "",
            hint = strings.profileNameHint,
            confirmText = strings.save,
            cancelText = strings.cancel,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreateHud(name)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun InteractiveHudCanvas(
    hud: HudPreset,
    strings: AppStrings,
    onFireMoved: (Float, Float) -> Unit,
    onGlooMoved: (Float, Float) -> Unit
) {
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(hud.screenPreset.aspectRatio.coerceIn(1.5f, 2.35f))
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianVoid)
            .border(1.5.dp, DemonCrimson.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val alphaFactor = (hud.opacityPercent / 100f).coerceIn(0.2f, 1f)

        // Background tactical grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 6
            val rows = 4
            for (i in 1 until cols) {
                val x = size.width * (i.toFloat() / cols)
                drawLine(BorderSubtle.copy(alpha = 0.45f), Offset(x, 0f), Offset(x, size.height), 1f)
            }
            for (j in 1 until rows) {
                val y = size.height * (j.toFloat() / rows)
                drawLine(BorderSubtle.copy(alpha = 0.45f), Offset(0f, y), Offset(size.width, y), 1f)
            }
            // Center crosshair reference
            val cx = size.width / 2f
            val cy = size.height / 2f
            drawCircle(DemonCrimson.copy(alpha = 0.35f), radius = 12f, center = Offset(cx, cy))
        }

        // Static reference buttons (Jump, Crouch, Scope) positioned by finger layout
        val jumpPos = when (hud.fingerLayout) {
            FingerLayout.TWO_FINGERS -> 0.88f to 0.44f
            FingerLayout.THREE_FINGERS -> 0.24f to 0.24f
            FingerLayout.FOUR_FINGERS -> 0.76f to 0.24f
        }
        val crouchPos = when (hud.fingerLayout) {
            FingerLayout.TWO_FINGERS -> 0.75f to 0.80f
            FingerLayout.THREE_FINGERS -> 0.74f to 0.78f
            FingerLayout.FOUR_FINGERS -> 0.26f to 0.24f
        }
        val scopePos = when (hud.fingerLayout) {
            FingerLayout.TWO_FINGERS -> 0.90f to 0.28f
            FingerLayout.THREE_FINGERS -> 0.90f to 0.34f
            FingerLayout.FOUR_FINGERS -> 0.88f to 0.24f
        }

        HudPreviewCircle(
            label = strings.jumpButton,
            sizePercent = hud.jumpButtonSize,
            xFrac = jumpPos.first,
            yFrac = jumpPos.second,
            areaWidthPx = widthPx,
            areaHeightPx = heightPx,
            accent = TextSecondary,
            alpha = alphaFactor
        )
        HudPreviewCircle(
            label = strings.crouchButton,
            sizePercent = hud.crouchButtonSize,
            xFrac = crouchPos.first,
            yFrac = crouchPos.second,
            areaWidthPx = widthPx,
            areaHeightPx = heightPx,
            accent = TextSecondary,
            alpha = alphaFactor
        )
        HudPreviewCircle(
            label = strings.scopeButton,
            sizePercent = hud.scopeButtonSize,
            xFrac = scopePos.first,
            yFrac = scopePos.second,
            areaWidthPx = widthPx,
            areaHeightPx = heightPx,
            accent = EmberAmber,
            alpha = alphaFactor
        )

        // Draggable Fire Button
        DraggableHudPreviewCircle(
            label = strings.fireButton,
            sizePercent = hud.fireButtonSize,
            xFrac = hud.firePosX,
            yFrac = hud.firePosY,
            areaWidthPx = widthPx,
            areaHeightPx = heightPx,
            accent = DemonCrimsonBright,
            alpha = alphaFactor,
            onDragEnd = onFireMoved
        )

        // Draggable Gloo Wall Button
        DraggableHudPreviewCircle(
            label = strings.glooButton,
            sizePercent = hud.glooWallSize,
            xFrac = hud.glooPosX,
            yFrac = hud.glooPosY,
            areaWidthPx = widthPx,
            areaHeightPx = heightPx,
            accent = EmeraldStatus,
            alpha = alphaFactor,
            onDragEnd = onGlooMoved
        )
    }
}

@Composable
private fun HudPreviewCircle(
    label: String,
    sizePercent: Int,
    xFrac: Float,
    yFrac: Float,
    areaWidthPx: Float,
    areaHeightPx: Float,
    accent: Color,
    alpha: Float
) {
    val diameterDp = (26f + (sizePercent / 100f) * 28f).dp
    val diameterPx = with(LocalDensity.current) { diameterDp.toPx() }
    val posX = (xFrac * areaWidthPx - diameterPx / 2f).roundToInt()
    val posY = (yFrac * areaHeightPx - diameterPx / 2f).roundToInt()

    Box(
        modifier = Modifier
            .offset { IntOffset(posX, posY) }
            .size(diameterDp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.22f))
            .border(1.5.dp, accent, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.take(4),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
    }
}

@Composable
private fun DraggableHudPreviewCircle(
    label: String,
    sizePercent: Int,
    xFrac: Float,
    yFrac: Float,
    areaWidthPx: Float,
    areaHeightPx: Float,
    accent: Color,
    alpha: Float,
    onDragEnd: (Float, Float) -> Unit
) {
    val diameterDp = (30f + (sizePercent / 100f) * 32f).dp
    val diameterPx = with(LocalDensity.current) { diameterDp.toPx() }
    var dragX by remember(xFrac) { mutableStateOf(xFrac) }
    var dragY by remember(yFrac) { mutableStateOf(yFrac) }

    val posX = (dragX * areaWidthPx - diameterPx / 2f).roundToInt()
    val posY = (dragY * areaHeightPx - diameterPx / 2f).roundToInt()

    Box(
        modifier = Modifier
            .offset { IntOffset(posX, posY) }
            .size(diameterDp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.30f))
            .border(2.dp, accent, CircleShape)
            .pointerInput(areaWidthPx, areaHeightPx) {
                detectDragGestures(
                    onDragEnd = { onDragEnd(dragX, dragY) }
                ) { change, dragAmount ->
                    change.consume()
                    dragX = (dragX + dragAmount.x / areaWidthPx).coerceIn(0.08f, 0.92f)
                    dragY = (dragY + dragAmount.y / areaHeightPx).coerceIn(0.15f, 0.88f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.take(4),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
    }
}

@Composable
private fun HudSizeSlider(
    label: String,
    value: Int,
    range: ClosedFloatingPointRange<Float>,
    unit: String,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        MonoValueBadge(value = "$value$unit")
    }
    Slider(
        value = value.toFloat(),
        onValueChange = { onChange(it.toInt()) },
        valueRange = range,
        colors = SliderDefaults.colors(
            thumbColor = DemonCrimsonBright,
            activeTrackColor = DemonCrimson,
            inactiveTrackColor = ShadowCardElevated
        )
    )
}
