package com.example.network

import android.content.Context
import com.example.game.GameState
import com.example.game.WifiSessionRole

/**
 * Local-only SharedPreferences snapshot storage for Host Pause/Resume
 * when Host disconnects or pauses a Wi-Fi match (zero cloud database).
 */
class LocalMatchStorage(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("dhoni_khela_local_save", Context.MODE_PRIVATE)

    fun saveHostMatch(state: GameState) {
        runCatching {
            val json = WifiJson.gameStateDtoAdapter.toJson(state.toDto())
            prefs.edit()
                .putString(KEY_HOST_MATCH, json)
                .putInt(KEY_HOST_LOCAL_ID, state.localPlayerId)
                .apply()
        }
    }

    fun hasSavedHostMatch(): Boolean = prefs.contains(KEY_HOST_MATCH)

    fun loadHostMatch(soundEnabled: Boolean): GameState? {
        val json = prefs.getString(KEY_HOST_MATCH, null) ?: return null
        val localId = prefs.getInt(KEY_HOST_LOCAL_ID, 0)
        return runCatching {
            val dto = WifiJson.gameStateDtoAdapter.fromJson(json) ?: return null
            dto.toDomain(
                localPlayerId = localId,
                wifiRole = WifiSessionRole.HOST,
                soundEnabled = soundEnabled,
                selectedTileIndex = null
            ).copy(isHostPaused = false, hostDisconnected = false)
        }.getOrNull()
    }

    fun clearSavedHostMatch() {
        prefs.edit().remove(KEY_HOST_MATCH).remove(KEY_HOST_LOCAL_ID).apply()
    }

    companion object {
        private const val KEY_HOST_MATCH = "saved_host_match_json"
        private const val KEY_HOST_LOCAL_ID = "saved_host_local_id"
    }
}
