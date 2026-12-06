package com.whxinna.app.data

import android.content.Context
import android.content.SharedPreferences
import com.whxinna.app.ui.theme.ExpressiveShapeStyle
import com.whxinna.app.ui.theme.ThemeDarkMode
import com.whxinna.app.ui.theme.ThemePalette
import com.whxinna.app.ui.theme.WhxinnaThemeConfig
import com.whxinna.kmp.model.BoundDevice
import com.whxinna.kmp.model.WhxinnaSession
import com.whxinna.kmp.network.WhxinnaApi
import kotlinx.serialization.builtins.ListSerializer

class AndroidSessionStore(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val json = WhxinnaApi.sharedJson

    var session: WhxinnaSession?
        get() {
            val raw = prefs.getString(KEY_SESSION_JSON, null)?.takeIf { it.isNotBlank() } ?: return null
            return runCatching {
                json.decodeFromString(WhxinnaSession.serializer(), raw)
            }.getOrNull()
        }
        set(value) {
            if (value == null) {
                prefs.edit().remove(KEY_SESSION_JSON).apply()
            } else {
                val encoded = json.encodeToString(WhxinnaSession.serializer(), value)
                prefs.edit().putString(KEY_SESSION_JSON, encoded).apply()
            }
        }

    var boundDevices: List<BoundDevice>
        get() {
            val raw = prefs.getString(KEY_BOUND_DEVICES_JSON, null)?.takeIf { it.isNotBlank() }
                ?: return emptyList()
            return runCatching {
                json.decodeFromString(ListSerializer(BoundDevice.serializer()), raw)
            }.getOrDefault(emptyList())
        }
        set(value) {
            val encoded = json.encodeToString(ListSerializer(BoundDevice.serializer()), value)
            prefs.edit().putString(KEY_BOUND_DEVICES_JSON, encoded).apply()
        }

    var themeConfig: WhxinnaThemeConfig
        get() = WhxinnaThemeConfig(
            palette = ThemePalette.fromKey(prefs.getString(KEY_THEME_PALETTE, null)),
            darkMode = ThemeDarkMode.fromKey(prefs.getString(KEY_THEME_DARK_MODE, null)),
            dynamicColor = prefs.getBoolean(KEY_THEME_DYNAMIC, false),
            shapeStyle = ExpressiveShapeStyle.fromKey(prefs.getString(KEY_THEME_SHAPE, null)),
        )
        set(value) {
            prefs.edit()
                .putString(KEY_THEME_PALETTE, value.palette.key)
                .putString(KEY_THEME_DARK_MODE, value.darkMode.key)
                .putBoolean(KEY_THEME_DYNAMIC, value.dynamicColor)
                .putString(KEY_THEME_SHAPE, value.shapeStyle.key)
                .apply()
        }

    var localNickname: String
        get() = prefs.getString(KEY_LOCAL_NICKNAME, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_LOCAL_NICKNAME, value.trim()).apply()
        }

    var localAvatarPath: String
        get() = prefs.getString(KEY_LOCAL_AVATAR_PATH, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_LOCAL_AVATAR_PATH, value.trim()).apply()
        }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_SESSION_JSON)
            .remove(KEY_LOCAL_NICKNAME)
            .remove(KEY_LOCAL_AVATAR_PATH)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "whxinna_kmp_prefs"
        const val KEY_SESSION_JSON = "whxinna_session_json"
        const val KEY_BOUND_DEVICES_JSON = "whxinna_bound_devices_json"
        const val KEY_THEME_PALETTE = "theme_palette"
        const val KEY_THEME_DARK_MODE = "theme_dark_mode"
        const val KEY_THEME_DYNAMIC = "theme_dynamic"
        const val KEY_THEME_SHAPE = "theme_shape"
        const val KEY_LOCAL_NICKNAME = "local_custom_nickname"
        const val KEY_LOCAL_AVATAR_PATH = "local_custom_avatar_path"
    }
}
