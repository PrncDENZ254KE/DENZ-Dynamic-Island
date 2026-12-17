package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AccentStyle
import com.example.model.CutoutPreset
import com.example.model.DynamicIslandUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@Composable
fun StudioScreen(
    state: DynamicIslandUiState,
    onApplyPreset: (CutoutPreset) -> Unit,
    onOffsetXChange: (Float) -> Unit,
    onOffsetYChange: (Float) -> Unit,
    onIdleWidthChange: (Float) -> Unit,
    onIdleHeightChange: (Float) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onAccentStyleChange: (AccentStyle) -> Unit,
    onEdgeGlowChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onAutoCollapseChange: (Int) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = state.config
    val accentColor = Color(config.accentStyle.hexColor)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Cutout Alignment Presets
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Smartphone, contentDescription = null, tint = accentColor)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Cutout Alignment Preset", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Match your device camera punch-hole or choose floating mode",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CutoutPreset.entries.chunked(2).forEach { rowPresets ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowPresets.forEach { preset ->
                                        val selected = config.cutoutPreset == preset
                                        Surface(
                                            onClick = { onApplyPreset(preset) },
                                            shape = MaterialTheme.shapes.medium,
                                            color = if (selected) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier.weight(1f).testTag("preset_${preset.name.lowercase()}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                // Miniature bezel preview
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(30.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(MaterialTheme.colorScheme.surface),
                                                    contentAlignment = Alignment.TopCenter
                                                ) {
                                                    val miniOffset = (preset.defaultOffsetX / 4f).dp
                                                    val miniTop = if (preset == CutoutPreset.FLOATING) 9.dp else 4.dp
                                                    val miniWidth = (preset.defaultWidth / 3.2f).dp
                                                    Box(
                                                        modifier = Modifier
                                                            .padding(top = miniTop)
                                                            .offset(x = miniOffset)
                                                            .width(miniWidth)
                                                            .height(10.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black)
                                                            .border(0.75.dp, accentColor.copy(alpha = 0.7f), CircleShape)
                                                    )
                                                }
                                                Text(preset.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    preset.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Geometry Calibration Sliders
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = accentColor)
                                Spacer(Modifier.width(8.dp))
                                Text("Capsule Geometry", style = MaterialTheme.typography.titleMedium)
                            }
                            OutlinedButton(
                                onClick = onResetDefaults,
                                modifier = Modifier.height(48.dp).testTag("studio_reset_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset")
                            }
                        }

                        CalibrationSlider(
                            label = "Horizontal Offset",
                            valueText = "${config.horizontalOffsetDp.roundToInt()} dp",
                            value = config.horizontalOffsetDp,
                            range = -120f..120f,
                            onValueChange = onOffsetXChange
                        )
                        CalibrationSlider(
                            label = "Top Margin",
                            valueText = "${config.verticalOffsetDp.roundToInt()} dp",
                            value = config.verticalOffsetDp,
                            range = 0f..36f,
                            onValueChange = onOffsetYChange
                        )
                        CalibrationSlider(
                            label = "Idle Width",
                            valueText = "${config.idleWidthDp.roundToInt()} dp",
                            value = config.idleWidthDp,
                            range = 144f..240f,
                            onValueChange = onIdleWidthChange
                        )
                        CalibrationSlider(
                            label = "Idle Height",
                            valueText = "${config.idleHeightDp.roundToInt()} dp",
                            value = config.idleHeightDp,
                            range = 26f..44f,
                            onValueChange = onIdleHeightChange
                        )
                        CalibrationSlider(
                            label = "Expanded Corner Radius",
                            valueText = "${config.cornerRadiusDp.roundToInt()} dp",
                            value = config.cornerRadiusDp,
                            range = 16f..36f,
                            onValueChange = onCornerRadiusChange
                        )
                    }
                }
            }

            // 3. Accent & Luminous Rim
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = accentColor)
                            Spacer(Modifier.width(8.dp))
                            Text("Aura & Finish", style = MaterialTheme.typography.titleMedium)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AccentStyle.entries.forEach { style ->
                                val selected = config.accentStyle == style
                                val swatchColor = Color(style.hexColor)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .clickable { onAccentStyleChange(style) }
                                        .padding(4.dp)
                                        .testTag("accent_${style.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = style.label, tint = Color.Black, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Text(
                                        text = style.label.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }

                        StudioSwitchRow(
                            title = "Luminous Specular Rim",
                            subtitle = "Gradient border glow on active & expanded capsules",
                            checked = config.edgeGlowEnabled,
                            onCheckedChange = onEdgeGlowChange,
                            testTag = "switch_edge_glow"
                        )
                        StudioSwitchRow(
                            title = "Tactile Haptic Pulses",
                            subtitle = "Vibration feedback on morphs and gestures",
                            checked = config.hapticsEnabled,
                            onCheckedChange = onHapticsChange,
                            testTag = "switch_haptics"
                        )
                    }
                }
            }

            // 4. Behavior & App Appearance
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Auto-Collapse Timeout", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0 to "Manual", 5 to "5s", 8 to "8s", 15 to "15s").forEach { (sec, label) ->
                                FilterChip(
                                    selected = config.autoCollapseSeconds == sec,
                                    onClick = { onAutoCollapseChange(sec) },
                                    label = { Text(label) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("collapse_$sec")
                                )
                            }
                        }

                        StudioSwitchRow(
                            title = "Obsidian Dark Studio",
                            subtitle = "High-contrast dark canvas matched to OLED hardware",
                            checked = config.darkTheme,
                            onCheckedChange = onDarkThemeChange,
                            testTag = "switch_dark_theme"
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            StudioSwitchRow(
                                title = "Material You Dynamic Color",
                                subtitle = "Adapt studio surfaces to your wallpaper palette",
                                checked = config.useDynamicColor,
                                onCheckedChange = onDynamicColorChange,
                                testTag = "switch_dynamic_color"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalibrationSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}

@Composable
private fun StudioSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
