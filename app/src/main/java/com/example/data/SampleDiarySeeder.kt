package com.example.data

import java.util.concurrent.TimeUnit

object SampleDiarySeeder {
    fun createInitialEntries(nowMillis: Long = System.currentTimeMillis()): List<JournalEntry> {
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val hourMs = TimeUnit.HOURS.toMillis(1)

        return listOf(
            JournalEntry(
                id = 1L,
                title = "Rain Against the Study Window",
                content = """
                    A slow winter rain tapped against the glass all evening while I sat with a warm lamp and an open notebook. Days have felt fast lately, yet listening to water fall on the street made everything inside feel remarkably still.

                    **What stood out today:**
                    - Finishing the architecture notes without rushing
                    - Letting the evening stay quiet instead of filling it with noise
                    - Realizing how much clearer thoughts become when written by hand
                """.trimIndent(),
                timestamp = nowMillis - (2 * hourMs),
                mood = "Reflective",
                tagsCsv = "Reflective,Night,Peaceful,Rain",
                imageUri = "drawable://img_entry_night_rain",
                locationTag = "Study Desk",
                hasVoiceNote = true,
                voiceDurationSec = 42,
                harmonyScore = 88,
                aiReflection = "Rainy evenings consistently ground your pace—pairing quiet ambient sound with unhurried writing sharpens your focus.",
                connectedIdsCsv = "3,6"
            ),
            JournalEntry(
                id = 2L,
                title = "Dawn Mist Through the Pines",
                content = """
                    Woke before sunrise and walked the quiet trail before anyone else was out. Golden light sliced diagonally through the mist between the evergreens, and the air smelled of cedar and damp earth.

                    *Sometimes clarity doesn't arrive through thinking harder—it arrives by walking outside and noticing the light.*
                """.trimIndent(),
                timestamp = nowMillis - (1 * dayMs) - (3 * hourMs),
                mood = "Peaceful",
                tagsCsv = "Nature,Peaceful,Morning,Mindfulness",
                imageUri = "drawable://img_entry_morning_forest",
                locationTag = "Cedar Trail",
                hasVoiceNote = false,
                voiceDurationSec = 0,
                harmonyScore = 92,
                aiReflection = "Morning nature walks remain one of your strongest emotional anchors, lifting your calm score above 90.",
                connectedIdsCsv = "4,7"
            ),
            JournalEntry(
                id = 3L,
                title = "First Tea & Sketching New Ideas",
                content = """
                    Brewed cardamom tea at seven and opened a fresh page before checking a single message. Outlined three creative experiments for next month—one feels genuinely exciting because it blends visual storytelling with calm daily rituals.

                    **Small anchors for tomorrow:**
                    - Protect the first 30 minutes of the morning
                    - Keep creative sketches rough and playful
                """.trimIndent(),
                timestamp = nowMillis - (2 * dayMs) - (5 * hourMs),
                mood = "Creative",
                tagsCsv = "Creative,Productive,Morning,Ritual",
                imageUri = "drawable://img_entry_tea_study",
                locationTag = "Oak Table",
                hasVoiceNote = false,
                voiceDurationSec = 0,
                harmonyScore = 85,
                aiReflection = "Screen-free mornings correlate closely with your highest Creative and Productive entries this week.",
                connectedIdsCsv = "1,5"
            ),
            JournalEntry(
                id = 4L,
                title = "Lantern Glow by the Quiet Lake",
                content = """
                    Stayed out by the wooden pier long after dusk until the Milky Way emerged above the ridge. The lake held the amber horizon like dark glass. Felt deeply grateful for quiet friendships, steady health, and the freedom to build things that matter.
                """.trimIndent(),
                timestamp = nowMillis - (3 * dayMs) - (1 * hourMs),
                mood = "Grateful",
                tagsCsv = "Grateful,Nature,Night,Reflective",
                imageUri = "drawable://img_entry_stargazing",
                locationTag = "Lakeside Pier",
                hasVoiceNote = true,
                voiceDurationSec = 68,
                harmonyScore = 94,
                aiReflection = "Stargazing and twilight reflections bring out a deep sense of perspective and gratitude in your writing.",
                connectedIdsCsv = "2,6"
            ),
            JournalEntry(
                id = 5L,
                title = "Deep Work Without the Rush",
                content = """
                    Cleared my calendar for a two-hour focus block this afternoon. Put on low instrumental ambient music and solved a design bottleneck that had been lingering since Monday. Proud of staying patient instead of forcing a quick fix.
                """.trimIndent(),
                timestamp = nowMillis - (4 * dayMs) - (4 * hourMs),
                mood = "Productive",
                tagsCsv = "Productive,Creative,Focus",
                imageUri = null,
                locationTag = "Home Studio",
                hasVoiceNote = false,
                voiceDurationSec = 0,
                harmonyScore = 82,
                aiReflection = "Uninterrupted deep work blocks leave you energized rather than drained when paired with deliberate pauses.",
                connectedIdsCsv = "3"
            ),
            JournalEntry(
                id = 6L,
                title = "Letting Go of Yesterday's Noise",
                content = """
                    Caught myself replaying an old conversation during dinner, then paused to ask whether it still mattered a week from now. It didn't. Writing three honest lines about what I actually control lifted the weight almost immediately.
                """.trimIndent(),
                timestamp = nowMillis - (5 * dayMs) - (2 * hourMs),
                mood = "Calm",
                tagsCsv = "Calm,Reflective,Mindfulness",
                imageUri = null,
                locationTag = "Balcony",
                hasVoiceNote = false,
                voiceDurationSec = 0,
                harmonyScore = 79,
                aiReflection = "Naming what is outside your control is a recurring pattern that restores your mental equilibrium quickly.",
                connectedIdsCsv = "1,4"
            ),
            JournalEntry(
                id = 7L,
                title = "Sunday Evening Reset & Gratitude",
                content = """
                    Tidied the desk, watered the plants, and listed five tiny moments from the week worth remembering—a warm conversation with family, crisp evening air, and a book chapter that lingered all weekend. Ready for a calm week ahead.
                """.trimIndent(),
                timestamp = nowMillis - (6 * dayMs) - (3 * hourMs),
                mood = "Grateful",
                tagsCsv = "Grateful,Peaceful,Ritual",
                imageUri = null,
                locationTag = "Living Room",
                hasVoiceNote = false,
                voiceDurationSec = 0,
                harmonyScore = 90,
                aiReflection = "Weekly Sunday resets consistently prime your Monday mood with steadiness and appreciation.",
                connectedIdsCsv = "2,4"
            )
        )
    }
}
