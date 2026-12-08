package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.ShadowPanelState
import com.example.ui.AppStrings
import com.example.ui.components.MonoValueBadge
import com.example.ui.components.NeonShadowCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.DemonCrimsonBright
import com.example.ui.theme.DemonCrimsonSubtle
import com.example.ui.theme.EmeraldStatus
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ShadowCardElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun InfoScreen(
    state: ShadowPanelState,
    strings: AppStrings,
    onLanguageChange: (AppLanguage) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("info_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                highlighted = true
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.shadow_panel_icon_1796755279242),
                        contentDescription = strings.appTitle,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(2.dp, DemonCrimson, CircleShape),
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
                            style = MaterialTheme.typography.labelMedium,
                            color = DemonCrimsonBright
                        )
                    }
                }
            }
        }

        // Language Switcher
        item {
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            ) {
                SectionHeader(title = strings.languageSection, icon = Icons.Rounded.Language)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = state.language == AppLanguage.AR,
                        onClick = { onLanguageChange(AppLanguage.AR) },
                        label = { Text(strings.arabicLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DemonCrimsonSubtle,
                            selectedLabelColor = TextPrimary,
                            containerColor = ShadowCardElevated,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.language == AppLanguage.AR,
                            borderColor = BorderSubtle,
                            selectedBorderColor = DemonCrimson
                        ),
                        modifier = Modifier.testTag("lang_ar_chip")
                    )
                    FilterChip(
                        selected = state.language == AppLanguage.EN,
                        onClick = { onLanguageChange(AppLanguage.EN) },
                        label = { Text(strings.englishLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DemonCrimsonSubtle,
                            selectedLabelColor = TextPrimary,
                            containerColor = ShadowCardElevated,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.language == AppLanguage.EN,
                            borderColor = BorderSubtle,
                            selectedBorderColor = DemonCrimson
                        ),
                        modifier = Modifier.testTag("lang_en_chip")
                    )
                }
            }
        }

        // Security & Fair-Play Guarantees
        item {
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            ) {
                SectionHeader(title = strings.securityComplianceTitle, icon = Icons.Rounded.VerifiedUser)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    strings.securityItems.forEach { item ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldStatus,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Technical Info
        item {
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            ) {
                SectionHeader(title = strings.technicalInfoTitle, icon = Icons.Rounded.Memory)
                Spacer(modifier = Modifier.height(10.dp))
                TechSpecRow(strings.versionLabel, "V99.1.0")
                Spacer(modifier = Modifier.height(8.dp))
                TechSpecRow(
                    strings.abiLabel,
                    Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
                )
                Spacer(modifier = Modifier.height(8.dp))
                TechSpecRow(
                    strings.minAndroidLabel,
                    "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
                )
            }
        }
    }
}

@Composable
private fun TechSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        MonoValueBadge(value = value)
    }
}
