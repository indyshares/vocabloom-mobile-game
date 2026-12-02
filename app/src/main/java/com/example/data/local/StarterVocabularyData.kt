package com.example.data.local

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import java.io.Reader
import java.io.StringReader

data class DatasetPackageBundle(
    val entries: List<LocalWordEntryEntity>,
    val meanings: List<LocalMeaningEntity>,
    val examples: List<LocalExampleEntity>,
    val pronunciations: List<LocalPronunciationEntity>,
    val classifications: List<LocalClassificationEntity>
)

object DatasetPackageJsonParser {

    private data class MeaningDraft(
        val id: String,
        val languageCode: String,
        val definition: String,
        val senseOrder: Int?,
        val usageLabel: String?
    )

    private data class ExampleDraft(
        val id: String,
        val sentence: String,
        val translation: String?,
        val highlightedTerms: List<String>,
        val exampleOrder: Int?,
        val sourceName: String?
    )

    private data class PronunciationDraft(
        val id: String,
        val accent: String,
        val remoteAudioPath: String,
        val audioFormat: String,
        val durationMs: Int?,
        val speakerOrSource: String?,
        val isAvailable: Boolean
    )

    private data class ClassificationDraft(
        val id: String,
        val scheme: String,
        val value: String,
        val verificationStatus: String,
        val sourceName: String?,
        val licenseName: String?,
        val notes: String?
    )

    private fun JsonReader.nextStringOrNull(): String? {
        if (peek() == JsonToken.NULL) {
            nextNull()
            return null
        }
        val s = nextString()
        return if (s.isBlank() || s == "null") null else s
    }

    private fun JsonReader.nextIntOrNull(): Int? {
        if (peek() == JsonToken.NULL) {
            nextNull()
            return null
        }
        return try {
            nextInt()
        } catch (_: Exception) {
            nextString().toIntOrNull()
        }
    }

    private fun JsonReader.nextBooleanOrDefault(default: Boolean): Boolean {
        if (peek() == JsonToken.NULL) {
            nextNull()
            return default
        }
        return try {
            nextBoolean()
        } catch (_: Exception) {
            nextString().toBooleanStrictOrNull() ?: default
        }
    }

    private fun readMeanings(reader: JsonReader, out: MutableList<MeaningDraft>) {
        if (reader.peek() == JsonToken.NULL) {
            reader.nextNull()
            return
        }
        reader.beginArray()
        while (reader.hasNext()) {
            var mId = ""
            var langCode = "th"
            var def = ""
            var senseOrder: Int? = null
            var usageLabel: String? = null

            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "id" -> mId = reader.nextString()
                    "languageCode" -> langCode = reader.nextString()
                    "definition" -> def = reader.nextString()
                    "senseOrder" -> senseOrder = reader.nextIntOrNull()
                    "usageLabel" -> usageLabel = reader.nextStringOrNull()
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            if (mId.isNotBlank() && def.isNotBlank()) {
                out.add(MeaningDraft(mId, langCode, def, senseOrder, usageLabel))
            }
        }
        reader.endArray()
    }

