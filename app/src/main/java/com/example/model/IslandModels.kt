package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

enum class IslandMorphState {
    IDLE,
    COMPACT,
    EXPANDED
}

enum class CutoutPreset(
    val title: String,
    val subtitle: String,
    val defaultOffsetX: Float,
    val defaultOffsetY: Float,
    val defaultWidth: Float,
    val defaultHeight: Float
) {
    CENTER_PUNCH(
        title = "Center Punch",
        subtitle = "Standard centered selfie camera",
        defaultOffsetX = 0f,
        defaultOffsetY = 8f,
        defaultWidth = 168f,
        defaultHeight = 32f
    ),
    LEFT_PUNCH(
        title = "Left Corner",
        subtitle = "Offset near left status edge",
        defaultOffsetX = -72f,
        defaultOffsetY = 8f,
        defaultWidth = 160f,
        defaultHeight = 32f
    ),
    PILL_WIDE(
        title = "Dual Pill",
        subtitle = "Wide face-unlock style capsule",
        defaultOffsetX = 0f,
        defaultOffsetY = 8f,
        defaultWidth = 192f,
        defaultHeight = 34f
    ),
    FLOATING(
        title = "Floating HUD",
        subtitle = "Lowered below status bar",
        defaultOffsetX = 0f,
        defaultOffsetY = 22f,
        defaultWidth = 176f,
        defaultHeight = 34f
    )
}

enum class AccentStyle(val label: String, val hexColor: Long, val secondaryHex: Long) {
    CYAN_PULSE("Electric Cyan", 0xFF22D3EE, 0xFF818CF8),
    INDIGO_GLOW("Indigo Aurora", 0xFF818CF8, 0xFFC084FC),
    CORAL_EMBER("Coral Pulse", 0xFFFB7185, 0xFFFBBF24),
    EMERALD_MINT("Emerald Live", 0xFF34D399, 0xFF22D3EE),
    MONOCHROME("Obsidian Pure", 0xFFF8FAFC, 0xFF94A3B8)
}

enum class ActivitySlot(val label: String) {
    MEDIA("Audio"),
    TIMER("Timer"),
    CALL("Call"),
    DELIVERY("Courier"),
    BATTERY("Power"),
    HARDWARE("HUD")
}

data class IslandConfig(
    val cutoutPreset: CutoutPreset = CutoutPreset.CENTER_PUNCH,
    val horizontalOffsetDp: Float = 0f,
    val verticalOffsetDp: Float = 8f,
    val idleWidthDp: Float = 168f,
    val idleHeightDp: Float = 32f,
    val cornerRadiusDp: Float = 26f,
    val accentStyle: AccentStyle = AccentStyle.CYAN_PULSE,
    val edgeGlowEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoCollapseSeconds: Int = 8,
    val darkTheme: Boolean = true,
    val useDynamicColor: Boolean = false,
    val mirrorNotifications: Boolean = false
)

data class TrackInfo(
    val id: String,
    val title: String,
    val artist: String,
    val durationSeconds: Int,
    val baseFreqHz: Double,
    @DrawableRes val artworkRes: Int
)

val BuiltInTracks = listOf(
    TrackInfo(
        id = "nebula",
        title = "Nebula Drift",
        artist = "Kairo Synth",
        durationSeconds = 195,
        baseFreqHz = 220.0,
        artworkRes = R.drawable.img_album_nebula_1796271440520
    ),
    TrackInfo(
        id = "solstice",
        title = "Solstice Echo",
        artist = "Vesper Wave",
        durationSeconds = 168,
        baseFreqHz = 261.63,
        artworkRes = R.drawable.img_album_solstice_1796271441399
    ),
    TrackInfo(
        id = "horizon",
        title = "Obsidian Pulse",
        artist = "Monolith Lab",
        durationSeconds = 214,
        baseFreqHz = 196.0,
        artworkRes = R.drawable.img_studio_backdrop_1796271441442
    )
)

data class MediaSessionState(
    val isActive: Boolean = false,
    val trackIndex: Int = 0,
    val isPlaying: Boolean = false,
    val elapsedSeconds: Int = 0,
    val synthAudioEnabled: Boolean = true,
    val volumePercent: Int = 65
) {
    val currentTrack: TrackInfo
        get() = BuiltInTracks[trackIndex.coerceIn(BuiltInTracks.indices)]
}

data class FocusTimerState(
    val isActive: Boolean = false,
    val label: String = "Deep Focus",
    val totalSeconds: Int = 300,
    val remainingSeconds: Int = 300,
    val isRunning: Boolean = false,
    val isCompleted: Boolean = false
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else (1f - remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
}

enum class CallPhase {
    IDLE,
    RINGING,
    CONNECTED
}

data class VoiceCallState(
    val phase: CallPhase = CallPhase.IDLE,
    val callerName: String = "Elena Vance",
    val callerSubtitle: String = "Studio Line • HD Audio",
    val durationSeconds: Int = 0,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false
)

enum class DeliveryStage(val label: String) {
    PREPARING("Preparing order"),
    ON_THE_WAY("Courier en route"),
    ARRIVING("Arriving at curb"),
    DELIVERED("Delivered")
}

data class DeliveryTrackerState(
    val isActive: Boolean = false,
    val merchant: String = "Kuro Ramen",
    val etaMinutes: Int = 12,
    val progress: Float = 0.25f,
    val stage: DeliveryStage = DeliveryStage.ON_THE_WAY
)

data class BatteryTelemetryState(
    val isBannerVisible: Boolean = false,
    val levelPercent: Int = 85,
    val isCharging: Boolean = false,
    val chargeSource: String = "Battery",
    val temperatureC: Float = 29.4f,
    val voltageMv: Int = 4120,
    val healthLabel: String = "Good"
)

data class HardwareHudState(
    val isVisible: Boolean = false,
    val torchEnabled: Boolean = false,
    val torchAvailable: Boolean = false,
    val ringerModeLabel: String = "Normal",
    val mediaVolumePercent: Int = 65
)

data class GestureEventLog(
    val id: Long,
    val timestampLabel: String,
    val action: String,
    val detail: String
)

data class DynamicIslandUiState(
    val config: IslandConfig = IslandConfig(),
    val morphState: IslandMorphState = IslandMorphState.IDLE,
    val primarySlot: ActivitySlot? = null,
    val secondarySlot: ActivitySlot? = null,
    val media: MediaSessionState = MediaSessionState(),
    val timer: FocusTimerState = FocusTimerState(),
    val call: VoiceCallState = VoiceCallState(),
    val delivery: DeliveryTrackerState = DeliveryTrackerState(),
    val battery: BatteryTelemetryState = BatteryTelemetryState(),
    val hardware: HardwareHudState = HardwareHudState(),
    val notificationPermissionGranted: Boolean = false,
    val gestureLogs: List<GestureEventLog> = emptyList(),
    val statusBannerMessage: String? = null
)
