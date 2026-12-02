package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.ui.i18n.AppStringsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalizationTest {

    @Test
    fun `default AppSettings language is Thai`() {
        assertEquals(AppLanguage.THAI, AppSettings().language)
        assertEquals("th", AppLanguage.THAI.code)
        assertEquals("en", AppLanguage.ENGLISH.code)
    }

    @Test
    fun `strings_th json and strings_en json have 100 percent key parity and non-empty values`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val thMap = AppStringsRepository.loadMap(context, AppLanguage.THAI)
        val enMap = AppStringsRepository.loadMap(context, AppLanguage.ENGLISH)

        assertTrue("Expected Thai localization keys to be loaded", thMap.isNotEmpty())
        assertEquals(
            "Expected strings_th.json and strings_en.json to have identical keys",
            thMap.keys,
            enMap.keys
        )

        thMap.forEach { (key, value) ->
            assertFalse("Thai value for '$key' must not be blank", value.isBlank())
        }
        enMap.forEach { (key, value) ->
            assertFalse("English value for '$key' must not be blank", value.isBlank())
        }
    }

    @Test
    fun `AppStrings format replaces placeholder tokens cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val thStrings = AppStringsRepository.load(context, AppLanguage.THAI)
        val enStrings = AppStringsRepository.load(context, AppLanguage.ENGLISH)

        assertEquals("20 คำ", thStrings.format("welcome_cards_unit", "count" to 20))
        assertEquals("20 cards", enStrings.format("welcome_cards_unit", "count" to 20))
    }

    @Test
    fun `user facing strings never mention Supabase`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val thMap = AppStringsRepository.loadMap(context, AppLanguage.THAI)
        val enMap = AppStringsRepository.loadMap(context, AppLanguage.ENGLISH)

        thMap.forEach { (key, value) ->
            assertFalse("Thai string '$key' must not mention Supabase", value.contains("supabase", ignoreCase = true))
        }
        enMap.forEach { (key, value) ->
            assertFalse("English string '$key' must not mention Supabase", value.contains("supabase", ignoreCase = true))
        }
    }
}
