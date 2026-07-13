package com.example.slideshowkioskapp

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "settings")

object SettingsStore {
    val PASSWORD_KEY = stringPreferencesKey("password")
    val SLIDESHOW_INTERVAL_KEY = intPreferencesKey("slideshow_interval")
    val SCREENSAVER_TIMEOUT_KEY = intPreferencesKey("screensaver_timeout")
    val IMAGE_SCALE_KEY = stringPreferencesKey("image_scale")
    val ENABLE_ANIMATION_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("enable_animation")
    val ANIMATION_SPEED_KEY = intPreferencesKey("animation_speed")
    val ANIMATION_MAX_ZOOM_KEY = androidx.datastore.preferences.core.floatPreferencesKey("animation_max_zoom")
    val SELECTED_IMAGES_KEY = stringPreferencesKey("selected_images_list")
    val ALLOWED_APPS_KEY = stringPreferencesKey("allowed_apps_list")

    fun getPassword(context: Context): Flow<String> = context.dataStore.data.map { it[PASSWORD_KEY] ?: "0000" }
    fun getSlideInterval(context: Context): Flow<Int> = context.dataStore.data.map { it[SLIDESHOW_INTERVAL_KEY] ?: 3 }
    fun getScreensaverTimeout(context: Context): Flow<Int> = context.dataStore.data.map { it[SCREENSAVER_TIMEOUT_KEY] ?: 30 }
    fun getImageScale(context: Context): Flow<String> = context.dataStore.data.map { it[IMAGE_SCALE_KEY] ?: "FIT" }
    fun getEnableAnimation(context: Context): Flow<Boolean> = context.dataStore.data.map { it[ENABLE_ANIMATION_KEY] ?: false }
    fun getAnimationSpeed(context: Context): Flow<Int> = context.dataStore.data.map { it[ANIMATION_SPEED_KEY] ?: 60 }
    fun getAnimationMaxZoom(context: Context): Flow<Float> = context.dataStore.data.map { it[ANIMATION_MAX_ZOOM_KEY] ?: 1.15f }
    fun getAllowedApps(context: Context): Flow<List<String>> = context.dataStore.data.map { 
        val str = it[ALLOWED_APPS_KEY] ?: ""
        if (str.isEmpty()) emptyList() else str.split("|||")
    }

    fun getSelectedImages(context: Context): Flow<List<String>> = context.dataStore.data.map { 
        val str = it[SELECTED_IMAGES_KEY] ?: ""
        if (str.isEmpty()) emptyList() else str.split("|||")
    }

    suspend fun savePassword(context: Context, password: String) {
        context.dataStore.edit { it[PASSWORD_KEY] = password }
    }
    suspend fun saveSlideInterval(context: Context, seconds: Int) {
        context.dataStore.edit { it[SLIDESHOW_INTERVAL_KEY] = seconds }
    }
    suspend fun saveScreensaverTimeout(context: Context, seconds: Int) {
        context.dataStore.edit { it[SCREENSAVER_TIMEOUT_KEY] = seconds }
    }
    suspend fun saveImageScale(context: Context, scaleType: String) {
        context.dataStore.edit { it[IMAGE_SCALE_KEY] = scaleType }
    }
    suspend fun saveEnableAnimation(context: Context, enable: Boolean) {
        context.dataStore.edit { it[ENABLE_ANIMATION_KEY] = enable }
    }
    suspend fun saveAnimationSpeed(context: Context, speed: Int) {
        context.dataStore.edit { it[ANIMATION_SPEED_KEY] = speed }
    }
    suspend fun saveAnimationMaxZoom(context: Context, maxZoom: Float) {
        context.dataStore.edit { it[ANIMATION_MAX_ZOOM_KEY] = maxZoom }
    }
    suspend fun saveSelectedImages(context: Context, uris: List<String>) {
        context.dataStore.edit { it[SELECTED_IMAGES_KEY] = uris.joinToString("|||") }
    }
    suspend fun saveAllowedApps(context: Context, packages: List<String>) {
        context.dataStore.edit { it[ALLOWED_APPS_KEY] = packages.joinToString("|||") }
    }

    fun getCropParams(context: Context, uri: String): Flow<CropParams> = context.dataStore.data.map { preferences ->
        val key = stringPreferencesKey("crop_${uri.hashCode()}")
        val raw = preferences[key] ?: ""
        CropParams.parse(raw)
    }

    suspend fun saveCropParams(context: Context, uri: String, params: CropParams) {
        context.dataStore.edit { preferences ->
            val key = stringPreferencesKey("crop_${uri.hashCode()}")
            preferences[key] = params.toString()
        }
    }
}

data class CropParams(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
) {
    override fun toString(): String {
        return "$scale,$offsetX,$offsetY"
    }

    companion object {
        fun parse(raw: String): CropParams {
            if (raw.isEmpty()) return CropParams()
            return try {
                val parts = raw.split(",")
                CropParams(
                    scale = parts[0].toFloat(),
                    offsetX = parts[1].toFloat(),
                    offsetY = parts[2].toFloat()
                )
            } catch (e: Exception) {
                CropParams()
            }
        }
    }
}

