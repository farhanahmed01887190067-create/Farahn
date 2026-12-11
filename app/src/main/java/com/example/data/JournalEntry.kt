package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "journal_entries")
data class JournalEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val content: String,
    val timestamp: Long,
    val mood: String,
    val tagsCsv: String,
    val imageUri: String? = null,
    val locationTag: String? = null,
    val hasVoiceNote: Boolean = false,
    val voiceDurationSec: Int = 0,
    val harmonyScore: Int = 78,
    val aiReflection: String? = null,
    val connectedIdsCsv: String = ""
) {
    val tags: List<String>
        get() = tagsCsv.split(",")
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }

    val connectedIds: List<Long>
        get() = connectedIdsCsv.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
}
