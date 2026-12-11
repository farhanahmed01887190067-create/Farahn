package com.example.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class JournalRepository(private val dao: JournalDao) {

    val allEntries: Flow<List<JournalEntry>> = dao.observeAllEntries()

    suspend fun ensureSeeded() {
        if (dao.countEntries() == 0) {
            dao.insertEntries(SampleDiarySeeder.createInitialEntries())
        }
    }

    suspend fun getAllOnce(): List<JournalEntry> = dao.getAllEntriesOnce()

    suspend fun getById(id: Long): JournalEntry? = dao.getEntryById(id)

    suspend fun saveEntry(entry: JournalEntry): Long {
        return if (entry.id == 0L) {
            dao.insertEntry(entry)
        } else {
            dao.updateEntry(entry)
            entry.id
        }
    }

    suspend fun deleteEntry(id: Long) {
        dao.deleteEntryById(id)
    }

    fun calculateConsecutiveStreak(entries: List<JournalEntry>): Int {
        if (entries.isEmpty()) return 0
        val cal = Calendar.getInstance()
        val dayKeys = entries.map { entry ->
            cal.timeInMillis = entry.timestamp
            cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        }.toSet()

        cal.timeInMillis = System.currentTimeMillis()
        var currentKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        if (currentKey !in dayKeys) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            currentKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
            if (currentKey !in dayKeys) return 0
        }

        var streak = 0
        while (currentKey in dayKeys) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
            currentKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        }
        return streak
    }

    fun exportToJson(entries: List<JournalEntry>): String {
        val root = JSONObject()
        root.put("app", "Farhan Diary")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("version", 1)
        val arr = JSONArray()
        for (entry in entries) {
            val obj = JSONObject()
            obj.put("id", entry.id)
            obj.put("title", entry.title)
            obj.put("content", entry.content)
            obj.put("timestamp", entry.timestamp)
            obj.put("mood", entry.mood)
            obj.put("tagsCsv", entry.tagsCsv)
            obj.put("imageUri", entry.imageUri ?: JSONObject.NULL)
            obj.put("locationTag", entry.locationTag ?: JSONObject.NULL)
            obj.put("hasVoiceNote", entry.hasVoiceNote)
            obj.put("voiceDurationSec", entry.voiceDurationSec)
            obj.put("harmonyScore", entry.harmonyScore)
            obj.put("aiReflection", entry.aiReflection ?: JSONObject.NULL)
            obj.put("connectedIdsCsv", entry.connectedIdsCsv)
            arr.put(obj)
        }
        root.put("entries", arr)
        return root.toString(2)
    }

    fun exportToPlainText(entries: List<JournalEntry>): String {
        val sdf = SimpleDateFormat("EEEE, MMM d, yyyy • h:mm a", Locale.getDefault())
        return buildString {
            appendLine("FARHAN DIARY — PERSONAL REFLECTIONS")
            appendLine("Exported: ${sdf.format(Date())}")
            appendLine("Total Entries: ${entries.size}")
            appendLine("==================================================")
            appendLine()
            entries.forEach { entry ->
                appendLine(entry.title.ifBlank { "Untitled Reflection" })
                appendLine("${sdf.format(Date(entry.timestamp))}  |  Mood: ${entry.mood}  |  Harmony: ${entry.harmonyScore}%")
                if (!entry.locationTag.isNullOrBlank()) {
                    appendLine("Location: ${entry.locationTag}")
                }
                if (entry.tags.isNotEmpty()) {
                    appendLine(entry.tags.joinToString(" ") { "#$it" })
                }
                appendLine()
                appendLine(entry.content)
                if (!entry.aiReflection.isNullOrBlank()) {
                    appendLine()
                    appendLine("[AI Reflection] ${entry.aiReflection}")
                }
                appendLine()
                appendLine("--------------------------------------------------")
                appendLine()
            }
        }
    }

    suspend fun importFromJson(jsonString: String): Int {
        val trimmed = jsonString.trim()
        val array = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            root.getJSONArray("entries")
        }

        val existing = dao.getAllEntriesOnce()
        val existingSignatures = existing.map { "${it.timestamp}_${it.title}" }.toHashSet()
        val toInsert = mutableListOf<JournalEntry>()

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val title = obj.optString("title", "Imported Reflection")
            val timestamp = obj.optLong("timestamp", System.currentTimeMillis() - i * 60_000L)
            val sig = "${timestamp}_$title"
            if (sig !in existingSignatures) {
                toInsert.add(
                    JournalEntry(
                        id = 0L,
                        title = title,
                        content = obj.optString("content", ""),
                        timestamp = timestamp,
                        mood = obj.optString("mood", "Reflective"),
                        tagsCsv = obj.optString("tagsCsv", "Reflective"),
                        imageUri = obj.optString("imageUri", "").takeIf { it.isNotBlank() && it != "null" },
                        locationTag = obj.optString("locationTag", "").takeIf { it.isNotBlank() && it != "null" },
                        hasVoiceNote = obj.optBoolean("hasVoiceNote", false),
                        voiceDurationSec = obj.optInt("voiceDurationSec", 0),
                        harmonyScore = obj.optInt("harmonyScore", 80).coerceIn(10, 100),
                        aiReflection = obj.optString("aiReflection", "").takeIf { it.isNotBlank() && it != "null" },
                        connectedIdsCsv = obj.optString("connectedIdsCsv", "")
                    )
                )
            }
        }
        if (toInsert.isNotEmpty()) {
            dao.insertEntries(toInsert)
        }
        return toInsert.size
    }
}
