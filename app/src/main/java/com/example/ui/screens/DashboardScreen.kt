package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SensitivityField
import com.example.data.ShadowPanelState
import com.example.ui.AppStrings
import com.example.ui.PermissionStatus
import com.example.ui.components.MonoValueBadge
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.NeonSecondaryButton
import com.example.ui.components.NeonShadowCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.DemonCrimsonBright
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.EmeraldStatus
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ShadowCardElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun DashboardScreen(
    state: ShadowPanelState,
    strings: AppStrings,
    permissions: PermissionStatus,
    isOverlayRunning: Boolean,
    onToggleOverlay: () -> Unit,
    onResetBubblePosition: () -> Unit,
    onOpacityChange: (Int) -> Unit,
    onCrosshairToggle: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isOverlayRunning) 1.08f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "powerPulse"
    )
    val powerAccent by animateColorAsState(
        targetValue = if (isOverlayRunning) EmeraldStatus else DemonCrimson,
        animationSpec = tween(300),
        label = "powerColor"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .height(166.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(DemonCrimson, DemonCrimson.copy(alpha = 0.2f))
                        ),
                        shape = RoundedCornerShape(22.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_shadow_banner),
                    contentDescription = strings.appTitle,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    ObsidianVoid.copy(alpha = 0.94f),
                                    ObsidianVoid.copy(alpha = 0.68f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.shadow_panel_icon_1796755279242),
                            contentDescription = strings.editionSubtitle,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, DemonCrimson, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Column {
                            Text(
                                text = strings.appTitle,
                                fontFamily = OrbitronFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = strings.editionSubtitle,
                                fontFamily = OrbitronFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = DemonCrimsonBright
                            )
                        }
                    }

                    StatusPill(
                        label = strings.compatibilityBadge,
                        accentColor = DemonCrimsonBright
                    )
                }
            }
        }

        // Master Floating Overlay Power Control Card
        item {
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                glowColor = powerAccent,
                highlighted = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.floatingPanelTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        StatusPill(
                            label = if (isOverlayRunning) strings.floatingActive else strings.floatingInactive,
                            accentColor = powerAccent
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(powerAccent.copy(alpha = 0.18f))
                            .border(2.dp, powerAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = strings.floatingPanelTitle,
                            tint = powerAccent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeonPrimaryButton(
                        text = if (isOverlayRunning) strings.stopFloatingPanel else strings.startFloatingPanel,
                        onClick = onToggleOverlay,
                        icon = Icons.Rounded.PowerSettingsNew,
                        containerColor = if (isOverlayRunning) Color(0xFFB71C1C) else DemonCrimson,
                        testTag = "toggle_floating_panel_btn",
                        modifier = Modifier.weight(1f)
                    )
                    NeonSecondaryButton(
                        text = strings.resetBubblePosition,
                        onClick = onResetBubblePosition,
                        icon = Icons.Rounded.Refresh,
                        testTag = "reset_bubble_pos_btn"
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Opacity Control
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.overlayOpacityLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    MonoValueBadge(value = "${state.overlayConfig.opacityPercent}%")
                }
                Slider(
                    value = state.overlayConfig.opacityPercent.toFloat(),
                    onValueChange = { onOpacityChange(it.toInt()) },
                    valueRange = 45f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = DemonCrimsonBright,
                        activeTrackColor = DemonCrimson,
                        inactiveTrackColor = ShadowCardElevated
                    ),
                    modifier = Modifier.testTag("overlay_opacity_slider")
                )

                // Subtle Reticle Guide Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = null,
                            tint = DemonCrimsonBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.crosshairGuideToggle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                    Switch(
                        checked = state.overlayConfig.showCrosshairGuide,
                        onCheckedChange = onCrosshairToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = TextPrimary,
                            checkedTrackColor = DemonCrimson,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = ShadowCardElevated
                        ),
                        modifier = Modifier.testTag("reticle_guide_switch")
                    )
                }
            }
        }

        // Permissions & System Status
        item {
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            ) {
                SectionHeader(
                    title = strings.permissionsStatusTitle,
                    icon = Icons.Rounded.Security
                )
                Spacer(modifier = Modifier.height(12.dp))

                PermissionRow(
                    label = strings.overlayPermission,
                    icon = Icons.Rounded.Layers,
                    isGranted = permissions.canDrawOverlays,
                    grantedText = strings.granted,
                    missingText = strings.missing,
                    actionLabel = strings.grantAction,
                    onGrantClick = onRequestOverlayPermission,
                    testTag = "grant_overlay_btn"
                )
                Spacer(modifier = Modifier.height(10.dp))

                val notifNeeded = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                PermissionRow(
                    label = strings.notificationPermission,
                    icon = Icons.Rounded.NotificationsActive,
                    isGranted = permissions.hasNotificationPermission,
                    grantedText = if (notifNeeded) strings.granted else strings.notRequiredApi,
                    missingText = strings.missing,
                    actionLabel = strings.grantAction,
                    onGrantClick = onRequestNotificationPermission,
                    testTag = "grant_notif_btn"
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ShadowCardElevated)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isOverlayRunning) EmeraldStatus else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.foregroundServiceLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                    StatusPill(
                        label = if (isOverlayRunning) strings.running else strings.ready,
                        accentColor = if (isOverlayRunning) EmeraldStatus else EmberAmber
                    )
                }
            }
        }

        // Active Profile Snapshot
        item {
            val active = state.activeSensitivity
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            ) {
                SectionHeader(
                    title = "${strings.activeReferenceSnapshot}: ${active.name}",
                    icon = Icons.Rounded.Tune,
                    trailing = {
                        MonoValueBadge(value = "DPI ${active.dpiRecommendation}")
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SnapshotStat(
                        label = "GEN",
                        value = active.valueFor(SensitivityField.GENERAL).toString(),
                        modifier = Modifier.weight(1f)
                    )
                    SnapshotStat(
                        label = "RED",
                        value = active.valueFor(SensitivityField.RED_DOT).toString(),
                        modifier = Modifier.weight(1f)
                    )
                    SnapshotStat(
                        label = "2X",
                        value = active.valueFor(SensitivityField.SCOPE_2X).toString(),
                        modifier = Modifier.weight(1f)
                    )
                    SnapshotStat(
                        label = "4X",
                        value = active.valueFor(SensitivityField.SCOPE_4X).toString(),
                        modifier = Modifier.weight(1f)
                    )
                    SnapshotStat(
                        label = "AWM",
                        value = active.valueFor(SensitivityField.SNIPER_SCOPE).toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Module Shortcuts Grid
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = strings.quickModulesTitle,
                    icon = Icons.Rounded.DashboardCustomize
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModuleShortcutCard(
                        title = strings.navSensitivity,
                        subtitle = state.activeSensitivity.name,
                        icon = Icons.Rounded.Tune,
                        onClick = { onNavigate("sensitivity") },
                        testTag = "quick_nav_sensitivity",
                        modifier = Modifier.weight(1f)
                    )
                    ModuleShortcutCard(
                        title = strings.navTraining,
                        subtitle = "${state.trainingHistory.size} ${strings.totalSessions}",
                        icon = Icons.Rounded.GpsFixed,
                        onClick = { onNavigate("training") },
                        testTag = "quick_nav_training",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModuleShortcutCard(
                        title = strings.navHud,
                        subtitle = state.activeHud.name,
                        icon = Icons.Rounded.Layers,
                        onClick = { onNavigate("hud") },
                        testTag = "quick_nav_hud",
                        modifier = Modifier.weight(1f)
                    )
                    ModuleShortcutCard(
                        title = strings.navProfiles,
                        subtitle = "${state.sensitivityProfiles.size} JSON",
                        icon = Icons.Rounded.FolderCopy,
                        onClick = { onNavigate("profiles") },
                        testTag = "quick_nav_profiles",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    label: String,
    icon: ImageVector,
    isGranted: Boolean,
    grantedText: String,
    missingText: String,
    actionLabel: String,
    onGrantClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ShadowCardElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (isGranted) icon else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (isGranted) EmeraldStatus else WarningAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (isGranted) {
            StatusPill(label = grantedText, accentColor = EmeraldStatus)
        } else {
            NeonPrimaryButton(
                text = actionLabel,
                onClick = onGrantClick,
                testTag = testTag
            )
        }
    }
}

@Composable
private fun SnapshotStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ShadowCardElevated)
            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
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
private fun ModuleShortcutCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    NeonShadowCard(
        modifier = modifier.testTag(testTag),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = DemonCrimsonBright,
                modifier = Modifier.size(22.dp)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