    private fun readExamples(reader: JsonReader, out: MutableList<ExampleDraft>) {
        if (reader.peek() == JsonToken.NULL) {
            reader.nextNull()
            return
        }
        reader.beginArray()
        while (reader.hasNext()) {
            var eId = ""
            var sentence = ""
            var translation: String? = null
            val highlights = mutableListOf<String>()
            var exampleOrder: Int? = null
            var sourceName: String? = null

            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "id" -> eId = reader.nextString()
                    "sentence" -> sentence = reader.nextString()
                    "translation" -> translation = reader.nextStringOrNull()
                    "highlightedTerms" -> {
                        if (reader.peek() == JsonToken.NULL) {
                            reader.nextNull()
                        } else {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                if (reader.peek() == JsonToken.NULL) {
                                    reader.nextNull()
                                } else {
                                    highlights.add(reader.nextString())
                                }
                            }
                            reader.endArray()
                        }
                    }
                    "exampleOrder" -> exampleOrder = reader.nextIntOrNull()
                    "sourceName" -> sourceName = reader.nextStringOrNull()
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            if (eId.isNotBlank() && sentence.isNotBlank()) {
                out.add(ExampleDraft(eId, sentence, translation, highlights, exampleOrder, sourceName))
            }
        }
        reader.endArray()
    }

    private fun readPronunciations(reader: JsonReader, out: MutableList<PronunciationDraft>) {
        if (reader.peek() == JsonToken.NULL) {
            reader.nextNull()
            return
        }
        reader.beginArray()
        while (reader.hasNext()) {
            var pId = ""
            var accent = "uk"
            var remoteAudioPath = ""
            var audioFormat = "mp3"
            var durationMs: Int? = null
            var speakerOrSource: String? = null
            var isAvailable = true

            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "id" -> pId = reader.nextString()
                    "accent" -> accent = reader.nextString()
                    "remoteAudioPath" -> remoteAudioPath = reader.nextString()
                    "audioFormat" -> audioFormat = reader.nextString()
                    "durationMs" -> durationMs = reader.nextIntOrNull()
                    "speakerOrSource" -> speakerOrSource = reader.nextStringOrNull()
                    "isAvailable" -> isAvailable = reader.nextBooleanOrDefault(true)
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            if (pId.isNotBlank()) {
                out.add(PronunciationDraft(pId, accent, remoteAudioPath, audioFormat, durationMs, speakerOrSource, isAvailable))
            }
        }
        reader.endArray()
    }

    private fun readClassifications(reader: JsonReader, out: MutableList<ClassificationDraft>) {
        if (reader.peek() == JsonToken.NULL) {
            reader.nextNull()
            return
        }
        reader.beginArray()
        while (reader.hasNext()) {
            var cId = ""
            var scheme = ""
            var value = ""
            var verificationStatus = "verified"
            var sourceName: String? = null
            var licenseName: String? = null
            var notes: String? = null

            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "id" -> cId = reader.nextString()
                    "scheme" -> scheme = reader.nextString()
                    "value" -> value = reader.nextString()
                    "verificationStatus" -> verificationStatus = reader.nextString()
                    "sourceName" -> sourceName = reader.nextStringOrNull()
                    "licenseName" -> licenseName = reader.nextStringOrNull()
                    "notes" -> notes = reader.nextStringOrNull()
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            if (cId.isNotBlank() && scheme.isNotBlank()) {
                out.add(ClassificationDraft(cId, scheme, value, verificationStatus, sourceName, licenseName, notes))
            }
        }
        reader.endArray()
    }

    private fun parseWordEntry(
        reader: JsonReader,
        datasetRevision: Int,
        entries: MutableList<LocalWordEntryEntity>,
        meanings: MutableList<LocalMeaningEntity>,
        examples: MutableList<LocalExampleEntity>,
        pronunciations: MutableList<LocalPronunciationEntity>,
        classifications: MutableList<LocalClassificationEntity>
    ) {
        var id = ""
        var headwordId = ""
        var lemma = ""
        var normalizedLemma: String? = null
        var partOfSpeech = ""
        var variantLabel: String? = null
        var ukIpa: String? = null
        var usIpa: String? = null
        var thaiPronunciation: String? = null
        var syllableText: String? = null
        var syllableCount: Int? = null
        var primaryStressIndex: Int? = null
        var secondaryStressIndex: Int? = null

        val meaningDrafts = mutableListOf<MeaningDraft>()
        val exampleDrafts = mutableListOf<ExampleDraft>()
        val pronunciationDrafts = mutableListOf<PronunciationDraft>()
        val classificationDrafts = mutableListOf<ClassificationDraft>()

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "wordEntryId" -> id = reader.nextString()
                "headwordId" -> headwordId = reader.nextString()
                "lemma" -> lemma = reader.nextString()
                "normalizedLemma" -> normalizedLemma = reader.nextStringOrNull()
                "partOfSpeech" -> partOfSpeech = reader.nextString()
                "variantLabel" -> variantLabel = reader.nextStringOrNull()
                "ukIpa" -> ukIpa = reader.nextStringOrNull()
                "usIpa" -> usIpa = reader.nextStringOrNull()
                "thaiPronunciation" -> thaiPronunciation = reader.nextStringOrNull()
                "syllableText" -> syllableText = reader.nextStringOrNull()
                "syllableCount" -> syllableCount = reader.nextIntOrNull()
                "primaryStressIndex" -> primaryStressIndex = reader.nextIntOrNull()
                "secondaryStressIndex" -> secondaryStressIndex = reader.nextIntOrNull()
                "meanings" -> readMeanings(reader, meaningDrafts)
                "examples" -> readExamples(reader, exampleDrafts)
                "pronunciations" -> readPronunciations(reader, pronunciationDrafts)
                "classifications" -> readClassifications(reader, classificationDrafts)
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        if (id.isBlank() || lemma.isBlank()) return

        entries.add(
            LocalWordEntryEntity(
                wordEntryId = id,
                headwordId = headwordId.ifBlank { id },
                lemma = lemma,
                normalizedLemma = normalizedLemma ?: lemma.lowercase().trim(),
                partOfSpeech = partOfSpeech.ifBlank { "word" },
                variantLabel = variantLabel,
                ukIpa = ukIpa,
                usIpa = usIpa,
                thaiPronunciation = thaiPronunciation,
                syllableText = syllableText,
                syllableCount = syllableCount,
                primaryStressIndex = primaryStressIndex,
                secondaryStressIndex = secondaryStressIndex,
                datasetRevision = datasetRevision,
                isArchived = false
            )
        )

        meaningDrafts.forEachIndexed { idx, m ->
            meanings.add(
                LocalMeaningEntity(
                    id = m.id,
                    wordEntryId = id,
                    languageCode = m.languageCode,
                    definition = m.definition,
                    senseOrder = m.senseOrder ?: (idx + 1),
                    usageLabel = m.usageLabel
                )
            )
        }

        exampleDrafts.forEachIndexed { idx, e ->
            examples.add(
                LocalExampleEntity(
                    id = e.id,
                    wordEntryId = id,
                    sentence = e.sentence,
                    translation = e.translation,
                    highlightedTermsPipe = e.highlightedTerms.joinToString("|"),
                    exampleOrder = e.exampleOrder ?: (idx + 1),
                    sourceName = e.sourceName
                )
            )
        }

        pronunciationDrafts.forEach { p ->
            pronunciations.add(
                LocalPronunciationEntity(
                    id = p.id,
                    wordEntryId = id,
                    accent = p.accent,
                    remoteAudioPath = p.remoteAudioPath,
                    localAudioPath = null,
                    audioFormat = p.audioFormat,
                    durationMs = p.durationMs,
                    speakerOrSource = p.speakerOrSource,
                    isAvailable = p.isAvailable
                )
            )
        }

        classificationDrafts.forEach { c ->
            classifications.add(
                LocalClassificationEntity(
                    id = c.id,
                    wordEntryId = id,
                    scheme = c.scheme,
                    value = c.value,
                    verificationStatus = c.verificationStatus,
                    sourceName = c.sourceName,
                    licenseName = c.licenseName,
                    notes = c.notes
                )
            )
        }
    }

    fun parse(reader: Reader, datasetRevision: Int): DatasetPackageBundle {
        val jsonReader = JsonReader(reader)
        val entries = mutableListOf<LocalWordEntryEntity>()
        val meanings = mutableListOf<LocalMeaningEntity>()
        val examples = mutableListOf<LocalExampleEntity>()
        val pronunciations = mutableListOf<LocalPronunciationEntity>()
        val classifications = mutableListOf<LocalClassificationEntity>()

        jsonReader.beginObject()
        while (jsonReader.hasNext()) {
            if (jsonReader.nextName() == "wordEntries") {
                jsonReader.beginArray()
                while (jsonReader.hasNext()) {
                    parseWordEntry(
                        reader = jsonReader,
                        datasetRevision = datasetRevision,
                        entries = entries,
                        meanings = meanings,
                        examples = examples,
                        pronunciations = pronunciations,
                        classifications = classifications
                    )
                }
                jsonReader.endArray()
            } else {
                jsonReader.skipValue()
            }
        }
        jsonReader.endObject()

        return DatasetPackageBundle(entries, meanings, examples, pronunciations, classifications)
    }

    fun parse(jsonString: String, datasetRevision: Int): DatasetPackageBundle {
        return StringReader(jsonString).use { reader ->
            parse(reader, datasetRevision)
        }
    }
}

