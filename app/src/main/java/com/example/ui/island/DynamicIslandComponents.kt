package com.example.ui.island

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActivitySlot
import com.example.model.BatteryTelemetryState
import com.example.model.CallPhase
import com.example.model.DeliveryTrackerState
import com.example.model.DynamicIslandUiState
import com.example.model.FocusTimerState
import com.example.model.HardwareHudState
import com.example.model.MediaSessionState
import com.example.model.VoiceCallState
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.IndigoGlow
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

fun formatDurationSeconds(totalSec: Int): String {
    val clamped = totalSec.coerceAtLeast(0)
    val mins = clamped / 60
    val secs = clamped % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Composable
fun AnimatedAudioBars(
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 4,
    barHeight: Dp = 16.dp
) {
    val transition = rememberInfiniteTransition(label = "audio_eq")
    val phase1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq1"
    )
    val phase2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq2"
    )
    val phase3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(510, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq3"
    )

    val levels = listOf(phase1, phase2, phase3, (phase1 + phase2) * 0.5f)
    Canvas(modifier = modifier.height(barHeight).width((barCount * 5).dp)) {
        val barWidth = size.width / (barCount * 1.8f)
        val gap = (size.width - barWidth * barCount) / (barCount - 1).coerceAtLeast(1)
        for (i in 0 until barCount) {
            val level = if (isPlaying) levels[i % levels.size] else 0.22f
            val h = size.height * level
            val x = i * (barWidth + gap)
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun CompactSlotContent(
    slot: ActivitySlot,
    state: DynamicIslandUiState,
    accentColor: Color
) {
    when (slot) {
        ActivitySlot.MEDIA -> {
            val track = state.media.currentTrack
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(track.artworkRes),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(22.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = track.title,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                AnimatedAudioBars(
                    isPlaying = state.media.isPlaying,
                    accentColor = accentColor,
                    barHeight = 14.dp
                )
            }
        }

        ActivitySlot.TIMER -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "Focus timer",
                        tint = if (state.timer.isCompleted) EmeraldLive else AmberWarm,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (state.timer.isCompleted) "Done" else state.timer.label,
                        color = Color(0xFFCBD5E1),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = formatDurationSeconds(state.timer.remainingSeconds),
                    color = if (state.timer.isCompleted) EmeraldLive else AmberWarm,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        ActivitySlot.CALL -> {
            val isRinging = state.call.phase == CallPhase.RINGING
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(EmeraldLive.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "Active call",
                            tint = EmeraldLive,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = state.call.callerName,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (isRinging) "Incoming" else formatDurationSeconds(state.call.durationSeconds),
                    color = EmeraldLive,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        ActivitySlot.DELIVERY -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.DeliveryDining,
                        contentDescription = "Courier tracker",
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = state.delivery.merchant,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (state.delivery.etaMinutes == 0) "Arrived" else "${state.delivery.etaMinutes}m",
                    color = accentColor,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        ActivitySlot.BATTERY -> {
            val battColor = when {
                state.battery.isCharging -> EmeraldLive
                state.battery.levelPercent <= 20 -> CoralAlert
                else -> CyanPulse
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (state.battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = "Battery telemetry",
                        tint = battColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = state.battery.chargeSource,
                        color = Color(0xFFCBD5E1),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Text(
                    text = "${state.battery.levelPercent}%",
                    color = battColor,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        ActivitySlot.HARDWARE -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (state.hardware.torchEnabled) Icons.Rounded.FlashlightOn else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Hardware HUD",
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = state.hardware.ringerModeLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Text(
                    text = "Vol ${state.hardware.mediaVolumePercent}%",
                    color = accentColor,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun SplitBubbleIcon(
    slot: ActivitySlot,
    state: DynamicIslandUiState,
    accentColor: Color
) {
    when (slot) {
        ActivitySlot.MEDIA -> AnimatedAudioBars(
            isPlaying = state.media.isPlaying,
            accentColor = accentColor,
            barCount = 3,
            barHeight = 14.dp
        )
        ActivitySlot.TIMER -> Icon(
            imageVector = Icons.Rounded.Timer,
            contentDescription = "Timer bubble",
            tint = AmberWarm,
            modifier = Modifier.size(16.dp)
        )
        ActivitySlot.CALL -> Icon(
            imageVector = Icons.Rounded.Call,
            contentDescription = "Call bubble",
            tint = EmeraldLive,
            modifier = Modifier.size(16.dp)
        )
        ActivitySlot.DELIVERY -> Icon(
            imageVector = Icons.Rounded.DeliveryDining,
            contentDescription = "Courier bubble",
            tint = accentColor,
            modifier = Modifier.size(16.dp)
        )
        ActivitySlot.BATTERY -> Icon(
            imageVector = Icons.Rounded.BatteryChargingFull,
            contentDescription = "Battery bubble",
            tint = EmeraldLive,
            modifier = Modifier.size(16.dp)
        )
        ActivitySlot.HARDWARE -> Icon(
            imageVector = if (state.hardware.torchEnabled) Icons.Rounded.FlashlightOn else Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = "Hardware bubble",
            tint = accentColor,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun ExpandedMediaView(
    media: MediaSessionState,
    accentColor: Color,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val track = media.currentTrack
    val progress = (media.elapsedSeconds.toFloat() / track.durationSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Image(
                painter = painterResource(track.artworkRes),
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    color = Color(0xFF94A3B8),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AnimatedAudioBars(
                isPlaying = media.isPlaying,
                accentColor = accentColor,
                barCount = 4,
                barHeight = 20.dp
            )
            Spacer(Modifier.width(4.dp))
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("island_dismiss_media")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close audio", tint = Color(0xFF94A3B8))
            }
        }

        Column {
            Slider(
                value = progress,
                onValueChange = onSeek,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = Color(0xFF283248)
                ),
                modifier = Modifier.fillMaxWidth().height(24.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDurationSeconds(media.elapsedSeconds),
                    color = Color(0xFF94A3B8),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp
                )
                Text(
                    text = formatDurationSeconds(track.durationSeconds),
                    color = Color(0xFF94A3B8),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPrev,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("island_media_prev")
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", tint = Color.White)
            }
            Surface(
                onClick = onTogglePlay,
                shape = CircleShape,
                color = accentColor,
                modifier = Modifier.size(48.dp).testTag("island_media_play_pause")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (media.isPlaying) "Pause" else "Play",
                        tint = Color(0xFF061018)
                    )
                }
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("island_media_next")
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", tint = Color.White)
            }
        }
    }
}

@Composable
fun ExpandedTimerView(
    timer: FocusTimerState,
    onTogglePause: () -> Unit,
    onAddMinute: () -> Unit,
    onDismiss: () -> Unit
) {
    val ringColor = if (timer.isCompleted) EmeraldLive else AmberWarm
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(54.dp)) {
                Canvas(modifier = Modifier.size(50.dp)) {
                    drawCircle(
                        color = Color(0xFF283248),
                        style = Stroke(width = 5.dp.toPx())
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * (1f - timer.progress),
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = ringColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = if (timer.isCompleted) "Session Complete" else timer.label,
                    color = Color(0xFFCBD5E1),
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = formatDurationSeconds(timer.remainingSeconds),
                    color = Color.White,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                onClick = onAddMinute,
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF1E293B),
                modifier = Modifier.height(48.dp).testTag("island_timer_plus_min")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text("+1m", color = Color.White, fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp)
                }
            }
            Surface(
                onClick = onTogglePause,
                shape = CircleShape,
                color = ringColor,
                modifier = Modifier.size(48.dp).testTag("island_timer_toggle")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (timer.isRunning) "Pause timer" else "Resume timer",
                        tint = Color(0xFF0A0F15)
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("island_dismiss_timer")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss timer", tint = Color(0xFF94A3B8))
            }
        }
    }
}

@Composable
fun ExpandedCallView(
    call: VoiceCallState,
    onAccept: () -> Unit,
    onEnd: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(IndigoGlow.copy(alpha = 0.25f))
                    .border(1.dp, IndigoGlow.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = call.callerName.take(1),
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(call.callerName, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (call.phase == CallPhase.RINGING) call.callerSubtitle else "Connected • ${formatDurationSeconds(call.durationSeconds)}",
                    color = EmeraldLive,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (call.phase == CallPhase.CONNECTED) {
                AnimatedAudioBars(isPlaying = !call.isMuted, accentColor = EmeraldLive, barHeight = 18.dp)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (call.phase == CallPhase.CONNECTED) {
                Surface(
                    onClick = onToggleMute,
                    shape = CircleShape,
                    color = if (call.isMuted) Color.White else Color(0xFF1E293B),
                    modifier = Modifier.size(48.dp).testTag("island_call_mute")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (call.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = "Mute toggle",
                            tint = if (call.isMuted) Color.Black else Color.White
                        )
                    }
                }
                Surface(
                    onClick = onToggleSpeaker,
                    shape = CircleShape,
                    color = if (call.isSpeakerOn) CyanPulse else Color(0xFF1E293B),
                    modifier = Modifier.size(48.dp).testTag("island_call_speaker")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Speaker toggle",
                            tint = if (call.isSpeakerOn) Color.Black else Color.White
                        )
                    }
                }
            }

            Surface(
                onClick = onEnd,
                shape = CircleShape,
                color = CoralAlert,
                modifier = Modifier.size(48.dp).testTag("island_call_end")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "End or decline call", tint = Color.White)
                }
            }

            if (call.phase == CallPhase.RINGING) {
                Surface(
                    onClick = onAccept,
                    shape = CircleShape,
                    color = EmeraldLive,
                    modifier = Modifier.size(48.dp).testTag("island_call_accept")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Call, contentDescription = "Accept call", tint = Color(0xFF061018))
                    }
                }
            }
        }
    }
}

@Composable
fun ExpandedDeliveryView(
    delivery: DeliveryTrackerState,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.DeliveryDining, contentDescription = null, tint = accentColor)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(delivery.merchant, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(delivery.stage.label, color = accentColor, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                text = if (delivery.etaMinutes == 0) "Here" else "${delivery.etaMinutes} min",
                color = Color.White,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize().testTag("island_dismiss_delivery")) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss courier", tint = Color(0xFF94A3B8))
            }
        }

        Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
            val cy = size.height / 2f
            drawLine(
                color = Color(0xFF283248),
                start = Offset(8f, cy),
                end = Offset(size.width - 8f, cy),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )
            val markerX = 8f + (size.width - 16f) * delivery.progress.coerceIn(0f, 1f)
            drawLine(
                color = accentColor,
                start = Offset(8f, cy),
                end = Offset(markerX, cy),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(markerX, cy))
        }
    }
}

