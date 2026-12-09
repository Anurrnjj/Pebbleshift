package com.example.habitflow.mindset

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDate

@Immutable
data class ScorecardItem(
    val text: String,
    val rating: String // "+", "-", "="
)

@Immutable
data class MindsetUserState(
    val bookmarks: Set<String> = emptySet(),
    val completedChallengeDays: Map<String, Long> = emptyMap(),
    val checkedLawSteps: Set<String> = emptySet(),
    val completedReflections: Set<String> = emptySet(),
    val reflectionInputs: Map<String, Map<String, String>> = emptyMap(),
    val scorecardItems: List<ScorecardItem> = emptyList(),
    val practicedIds: Set<String> = emptySet()
) {
    fun isBookmarked(id: String): Boolean = id in bookmarks

    fun isChallengeDoneToday(id: String, today: LocalDate): Boolean =
        completedChallengeDays[id] == today.toEpochDay()

    fun isChallengeEverDone(id: String): Boolean = id in completedChallengeDays

    fun isLawCheckChecked(lawId: String, index: Int): Boolean =
        "$lawId:$index" in checkedLawSteps

    fun isReflectionCompleted(id: String): Boolean = id in completedReflections

    fun fieldValue(exerciseId: String, fieldKey: String, default: String = ""): String =
        reflectionInputs[exerciseId]?.get(fieldKey) ?: default

    fun completedActionsCount(): Int =
        completedChallengeDays.size + completedReflections.size + practicedIds.size
}

class MindsetStore(context: Context) {
    private val prefs: SharedPreferences =
        (context.applicationContext ?: context).getSharedPreferences("mindset_state", Context.MODE_PRIVATE)

    var state by mutableStateOf(loadState())
        private set

    private var reflectionInputsDirty = false

    private fun safeStringSet(key: String): Set<String> = try {
        prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet()
    } catch (_: ClassCastException) {
        emptySet()
    }

    private fun safeString(key: String): String? = try {
        prefs.getString(key, null)
    } catch (_: ClassCastException) {
        null
    }

    private fun normalizeRating(rating: String): String = when (rating) {
        "+", "-", "=" -> rating
        else -> "="
    }

