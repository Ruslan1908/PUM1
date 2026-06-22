package com.example.kinoguru



import android.content.Context

import kotlinx.coroutines.flow.MutableStateFlow

import kotlinx.coroutines.flow.StateFlow

import kotlinx.coroutines.flow.asStateFlow



data class WatchHistoryEntry(

    val movieId: String,

    val watchedAt: Long

)



/**

 * Ulubione i historia oglądania (SharedPreferences).

 */

class UserDataRepository(context: Context) {



    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)



    private val _favorites = MutableStateFlow(loadFavorites())

    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()



    private val _history = MutableStateFlow(loadHistory())

    val history: StateFlow<List<WatchHistoryEntry>> = _history.asStateFlow()



    private val _notes = MutableStateFlow(loadNotes())

    val notes: StateFlow<Map<String, String>> = _notes.asStateFlow()



    fun isFavorite(movieId: String): Boolean = movieId in _favorites.value



    fun toggleFavorite(movieId: String) {

        val updated = _favorites.value.toMutableSet()

        if (!updated.add(movieId)) {

            updated.remove(movieId)

        }

        _favorites.value = updated

        prefs.edit().putStringSet(KEY_FAVORITES, updated).apply()

    }



    fun recordWatch(movieId: String) {

        val withoutDuplicate = _history.value.filter { it.movieId != movieId }

        val updated = (listOf(WatchHistoryEntry(movieId, System.currentTimeMillis())) + withoutDuplicate)

            .sortedByDescending { it.watchedAt }

        _history.value = updated

        saveHistory(updated)

    }



    fun saveNote(movieId: String, note: String) {

        val updated = _notes.value.toMutableMap()

        if (note.isBlank()) {

            updated.remove(movieId)

        } else {

            updated[movieId] = note

        }

        _notes.value = updated

        saveNotes(updated)

    }



    private fun loadFavorites(): Set<String> =
        (prefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet())
            .filter(::isValidImdbId)
            .toSet()



    private fun loadHistory(): List<WatchHistoryEntry> {

        val raw = prefs.getString(KEY_HISTORY, "") ?: return emptyList()

        if (raw.isBlank()) return emptyList()

        return raw.split(";")

            .mapNotNull { part ->

                val pieces = part.split(":")

                if (pieces.size != 2) return@mapNotNull null

                val id = pieces[0].takeIf { it.isNotBlank() && isValidImdbId(it) } ?: return@mapNotNull null

                val time = pieces[1].toLongOrNull() ?: return@mapNotNull null

                WatchHistoryEntry(id, time)

            }

            .sortedByDescending { it.watchedAt }

    }



    private fun saveHistory(entries: List<WatchHistoryEntry>) {

        val serialized = entries.joinToString(";") { "${it.movieId}:${it.watchedAt}" }

        prefs.edit().putString(KEY_HISTORY, serialized).apply()

    }



    private fun loadNotes(): Map<String, String> {

        val raw = prefs.getString(KEY_NOTES, "") ?: return emptyMap()

        if (raw.isBlank()) return emptyMap()

        return raw.split("||")

            .mapNotNull { part ->

                val pieces = part.split("::", limit = 2)

                if (pieces.size != 2) return@mapNotNull null

                val id = pieces[0].takeIf { it.isNotBlank() } ?: return@mapNotNull null

                id to pieces[1]

            }.toMap()

    }



    private fun saveNotes(notes: Map<String, String>) {

        val serialized = notes.entries.joinToString("||") { "${it.key}::${it.value}" }

        prefs.edit().putString(KEY_NOTES, serialized).apply()

    }



    companion object {

        private const val PREFS_NAME = "freekino_user_data"

        private const val KEY_FAVORITES = "favorites"

        private const val KEY_HISTORY = "watch_history"

        private const val KEY_NOTES = "user_notes"

    }

}

