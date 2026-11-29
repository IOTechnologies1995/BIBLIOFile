package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "AiBookRepository"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val AI_TIMEOUT_MS = 60_000L

class AiBookRepository {

    private val recommendationSchema = Schema.obj(
        properties = mapOf(
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Exact book title"),
                        "author" to Schema.string(description = "Author full name"),
                        "genre" to Schema.string(description = "Primary literary genre"),
                        "publicationYear" to Schema.integer(description = "Original publication year"),
                        "estimatedPages" to Schema.integer(description = "Typical paperback page count"),
                        "matchReason" to Schema.string(description = "2-sentence personalized reason tying this pick to the reader's catalog, ratings, or mood"),
                        "adaptationType" to Schema.enumeration(
                            values = listOf("NONE", "FILM", "TV", "BOTH"),
                            description = "Whether the book has a released film adaptation, TV series adaptation, both, or none"
                        ),
                        "adaptationDetails" to Schema.string(description = "Short factual summary of notable film or TV adaptations with years, or empty string if NONE")
                    )
                ),
                description = "Exactly 5 tailored book recommendations"
            )
        )
    )

    private val adaptationSchema = Schema.obj(
        properties = mapOf(
            "adaptationType" to Schema.enumeration(
                values = listOf("NONE", "FILM", "TV", "BOTH"),
                description = "Whether the book has a released film adaptation, TV series adaptation, both, or none"
            ),
            "adaptationDetails" to Schema.string(
                description = "Concise factual summary naming major film/TV adaptations and release years, or a brief note that no major screen adaptation exists"
            )
        )
    )

    private val recommendationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = recommendationSchema
            }
        )
    }

    private val adaptationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = adaptationSchema
            }
        )
    }

    suspend fun generateRecommendations(
        libraryBooks: List<Book>,
        moodPrompt: String
    ): Result<List<BookRecommendation>> {
        return try {
            val catalogSummary = if (libraryBooks.isEmpty()) {
                "The reader's catalog is currently empty. Recommend 5 acclaimed, diverse, high-craft books across genres (mixing literary fiction, sci-fi, thriller, and non-fiction) that fit their request."
            } else {
                libraryBooks.take(40).joinToString("\n") { b ->
                    "- \"${b.title}\" by ${b.author} | Genre: ${b.genre.ifBlank { "General" }} | Status: ${b.readingStatusEnum().label} | Rating: ${if (b.rating > 0) "${b.rating}/5" else "Unrated"} | Times Read: ${b.timesRead} | Adapted: ${b.adaptationTypeEnum().shortBadge}"
                }
            }

            val moodSection = moodPrompt.trim().ifBlank {
                "Balanced next reads tailored to my highest-rated and most-reread books."
            }

            val prompt = buildString {
                appendLine("You are BIBLIOFile's expert literary curator and screen-adaptation archivist.")
                appendLine("Analyze the user's personal book library below and recommend 5 distinct books they do NOT already own in their catalog.")
                appendLine("Prioritize patterns in their 4–5 star ratings, reread counts, and genres.")
                appendLine()
                appendLine("USER LIBRARY CATALOG:")
                appendLine(catalogSummary)
                appendLine()
                appendLine("USER PREFERENCE / MOOD:")
                appendLine(moodSection)
                appendLine()
                appendLine("For each recommendation, accurately indicate whether the book has a Film adaptation, TV series adaptation, BOTH, or NONE, with concise adaptation titles and years.")
            }

            val response = withTimeout(AI_TIMEOUT_MS) {
                recommendationModel.generateContent(prompt)
            }
            val jsonText = response.text?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalStateException("Gemini returned an empty response."))

            val root = JSONObject(jsonText)
            val arr = root.getJSONArray("recommendations")
            val results = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val type = AdaptationType.fromRaw(obj.optString("adaptationType", "NONE"))
                    add(
                        BookRecommendation(
                            title = obj.optString("title", "Untitled").trim(),
                            author = obj.optString("author", "Unknown Author").trim(),
                            genre = obj.optString("genre", "Fiction").trim(),
                            publicationYear = obj.optInt("publicationYear", 0).coerceIn(0, 2100),
                            estimatedPages = obj.optInt("estimatedPages", 320).coerceIn(1, 5000),
                            matchReason = obj.optString("matchReason", "").trim(),
                            adaptationType = type,
                            adaptationDetails = if (type == AdaptationType.NONE) "" else obj.optString("adaptationDetails", "").trim()
                        )
                    )
                }
            }
            if (results.isEmpty()) {
                Result.failure(IllegalStateException("No recommendations were generated. Please try again."))
            } else {
                Result.success(results)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Recommendation generation timed out", e)
            Result.failure(Exception("Recommendation request timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Recommendation generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun checkAdaptation(title: String, author: String): Result<AdaptationCheckResult> {
        return try {
            val cleanTitle = title.trim()
            val cleanAuthor = author.trim()
            if (cleanTitle.isEmpty()) {
                return Result.failure(IllegalArgumentException("Enter a book title first."))
            }

            val prompt = buildString {
                appendLine("Determine whether the book \"$cleanTitle\" by \"${cleanAuthor.ifBlank { "Unknown Author" }}\" has been adapted into a released feature film, a television/streaming series, both, or neither.")
                appendLine("Return adaptationType as NONE, FILM, TV, or BOTH.")
                appendLine("In adaptationDetails, list the notable adaptation title(s), format, and release year(s) concisely in under 250 characters (or state that no notable screen adaptation has been released).")
            }

            val response = withTimeout(AI_TIMEOUT_MS) {
                adaptationModel.generateContent(prompt)
            }
            val jsonText = response.text?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalStateException("Gemini returned an empty response."))

            val root = JSONObject(jsonText)
            val type = AdaptationType.fromRaw(root.optString("adaptationType", "NONE"))
            val details = root.optString("adaptationDetails", "").trim().take(400)
            Result.success(AdaptationCheckResult(adaptationType = type, adaptationDetails = details))
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Adaptation check timed out", e)
            Result.failure(Exception("Adaptation lookup timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Adaptation check failed", e)
            Result.failure(e)
        }
    }
}
