package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LibraryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    fun observeBooks(userId: String): Flow<List<Book>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch for observeBooks." }
        val path = "users/$uid/books"
        emitAll(
            db.collection("users").document(uid).collection("books")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Book::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch for observeUserProfile." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(defaultTheme: BiblioDesignTheme): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val rawName = auth.currentUser?.displayName?.trim().orEmpty()
                val safeName = (rawName.ifBlank { "Reader" }).take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "designTheme" to defaultTheme.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDesignTheme(theme: BiblioDesignTheme): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "designTheme" to theme.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val rawName = auth.currentUser?.displayName?.trim().orEmpty()
                val safeName = (rawName.ifBlank { "Reader" }).take(80)
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "designTheme" to theme.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addBook(book: Book): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/books"
        return try {
            val uid = requireUserId()
            val cleanTitle = book.title.trim().take(200)
            val cleanAuthor = book.author.trim().take(150)
            require(cleanTitle.isNotEmpty()) { "Book title is required." }
            require(cleanAuthor.isNotEmpty()) { "Author name is required." }

            val safeTotalPages = book.totalPages.coerceIn(1, 20000)
            val safeCurrentPage = book.currentPage.coerceIn(0, safeTotalPages)
            val safeStatus = ReadingStatus.fromRaw(book.status)
            val safeRating = book.rating.coerceIn(0, 5)
            val safeTimesRead = book.timesRead.coerceIn(0, 999)
            val safeYear = book.publicationYear.coerceIn(0, 2100)
            val safeAdaptation = AdaptationType.fromRaw(book.adaptationType)

            val docRef = db.collection("users").document(uid).collection("books").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "author" to cleanAuthor,
                "genre" to book.genre.trim().take(80),
                "publicationYear" to safeYear,
                "totalPages" to safeTotalPages,
                "currentPage" to safeCurrentPage,
                "status" to safeStatus.name,
                "rating" to safeRating,
                "timesRead" to safeTimesRead,
                "adaptationType" to safeAdaptation.name,
                "adaptationDetails" to book.adaptationDetails.trim().take(400),
                "notes" to book.notes.trim().take(2000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBook(book: Book): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/books/${book.id}"
        return try {
            val uid = requireUserId()
            require(book.id.isNotBlank()) { "Book ID must not be blank for update." }
            val cleanTitle = book.title.trim().take(200)
            val cleanAuthor = book.author.trim().take(150)
            require(cleanTitle.isNotEmpty()) { "Book title is required." }
            require(cleanAuthor.isNotEmpty()) { "Author name is required." }

            val safeTotalPages = book.totalPages.coerceIn(1, 20000)
            val safeCurrentPage = book.currentPage.coerceIn(0, safeTotalPages)
            val safeStatus = ReadingStatus.fromRaw(book.status)
            val safeRating = book.rating.coerceIn(0, 5)
            val safeTimesRead = book.timesRead.coerceIn(0, 999)
            val safeYear = book.publicationYear.coerceIn(0, 2100)
            val safeAdaptation = AdaptationType.fromRaw(book.adaptationType)

            val docRef = db.collection("users").document(uid).collection("books").document(book.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "author" to cleanAuthor,
                    "genre" to book.genre.trim().take(80),
                    "publicationYear" to safeYear,
                    "totalPages" to safeTotalPages,
                    "currentPage" to safeCurrentPage,
                    "status" to safeStatus.name,
                    "rating" to safeRating,
                    "timesRead" to safeTimesRead,
                    "adaptationType" to safeAdaptation.name,
                    "adaptationDetails" to book.adaptationDetails.trim().take(400),
                    "notes" to book.notes.trim().take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProgress(
        bookId: String,
        currentPage: Int,
        totalPages: Int,
        status: ReadingStatus,
        timesRead: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/books/$bookId"
        return try {
            val uid = requireUserId()
            require(bookId.isNotBlank()) { "Book ID must not be blank." }
            val safePage = currentPage.coerceIn(0, totalPages.coerceIn(1, 20000))
            val safeTimesRead = timesRead.coerceIn(0, 999)
            val docRef = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "currentPage" to safePage,
                    "status" to status.name,
                    "timesRead" to safeTimesRead,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRating(bookId: String, rating: Int): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/books/$bookId"
        return try {
            val uid = requireUserId()
            require(bookId.isNotBlank()) { "Book ID must not be blank." }
            val safeRating = rating.coerceIn(0, 5)
            val docRef = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "rating" to safeRating,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAdaptation(
        bookId: String,
        adaptationType: AdaptationType,
        adaptationDetails: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/books/$bookId"
        return try {
            val uid = requireUserId()
            require(bookId.isNotBlank()) { "Book ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "adaptationType" to adaptationType.name,
                    "adaptationDetails" to adaptationDetails.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBook(bookId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/books/$bookId"
        return try {
            val uid = requireUserId()
            require(bookId.isNotBlank()) { "Book ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
