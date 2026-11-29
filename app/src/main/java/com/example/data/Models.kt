package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ReadingStatus(val label: String) {
    WANT_TO_READ("Want to Read"),
    READING("Reading"),
    COMPLETED("Completed"),
    ON_HOLD("On Hold");

    companion object {
        fun fromRaw(raw: String?): ReadingStatus =
            entries.firstOrNull { it.name == raw } ?: WANT_TO_READ
    }
}

enum class AdaptationType(val label: String, val shortBadge: String) {
    NONE("No Known Adaptation", "Book Only"),
    FILM("Film Adaptation", "Film"),
    TV("TV Series Adaptation", "TV Series"),
    BOTH("Film & TV Adaptations", "Film & TV");

    companion object {
        fun fromRaw(raw: String?): AdaptationType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class BiblioDesignTheme(
    val displayName: String,
    val subtitle: String,
    val tagline: String
) {
    CYBER(
        displayName = "Cyber",
        subtitle = "Obsidian & Neon Cyan Telemetry",
        tagline = "HUD grid, sharp bevels, Orbitron + JetBrains Mono"
    ),
    FRUTIGER_AERO(
        displayName = "Frutiger Aero",
        subtitle = "Glossy Glass & Ice Cyan",
        tagline = "Luminous acrylic sheen, soft rounded capsules, Quicksand"
    ),
    MINIMALIST(
        displayName = "Minimalist",
        subtitle = "Editorial White & Cool Grey",
        tagline = "Gallery whitespace, hairline rules, Playfair Display"
    ),
    RETRO(
        displayName = "Retro",
        subtitle = "90s Archival Card Workstation",
        tagline = "Hard pixel shadows, crisp black frames, Silkscreen + IBM Plex Mono"
    ),
    MATERIAL(
        displayName = "Material Design",
        subtitle = "Modern M3 Cyan & Graphite",
        tagline = "Tonal elevation, balanced surfaces, Plus Jakarta Sans"
    );

    companion object {
        fun fromRaw(raw: String?): BiblioDesignTheme =
            entries.firstOrNull { it.name == raw } ?: CYBER
    }
}

enum class BookSortOption(val label: String) {
    RECENTLY_UPDATED("Recently Updated"),
    TITLE_ASC("Title A–Z"),
    HIGHEST_RATED("Highest Rated"),
    MOST_READ("Most Read"),
    PROGRESS_DESC("Progress %")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val designTheme: String = BiblioDesignTheme.CYBER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedTheme(): BiblioDesignTheme = BiblioDesignTheme.fromRaw(designTheme)
}

@Keep
@IgnoreExtraProperties
data class Book(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val author: String = "",
    val genre: String = "",
    val publicationYear: Int = 0,
    val totalPages: Int = 300,
    val currentPage: Int = 0,
    val status: String = ReadingStatus.WANT_TO_READ.name,
    val rating: Int = 0,
    val timesRead: Int = 0,
    val adaptationType: String = AdaptationType.NONE.name,
    val adaptationDetails: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun readingStatusEnum(): ReadingStatus = ReadingStatus.fromRaw(status)

    fun adaptationTypeEnum(): AdaptationType = AdaptationType.fromRaw(adaptationType)

    fun progressFraction(): Float {
        if (totalPages <= 0) return 0f
        return (currentPage.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
    }

    fun progressPercent(): Int = (progressFraction() * 100f).toInt()

    fun hasScreenAdaptation(): Boolean = adaptationTypeEnum() != AdaptationType.NONE
}

data class BookRecommendation(
    val title: String,
    val author: String,
    val genre: String,
    val publicationYear: Int,
    val estimatedPages: Int,
    val matchReason: String,
    val adaptationType: AdaptationType,
    val adaptationDetails: String
)

data class AdaptationCheckResult(
    val adaptationType: AdaptationType,
    val adaptationDetails: String
)