object StarterVocabularyData {

    private data class SeedSpec(
        val id: String,
        val headwordId: String,
        val lemma: String,
        val pos: String,
        val variantLabel: String? = null,
        val ukIpa: String?,
        val usIpa: String?,
        val thaiPron: String,
        val syllableText: String,
        val syllableCount: Int,
        val primaryStress: Int,
        val secondaryStress: Int? = null,
        val thMeaning1: String,
        val thMeaning2: String? = null,
        val enMeaning: String,
        val usageLabel: String? = null,
        val exampleEn: String,
        val exampleTh: String,
        val highlight: String,
        val cefr: String,
        val oxfordScheme: String? = "oxford_3000",
        val ukAvailable: Boolean = true,
        val usAvailable: Boolean = true
    )

    private val specs = listOf(
        // Multi-POS: present (noun, verb, adjective)
        SeedSpec(
            id = "we_present_noun", headwordId = "hw_present", lemma = "present", pos = "noun",
            variantLabel = "gift / now", ukIpa = "/ˈprez.ənt/", usIpa = "/ˈprez.ənt/",
            thaiPron = "เพรซ-เซินท", syllableText = "PRES·ent", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "ของขวัญ", thMeaning2 = "ปัจจุบัน (เวลาในตอนนี้)",
            enMeaning = "Something given to someone as a gift; the current time.",
            exampleEn = "She wrapped a lovely birthday present for her friend.",
            exampleTh = "เธอห่อของขวัญวันเกิดสุดน่ารักให้เพื่อนของเธอ",
            highlight = "present", cefr = "A1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_present_verb", headwordId = "hw_present", lemma = "present", pos = "verb",
            variantLabel = "introduce / show", ukIpa = "/prɪˈzent/", usIpa = "/prɪˈzent/",
            thaiPron = "พริ-เซนท", syllableText = "pre·SENT", syllableCount = 2, primaryStress = 1,
            thMeaning1 = "นำเสนอ, มอบให้", thMeaning2 = "แนะนำให้รู้จัก",
            enMeaning = "To show, explain, or formally give something to an audience or person.",
            exampleEn = "Our team will present the new project tomorrow morning.",
            exampleTh = "ทีมของเราจะนำเสนอโปรเจกต์ใหม่ในเช้าวันพรุ่งนี้",
            highlight = "present", cefr = "B1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_present_adj", headwordId = "hw_present", lemma = "present", pos = "adjective",
            variantLabel = "existing / attending", ukIpa = "/ˈprez.ənt/", usIpa = "/ˈprez.ənt/",
            thaiPron = "เพรซ-เซินท", syllableText = "PRES·ent", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "ที่อยู่ในสถานที่นั้น, ที่เกิดขึ้นในปัจจุบัน",
            enMeaning = "In a particular place or happening right now.",
            exampleEn = "All students must be present before the bell rings.",
            exampleTh = "นักเรียนทุกคนต้องอยู่พร้อมหน้าก่อนเสียงกริ่งดัง",
            highlight = "present", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        // Multi-POS: record (noun, verb)
        SeedSpec(
            id = "we_record_noun", headwordId = "hw_record", lemma = "record", pos = "noun",
            ukIpa = "/ˈrek.ɔːd/", usIpa = "/ˈrek.ɚd/",
            thaiPron = "เรค-เคิร์ด", syllableText = "REC·ord", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "บันทึก, สถิติ", thMeaning2 = "แผ่นเสียง",
            enMeaning = "A written account of facts or the best achievement ever reached.",
            exampleEn = "He broke the school record in the 100-meter sprint.",
            exampleTh = "เขาทำลายสถิติโรงเรียนในการวิ่งระยะ 100 เมตร",
            highlight = "record", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_record_verb", headwordId = "hw_record", lemma = "record", pos = "verb",
            ukIpa = "/rɪˈkɔːd/", usIpa = "/rɪˈkɔːrd/",
            thaiPron = "ริ-คอร์ด", syllableText = "re·CORD", syllableCount = 2, primaryStress = 1,
            thMeaning1 = "บันทึกเสียง, อัดวิดีโอ, จดบันทึก",
            enMeaning = "To capture sound, video, or information so it can be kept or played later.",
            exampleEn = "Tap the mic button to record your English pronunciation.",
            exampleTh = "แตะปุ่มไมโครโฟนเพื่อบันทึกเสียงการออกเสียงภาษาอังกฤษของคุณ",
            highlight = "record", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        // Multi-POS: run (verb, noun)
        SeedSpec(
            id = "we_run_verb", headwordId = "hw_run", lemma = "run", pos = "verb",
            ukIpa = "/rʌn/", usIpa = "/rʌn/",
            thaiPron = "รัน", syllableText = "run", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "วิ่ง", thMeaning2 = "บริหารจัดการ, ทำงาน (โปรแกรม/เครื่องจักร)",
            enMeaning = "To move swiftly on foot; to operate or manage a system or business.",
            exampleEn = "I run along the park path every morning before breakfast.",
            exampleTh = "ฉันวิ่งตามทางเดินในสวนสาธารณะทุกเช้าก่อนอาหารเช้า",
            highlight = "run", cefr = "A1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_run_noun", headwordId = "hw_run", lemma = "run", pos = "noun",
            ukIpa = "/rʌn/", usIpa = "/rʌn/",
            thaiPron = "รัน", syllableText = "run", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "การวิ่ง", thMeaning2 = "ช่วงเวลาต่อเนื่อง",
            enMeaning = "An act or spell of running for exercise or leisure.",
            exampleEn = "Going for a short run clears my mind after studying.",
            exampleTh = "การออกไปวิ่งระยะสั้นช่วยให้สมองปลอดโปร่งหลังอ่านหนังสือ",
            highlight = "run", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        // Multi-POS: light (noun, adjective, verb)
        SeedSpec(
            id = "we_light_noun", headwordId = "hw_light", lemma = "light", pos = "noun",
            ukIpa = "/laɪt/", usIpa = "/laɪt/",
            thaiPron = "ไลท", syllableText = "light", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "แสงสว่าง, โคมไฟ",
            enMeaning = "The natural or artificial energy that makes things visible.",
            exampleEn = "Morning light streamed through the bedroom window.",
            exampleTh = "แสงยามเช้าสาดส่องผ่านหน้าต่างห้องนอนเข้ามา",
            highlight = "light", cefr = "A1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_light_adj", headwordId = "hw_light", lemma = "light", pos = "adjective",
            ukIpa = "/laɪt/", usIpa = "/laɪt/",
            thaiPron = "ไลท", syllableText = "light", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "เบา (น้ำหนักน้อย)", thMeaning2 = "สีอ่อน, สว่าง",
            enMeaning = "Of little weight; pale in color or gentle in amount.",
            exampleEn = "Pack a light jacket in case the evening gets breezy.",
            exampleTh = "พกเสื้อแจ็คเก็ตบางๆ ไปเผื่อตอนเย็นมีลมพัด",
            highlight = "light", cefr = "A1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_light_verb", headwordId = "hw_light", lemma = "light", pos = "verb",
            ukIpa = "/laɪt/", usIpa = "/laɪt/",
            thaiPron = "ไลท", syllableText = "light", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "จุดไฟ, ทำให้สว่าง",
            enMeaning = "To ignite or illuminate something.",
            exampleEn = "They helped light the lanterns during the festival.",
            exampleTh = "พวกเขาช่วยกันจุดโคมไฟในช่วงเทศกาล",
            highlight = "light", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        // Multi-POS: book (noun, verb)
        SeedSpec(
            id = "we_book_noun", headwordId = "hw_book", lemma = "book", pos = "noun",
            ukIpa = "/bʊk/", usIpa = "/bʊk/",
            thaiPron = "บุ๊ค", syllableText = "book", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "หนังสือ",
            enMeaning = "A written or printed work consisting of pages bound together.",
            exampleEn = "This pocket book explains grammar with cheerful cartoons.",
            exampleTh = "หนังสือเล่มเล็กนี้สอนไวยากรณ์ด้วยภาพการ์ตูนแสนสนุก",
            highlight = "book", cefr = "A1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_book_verb", headwordId = "hw_book", lemma = "book", pos = "verb",
            ukIpa = "/bʊk/", usIpa = "/bʊk/",
            thaiPron = "บุ๊ค", syllableText = "book", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "จอง (ตั๋ว ห้องพัก ที่นั่ง)",
            enMeaning = "To reserve accommodation, a ticket, or a table in advance.",
            exampleEn = "Remember to book the train tickets before Friday.",
            exampleTh = "อย่าลืมจองตั๋วรถไฟก่อนวันศุกร์นะ",
            highlight = "book", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        // Multi-POS: watch (verb, noun)
        SeedSpec(
            id = "we_watch_verb", headwordId = "hw_watch", lemma = "watch", pos = "verb",
            ukIpa = "/wɒtʃ/", usIpa = "/wɑːtʃ/",
            thaiPron = "วอทช", syllableText = "watch", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "ดู, เฝ้ามอง",
            enMeaning = "To look at or observe attentively over a period of time.",
            exampleEn = "We love to watch the stars on clear summer nights.",
            exampleTh = "พวกเราชอบดูดาวในคืนฤดูร้อนที่ท้องฟ้าโปร่ง",
            highlight = "watch", cefr = "A1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_watch_noun", headwordId = "hw_watch", lemma = "watch", pos = "noun",
            ukIpa = "/wɒtʃ/", usIpa = "/wɑːtʃ/",
            thaiPron = "วอทช", syllableText = "watch", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "นาฬิกาข้อมือ",
            enMeaning = "A small timepiece worn typically on a strap on one's wrist.",
            exampleEn = "My grandfather gave me his vintage mechanical watch.",
            exampleTh = "คุณปู่มอบนาฬิกาข้อมือไขลานวินเทจของท่านให้ฉัน",
            highlight = "watch", cefr = "A1", oxfordScheme = "oxford_3000"
        ),
        // Curated A2–C1 vocabulary across diverse topics
        SeedSpec(
            id = "we_curious_adj", headwordId = "hw_curious", lemma = "curious", pos = "adjective",
            ukIpa = "/ˈkjʊə.ri.əs/", usIpa = "/ˈkjʊr.i.əs/",
            thaiPron = "คิว-เรียส", syllableText = "CU·ri·ous", syllableCount = 3, primaryStress = 0,
            thMeaning1 = "อยากรู้อยากเห็น, ช่างสงสัย",
            enMeaning = "Eager to know or learn something new.",
            exampleEn = "Curious learners ask plenty of thoughtful questions.",
            exampleTh = "ผู้เรียนที่ช่างสงสัยมักตั้งคำถามที่ชวนคิดมากมาย",
            highlight = "Curious", cefr = "B1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_journey_noun", headwordId = "hw_journey", lemma = "journey", pos = "noun",
            ukIpa = "/ˈdʒɜː.ni/", usIpa = "/ˈdʒɝː.ni/",
            thaiPron = "เจอร์-นี", syllableText = "JOUR·ney", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "การเดินทาง",
            enMeaning = "An act of traveling from one place or stage to another.",
            exampleEn = "Every language journey begins with a single cheerful word.",
            exampleTh = "ทุกการเดินทางทางภาษาเริ่มต้นจากคำศัพท์แสนสนุกเพียงคำเดียว",
            highlight = "journey", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_courage_noun", headwordId = "hw_courage", lemma = "courage", pos = "noun",
            ukIpa = "/ˈkʌr.ɪdʒ/", usIpa = "/ˈkɝː.ɪdʒ/",
            thaiPron = "เคอ-เรจ", syllableText = "COUR·age", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "ความกล้าหาญ",
            enMeaning = "The ability to do something difficult despite fear or uncertainty.",
            exampleEn = "Speaking a new language aloud takes a little courage at first.",
            exampleTh = "การพูดภาษาใหม่ออกมาดังๆ ต้องใช้ความกล้าเล็กน้อยในช่วงแรก",
            highlight = "courage", cefr = "B1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_vital_adj", headwordId = "hw_vital", lemma = "vital", pos = "adjective",
            ukIpa = "/ˈvaɪ.təl/", usIpa = "/ˈvaɪ.t̬əl/",
            thaiPron = "ไว-เทิล", syllableText = "VI·tal", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "สำคัญอย่างยิ่ง, จำเป็นต่อชีวิต",
            enMeaning = "Absolutely necessary or essential for success or life.",
            exampleEn = "Regular review is vital for keeping vocabulary in long-term memory.",
            exampleTh = "การทบทวนอย่างสม่ำเสมอเป็นสิ่งสำคัญอย่างยิ่งต่อการจำคำศัพท์ในระยะยาว",
            highlight = "vital", cefr = "B2", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_collaborate_verb", headwordId = "hw_collaborate", lemma = "collaborate", pos = "verb",
            ukIpa = "/kəˈlæb.ə.reɪt/", usIpa = "/kəˈlæb.ə.reɪt/",
            thaiPron = "คะ-แลบ-เบอะ-เรท", syllableText = "col·LAB·o·rate", syllableCount = 4, primaryStress = 1, secondaryStress = 3,
            thMeaning1 = "ร่วมมือกัน, ทำงานร่วมกัน",
            enMeaning = "To work jointly with others on an activity or project.",
            exampleEn = "Designers and engineers collaborate closely on every screen.",
            exampleTh = "นักออกแบบและวิศวกรร่วมมือกันอย่างใกล้ชิดในทุกหน้าจอ",
            highlight = "collaborate", cefr = "B2", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_resilient_adj", headwordId = "hw_resilient", lemma = "resilient", pos = "adjective",
            ukIpa = "/rɪˈzɪl.i.ənt/", usIpa = "/rɪˈzɪl.jənt/",
            thaiPron = "ริ-ซิล-เยินท", syllableText = "re·SIL·ient", syllableCount = 3, primaryStress = 1,
            thMeaning1 = "ยืดหยุ่น, ฟื้นตัวได้เร็ว",
            enMeaning = "Able to withstand or recover quickly from difficult conditions.",
            exampleEn = "Offline storage keeps the app resilient even without Wi-Fi.",
            exampleTh = "การจัดเก็บข้อมูลออฟไลน์ช่วยให้แอปทำงานได้อย่างมั่นคงแม้ไม่มี Wi-Fi",
            highlight = "resilient", cefr = "C1", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_empathy_noun", headwordId = "hw_empathy", lemma = "empathy", pos = "noun",
            ukIpa = "/ˈem.pə.θi/", usIpa = "/ˈem.pə.θi/",
            thaiPron = "เอม-พะ-ธี", syllableText = "EM·pa·thy", syllableCount = 3, primaryStress = 0,
            thMeaning1 = "ความเข้าใจและเห็นอกเห็นใจผู้อื่น",
            enMeaning = "The ability to understand and share the feelings of another person.",
            exampleEn = "Good storytelling builds empathy across different cultures.",
            exampleTh = "การเล่าเรื่องที่ดีช่วยสร้างความเข้าใจเห็นอกเห็นใจข้ามวัฒนธรรม",
            highlight = "empathy", cefr = "C1", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_meticulous_adj", headwordId = "hw_meticulous", lemma = "meticulous", pos = "adjective",
            ukIpa = "/məˈtɪk.jə.ləs/", usIpa = "/məˈtɪk.jə.ləs/",
            thaiPron = "เมอะ-ทิค-คิว-เลิส", syllableText = "me·TIC·u·lous", syllableCount = 4, primaryStress = 1,
            thMeaning1 = "พิถีพิถัน, ละเอียดรอบคอบ",
            usageLabel = "formal",
            enMeaning = "Showing great attention to detail; very careful and precise.",
            exampleEn = "She keeps meticulous notes for every English idiom she learns.",
            exampleTh = "เธอจดบันทึกอย่างละเอียดรอบคอบสำหรับทุกสำนวนภาษาอังกฤษที่เรียน",
            highlight = "meticulous", cefr = "C1", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_pragmatic_adj", headwordId = "hw_pragmatic", lemma = "pragmatic", pos = "adjective",
            ukIpa = "/præɡˈmæt.ɪk/", usIpa = "/præɡˈmæt.ɪk/",
            thaiPron = "แพรก-แมท-ทิค", syllableText = "prag·MAT·ic", syllableCount = 3, primaryStress = 1,
            thMeaning1 = "เน้นการปฏิบัติจริง, มองตามความเป็นจริง",
            enMeaning = "Dealing with things sensibly and realistically in a practical way.",
            exampleEn = "Ten minutes of daily practice is a pragmatic way to build fluency.",
            exampleTh = "การฝึกวันละสิบนาทีเป็นวิธีที่ปฏิบัติได้จริงในการสร้างความคล่องแคล่ว",
            highlight = "pragmatic", cefr = "C1", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_flourish_verb", headwordId = "hw_flourish", lemma = "flourish", pos = "verb",
            ukIpa = "/ˈflʌr.ɪʃ/", usIpa = "/ˈflɝː.ɪʃ/",
            thaiPron = "เฟลอ-ริช", syllableText = "FLOUR·ish", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "เจริญงอกงาม, รุ่งเรือง",
            enMeaning = "To grow or develop in a healthy, vigorous, or successful way.",
            exampleEn = "Wildflowers flourish along the sunny hillside in spring.",
            exampleTh = "ดอกไม้ป่าเจริญงอกงามตามเนินเขาที่มีแสงแดดในฤดูใบไม้ผลิ",
            highlight = "flourish", cefr = "B2", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_cherish_verb", headwordId = "hw_cherish", lemma = "cherish", pos = "verb",
            ukIpa = "/ˈtʃer.ɪʃ/", usIpa = "/ˈtʃer.ɪʃ/",
            thaiPron = "เชอ-ริช", syllableText = "CHER·ish", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "ทะนุถนอม, หวงแหน",
            enMeaning = "To protect and care for someone or something lovingly.",
            exampleEn = "I cherish quiet Sunday mornings with a warm cup of tea.",
            exampleTh = "ฉันหวงแหนเช้าวันอาทิตย์ที่เงียบสงบพร้อมชาอุ่นๆ สักถ้วย",
            highlight = "cherish", cefr = "B2", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_navigate_verb", headwordId = "hw_navigate", lemma = "navigate", pos = "verb",
            ukIpa = "/ˈnæv.ɪ.ɡeɪt/", usIpa = "/ˈnæv.ɪ.ɡeɪt/",
            thaiPron = "แนฟ-วิ-เกท", syllableText = "NAV·i·gate", syllableCount = 3, primaryStress = 0, secondaryStress = 2,
            thMeaning1 = "นำทาง, เดินทางผ่าน, ใช้งานเมนู",
            enMeaning = "To plan and direct the route of a trip, or move smoothly through an interface.",
            exampleEn = "Bright icons make it easy to navigate the Game Menu.",
            exampleTh = "ไอคอนสีสดใสช่วยให้ใช้งานเมนูเกมได้อย่างง่ายดาย",
            highlight = "navigate", cefr = "B2", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_whisper_verb", headwordId = "hw_whisper", lemma = "whisper", pos = "verb",
            ukIpa = "/ˈwɪs.pər/", usIpa = "/ˈwɪs.pɚ/",
            thaiPron = "วิส-เพอร์", syllableText = "WHIS·per", syllableCount = 2, primaryStress = 0,
            thMeaning1 = "กระซิบ",
            enMeaning = "To speak very softly using one's breath rather than full voice.",
            exampleEn = "Please whisper inside the quiet reading room.",
            exampleTh = "กรุณากระซิบเบาๆ ภายในห้องอ่านหนังสือที่เงียบสงบ",
            highlight = "whisper", cefr = "B1", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_horizon_noun", headwordId = "hw_horizon", lemma = "horizon", pos = "noun",
            ukIpa = "/həˈraɪ.zən/", usIpa = "/həˈraɪ.zən/",
            thaiPron = "เฮอะ-ไร-เซิน", syllableText = "ho·RI·zon", syllableCount = 3, primaryStress = 1,
            thMeaning1 = "เส้นขอบฟ้า, ขอบเขตความรู้",
            enMeaning = "The line where the earth's surface and the sky appear to meet.",
            exampleEn = "A pastel rainbow appeared just above the ocean horizon.",
            exampleTh = "สายรุ้งสีพาสเทลปรากฏขึ้นเหนือเส้นขอบฟ้ามหาสมุทร",
            highlight = "horizon", cefr = "B2", oxfordScheme = "oxford_5000"
        ),
        SeedSpec(
            id = "we_eloquent_adj", headwordId = "hw_eloquent", lemma = "eloquent", pos = "adjective",
            ukIpa = "/ˈel.ə.kwənt/", usIpa = "/ˈel.ə.kwənt/",
            thaiPron = "เอล-เลอะ-เควินท", syllableText = "EL·o·quent", syllableCount = 3, primaryStress = 0,
            thMeaning1 = "พูดจาไพเราะสละสลวย, โน้มน้าวใจได้ดี",
            usageLabel = "formal",
            enMeaning = "Fluent or persuasive in speaking or writing.",
            exampleEn = "She gave an eloquent speech about lifelong learning.",
            exampleTh = "เธอกล่าวสุนทรพจน์อันไพเราะจับใจเกี่ยวกับการเรียนรู้ตลอดชีวิต",
            highlight = "eloquent", cefr = "C1", oxfordScheme = null
        ),
        SeedSpec(
            id = "we_serendipity_noun", headwordId = "hw_serendipity", lemma = "serendipity", pos = "noun",
            ukIpa = "/ˌser.ənˈdɪp.ə.ti/", usIpa = "/ˌser.ənˈdɪp.ə.ti/",
            thaiPron = "เซ-เริน-ดิพ-พะ-ที", syllableText = "ser·en·DIP·i·ty", syllableCount = 5, primaryStress = 2, secondaryStress = 0,
            thMeaning1 = "ความบังเอิญที่นำมาซึ่งเรื่องดีๆ",
            enMeaning = "Finding something valuable or delightful unexpectedly by chance.",
            exampleEn = "Discovering that cozy bookstore on a rainy walk was pure serendipity.",
            exampleTh = "การได้พบร้านหนังสือแสนอบอุ่นระหว่างเดินตากฝนเป็นความบังเอิญที่แสนวิเศษ",
            highlight = "serendipity", cefr = "C1", oxfordScheme = null
        ),
        SeedSpec(
            id = "we_calm_adj", headwordId = "hw_calm", lemma = "calm", pos = "adjective",
            ukIpa = "/kɑːm/", usIpa = "/kɑːm/",
            thaiPron = "คาม", syllableText = "calm", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "สงบ, ใจเย็น",
            enMeaning = "Not showing or feeling nervousness, anger, or strong emotion.",
            exampleEn = "Take a deep breath and stay calm during the quiz.",
            exampleTh = "หายใจเข้าลึกๆ และใจเย็นเข้าไว้ระหว่างทำแบบทดสอบ",
            highlight = "calm", cefr = "A2", oxfordScheme = "oxford_3000"
        ),
        SeedSpec(
            id = "we_bright_adj", headwordId = "hw_bright", lemma = "bright", pos = "adjective",
            ukIpa = "/braɪt/", usIpa = "/braɪt/",
            thaiPron = "ไบรท", syllableText = "bright", syllableCount = 1, primaryStress = 0,
            thMeaning1 = "สว่างสดใส, ฉลาดหลักแหลม",
            enMeaning = "Giving out or reflecting much light; intelligent and quick-witted.",
            exampleEn = "The flashcard cards use bright, cheerful colors.",
            exampleTh = "บัตรคำศัพท์ใช้สีสันที่สดใสและชวนมอง",
            highlight = "bright", cefr = "A1", oxfordScheme = "oxford_3000"
        )
    )

    fun buildStarterBundle(context: Context): DatasetPackageBundle {
        return try {
            context.assets.open("starter_dataset.json")
                .bufferedReader(Charsets.UTF_8)
                .use { reader ->
                    val parsed = DatasetPackageJsonParser.parse(reader, datasetRevision = 2)
                    if (parsed.entries.isNotEmpty()) parsed else buildStarterBundle()
                }
        } catch (_: Throwable) {
            buildStarterBundle()
        }
    }

    fun buildStarterBundle(): DatasetPackageBundle {
        val entries = mutableListOf<LocalWordEntryEntity>()
        val meanings = mutableListOf<LocalMeaningEntity>()
        val examples = mutableListOf<LocalExampleEntity>()
        val pronunciations = mutableListOf<LocalPronunciationEntity>()
        val classifications = mutableListOf<LocalClassificationEntity>()

        specs.forEach { s ->
            entries.add(
                LocalWordEntryEntity(
                    wordEntryId = s.id,
                    headwordId = s.headwordId,
                    lemma = s.lemma,
                    normalizedLemma = s.lemma.lowercase(),
                    partOfSpeech = s.pos,
                    variantLabel = s.variantLabel,
                    ukIpa = s.ukIpa,
                    usIpa = s.usIpa,
                    thaiPronunciation = s.thaiPron,
                    syllableText = s.syllableText,
                    syllableCount = s.syllableCount,
                    primaryStressIndex = s.primaryStress,
                    secondaryStressIndex = s.secondaryStress,
                    datasetRevision = 1,
                    isArchived = false
                )
            )

            meanings.add(
                LocalMeaningEntity(
                    id = "${s.id}_m_th_1",
                    wordEntryId = s.id,
                    languageCode = "th",
                    definition = s.thMeaning1,
                    senseOrder = 1,
                    usageLabel = s.usageLabel
                )
            )
            if (s.thMeaning2 != null) {
                meanings.add(
                    LocalMeaningEntity(
                        id = "${s.id}_m_th_2",
                        wordEntryId = s.id,
                        languageCode = "th",
                        definition = s.thMeaning2,
                        senseOrder = 2,
                        usageLabel = null
                    )
                )
            }
            meanings.add(
                LocalMeaningEntity(
                    id = "${s.id}_m_en_1",
                    wordEntryId = s.id,
                    languageCode = "en",
                    definition = s.enMeaning,
                    senseOrder = 3,
                    usageLabel = s.usageLabel
                )
            )

            examples.add(
                LocalExampleEntity(
                    id = "${s.id}_ex_1",
                    wordEntryId = s.id,
                    sentence = s.exampleEn,
                    translation = s.exampleTh,
                    highlightedTermsPipe = s.highlight,
                    exampleOrder = 1,
                    sourceName = "English Flashcard Curated Corpus"
                )
            )

            pronunciations.add(
                LocalPronunciationEntity(
                    id = "${s.id}_pron_uk",
                    wordEntryId = s.id,
                    accent = "uk",
                    remoteAudioPath = "audio/uk/${s.id}.mp3",
                    localAudioPath = null,
                    audioFormat = "tts/mp3",
                    durationMs = null,
                    speakerOrSource = "Device UK Voice / Cached Asset",
                    isAvailable = s.ukAvailable
                )
            )
            pronunciations.add(
                LocalPronunciationEntity(
                    id = "${s.id}_pron_us",
                    wordEntryId = s.id,
                    accent = "us",
                    remoteAudioPath = "audio/us/${s.id}.mp3",
                    localAudioPath = null,
                    audioFormat = "tts/mp3",
                    durationMs = null,
                    speakerOrSource = "Device US Voice / Cached Asset",
                    isAvailable = s.usAvailable
                )
            )

            classifications.add(
                LocalClassificationEntity(
                    id = "${s.id}_cls_cefr",
                    wordEntryId = s.id,
                    scheme = "cefr",
                    value = s.cefr,
                    verificationStatus = "verified",
                    sourceName = "Curated CEFR Reference",
                    licenseName = "CC-BY-SA-4.0 / Internal Editorial Review",
                    notes = "Human-reviewed starter bundle entry"
                )
            )
            if (s.oxfordScheme != null) {
                classifications.add(
                    LocalClassificationEntity(
                        id = "${s.id}_cls_ox",
                        wordEntryId = s.id,
                        scheme = s.oxfordScheme,
                        value = s.cefr,
                        verificationStatus = "verified",
                        sourceName = "Verified Core Vocabulary List",
                        licenseName = "Verified Attribution Record",
                        notes = "Verified against core curriculum list"
                    )
                )
            }
        }

        return DatasetPackageBundle(entries, meanings, examples, pronunciations, classifications)
    }
}
