package com.example.data

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val LOOKUP_TAG = "BookLookupRepository"

data class BookLookupResult(
    val barcode: String,
    val title: String,
    val author: String,
    val genre: String,
    val publicationYear: Int,
    val totalPages: Int,
    val notes: String,
    val source: String
)

class BookLookupRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    suspend fun lookupByBarcode(rawCode: String): Result<BookLookupResult> = withContext(Dispatchers.IO) {
        val code = normalizeBarcode(rawCode)
        if (code.length < 8) {
            return@withContext Result.failure(
                IllegalArgumentException("Enter or scan a valid 8–13 digit UPC or ISBN barcode.")
            )
        }

        try {
            // 1. Try Google Books ISBN query first (covers 978/979 EAN-13 & ISBN-10)
            val googleIsbn = fetchFromGoogleBooks(query = "isbn:$code", code = code)
            // 2. Also query Open Library for missing fields or as primary fallback
            val openLib = if (googleIsbn == null || googleIsbn.totalPages <= 0 || googleIsbn.genre.isBlank()) {
                fetchFromOpenLibrary(code)
            } else {
                null
            }

            val merged = mergeResults(googleIsbn, openLib)
            if (merged != null) {
                return@withContext Result.success(merged)
            }

            // 3. Fallback: general Google Books search (helps with 12-digit retail UPC-A codes)
            val googleGeneral = fetchFromGoogleBooks(query = code, code = code)
            if (googleGeneral != null) {
                return@withContext Result.success(googleGeneral)
            }

            Result.failure(
                NoSuchElementException("No book match found for barcode $code. You can enter the details manually.")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(LOOKUP_TAG, "Barcode lookup failed for $code", e)
            Result.failure(
                Exception(e.localizedMessage ?: "Network error while looking up barcode $code.")
            )
        }
    }

    private fun normalizeBarcode(raw: String): String {
        val cleaned = raw.trim().uppercase().replace("-", "").replace(" ", "")
        return cleaned.filter { it.isDigit() || it == 'X' }
    }

    private fun fetchFromGoogleBooks(query: String, code: String): BookLookupResult? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://www.googleapis.com/books/v1/volumes?q=$encoded&maxResults=1"
        val body = executeGet(url) ?: return null
        val root = JSONObject(body)
        val items = root.optJSONArray("items") ?: return null
        if (items.length() == 0) return null

        val volumeInfo = items.getJSONObject(0).optJSONObject("volumeInfo") ?: return null
        val title = volumeInfo.optString("title", "").trim()
        if (title.isEmpty()) return null

        val subtitle = volumeInfo.optString("subtitle", "").trim()
        val fullTitle = if (subtitle.isNotEmpty() && (title.length + subtitle.length + 2) <= 180) {
            "$title: $subtitle"
        } else {
            title
        }.take(200)

        val authorsArr = volumeInfo.optJSONArray("authors")
        val authors = buildList {
            if (authorsArr != null) {
                for (i in 0 until authorsArr.length()) {
                    val a = authorsArr.optString(i, "").trim()
                    if (a.isNotEmpty()) add(a)
                }
            }
        }.joinToString(", ").take(150)

        val categoriesArr = volumeInfo.optJSONArray("categories")
        val genre = if (categoriesArr != null && categoriesArr.length() > 0) {
            categoriesArr.optString(0, "").trim().take(80)
        } else {
            ""
        }

        val year = extractYear(volumeInfo.optString("publishedDate", ""))
        val pageCount = volumeInfo.optInt("pageCount", 0).coerceIn(0, 20000)
        val description = volumeInfo.optString("description", "")
            .replace(Regex("<[^>]*>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(500)

        return BookLookupResult(
            barcode = code,
            title = fullTitle,
            author = authors,
            genre = genre,
            publicationYear = year,
            totalPages = pageCount,
            notes = description,
            source = "Google Books"
        )
    }

    private fun fetchFromOpenLibrary(code: String): BookLookupResult? {
        val encoded = URLEncoder.encode("ISBN:$code", "UTF-8")
        val url = "https://openlibrary.org/api/books?bibkeys=$encoded&format=json&jscmd=data"
        val body = executeGet(url) ?: return null
        val root = JSONObject(body)
        val bookObj = root.optJSONObject("ISBN:$code") ?: return null

        val title = bookObj.optString("title", "").trim().take(200)
        if (title.isEmpty()) return null

        val authorsArr = bookObj.optJSONArray("authors")
        val authors = buildList {
            if (authorsArr != null) {
                for (i in 0 until authorsArr.length()) {
                    val name = authorsArr.optJSONObject(i)?.optString("name", "")?.trim().orEmpty()
                    if (name.isNotEmpty()) add(name)
                }
            }
        }.joinToString(", ").take(150)

        val subjectsArr = bookObj.optJSONArray("subjects")
        val genre = if (subjectsArr != null && subjectsArr.length() > 0) {
            subjectsArr.optJSONObject(0)?.optString("name", "")?.trim().orEmpty().take(80)
        } else {
            ""
        }

        val year = extractYear(bookObj.optString("publish_date", ""))
        val pages = bookObj.optInt("number_of_pages", 0).coerceIn(0, 20000)
        val notes = bookObj.optString("notes", "").trim().take(500)

        return BookLookupResult(
            barcode = code,
            title = title,
            author = authors,
            genre = genre,
            publicationYear = year,
            totalPages = pages,
            notes = notes,
            source = "Open Library"
        )
    }

    private fun mergeResults(
        primary: BookLookupResult?,
        secondary: BookLookupResult?
    ): BookLookupResult? {
        if (primary == null) return secondary
        if (secondary == null) return primary
        return primary.copy(
            author = primary.author.ifBlank { secondary.author },
            genre = primary.genre.ifBlank { secondary.genre },
            publicationYear = if (primary.publicationYear > 0) primary.publicationYear else secondary.publicationYear,
            totalPages = if (primary.totalPages > 0) primary.totalPages else secondary.totalPages,
            notes = primary.notes.ifBlank { secondary.notes }
        )
    }

    private fun executeGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "BIBLIOFile-Android/1.0")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()
        }
    }

    private fun extractYear(dateString: String): Int {
        val match = Regex("\\b(1[0-9]{3}|20[0-9]{2})\\b").find(dateString)
        return match?.value?.toIntOrNull()?.coerceIn(0, 2100) ?: 0
    }
}
