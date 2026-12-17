package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.model.BuiltInTracks
import com.example.model.CallPhase
import com.example.model.DynamicIslandUiState
import com.example.model.IslandMorphState
import com.example.ui.island.formatDurationSeconds
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.IndigoGlow
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun HubScreen(
    state: DynamicIslandUiState,
    onSetMorphState: (IslandMorphState) -> Unit,
    onLaunchSplitDemo: () -> Unit,
    onClearAll: () -> Unit,
    onStartTrack: (Int) -> Unit,
    onToggleMedia: () -> Unit,
    onToggleSynthAudio: (Boolean) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onStartTimer: (Int, String) -> Unit,
    onToggleTimerPause: () -> Unit,
    onTriggerCall: () -> Unit,
    onStartDelivery: () -> Unit,
    onToggleBatteryBanner: () -> Unit,
    onToggleHardwareHud: () -> Unit,
    onToggleMirrorNotifications: (Boolean) -> Unit,
    onNotificationPermissionResult: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = Color(state.config.accentStyle.hexColor)
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            onNotificationPermissionResult(granted)
            if (granted) {
                onToggleMirrorNotifications(true)
            }
        }
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Capsule Control Banner
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(R.drawable.img_studio_backdrop_1796271441442),
                            contentDescription = "Capsule studio background",
                            contentScale = ContentScale.Crop,
                            alpha = 0.24f,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "CAPSULE LIVE HUD",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentColor
                                    )
                                    Text(
                                        text = when {
                                            state.primarySlot == null -> "Island Standing By"
                                            state.secondarySlot != null -> "${state.primarySlot.label} + ${state.secondarySlot.label}"
                                            else -> "${state.primarySlot.label} Active"
                                        },
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = accentColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = state.morphState.name,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                IslandMorphState.entries.forEachIndexed { idx, morph ->
                                    SegmentedButton(
                                        selected = state.morphState == morph,
                                        onClick = { onSetMorphState(morph) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = IslandMorphState.entries.size
                                        ),
                                        modifier = Modifier.testTag("morph_btn_${morph.name.lowercase()}")
                                    ) {
                                        Text(
                                            text = morph.name.lowercase().replaceFirstChar { it.uppercase() },
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onLaunchSplitDemo,
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color(0xFF051018)),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("launch_split_demo_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Dual-Split Demo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onClearAll,
                                    modifier = Modifier.height(48.dp).testTag("clear_all_activities_button")
                                ) {
                                    Icon(Icons.Rounded.ClearAll, contentDescription = "Clear all", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Idle")
                                }
                            }
                        }
                    }
                }
            }

            // 2. Live Audio & Synth Player Deck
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accentColor)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("Ambient Audio Capsule", style = MaterialTheme.typography.titleMedium)
                                    Text("Live waveform & AudioTrack synth", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            FilledTonalButton(
                                onClick = onToggleMedia,
                                modifier = Modifier.height(48.dp).testTag("hub_media_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (state.media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (state.media.isPlaying) "Pause" else "Play")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BuiltInTracks.forEachIndexed { index, track ->
                                val selected = state.media.isActive && state.media.trackIndex == index
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onStartTrack(index) }
                                        .testTag("track_card_$index")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(track.artworkRes),
                                            contentDescription = track.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(64.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Play live synth audio", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = state.media.synthAudioEnabled,
                                onCheckedChange = onToggleSynthAudio,
                                modifier = Modifier.testTag("synth_audio_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Vol ${state.media.volumePercent}%",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = state.media.volumePercent / 100f,
                                onValueChange = { onVolumeChange((it * 100).toInt()) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Focus Timer Card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = AmberWarm)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("Focus Timer Pill", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (state.timer.isActive) {
                                            "${state.timer.label} • ${formatDurationSeconds(state.timer.remainingSeconds)}"
                                        } else {
                                            "Launch a live countdown in the capsule"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (state.timer.isActive) AmberWarm else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (state.timer.isActive) {
                                IconButton(
                                    onClick = onToggleTimerPause,
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("hub_timer_pause")
                                ) {
                                    Icon(
                                        imageVector = if (state.timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Pause or resume timer"
                                    )
                                }
                            }
                        }

                        if (state.timer.isActive) {
                            LinearProgressIndicator(
                                progress = { state.timer.progress },
                                color = if (state.timer.isCompleted) EmeraldLive else AmberWarm,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1 to "1m", 5 to "5m", 15 to "15m", 25 to "25m").forEach { (mins, label) ->
                                FilterChip(
                                    selected = state.timer.isActive && state.timer.totalSeconds == mins * 60,
                                    onClick = { onStartTimer(mins, "Focus $label") },
                                    label = { Text(label, fontFamily = JetBrainsMonoFontFamily) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("timer_preset_$mins")
                                )
                            }
                        }
                    }
                }
            }

            // 4. Interactive Live Activity Triggers Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Live Triggers & Device Telemetry",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ActivityTriggerTile(
                            title = "Voice Call",
                            subtitle = if (state.call.phase == CallPhase.IDLE) "Incoming call UI" else state.call.callerName,
                            icon = Icons.Rounded.Call,
                            accent = EmeraldLive,
                            active = state.call.phase != CallPhase.IDLE,
                            onClick = onTriggerCall,
                            testTag = "trigger_call_tile",
                            modifier = Modifier.weight(1f)
                        )
                        ActivityTriggerTile(
                            title = "Courier ETA",
                            subtitle = if (state.delivery.isActive) "${state.delivery.etaMinutes}m away" else "Route tracker",
                            icon = Icons.Rounded.DeliveryDining,
                            accent = CyanPulse,
                            active = state.delivery.isActive,
                            onClick = onStartDelivery,
                            testTag = "trigger_delivery_tile",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ActivityTriggerTile(
                            title = "Battery ${state.battery.levelPercent}%",
                            subtitle = "${state.battery.chargeSource} • ${String.format("%.1f", state.battery.temperatureC)}°C",
                            icon = Icons.Rounded.BatteryChargingFull,
                            accent = EmeraldLive,
                            active = state.battery.isBannerVisible,
                            onClick = onToggleBatteryBanner,
                            testTag = "trigger_battery_tile",
                            modifier = Modifier.weight(1f)
                        )
                        ActivityTriggerTile(
                            title = "Hardware HUD",
                            subtitle = if (state.hardware.torchEnabled) "Torch ON" else "Torch & Ringer",
                            icon = if (state.hardware.torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.Tune,
                            accent = IndigoGlow,
                            active = state.hardware.isVisible,
                            onClick = onToggleHardwareHud,
                            testTag = "trigger_hardware_tile",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 5. System Notification Mirroring
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = accentColor)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("System Notification Mirror", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Syncs active timer & audio pill to Android notification shade",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = state.config.mirrorNotifications && state.notificationPermissionGranted,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable && !state.notificationPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToggleMirrorNotifications(wantEnable)
                                }
                            },
                            modifier = Modifier.testTag("mirror_notifications_switch")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityTriggerTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (active) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.height(92.dp).testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
                if (active) {
                    Box(
                        modifier = Modifier.size(8.dp).clip(CircleShape).background(accent)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
