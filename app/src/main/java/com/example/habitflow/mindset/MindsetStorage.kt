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
        context.getSharedPreferences("mindset_state", Context.MODE_PRIVATE)

    var state by mutableStateOf(loadState())
        private set

    private fun loadState(): MindsetUserState {
        val bookmarks = prefs.getStringSet("bookmarks", emptySet())?.toSet() ?: emptySet()
        val lawSteps = prefs.getStringSet("law_checks", emptySet())?.toSet() ?: emptySet()
        val completedReflections = prefs.getStringSet("completed_reflections", emptySet())?.toSet() ?: emptySet()
        val practiced = prefs.getStringSet("practiced_ids", emptySet())?.toSet() ?: emptySet()

        val challengesMap = mutableMapOf<String, Long>()
        val rawChallenges = prefs.getString("completed_challenges_json", null)
        if (!rawChallenges.isNullOrBlank()) {
            try {
                val obj = JSONObject(rawChallenges)
                obj.keys().forEach { key ->
                    challengesMap[key] = obj.optLong(key, 0L)
                }
            } catch (_: JSONException) {
            }
        }

        val inputsMap = mutableMapOf<String, Map<String, String>>()
        val rawInputs = prefs.getString("reflection_inputs_json", null)
        if (!rawInputs.isNullOrBlank()) {
            try {
                val root = JSONObject(rawInputs)
                root.keys().forEach { exId ->
                    val inner = root.optJSONObject(exId)
                    if (inner != null) {
                        val fields = mutableMapOf<String, String>()
                        inner.keys().forEach { fKey ->
                            fields[fKey] = inner.optString(fKey, "")
                        }
                        inputsMap[exId] = fields
                    }
                }
            } catch (_: JSONException) {
            }
        }

        val scorecardList = mutableListOf<ScorecardItem>()
        val rawScorecard = prefs.getString("scorecard_json", null)
        if (!rawScorecard.isNullOrBlank()) {
            try {
                val arr = JSONArray(rawScorecard)
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i)
                    if (item != null) {
                        val txt = item.optString("text", "")
                        val rating = item.optString("rating", "=")
                        if (txt.isNotBlank()) {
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
        prefs.edit().putStringSet("bookmarks", next).apply()
    }

    fun togglePracticed(id: String) {
        val next = if (id in state.practicedIds) state.practicedIds - id else state.practicedIds + id
        state = state.copy(practicedIds = next)
        prefs.edit().putStringSet("practiced_ids", next).apply()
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
        prefs.edit().putStringSet("law_checks", next).apply()
    }

    fun setReflectionField(exerciseId: String, fieldKey: String, value: String) {
        val outer = state.reflectionInputs.toMutableMap()
        val inner = (outer[exerciseId] ?: emptyMap()).toMutableMap()
        inner[fieldKey] = value
        outer[exerciseId] = inner
        state = state.copy(reflectionInputs = outer)

        val root = JSONObject()
        outer.forEach { (exKey, fields) ->
            val obj = JSONObject()
            fields.forEach { (k, v) -> obj.put(k, v) }
            root.put(exKey, obj)
        }
        prefs.edit().putString("reflection_inputs_json", root.toString()).apply()
    }

    fun toggleReflectionCompleted(exerciseId: String, completed: Boolean? = null) {
        val target = completed ?: (exerciseId !in state.completedReflections)
        val next = if (target) state.completedReflections + exerciseId else state.completedReflections - exerciseId
        state = state.copy(completedReflections = next)
        prefs.edit().putStringSet("completed_reflections", next).apply()
    }

    fun addScorecardItem(text: String, rating: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        val next = state.scorecardItems + ScorecardItem(cleaned, rating)
        saveScorecard(next)
    }

    fun updateScorecardRating(index: Int, rating: String) {
        if (index !in state.scorecardItems.indices) return
        val next = state.scorecardItems.toMutableList()
        next[index] = next[index].copy(rating = rating)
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
}

@Composable
fun rememberMindsetStore(context: Context): MindsetStore =
    remember(context.applicationContext) { MindsetStore(context.applicationContext) }