    private fun loadState(): MindsetUserState {
        val bookmarks = safeStringSet("bookmarks")
        val lawSteps = safeStringSet("law_checks")
        val completedReflections = safeStringSet("completed_reflections")
        val practiced = safeStringSet("practiced_ids")

        val challengesMap = mutableMapOf<String, Long>()
        val rawChallenges = safeString("completed_challenges_json")
        if (!rawChallenges.isNullOrBlank()) {
            try {
                val obj = JSONObject(rawChallenges)
                obj.keys().forEach { key ->
                    if (key.isNotBlank() && !obj.isNull(key)) {
                        val day = obj.optLong(key, Long.MIN_VALUE)
                        if (day != Long.MIN_VALUE) {
                            challengesMap[key] = day
                        }
                    }
                }
            } catch (_: JSONException) {
            }
        }

        val inputsMap = mutableMapOf<String, Map<String, String>>()
        val rawInputs = safeString("reflection_inputs_json")
        if (!rawInputs.isNullOrBlank()) {
            try {
                val root = JSONObject(rawInputs)
                root.keys().forEach { exId ->
                    val inner = root.optJSONObject(exId)
                    if (inner != null) {
                        val fields = mutableMapOf<String, String>()
                        inner.keys().forEach { fKey ->
                            if (!inner.isNull(fKey)) {
                                fields[fKey] = inner.optString(fKey, "")
                            }
                        }
                        if (fields.isNotEmpty()) {
                            inputsMap[exId] = fields
                        }
                    }
                }
            } catch (_: JSONException) {
            }
        }

        val scorecardList = mutableListOf<ScorecardItem>()
        val rawScorecard = safeString("scorecard_json")
        if (!rawScorecard.isNullOrBlank()) {
            try {
                val arr = JSONArray(rawScorecard)
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i)
                    if (item != null && !item.isNull("text")) {
                        val txt = item.optString("text", "").trim()
                        val rating = if (item.isNull("rating")) "=" else normalizeRating(item.optString("rating", "="))
                        if (txt.isNotEmpty()) {
                            scorecardList.add(ScorecardItem(txt, rating))
                        }
                    }
                }
            } catch (_: JSONException) {
            }
        }

        return MindsetUserState(
            bookmarks = bookmarks,
            completedChallengeDays = challengesMap,
            checkedLawSteps = lawSteps,
            completedReflections = completedReflections,
            reflectionInputs = inputsMap,
            scorecardItems = scorecardList,
            practicedIds = practiced
        )
    }

    fun toggleBookmark(id: String) {
        val next = if (id in state.bookmarks) state.bookmarks - id else state.bookmarks + id
        state = state.copy(bookmarks = next)
        prefs.edit().putStringSet("bookmarks", HashSet(next)).apply()
    }

    fun togglePracticed(id: String) {
        val next = if (id in state.practicedIds) state.practicedIds - id else state.practicedIds + id
        state = state.copy(practicedIds = next)
        prefs.edit().putStringSet("practiced_ids", HashSet(next)).apply()
    }

    fun toggleChallengeToday(id: String, today: LocalDate) {
        val todayEpoch = today.toEpochDay()
        val next = state.completedChallengeDays.toMutableMap()
        if (next[id] == todayEpoch) {
            next.remove(id)
        } else {
            next[id] = todayEpoch
        }
        state = state.copy(completedChallengeDays = next)
        val json = JSONObject().apply {
            next.forEach { (k, v) -> put(k, v) }
        }
        prefs.edit().putString("completed_challenges_json", json.toString()).apply()
    }

    fun toggleLawChecklist(lawId: String, index: Int) {
        val key = "$lawId:$index"
        val next = if (key in state.checkedLawSteps) state.checkedLawSteps - key else state.checkedLawSteps + key
        state = state.copy(checkedLawSteps = next)
        prefs.edit().putStringSet("law_checks", HashSet(next)).apply()
    }

    fun setReflectionField(exerciseId: String, fieldKey: String, value: String, persist: Boolean = true) {
        if (state.reflectionInputs[exerciseId]?.get(fieldKey) == value) {
            if (persist && reflectionInputsDirty) {
                flushReflectionInputs()
            }
            return
        }
        val outer = state.reflectionInputs.toMutableMap()
        val inner = (outer[exerciseId] ?: emptyMap()).toMutableMap()
        inner[fieldKey] = value
        outer[exerciseId] = inner
        state = state.copy(reflectionInputs = outer)

        if (persist) {
            reflectionInputsDirty = false
            persistReflectionInputs(outer)
        } else {
            reflectionInputsDirty = true
        }
    }

    fun flushReflectionInputs() {
        if (!reflectionInputsDirty) return
        reflectionInputsDirty = false
        persistReflectionInputs(state.reflectionInputs)
    }

    private fun persistReflectionInputs(inputs: Map<String, Map<String, String>>) {
        val root = JSONObject()
        inputs.forEach { (exKey, fields) ->
            val obj = JSONObject()
            fields.forEach { (k, v) -> obj.put(k, v) }
            root.put(exKey, obj)
        }
        prefs.edit().putString("reflection_inputs_json", root.toString()).apply()
    }

    fun toggleReflectionCompleted(exerciseId: String, completed: Boolean? = null) {
        val currentlyCompleted = exerciseId in state.completedReflections
        val target = completed ?: !currentlyCompleted
        if (target == currentlyCompleted) return
        val next = if (target) state.completedReflections + exerciseId else state.completedReflections - exerciseId
        state = state.copy(completedReflections = next)
        prefs.edit().putStringSet("completed_reflections", HashSet(next)).apply()
    }

    fun addScorecardItem(text: String, rating: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        val next = state.scorecardItems + ScorecardItem(cleaned, normalizeRating(rating))
        saveScorecard(next)
    }

    fun updateScorecardRating(index: Int, rating: String) {
        if (index !in state.scorecardItems.indices) return
        val normalized = normalizeRating(rating)
        if (state.scorecardItems[index].rating == normalized) return
        val next = state.scorecardItems.toMutableList()
        next[index] = next[index].copy(rating = normalized)
        saveScorecard(next)
    }

    fun removeScorecardItem(index: Int) {
        if (index !in state.scorecardItems.indices) return
        val next = state.scorecardItems.toMutableList().apply { removeAt(index) }
        saveScorecard(next)
    }

    private fun saveScorecard(items: List<ScorecardItem>) {
        state = state.copy(scorecardItems = items)
        val arr = JSONArray().apply {
            items.forEach { item ->
                put(JSONObject().put("text", item.text).put("rating", item.rating))
            }
        }
        prefs.edit().putString("scorecard_json", arr.toString()).apply()
    }

    companion object {
        @Volatile
        private var sharedInstance: MindsetStore? = null

        fun getInstance(context: Context): MindsetStore {
            val appContext = context.applicationContext ?: context
            return sharedInstance ?: synchronized(this) {
                sharedInstance ?: MindsetStore(appContext).also { sharedInstance = it }
            }
        }
    }
}

@Composable
fun rememberMindsetStore(context: Context): MindsetStore =
    remember(context.applicationContext) { MindsetStore.getInstance(context) }
