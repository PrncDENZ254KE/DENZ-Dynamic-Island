package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentStyle
import com.example.model.CutoutPreset
import com.example.model.IslandConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.islandDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "capsule_island_prefs"
)

class IslandPreferencesRepository(private val context: Context) {

    private object Keys {
        val CUTOUT_PRESET = stringPreferencesKey("cutout_preset")
        val OFFSET_X = floatPreferencesKey("offset_x_dp")
        val OFFSET_Y = floatPreferencesKey("offset_y_dp")
        val IDLE_WIDTH = floatPreferencesKey("idle_width_dp")
        val IDLE_HEIGHT = floatPreferencesKey("idle_height_dp")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius_dp")
        val ACCENT_STYLE = stringPreferencesKey("accent_style")
        val EDGE_GLOW = booleanPreferencesKey("edge_glow")
        val HAPTICS = booleanPreferencesKey("haptics")
        val AUTO_COLLAPSE = intPreferencesKey("auto_collapse_sec")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val MIRROR_NOTIFICATIONS = booleanPreferencesKey("mirror_notifications")
    }

    val configFlow: Flow<IslandConfig> = context.islandDataStore.data.map { prefs ->
        val preset = prefs[Keys.CUTOUT_PRESET]?.let { name ->
            CutoutPreset.entries.firstOrNull { it.name == name }
        } ?: CutoutPreset.CENTER_PUNCH

        val accent = prefs[Keys.ACCENT_STYLE]?.let { name ->
            AccentStyle.entries.firstOrNull { it.name == name }
        } ?: AccentStyle.CYAN_PULSE

        IslandConfig(
            cutoutPreset = preset,
            horizontalOffsetDp = prefs[Keys.OFFSET_X] ?: preset.defaultOffsetX,
            verticalOffsetDp = prefs[Keys.OFFSET_Y] ?: preset.defaultOffsetY,
            idleWidthDp = prefs[Keys.IDLE_WIDTH] ?: preset.defaultWidth,
            idleHeightDp = prefs[Keys.IDLE_HEIGHT] ?: preset.defaultHeight,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 26f,
            accentStyle = accent,
            edgeGlowEnabled = prefs[Keys.EDGE_GLOW] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            autoCollapseSeconds = prefs[Keys.AUTO_COLLAPSE] ?: 8,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            useDynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            mirrorNotifications = prefs[Keys.MIRROR_NOTIFICATIONS] ?: false
        )
    }

    suspend fun saveConfig(config: IslandConfig) {
        context.islandDataStore.edit { prefs ->
            prefs[Keys.CUTOUT_PRESET] = config.cutoutPreset.name
            prefs[Keys.OFFSET_X] = config.horizontalOffsetDp
            prefs[Keys.OFFSET_Y] = config.verticalOffsetDp
            prefs[Keys.IDLE_WIDTH] = config.idleWidthDp
            prefs[Keys.IDLE_HEIGHT] = config.idleHeightDp
            prefs[Keys.CORNER_RADIUS] = config.cornerRadiusDp
            prefs[Keys.ACCENT_STYLE] = config.accentStyle.name
            prefs[Keys.EDGE_GLOW] = config.edgeGlowEnabled
            prefs[Keys.HAPTICS] = config.hapticsEnabled
            prefs[Keys.AUTO_COLLAPSE] = config.autoCollapseSeconds
            prefs[Keys.DARK_THEME] = config.darkTheme
            prefs[Keys.DYNAMIC_COLOR] = config.useDynamicColor
            prefs[Keys.MIRROR_NOTIFICATIONS] = config.mirrorNotifications
        }
    }

    suspend fun resetDefaults() {
        saveConfig(IslandConfig())
    }
}
