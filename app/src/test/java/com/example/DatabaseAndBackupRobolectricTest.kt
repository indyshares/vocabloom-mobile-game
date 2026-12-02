package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.BackupJsonSerializer
import com.example.data.local.FavoriteEntity
import com.example.data.local.InstalledDatasetEntity
import com.example.data.local.ReviewStateEntity
import com.example.data.local.StarterVocabularyData
import com.example.data.local.DatasetPackageJsonParser
import com.example.domain.model.AppSettings
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseAndBackupRobolectricTest {

    @Test
    fun `room migration 1 to 2 preserves player review state and adds dailyGoalCards`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_${System.nanoTime()}.db"
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `player_profile` (`id` TEXT NOT NULL, `displayName` TEXT NOT NULL, `createdAtMs` INTEGER NOT NULL, `totalXp` INTEGER NOT NULL, `level` INTEGER NOT NULL, `currentStreak` INTEGER NOT NULL, `longestStreak` INTEGER NOT NULL, `lastActiveDate` TEXT, PRIMARY KEY(`id`))"
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `review_states` (`wordEntryId` TEXT NOT NULL, `dueAtMs` INTEGER NOT NULL, `intervalDays` REAL NOT NULL, `easeFactor` REAL NOT NULL, `repetitions` INTEGER NOT NULL, `lapses` INTEGER NOT NULL, `lastReviewedAtMs` INTEGER, `lastRating` TEXT, `updatedAtMs` INTEGER NOT NULL, PRIMARY KEY(`wordEntryId`))"
                    )
                    db.execSQL(
                        "INSERT INTO player_profile VALUES ('local_player', 'Tester', 1000, 250, 2, 3, 5, '2026-11-23')"
                    )
                    db.execSQL(
                        "INSERT INTO review_states VALUES ('we_present_noun', 2000, 3.0, 2.5, 2, 0, 1500, 'GOOD', 1500)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val v1Helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val v1Db = v1Helper.writableDatabase
        AppDatabase.MIGRATION_1_2.migrate(v1Db)

        v1Db.query("SELECT dailyGoalCards, totalXp FROM player_profile WHERE id = 'local_player'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(10, cursor.getInt(0))
            assertEquals(250, cursor.getInt(1))
        }
        v1Db.query("SELECT repetitions FROM review_states WHERE wordEntryId = 'we_present_noun'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(2, cursor.getInt(0))
        }
        v1Helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `dataset staging update preserves SRS review state and archives removed entries`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val vocabDao = db.vocabularyDao()
            val reviewDao = db.reviewDao()
            val datasetDao = db.datasetDao()

            val starter = StarterVocabularyData.buildStarterBundle()
            vocabDao.activateDatasetPackage(
                entries = starter.entries,
                meanings = starter.meanings,
                examples = starter.examples,
                pronunciations = starter.pronunciations,
                classifications = starter.classifications,
                installedDataset = InstalledDatasetEntity(
                    version = "1.0.0",
                    schemaVersion = 1,
                    checksumSha256 = "abc",
                    packageSizeBytes = 100L,
                    installedAtMs = 1000L,
                    releaseNotesJoined = "v1",
                    entryCount = starter.entries.size,
                    isBundledStarter = true
                ),
                datasetDao = datasetDao
            )

            // Save SRS review state for present (noun) & calm (adj)
            reviewDao.upsertReviewState(
                ReviewStateEntity("we_present_noun", 5000L, 3.0, 2.5, 2, 0, 1000L, "GOOD", 1000L)
            )

            // Simulate update where only first 5 entries remain
            val subsetEntries = starter.entries.take(5)
            val subsetIds = subsetEntries.map { it.wordEntryId }.toSet()
            vocabDao.activateDatasetPackage(
                entries = subsetEntries,
                meanings = starter.meanings.filter { it.wordEntryId in subsetIds },
                examples = starter.examples.filter { it.wordEntryId in subsetIds },
                pronunciations = starter.pronunciations.filter { it.wordEntryId in subsetIds },
                classifications = starter.classifications.filter { it.wordEntryId in subsetIds },
                installedDataset = InstalledDatasetEntity(
                    version = "1.1.0",
                    schemaVersion = 1,
                    checksumSha256 = "def",
                    packageSizeBytes = 200L,
                    installedAtMs = 2000L,
                    releaseNotesJoined = "v1.1",
                    entryCount = subsetEntries.size,
                    isBundledStarter = false
                ),
                datasetDao = datasetDao
            )

            // Review state MUST still exist!
            val preserved = reviewDao.getReviewState("we_present_noun")
            assertNotNull(preserved)
            assertEquals(2, preserved!!.repetitions)
            assertEquals(5, vocabDao.getActiveEntryCount())
        } finally {
            db.close()
        }
    }

    @Test
    fun `backup json serializer round trip validates and rejects malformed input`() {
        val json = BackupJsonSerializer.serialize(
            appVersion = "1.0",
            installedDatasetVersion = "1.0.0",
            profile = null,
            settings = AppSettings(),
            reviewStates = listOf(
                ReviewStateEntity("we_present_noun", 9999L, 1.0, 2.5, 1, 0, 8888L, "GOOD", 8888L)
            ),
            favorites = listOf(FavoriteEntity("we_missing_legacy", 7777L)),
            collections = emptyList(),
            collectionItems = emptyList(),
            achievements = emptyList(),
            quests = emptyList(),
            dailyActivities = emptyList()
        )

        val (validResult, parsed) = BackupJsonSerializer.parseAndValidate(
            rawJson = json,
            activeWordEntryIds = setOf("we_present_noun")
        )
        assertTrue(validResult.isValid)
        assertEquals(1, validResult.reviewCount)
        assertEquals(listOf("we_missing_legacy"), validResult.orphanedWordIds)
        assertNotNull(parsed)

        val (invalidResult, _) = BackupJsonSerializer.parseAndValidate("{broken json", emptySet())
        assertFalse(invalidResult.isValid)
    }

    @Test
    fun `DatasetPackageJsonParser parses small json string payload correctly`() {
        val sampleJson = """
            {
              "wordEntries": [
                {
                  "wordEntryId": "test_word_1",
                  "headwordId": "hw_test_1",
                  "lemma": "bloom",
                  "normalizedLemma": "bloom",
                  "partOfSpeech": "verb",
                  "meanings": [
                    {
                      "id": "m1",
                      "languageCode": "th",
                      "definition": "เบ่งบาน",
                      "senseOrder": 1
                    }
                  ],
                  "examples": [
                    {
                      "id": "e1",
                      "sentence": "Flowers bloom in spring.",
                      "translation": "ดอกไม้บานในฤดูใบไม้ผลิ",
                      "highlightedTerms": ["bloom"],
                      "exampleOrder": 1
                    }
                  ],
                  "pronunciations": [
                    {
                      "id": "p1",
                      "accent": "us",
                      "remoteAudioPath": "bloom.mp3"
                    }
                  ],
                  "classifications": [
                    {
                      "id": "c1",
                      "scheme": "cefr",
                      "value": "A2"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val bundle = DatasetPackageJsonParser.parse(sampleJson, datasetRevision = 2)
        assertEquals(1, bundle.entries.size)
        assertEquals("test_word_1", bundle.entries[0].wordEntryId)
        assertEquals("bloom", bundle.entries[0].lemma)
        assertEquals(1, bundle.meanings.size)
        assertEquals("เบ่งบาน", bundle.meanings[0].definition)
        assertEquals(1, bundle.examples.size)
        assertEquals("bloom", bundle.examples[0].highlightedTermsPipe)
        assertEquals(1, bundle.pronunciations.size)
        assertEquals(1, bundle.classifications.size)
    }

    @Test
    fun `StarterVocabularyData buildStarterBundle loads without OOM and contains word entries`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bundle = StarterVocabularyData.buildStarterBundle(context)
        assertTrue(bundle.entries.isNotEmpty())
        assertTrue(bundle.meanings.isNotEmpty())
    }
}
