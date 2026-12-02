package com.example.ui.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.example.domain.model.AppLanguage
import com.example.domain.model.CustomPlayMode
import com.example.domain.model.ReviewRating
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

class AppStrings(
    val language: AppLanguage,
    private val strings: Map<String, String>,
    private val fallbackStrings: Map<String, String> = emptyMap()
) {
    fun get(key: String, defaultValue: String = key): String {
        return strings[key] ?: fallbackStrings[key] ?: defaultValue
    }

    fun format(key: String, vararg args: Pair<String, Any>, defaultValue: String = key): String {
        var result = get(key, defaultValue)
        for ((name, value) in args) {
            result = result.replace("{$name}", value.toString())
        }
        return result
    }

    fun ratingLabel(rating: ReviewRating): String = when (rating) {
        ReviewRating.AGAIN -> get("rating_again", rating.label)
        ReviewRating.HARD -> get("rating_hard", rating.label)
        ReviewRating.GOOD -> get("rating_good", rating.label)
        ReviewRating.EASY -> get("rating_easy", rating.label)
    }

    fun modeLabel(mode: CustomPlayMode): String = when (mode) {
        CustomPlayMode.FLASHCARDS -> get("mode_label_flashcards", mode.label)
        CustomPlayMode.QUIZ -> get("mode_label_quiz", mode.label)
        CustomPlayMode.PRONUNCIATION -> get("mode_label_pronunciation", mode.label)
        CustomPlayMode.REVIEW -> get("mode_label_review", mode.label)
    }

    val keys: Set<String> get() = strings.keys
}

object AppStringsRepository {
    private val cache = ConcurrentHashMap<AppLanguage, Map<String, String>>()

    fun load(context: Context, language: AppLanguage): AppStrings {
        val thMap = loadMap(context, AppLanguage.THAI)
        val targetMap = if (language == AppLanguage.THAI) thMap else loadMap(context, language)
        return AppStrings(language = language, strings = targetMap, fallbackStrings = thMap)
    }

    fun loadMap(context: Context, language: AppLanguage): Map<String, String> {
        return cache.getOrPut(language) {
            val fileName = "i18n/strings_${language.code}.json"
            val json = try {
                context.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
            } catch (_: Exception) {
                "{}"
            }
            parseJsonMap(json)
        }
    }

    private fun parseJsonMap(raw: String): Map<String, String> {
        val obj = JSONObject(raw)
        val map = LinkedHashMap<String, String>(obj.length())
        val iter = obj.keys()
        while (iter.hasNext()) {
            val key = iter.next()
            map[key] = obj.optString(key, key)
        }
        return map
    }
}

val LocalAppStrings = staticCompositionLocalOf {
    AppStrings(language = AppLanguage.THAI, strings = emptyMap())
}

@Composable
@ReadOnlyComposable
fun appStrings(): AppStrings = LocalAppStrings.current

@Composable
fun rememberAppStrings(language: AppLanguage): AppStrings {
    val context = LocalContext.current
    return remember(context, language) {
        AppStringsRepository.load(context, language)
    }
}
