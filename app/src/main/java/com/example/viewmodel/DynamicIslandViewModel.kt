package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.IslandPreferencesRepository
import com.example.model.AccentStyle
import com.example.model.ActivitySlot
import com.example.model.BuiltInTracks
import com.example.model.CallPhase
import com.example.model.CutoutPreset
import com.example.model.DeliveryStage
import com.example.model.DynamicIslandUiState
import com.example.model.GestureEventLog
import com.example.model.IslandConfig
import com.example.model.IslandMorphState
import com.example.service.AmbientAudioEngine
import com.example.service.DeviceTelemetryManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DynamicIslandViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = IslandPreferencesRepository(application)
    private val telemetryManager = DeviceTelemetryManager(application)
    private val audioEngine = AmbientAudioEngine()

    private val _uiState = MutableStateFlow(
        DynamicIslandUiState(
            notificationPermissionGranted = telemetryManager.hasNotificationPermission()
        )
    )
    val uiState: StateFlow<DynamicIslandUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var mediaJob: Job? = null
    private var callJob: Job? = null
    private var deliveryJob: Job? = null
    private var autoCollapseJob: Job? = null
    private var slotRotationOffset: Int = 0
    private var logSequence: Long = 1L

    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    init {
        viewModelScope.launch {
            preferencesRepository.configFlow.collect { savedConfig ->
                _uiState.update { it.copy(config = savedConfig) }
            }
        }

        var initialBatteryEmission = true
        viewModelScope.launch {
            telemetryManager.observeBatteryTelemetry().collect { battery ->
                _uiState.update { state ->
                    val prevCharging = state.battery.isCharging
                    val shouldPopBanner = !initialBatteryEmission && !prevCharging && battery.isCharging
                    initialBatteryEmission = false
                    val updatedBattery = battery.copy(
                        isBannerVisible = state.battery.isBannerVisible || shouldPopBanner
                    )
                    recalculateSlots(state.copy(battery = updatedBattery))
                }
            }
        }

        refreshHardwareSnapshot()
    }

    fun refreshNotificationPermission() {
        _uiState.update {
            it.copy(notificationPermissionGranted = telemetryManager.hasNotificationPermission())
        }
    }

    fun refreshHardwareSnapshot() {
        val torchAvail = telemetryManager.isTorchAvailable()
        val ringer = telemetryManager.getRingerModeLabel()
        val vol = telemetryManager.getMediaVolumePercent()
        _uiState.update { state ->
            state.copy(
                hardware = state.hardware.copy(
                    torchAvailable = torchAvail,
                    ringerModeLabel = ringer,
                    mediaVolumePercent = vol
                ),
                media = state.media.copy(volumePercent = vol)
            )
        }
    }

    // --- Island Gesture & Morph Controls ---

    fun onIslandTap() {
        val current = _uiState.value
        haptic(heavy = false)
        val nextMorph = when (current.morphState) {
            IslandMorphState.IDLE -> {
                if (current.primarySlot != null) IslandMorphState.COMPACT
                else {
                    // Quick reveal Hardware HUD when tapped while idle
                    showHardwareHudInternal()
                    return
                }
            }
            IslandMorphState.COMPACT -> IslandMorphState.EXPANDED
            IslandMorphState.EXPANDED -> IslandMorphState.COMPACT
        }
        _uiState.update { it.copy(morphState = nextMorph) }
        logGesture("Tap Pill", "Morphed ${current.morphState.name} → ${nextMorph.name}")
        scheduleAutoCollapseIfNeeded()
    }

    fun onIslandLongPress() {
        val current = _uiState.value
        haptic(heavy = true)
        if (current.primarySlot == null) {
            showHardwareHudInternal()
            logGesture("Long Press", "Opened Hardware HUD")
            return
        }
        val nextMorph = if (current.morphState == IslandMorphState.EXPANDED) {
            IslandMorphState.COMPACT
        } else {
            IslandMorphState.EXPANDED
        }
        _uiState.update { it.copy(morphState = nextMorph) }
        logGesture("Long Press", "Toggled ${nextMorph.name}")
        scheduleAutoCollapseIfNeeded()
    }

    fun onIslandSwipeHorizontal() {
        val activeSlots = collectActiveSlots(_uiState.value)
        if (activeSlots.size <= 1) {
            haptic(heavy = false)
            logGesture("Horizontal Swipe", "Only ${activeSlots.size} active slot")
            return
        }
        haptic(heavy = false)
        slotRotationOffset = (slotRotationOffset + 1) % activeSlots.size
        _uiState.update { state ->
            recalculateSlots(state)
        }
        val primary = _uiState.value.primarySlot?.label ?: "None"
        logGesture("Horizontal Swipe", "Switched focus to $primary")
    }

    fun onIslandSwipeUpCollapse() {
        val current = _uiState.value
        if (current.morphState == IslandMorphState.EXPANDED) {
            haptic(heavy = false)
            _uiState.update { it.copy(morphState = IslandMorphState.COMPACT) }
            logGesture("Swipe Up", "Collapsed to Compact pill")
            autoCollapseJob?.cancel()
        }
    }

    fun onOutsideTouchCollapse() {
        val current = _uiState.value
        if (current.morphState == IslandMorphState.EXPANDED) {
            haptic(heavy = false)
            _uiState.update { it.copy(morphState = IslandMorphState.COMPACT) }
            logGesture("Outside Touch", "Collapsed expanded card")
            autoCollapseJob?.cancel()
        }
    }

    fun setMorphStateDirect(target: IslandMorphState) {
        haptic(heavy = false)
        _uiState.update { state ->
            val resolved = if (target != IslandMorphState.IDLE && state.primarySlot == null) {
                state.copy(
                    hardware = state.hardware.copy(isVisible = true),
                    morphState = target
                )
            } else {
                state.copy(morphState = target)
            }
            recalculateSlots(resolved)
        }
        logGesture("Manual State", "Set state to ${target.name}")
        scheduleAutoCollapseIfNeeded()
    }

    fun focusSecondaryBubble() {
        val activeSlots = collectActiveSlots(_uiState.value)
        if (activeSlots.size >= 2) {
            haptic(heavy = false)
            slotRotationOffset = (slotRotationOffset + 1) % activeSlots.size
            _uiState.update { state ->
                recalculateSlots(state.copy(morphState = IslandMorphState.EXPANDED))
            }
            logGesture("Tap Split Bubble", "Swapped & expanded secondary activity")
            scheduleAutoCollapseIfNeeded()
        }
    }

    // --- Media Player Live Activity ---

    fun toggleMediaSession(startIfInactive: Boolean = true) {
        val current = _uiState.value.media
        if (!current.isActive && startIfInactive) {
            startMediaPlayback(trackIndex = current.trackIndex)
        } else if (current.isActive) {
            if (current.isPlaying) {
                pauseMedia()
            } else {
                resumeMedia()
            }
        }
    }

    fun startMediaPlayback(trackIndex: Int = _uiState.value.media.trackIndex) {
        val validIdx = trackIndex.coerceIn(BuiltInTracks.indices)
        val track = BuiltInTracks[validIdx]
        haptic(heavy = false)
        _uiState.update { state ->
            val updated = state.copy(
                media = state.media.copy(
                    isActive = true,
                    trackIndex = validIdx,
                    isPlaying = true,
                    elapsedSeconds = if (state.media.trackIndex == validIdx) state.media.elapsedSeconds else 0
                ),
                morphState = if (state.morphState == IslandMorphState.IDLE) IslandMorphState.COMPACT else state.morphState
            )
            recalculateSlots(updated)
        }
        startOrUpdateSynthAudio()
        startMediaTicker()
        syncLiveNotification()
        logGesture("Audio Started", "${track.title} • ${track.artist}")
    }

    private fun pauseMedia() {
        haptic(heavy = false)
        audioEngine.stopAmbientPad()
        mediaJob?.cancel()
        _uiState.update { state ->
            state.copy(media = state.media.copy(isPlaying = false))
        }
        syncLiveNotification()
        logGesture("Audio Paused", _uiState.value.media.currentTrack.title)
    }

    private fun resumeMedia() {
        haptic(heavy = false)
        _uiState.update { state ->
            state.copy(media = state.media.copy(isPlaying = true))
        }
        startOrUpdateSynthAudio()
        startMediaTicker()
        syncLiveNotification()
        logGesture("Audio Resumed", _uiState.value.media.currentTrack.title)
    }

    fun nextTrack() {
        val next = (_uiState.value.media.trackIndex + 1) % BuiltInTracks.size
        startMediaPlayback(next)
    }

    fun prevTrack() {
        val prev = (_uiState.value.media.trackIndex - 1 + BuiltInTracks.size) % BuiltInTracks.size
        startMediaPlayback(prev)
    }

    fun seekMediaTo(fraction: Float) {
        val duration = _uiState.value.media.currentTrack.durationSeconds
        val target = (fraction.coerceIn(0f, 1f) * duration).toInt()
        _uiState.update { state ->
            state.copy(media = state.media.copy(elapsedSeconds = target))
        }
    }

    fun toggleSynthAudioOutput(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(media = state.media.copy(synthAudioEnabled = enabled))
        }
        if (enabled && _uiState.value.media.isPlaying) {
            startOrUpdateSynthAudio()
        } else {
            audioEngine.stopAmbientPad()
        }
    }

    fun setVolumePercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        telemetryManager.setMediaVolumePercent(clamped)
        _uiState.update { state ->
            state.copy(
                media = state.media.copy(volumePercent = clamped),
                hardware = state.hardware.copy(mediaVolumePercent = clamped)
            )
        }
        if (_uiState.value.media.isPlaying && _uiState.value.media.synthAudioEnabled) {
            audioEngine.updateParameters(_uiState.value.media.currentTrack.baseFreqHz, clamped)
        }
    }

    fun dismissMedia() {
        audioEngine.stopAmbientPad()
        mediaJob?.cancel()
        _uiState.update { state ->
            val updated = state.copy(media = state.media.copy(isActive = false, isPlaying = false, elapsedSeconds = 0))
            recalculateSlots(updated)
        }
        syncLiveNotification()
    }

    private fun startOrUpdateSynthAudio() {
        val media = _uiState.value.media
        if (media.isPlaying && media.synthAudioEnabled) {
            audioEngine.startAmbientPad(
                scope = viewModelScope,
                baseFreqHz = media.currentTrack.baseFreqHz,
                volumePercent = media.volumePercent
            )
        }
    }

    private fun startMediaTicker() {
        mediaJob?.cancel()
        mediaJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val current = _uiState.value.media
                if (!current.isActive || !current.isPlaying) break
                val duration = current.currentTrack.durationSeconds
                if (current.elapsedSeconds + 1 >= duration) {
                    nextTrack()
                } else {
                    _uiState.update { state ->
                        state.copy(media = state.media.copy(elapsedSeconds = state.media.elapsedSeconds + 1))
                    }
                }
            }
        }
    }

    // --- Focus Timer Live Activity ---

    fun startFocusTimer(minutes: Int, label: String = "Deep Focus") {
        val total = (minutes.coerceIn(1, 120)) * 60
        haptic(heavy = false)
        _uiState.update { state ->
            val updated = state.copy(
                timer = state.timer.copy(
                    isActive = true,
                    label = label,
                    totalSeconds = total,
                    remainingSeconds = total,
                    isRunning = true,
                    isCompleted = false
                ),
                morphState = if (state.morphState == IslandMorphState.IDLE) IslandMorphState.COMPACT else state.morphState
            )
            recalculateSlots(updated)
        }
        startTimerTicker()
        syncLiveNotification()
        logGesture("Timer Started", "$label (${minutes}m)")
    }

    fun toggleTimerPause() {
        val timer = _uiState.value.timer
        if (!timer.isActive) return
        haptic(heavy = false)
        if (timer.isCompleted) {
            startFocusTimer((timer.totalSeconds / 60).coerceAtLeast(1), timer.label)
            return
        }
        val nextRunning = !timer.isRunning
        _uiState.update { state ->
            state.copy(timer = state.timer.copy(isRunning = nextRunning))
        }
        if (nextRunning) startTimerTicker() else timerJob?.cancel()
        syncLiveNotification()
    }

    fun addOneMinuteToTimer() {
        haptic(heavy = false)
        _uiState.update { state ->
            val t = state.timer
            if (!t.isActive) return@update state
            state.copy(
                timer = t.copy(
                    totalSeconds = t.totalSeconds + 60,
                    remainingSeconds = t.remainingSeconds + 60,
                    isCompleted = false
                )
            )
        }
    }

    fun dismissTimer() {
        timerJob?.cancel()
        _uiState.update { state ->
            recalculateSlots(state.copy(timer = state.timer.copy(isActive = false, isRunning = false, isCompleted = false)))
        }
        syncLiveNotification()
    }

    private fun startTimerTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val t = _uiState.value.timer
                if (!t.isActive || !t.isRunning) break
                if (t.remainingSeconds <= 1) {
                    _uiState.update { state ->
                        val finished = state.copy(
                            timer = state.timer.copy(
                                remainingSeconds = 0,
                                isRunning = false,
                                isCompleted = true
                            ),
                            morphState = IslandMorphState.EXPANDED
                        )
                        recalculateSlots(finished)
                    }
                    haptic(heavy = true)
                    audioEngine.playTimerChime(viewModelScope)
                    syncLiveNotification()
                    logGesture("Timer Complete", "${t.label} finished")
                    break
                } else {
                    _uiState.update { state ->
                        state.copy(timer = state.timer.copy(remainingSeconds = t.remainingSeconds - 1))
                    }
                    if (t.remainingSeconds % 5 == 0) {
                        syncLiveNotification()
                    }
                }
            }
        }
    }

    // --- Voice Call Live Activity ---

    fun triggerIncomingCall(callerName: String = "Elena Vance") {
        haptic(heavy = true)
        callJob?.cancel()
        _uiState.update { state ->
            val updated = state.copy(
                call = state.call.copy(
                    phase = CallPhase.RINGING,
                    callerName = callerName,
                    durationSeconds = 0,
                    isMuted = false,
                    isSpeakerOn = false
                ),
                morphState = IslandMorphState.EXPANDED
            )
            recalculateSlots(updated)
        }
        logGesture("Incoming Call", callerName)
    }

    fun acceptCall() {
        haptic(heavy = false)
        _uiState.update { state ->
            state.copy(
                call = state.call.copy(phase = CallPhase.CONNECTED, durationSeconds = 0),
                morphState = IslandMorphState.COMPACT
            )
        }
        callJob?.cancel()
        callJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                if (_uiState.value.call.phase != CallPhase.CONNECTED) break
                _uiState.update { state ->
                    state.copy(call = state.call.copy(durationSeconds = state.call.durationSeconds + 1))
                }
            }
        }
        logGesture("Call Connected", _uiState.value.call.callerName)
    }

    fun toggleCallMute() {
        haptic(heavy = false)
        _uiState.update { state ->
            state.copy(call = state.call.copy(isMuted = !state.call.isMuted))
        }
    }

    fun toggleCallSpeaker() {
        haptic(heavy = false)
        _uiState.update { state ->
            state.copy(call = state.call.copy(isSpeakerOn = !state.call.isSpeakerOn))
        }
    }

    fun endCall() {
        haptic(heavy = true)
        callJob?.cancel()
        _uiState.update { state ->
            recalculateSlots(state.copy(call = state.call.copy(phase = CallPhase.IDLE, durationSeconds = 0)))
        }
        logGesture("Call Ended", "Cleared call pill")
    }

    // --- Delivery Live Tracker ---

    fun startDeliveryTracker(merchant: String = "Kuro Ramen") {
        haptic(heavy = false)
        deliveryJob?.cancel()
        _uiState.update { state ->
            val updated = state.copy(
                delivery = state.delivery.copy(
                    isActive = true,
                    merchant = merchant,
                    etaMinutes = 10,
                    progress = 0.2f,
                    stage = DeliveryStage.PREPARING
                ),
                morphState = IslandMorphState.COMPACT
            )
            recalculateSlots(updated)
        }
        deliveryJob = viewModelScope.launch {
            while (isActive) {
                delay(2500L)
                val d = _uiState.value.delivery
                if (!d.isActive) break
                val nextProgress = (d.progress + 0.08f).coerceAtMost(1f)
                val nextStage = when {
                    nextProgress < 0.35f -> DeliveryStage.PREPARING
                    nextProgress < 0.78f -> DeliveryStage.ON_THE_WAY
                    nextProgress < 1f -> DeliveryStage.ARRIVING
                    else -> DeliveryStage.DELIVERED
                }
                val nextEta = ((1f - nextProgress) * 12f).toInt().coerceAtLeast(0)
                _uiState.update { state ->
                    state.copy(
                        delivery = d.copy(
                            progress = nextProgress,
                            stage = nextStage,
                            etaMinutes = nextEta
                        )
                    )
                }
                if (nextProgress >= 1f) {
                    haptic(heavy = true)
                    break
                }
            }
        }
        logGesture("Courier Live", "$merchant tracking active")
    }

    fun dismissDelivery() {
        deliveryJob?.cancel()
        _uiState.update { state ->
            recalculateSlots(state.copy(delivery = state.delivery.copy(isActive = false)))
        }
    }

    // --- Battery & Hardware HUD ---

    fun toggleBatteryBanner(show: Boolean = !_uiState.value.battery.isBannerVisible) {
        haptic(heavy = false)
        _uiState.update { state ->
            val updated = state.copy(
                battery = state.battery.copy(isBannerVisible = show),
                morphState = if (show) IslandMorphState.COMPACT else state.morphState
            )
            recalculateSlots(updated)
        }
        if (show) scheduleAutoCollapseIfNeeded()
    }

    private fun showHardwareHudInternal() {
        refreshHardwareSnapshot()
        _uiState.update { state ->
            val updated = state.copy(
                hardware = state.hardware.copy(isVisible = true),
                morphState = IslandMorphState.EXPANDED
            )
            recalculateSlots(updated)
        }
        scheduleAutoCollapseIfNeeded()
    }

    fun toggleHardwareHud(show: Boolean = !_uiState.value.hardware.isVisible) {
        haptic(heavy = false)
        if (show) {
            showHardwareHudInternal()
        } else {
            _uiState.update { state ->
                recalculateSlots(state.copy(hardware = state.hardware.copy(isVisible = false)))
            }
        }
    }

    fun toggleTorch() {
        haptic(heavy = false)
        val target = !_uiState.value.hardware.torchEnabled
        val result = telemetryManager.setTorchEnabled(target)
        result.onSuccess { enabled ->
            _uiState.update { state ->
                state.copy(
                    hardware = state.hardware.copy(torchEnabled = enabled, isVisible = true),
                    statusBannerMessage = if (enabled) "Flashlight turned ON" else "Flashlight turned OFF"
                )
            }
        }.onFailure { err ->
            _uiState.update { state ->
                state.copy(
                    hardware = state.hardware.copy(torchEnabled = false, torchAvailable = false),
                    statusBannerMessage = err.message ?: "Flash hardware unavailable on this device"
                )
            }
        }
    }

    fun launchSplitDualDemo() {
        haptic(heavy = true)
        startMediaPlayback(0)
        startFocusTimer(15, "Sprint")
        _uiState.update { state ->
            recalculateSlots(state.copy(morphState = IslandMorphState.COMPACT))
        }
        logGesture("Split Mode Demo", "Audio + Timer active in dual island")
    }

    fun clearAllActivities() {
        haptic(heavy = true)
        audioEngine.stopAmbientPad()
        mediaJob?.cancel()
        timerJob?.cancel()
        callJob?.cancel()
        deliveryJob?.cancel()
        autoCollapseJob?.cancel()
        if (_uiState.value.hardware.torchEnabled) {
            telemetryManager.setTorchEnabled(false)
        }
        telemetryManager.cancelLiveNotification()
        _uiState.update { state ->
            state.copy(
                morphState = IslandMorphState.IDLE,
                primarySlot = null,
                secondarySlot = null,
                media = state.media.copy(isActive = false, isPlaying = false, elapsedSeconds = 0),
                timer = state.timer.copy(isActive = false, isRunning = false, isCompleted = false),
                call = state.call.copy(phase = CallPhase.IDLE, durationSeconds = 0),
                delivery = state.delivery.copy(isActive = false),
                battery = state.battery.copy(isBannerVisible = false),
                hardware = state.hardware.copy(isVisible = false, torchEnabled = false)
            )
        }
        logGesture("Clear All", "Returned Capsule to Idle state")
    }

    fun dismissActiveSlot(slot: ActivitySlot) {
        when (slot) {
            ActivitySlot.MEDIA -> dismissMedia()
            ActivitySlot.TIMER -> dismissTimer()
            ActivitySlot.CALL -> endCall()
            ActivitySlot.DELIVERY -> dismissDelivery()
            ActivitySlot.BATTERY -> toggleBatteryBanner(false)
            ActivitySlot.HARDWARE -> toggleHardwareHud(false)
        }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    // --- Studio Configuration Updates (Persisted via DataStore) ---

    fun applyCutoutPreset(preset: CutoutPreset) {
        haptic(heavy = false)
        updateConfig { config ->
            config.copy(
                cutoutPreset = preset,
                horizontalOffsetDp = preset.defaultOffsetX,
                verticalOffsetDp = preset.defaultOffsetY,
                idleWidthDp = preset.defaultWidth,
                idleHeightDp = preset.defaultHeight
            )
        }
    }

    fun updateHorizontalOffset(dp: Float) = updateConfig { it.copy(horizontalOffsetDp = dp) }
    fun updateVerticalOffset(dp: Float) = updateConfig { it.copy(verticalOffsetDp = dp) }
    fun updateIdleWidth(dp: Float) = updateConfig { it.copy(idleWidthDp = dp) }
    fun updateIdleHeight(dp: Float) = updateConfig { it.copy(idleHeightDp = dp) }
    fun updateCornerRadius(dp: Float) = updateConfig { it.copy(cornerRadiusDp = dp) }
    fun updateAccentStyle(style: AccentStyle) = updateConfig { it.copy(accentStyle = style) }
    fun updateEdgeGlow(enabled: Boolean) = updateConfig { it.copy(edgeGlowEnabled = enabled) }
    fun updateHaptics(enabled: Boolean) = updateConfig { it.copy(hapticsEnabled = enabled) }
    fun updateAutoCollapse(seconds: Int) = updateConfig { it.copy(autoCollapseSeconds = seconds) }
    fun updateDarkTheme(dark: Boolean) = updateConfig { it.copy(darkTheme = dark) }
    fun updateDynamicColor(dynamic: Boolean) = updateConfig { it.copy(useDynamicColor = dynamic) }

    fun updateMirrorNotifications(enabled: Boolean) {
        updateConfig { it.copy(mirrorNotifications = enabled) }
        if (enabled) {
            syncLiveNotification()
        } else {
            telemetryManager.cancelLiveNotification()
        }
    }

    fun resetStudioDefaults() {
        haptic(heavy = true)
        viewModelScope.launch {
            preferencesRepository.resetDefaults()
        }
        logGesture("Reset Studio", "Restored default pill geometry")
    }

    private inline fun updateConfig(crossinline transform: (IslandConfig) -> IslandConfig) {
        val next = transform(_uiState.value.config)
        _uiState.update { it.copy(config = next) }
        viewModelScope.launch {
            preferencesRepository.saveConfig(next)
        }
    }

    // --- Helpers ---

    private fun collectActiveSlots(state: DynamicIslandUiState): List<ActivitySlot> {
        val list = mutableListOf<ActivitySlot>()
        if (state.call.phase != CallPhase.IDLE) list.add(ActivitySlot.CALL)
        if (state.timer.isActive) list.add(ActivitySlot.TIMER)
        if (state.media.isActive) list.add(ActivitySlot.MEDIA)
        if (state.delivery.isActive) list.add(ActivitySlot.DELIVERY)
        if (state.battery.isBannerVisible) list.add(ActivitySlot.BATTERY)
        if (state.hardware.isVisible) list.add(ActivitySlot.HARDWARE)
        return list
    }

    private fun recalculateSlots(state: DynamicIslandUiState): DynamicIslandUiState {
        val active = collectActiveSlots(state)
        if (active.isEmpty()) {
            slotRotationOffset = 0
            return state.copy(
                primarySlot = null,
                secondarySlot = null,
                morphState = IslandMorphState.IDLE
            )
        }
        val safeOffset = slotRotationOffset % active.size
        val primary = active[safeOffset]
        val secondary = if (active.size >= 2) active[(safeOffset + 1) % active.size] else null
        val nextMorph = if (state.morphState == IslandMorphState.IDLE) IslandMorphState.COMPACT else state.morphState
        return state.copy(
            primarySlot = primary,
            secondarySlot = secondary,
            morphState = nextMorph
        )
    }

    private fun scheduleAutoCollapseIfNeeded() {
        autoCollapseJob?.cancel()
        val seconds = _uiState.value.config.autoCollapseSeconds
        if (seconds <= 0) return
        if (_uiState.value.morphState == IslandMorphState.EXPANDED &&
            _uiState.value.call.phase != CallPhase.RINGING
        ) {
            autoCollapseJob = viewModelScope.launch {
                delay(seconds * 1000L)
                _uiState.update { state ->
                    if (state.morphState == IslandMorphState.EXPANDED && state.primarySlot != null) {
                        state.copy(morphState = IslandMorphState.COMPACT)
                    } else {
                        state
                    }
                }
            }
        }
    }

    private fun syncLiveNotification() {
        val state = _uiState.value
        if (!state.config.mirrorNotifications || !state.notificationPermissionGranted) {
            telemetryManager.cancelLiveNotification()
            return
        }
        val title: String
        val body: String
        when {
            state.timer.isActive -> {
                val mins = state.timer.remainingSeconds / 60
                val secs = state.timer.remainingSeconds % 60
                title = "Capsule Timer • ${state.timer.label}"
                body = if (state.timer.isCompleted) "Session complete!" else String.format(Locale.US, "%02d:%02d remaining", mins, secs)
            }
            state.media.isActive -> {
                val track = state.media.currentTrack
                title = "Capsule Audio • ${track.title}"
                body = "${track.artist} (${if (state.media.isPlaying) "Playing" else "Paused"})"
            }
            else -> {
                telemetryManager.cancelLiveNotification()
                return
            }
        }
        telemetryManager.postLiveNotification(title, body)
    }

    private fun haptic(heavy: Boolean) {
        if (_uiState.value.config.hapticsEnabled) {
            telemetryManager.triggerHapticPulse(heavy)
        }
    }

    private fun logGesture(action: String, detail: String) {
        val entry = GestureEventLog(
            id = logSequence++,
            timestampLabel = timeFormatter.format(Date()),
            action = action,
            detail = detail
        )
        _uiState.update { state ->
            state.copy(gestureLogs = (listOf(entry) + state.gestureLogs).take(12))
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.stopAmbientPad()
        telemetryManager.cancelLiveNotification()
    }
}