@Composable
fun ExpandedBatteryView(
    battery: BatteryTelemetryState,
    onDismiss: () -> Unit
) {
    val color = when {
        battery.isCharging -> EmeraldLive
        battery.levelPercent <= 20 -> CoralAlert
        else -> CyanPulse
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(34.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "${battery.levelPercent}% • ${battery.chargeSource}",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = String.format(Locale.US, "%.1f°C • %d mV • %s", battery.temperatureC, battery.voltageMv, battery.healthLabel),
                    color = Color(0xFF94A3B8),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp
                )
            }
        }
        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize().testTag("island_dismiss_battery")) {
            Icon(Icons.Rounded.Close, contentDescription = "Close battery HUD", tint = Color(0xFF94A3B8))
        }
    }
}

@Composable
fun ExpandedHardwareHudView(
    hardware: HardwareHudState,
    accentColor: Color,
    onToggleTorch: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Hardware HUD • ${hardware.ringerModeLabel}", color = Color.White, style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize().testTag("island_dismiss_hardware")) {
                Icon(Icons.Rounded.Close, contentDescription = "Close hardware HUD", tint = Color(0xFF94A3B8))
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                onClick = onToggleTorch,
                shape = RoundedCornerShape(16.dp),
                color = if (hardware.torchEnabled) accentColor else Color(0xFF1E293B),
                modifier = Modifier.height(48.dp).testTag("island_torch_toggle")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = if (hardware.torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        contentDescription = "Flashlight",
                        tint = if (hardware.torchEnabled) Color.Black else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (hardware.torchEnabled) "Torch ON" else "Torch",
                        color = if (hardware.torchEnabled) Color.Black else Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Media Volume ${hardware.mediaVolumePercent}%",
                    color = Color(0xFF94A3B8),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp
                )
                Slider(
                    value = hardware.mediaVolumePercent / 100f,
                    onValueChange = { onVolumeChange((it * 100).toInt()) },
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = Color(0xFF283248)
                    ),
                    modifier = Modifier.height(24.dp)
                )
            }
        }
    }
}
