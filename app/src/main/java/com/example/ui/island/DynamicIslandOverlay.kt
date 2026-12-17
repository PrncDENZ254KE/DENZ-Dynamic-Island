package com.example.ui.island

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Battery2Bar
import androidx.compose.material.icons.rounded.Battery4Bar
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.model.ActivitySlot
import com.example.model.BatteryTelemetryState
import com.example.model.DynamicIslandUiState
import com.example.model.IslandMorphState
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.IslandPitchBlack
import com.example.ui.theme.IslandRimSpec
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DynamicIslandOverlay(
    state: DynamicIslandUiState,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onSwipeHorizontal: () -> Unit,
    onSwipeUpCollapse: () -> Unit,
    onFocusSecondaryBubble: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onSeekMedia: (Float) -> Unit,
    onToggleTimerPause: () -> Unit,
    onAddTimerMinute: () -> Unit,
    onAcceptCall: () -> Unit,
    onEndCall: () -> Unit,
    onToggleCallMute: () -> Unit,
    onToggleCallSpeaker: () -> Unit,
    onToggleTorch: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onDismissSlot: (ActivitySlot) -> Unit,
    modifier: Modifier = Modifier
) {
    val config = state.config
    val accentPrimary = Color(config.accentStyle.hexColor)
    val accentSecondary = Color(config.accentStyle.secondaryHex)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = config.verticalOffsetDp.coerceIn(0f, 36f).dp),
        contentAlignment = Alignment.TopCenter
    ) {
        val maxExpandedWidth = min(maxWidth - 24.dp, 396.dp)
        val hasSplitBubble = state.morphState == IslandMorphState.COMPACT && state.secondarySlot != null
        val compactTargetWidth = if (hasSplitBubble) {
            min(maxWidth - 76.dp, 228.dp)
        } else {
            min(maxWidth - 48.dp, 256.dp)
        }

        val targetWidth = when (state.morphState) {
            IslandMorphState.IDLE -> config.idleWidthDp.coerceAtLeast(144f).dp
            IslandMorphState.COMPACT -> compactTargetWidth
            IslandMorphState.EXPANDED -> maxExpandedWidth
        }

        val targetHeight = when (state.morphState) {
            IslandMorphState.IDLE -> config.idleHeightDp.dp
            IslandMorphState.COMPACT -> 42.dp
            IslandMorphState.EXPANDED -> when (state.primarySlot) {
                ActivitySlot.MEDIA -> 204.dp
                ActivitySlot.CALL -> 144.dp
                ActivitySlot.DELIVERY -> 114.dp
                ActivitySlot.HARDWARE -> 140.dp
                ActivitySlot.TIMER -> 104.dp
                ActivitySlot.BATTERY -> 90.dp
                null -> 100.dp
            }
        }

        val targetCorner = when (state.morphState) {
            IslandMorphState.IDLE -> (config.idleHeightDp / 2f).dp
            IslandMorphState.COMPACT -> 22.dp
            IslandMorphState.EXPANDED -> config.cornerRadiusDp.dp
        }

        val targetOffsetX = when (state.morphState) {
            IslandMorphState.EXPANDED -> 0.dp
            else -> config.horizontalOffsetDp.dp
        }

        val springSpec = spring<androidx.compose.ui.unit.Dp>(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow
        )

        val animatedWidth by animateDpAsState(targetWidth, animationSpec = springSpec, label = "island_w")
        val animatedHeight by animateDpAsState(targetHeight, animationSpec = springSpec, label = "island_h")
        val animatedCorner by animateDpAsState(targetCorner, animationSpec = springSpec, label = "island_r")
        val animatedOffsetX by animateDpAsState(targetOffsetX, animationSpec = springSpec, label = "island_x")

        val borderBrush = if (config.edgeGlowEnabled && state.morphState != IslandMorphState.IDLE) {
            Brush.linearGradient(
                listOf(
                    accentPrimary.copy(alpha = 0.75f),
                    accentSecondary.copy(alpha = 0.45f),
                    accentPrimary.copy(alpha = 0.65f)
                )
            )
        } else {
            Brush.linearGradient(listOf(IslandRimSpec, IslandRimSpec))
        }

        var dragOffsetY by remember(state.morphState) { mutableFloatStateOf(0f) }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .offset(x = animatedOffsetX)
                .graphicsLayer {
                    translationY = dragOffsetY
                }
        ) {
            val shape = RoundedCornerShape(animatedCorner)
            Box(
                modifier = Modifier
                    .width(animatedWidth)
                    .height(animatedHeight)
                    .shadow(
                        elevation = if (state.morphState == IslandMorphState.EXPANDED) 20.dp else 10.dp,
                        shape = shape,
                        ambientColor = accentPrimary.copy(alpha = 0.35f),
                        spotColor = accentPrimary.copy(alpha = 0.35f)
                    )
                    .clip(shape)
                    .background(IslandPitchBlack)
                    .border(
                        width = if (config.edgeGlowEnabled && state.morphState != IslandMorphState.IDLE) 1.25.dp else 1.dp,
                        brush = borderBrush,
                        shape = shape
                    )
                    .semantics {
                        contentDescription = "Dynamic Island Capsule in ${state.morphState.name} mode"
                    }
                    .testTag("dynamic_island_pill")
                    .combinedClickable(
                        onClick = onTap,
                        onLongClick = onLongPress
                    )
                    .pointerInput(state.morphState, state.primarySlot, state.secondarySlot) {
                        var totalDragX = 0f
                        var totalDragY = 0f
                        var handled = false
                        detectDragGestures(
                            onDragStart = {
                                totalDragX = 0f
                                totalDragY = 0f
                                dragOffsetY = 0f
                                handled = false
                            },
                            onDragEnd = {
                                if (!handled && state.morphState == IslandMorphState.EXPANDED && totalDragY < -20f) {
                                    handled = true
                                    onSwipeUpCollapse()
                                }
                                dragOffsetY = 0f
                            },
                            onDragCancel = {
                                dragOffsetY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                totalDragX += dragAmount.x
                                totalDragY += dragAmount.y
                                if (state.morphState == IslandMorphState.EXPANDED && totalDragY < 0f) {
                                    dragOffsetY = (totalDragY * 0.35f).coerceIn(-22f, 0f)
                                }
                                if (!handled) {
                                    if (abs(totalDragX) > 48f && abs(totalDragX) > abs(totalDragY)) {
                                        change.consume()
                                        handled = true
                                        dragOffsetY = 0f
                                        onSwipeHorizontal()
                                    } else if (state.morphState == IslandMorphState.EXPANDED &&
                                        totalDragY < -32f &&
                                        abs(totalDragY) > abs(totalDragX)
                                    ) {
                                        change.consume()
                                        handled = true
                                        dragOffsetY = 0f
                                        onSwipeUpCollapse()
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = state.morphState to state.primarySlot,
                    transitionSpec = {
                        (fadeIn() + scaleIn(initialScale = 0.94f)).togetherWith(fadeOut() + scaleOut(targetScale = 0.94f))
                    },
                    label = "island_inner_content"
                ) { (morph, slot) ->
                    when {
                        morph == IslandMorphState.IDLE || slot == null -> {
                            IdleCutoutContent(
                                battery = state.battery,
                                accentColor = accentPrimary,
                                glow = config.edgeGlowEnabled
                            )
                        }

                        morph == IslandMorphState.COMPACT -> {
                            CompactSlotContent(slot = slot, state = state, accentColor = accentPrimary)
                        }

                        morph == IslandMorphState.EXPANDED -> {
                            when (slot) {
                                ActivitySlot.MEDIA -> ExpandedMediaView(
                                    media = state.media,
                                    accentColor = accentPrimary,
                                    onTogglePlay = onTogglePlay,
                                    onPrev = onPrevTrack,
                                    onNext = onNextTrack,
                                    onSeek = onSeekMedia,
                                    onDismiss = { onDismissSlot(ActivitySlot.MEDIA) }
                                )
                                ActivitySlot.TIMER -> ExpandedTimerView(
                                    timer = state.timer,
                                    onTogglePause = onToggleTimerPause,
                                    onAddMinute = onAddTimerMinute,
                                    onDismiss = { onDismissSlot(ActivitySlot.TIMER) }
                                )
                                ActivitySlot.CALL -> ExpandedCallView(
                                    call = state.call,
                                    onAccept = onAcceptCall,
                                    onEnd = onEndCall,
                                    onToggleMute = onToggleCallMute,
                                    onToggleSpeaker = onToggleCallSpeaker
                                )
                                ActivitySlot.DELIVERY -> ExpandedDeliveryView(
                                    delivery = state.delivery,
                                    accentColor = accentPrimary,
                                    onDismiss = { onDismissSlot(ActivitySlot.DELIVERY) }
                                )
                                ActivitySlot.BATTERY -> ExpandedBatteryView(
                                    battery = state.battery,
                                    onDismiss = { onDismissSlot(ActivitySlot.BATTERY) }
                                )
                                ActivitySlot.HARDWARE -> ExpandedHardwareHudView(
                                    hardware = state.hardware,
                                    accentColor = accentPrimary,
                                    onToggleTorch = onToggleTorch,
                                    onVolumeChange = onVolumeChange,
                                    onDismiss = { onDismissSlot(ActivitySlot.HARDWARE) }
                                )
                            }
                        }
                    }
                }

                if (state.morphState == IslandMorphState.EXPANDED) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp)
                            .width(34.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.24f))
                    )
                }
            }

            AnimatedVisibility(
                visible = hasSplitBubble,
                enter = fadeIn() + scaleIn(initialScale = 0.5f),
                exit = fadeOut() + scaleOut(targetScale = 0.5f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .shadow(10.dp, CircleShape, ambientColor = accentPrimary.copy(alpha = 0.35f))
                            .clip(CircleShape)
                            .background(IslandPitchBlack)
                            .border(1.25.dp, borderBrush, CircleShape)
                            .clickable(onClick = onFocusSecondaryBubble)
                            .testTag("dynamic_island_split_bubble"),
                        contentAlignment = Alignment.Center
                    ) {
                        state.secondarySlot?.let { sec ->
                            SplitBubbleIcon(slot = sec, state = state, accentColor = accentPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IdleCutoutContent(
    battery: BatteryTelemetryState,
    accentColor: Color,
    glow: Boolean
) {
    val context = LocalContext.current
    val is24Hour = DateFormat.is24HourFormat(context)
    val pattern = if (is24Hour) "HH:mm" else "h:mm"
    var timeText by remember(pattern) {
        mutableStateOf(SimpleDateFormat(pattern, Locale.getDefault()).format(Date()))
    }

    LaunchedEffect(pattern) {
        val formatter = SimpleDateFormat(pattern, Locale.getDefault())
        while (true) {
            timeText = formatter.format(Date())
            val msIntoSecond = System.currentTimeMillis() % 1000L
            delay(1000L - msIntoSecond)
        }
    }

    val batteryTint = when {
        battery.isCharging -> EmeraldLive
        battery.levelPercent <= 20 -> CoralAlert
        glow -> accentColor
        else -> Color(0xFFE2E8F0)
    }

    val batteryIcon = when {
        battery.isCharging -> Icons.Rounded.BatteryChargingFull
        battery.levelPercent >= 80 -> Icons.Rounded.BatteryFull
        battery.levelPercent >= 40 -> Icons.Rounded.Battery4Bar
        else -> Icons.Rounded.Battery2Bar
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = timeText,
            color = Color.White,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.testTag("idle_pill_time")
        )

        // Subtle simulated front-camera lens optic
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(Color(0xFF0A0F1A))
                .border(1.dp, Color(0xFF1E293B), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(if (glow) accentColor.copy(alpha = 0.7f) else Color(0xFF1E3A5F))
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.testTag("idle_pill_battery")
        ) {
            Icon(
                imageVector = batteryIcon,
                contentDescription = "Battery ${battery.levelPercent}%",
                tint = batteryTint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "${battery.levelPercent}%",
                color = batteryTint,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
