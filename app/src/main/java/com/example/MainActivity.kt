package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AppLanguage
import com.example.overlay.OverlayPermissionHelper
import com.example.ui.ShadowViewModel
import com.example.ui.UiFeedbackEvent
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HudScreen
import com.example.ui.screens.InfoScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.SensitivityScreen
import com.example.ui.screens.TrainingScreen
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.DemonCrimsonBright
import com.example.ui.theme.DemonCrimsonSubtle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ShadowCard
import com.example.ui.theme.ShadowPanelTheme
import com.example.ui.theme.ShadowSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

object ShadowRoutes {
    const val DASHBOARD = "dashboard"
    const val SENSITIVITY = "sensitivity"
    const val TRAINING = "training"
    const val HUD = "hud"
    const val PROFILES = "profiles"
    const val INFO = "info"
}

private data class NavDestinationItem(
    val route: String,
    val icon: ImageVector,
    val label: String,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShadowPanelTheme {
                ShadowPanelApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShadowPanelApp(
    viewModel: ShadowViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.appState.collectAsStateWithLifecycle()
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val isOverlayRunning by viewModel.isOverlayRunning.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // Refresh overlay & notification permission whenever user returns from system settings
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions()
    }

    LaunchedEffect(Unit) {
        viewModel.feedback.collect { event ->
            when (event) {
                is UiFeedbackEvent.Toast -> snackbarHostState.showSnackbar(event.message)
                is UiFeedbackEvent.ShareJson -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_TEXT, event.json)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, strings.shareJson))
                }
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    val saveJsonFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.buildFullBackupJson().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                coroutineScope.launch { snackbarHostState.showSnackbar(strings.save) }
            }
        }
    }

    val openJsonFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader().readText()
                }
            }.onSuccess { content ->
                if (!content.isNullOrBlank()) {
                    viewModel.importJson(content)
                }
            }
        }
    }

    val navItems = remember(strings) {
        listOf(
            NavDestinationItem(ShadowRoutes.DASHBOARD, Icons.Rounded.Dashboard, strings.navDashboard, "nav_dashboard"),
            NavDestinationItem(ShadowRoutes.SENSITIVITY, Icons.Rounded.Tune, strings.navSensitivity, "nav_sensitivity"),
            NavDestinationItem(ShadowRoutes.TRAINING, Icons.Rounded.GpsFixed, strings.navTraining, "nav_training"),
            NavDestinationItem(ShadowRoutes.HUD, Icons.Rounded.Layers, strings.navHud, "nav_hud"),
            NavDestinationItem(ShadowRoutes.PROFILES, Icons.Rounded.FolderCopy, strings.navProfiles, "nav_profiles")
        )
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val layoutDirection = if (state.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
        ) {
            val useNavRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = ShadowSurface,
                        contentColor = TextPrimary,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.size(16.dp))
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = DemonCrimsonBright,
                                    selectedTextColor = DemonCrimsonBright,
                                    indicatorColor = DemonCrimsonSubtle,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = ObsidianVoid,
                    contentWindowInsets = WindowInsets.navigationBars,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        CenterAlignedTopAppBar(
                            modifier = Modifier.statusBarsPadding(),
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = ShadowSurface,
                                titleContentColor = TextPrimary
                            ),
                            navigationIcon = {
                                TextButton(
                                    onClick = {
                                        val nextLang = if (state.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                                        viewModel.setLanguage(nextLang)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_lang_toggle")
                                ) {
                                    Text(
                                        text = if (state.language == AppLanguage.AR) "EN" else "AR",
                                        color = DemonCrimsonBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = R.drawable.shadow_panel_icon_1796755279242),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, DemonCrimson, CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "SHADOW V99",
                                        fontFamily = OrbitronFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { navigateTo(ShadowRoutes.INFO) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_info_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = strings.navInfo,
                                        tint = if (currentDestination?.route == ShadowRoutes.INFO) DemonCrimsonBright else TextSecondary
                                    )
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (!useNavRail) {
                            Surface(
                                color = ShadowSurface,
                                tonalElevation = 8.dp
                            ) {
                                NavigationBar(
                                    containerColor = ShadowSurface,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    navItems.forEach { item ->
                                        val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTo(item.route) },
                                            icon = { Icon(item.icon, contentDescription = item.label) },
                                            label = {
                                                Text(
                                                    text = item.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = DemonCrimsonBright,
                                                selectedTextColor = DemonCrimsonBright,
                                                indicatorColor = DemonCrimsonSubtle,
                                                unselectedIconColor = TextSecondary,
                                                unselectedTextColor = TextSecondary
                                            ),
                                            modifier = Modifier.testTag(item.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ShadowRoutes.DASHBOARD
                        ) {
                            composable(ShadowRoutes.DASHBOARD) {
                                DashboardScreen(
                                    state = state,
                                    strings = strings,
                                    permissions = permissions,
                                    isOverlayRunning = isOverlayRunning,
                                    onToggleOverlay = {
                                        val started = viewModel.toggleFloatingOverlay()
                                        if (!started && !OverlayPermissionHelper.canDrawOverlays(context)) {
                                            context.startActivity(OverlayPermissionHelper.createOverlaySettingsIntent(context))
                                        }
                                    },
                                    onResetBubblePosition = { viewModel.resetBubblePosition() },
                                    onOpacityChange = { viewModel.setOverlayOpacity(it) },
                                    onCrosshairToggle = { viewModel.setCrosshairGuide(it) },
                                    onRequestOverlayPermission = {
                                        context.startActivity(OverlayPermissionHelper.createOverlaySettingsIntent(context))
                                    },
                                    onRequestNotificationPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    onNavigate = { route -> navigateTo(route) }
                                )
                            }

                            composable(ShadowRoutes.SENSITIVITY) {
                                SensitivityScreen(
                                    state = state,
                                    strings = strings,
                                    onSelectProfile = { viewModel.selectSensitivityProfile(it) },
                                    onCreateProfile = { name -> viewModel.createSensitivityProfile(name) },
                                    onUpdateField = { field, v -> viewModel.updateSensitivityField(field, v) },
                                    onResetField = { field -> viewModel.resetSensitivityField(field) },
                                    onResetAll = { viewModel.resetActiveSensitivityProfile() }
                                )
                            }

                            composable(ShadowRoutes.TRAINING) {
                                TrainingScreen(
                                    state = state,
                                    strings = strings,
                                    onRecordSession = { type, score, acc, hits, attempts, dur, react ->
                                        viewModel.recordTrainingSession(type, score, acc, hits, attempts, dur, react)
                                    },
                                    onClearHistory = { viewModel.clearTrainingHistory() }
                                )
                            }

                            composable(ShadowRoutes.HUD) {
                                HudScreen(
                                    state = state,
                                    strings = strings,
                                    onSelectHud = { viewModel.selectHudPreset(it) },
                                    onCreateHud = { name -> viewModel.createHudPreset(name) },
                                    onUpdateHud = { transform -> viewModel.updateActiveHud(transform) },
                                    onFingerLayoutChange = { viewModel.setHudFingerLayout(it) },
                                    onScreenPresetChange = { viewModel.setHudScreenPreset(it) }
                                )
                            }

                            composable(ShadowRoutes.PROFILES) {
                                ProfilesScreen(
                                    state = state,
                                    strings = strings,
                                    onSelectSensitivity = { viewModel.selectSensitivityProfile(it) },
                                    onCreateSensitivity = { name, src -> viewModel.createSensitivityProfile(name, src) },
                                    onRenameSensitivity = { id, name -> viewModel.renameSensitivityProfile(id, name) },
                                    onDeleteSensitivity = { viewModel.deleteSensitivityProfile(it) },
                                    onSelectHud = { viewModel.selectHudPreset(it) },
                                    onCreateHud = { name, src -> viewModel.createHudPreset(name, src) },
                                    onRenameHud = { id, name -> viewModel.renameHudPreset(id, name) },
                                    onDeleteHud = { viewModel.deleteHudPreset(it) },
                                    onCopyJson = { json ->
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("ShadowPanelV99", json))
                                        coroutineScope.launch { snackbarHostState.showSnackbar(strings.copiedMsg) }
                                    },
                                    onShareJson = { json ->
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, json)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, strings.shareJson))
                                    },
                                    onSaveJsonFile = {
                                        saveJsonFileLauncher.launch("shadow_panel_v99_backup.json")
                                    },
                                    onPickJsonFile = {
                                        openJsonFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    onImportJsonText = { raw -> viewModel.importJson(raw) },
                                    onRestoreDefaults = { viewModel.restoreFactoryDefaults() },
                                    exportFullJsonProvider = { viewModel.buildFullBackupJson() },
                                    exportActiveJsonProvider = { viewModel.buildActiveSensitivityJson() }
                                )
                            }

                            composable(ShadowRoutes.INFO) {
                                InfoScreen(
                                    state = state,
                                    strings = strings,
                                    onLanguageChange = { viewModel.setLanguage(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
