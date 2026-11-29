package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdaptationCheckResult
import com.example.data.AdaptationType
import com.example.data.AiBookRepository
import com.example.data.BiblioDesignTheme
import com.example.data.Book
import com.example.data.BookLookupRepository
import com.example.data.BookSortOption
import com.example.data.LibraryRepository
import com.example.data.ReadingStatus
import com.example.data.ThemePreferences
import com.example.data.UiState
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val LIB_VM_TAG = "LibraryViewModel"

data class LibraryFilterState(
    val searchQuery: String = "",
    val statusFilter: ReadingStatus? = null,
    val adaptedOnly: Boolean = false,
    val sortOption: BookSortOption = BookSortOption.RECENTLY_UPDATED
)

class LibraryViewModel(
    private val repository: LibraryRepository,
    private val aiRepository: AiBookRepository,
    private val themePreferences: ThemePreferences,
    private val currentUserId: String,
    private val bookLookupRepository: BookLookupRepository = BookLookupRepository()
) : ViewModel() {

    val booksState: StateFlow<UiState<List<Book>>> = repository.observeBooks(currentUserId)
        .map<List<Book>, UiState<List<Book>>> { books ->
            val sorted = books.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            UiState.Success(sorted)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(LIB_VM_TAG, "Error observing books", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load your library."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _filterState = MutableStateFlow(LibraryFilterState())
    val filterState: StateFlow<LibraryFilterState> = _filterState.asStateFlow()

    val filteredBooksState: StateFlow<UiState<List<Book>>> = combine(booksState, filterState) { state, filter ->
        when (state) {
            is UiState.Success -> {
                val query = filter.searchQuery.trim().lowercase()
                val filtered = state.data.filter { book ->
                    val matchesQuery = query.isEmpty() ||
                        book.title.lowercase().contains(query) ||
                        book.author.lowercase().contains(query) ||
                        book.genre.lowercase().contains(query) ||
                        book.adaptationDetails.lowercase().contains(query)
                    val matchesStatus = filter.statusFilter == null || book.readingStatusEnum() == filter.statusFilter
                    val matchesAdapted = !filter.adaptedOnly || book.hasScreenAdaptation()
                    matchesQuery && matchesStatus && matchesAdapted
                }
                val sorted = when (filter.sortOption) {
                    BookSortOption.RECENTLY_UPDATED -> filtered.sortedByDescending {
                        it.updatedAt ?: it.createdAt ?: Timestamp(0, 0)
                    }
                    BookSortOption.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
                    BookSortOption.HIGHEST_RATED -> filtered.sortedWith(
                        compareByDescending<Book> { it.rating }.thenBy { it.title.lowercase() }
                    )
                    BookSortOption.MOST_READ -> filtered.sortedWith(
                        compareByDescending<Book> { it.timesRead }.thenByDescending { it.rating }
                    )
                    BookSortOption.PROGRESS_DESC -> filtered.sortedByDescending { it.progressFraction() }
                }
                UiState.Success(sorted)
            }
            else -> state
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _adaptationLookupLoading = MutableStateFlow(false)
    val adaptationLookupLoading: StateFlow<Boolean> = _adaptationLookupLoading.asStateFlow()

    private val _barcodeLookupLoading = MutableStateFlow(false)
    val barcodeLookupLoading: StateFlow<Boolean> = _barcodeLookupLoading.asStateFlow()

    private val _barcodeLookupError = MutableStateFlow<String?>(null)
    val barcodeLookupError: StateFlow<String?> = _barcodeLookupError.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeUserProfile(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(LIB_VM_TAG, "Error observing profile", firestoreError ?: error)
                }
                .collect { profile ->
                    if (profile != null) {
                        themePreferences.saveTheme(profile.resolvedTheme())
                    }
                }
        }
    }

    fun ensureProfileSynced(currentTheme: BiblioDesignTheme) {
        viewModelScope.launch {
            repository.ensureUserProfile(currentTheme)
        }
    }

    fun selectTheme(theme: BiblioDesignTheme) {
        viewModelScope.launch {
            themePreferences.saveTheme(theme)
            val result = repository.updateDesignTheme(theme)
            if (result.isFailure) {
                _statusMessage.value = "Theme applied locally; cloud sync pending."
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(searchQuery = query)
    }

    fun updateStatusFilter(status: ReadingStatus?) {
        _filterState.value = _filterState.value.copy(statusFilter = status)
    }

    fun toggleAdaptedOnly() {
        _filterState.value = _filterState.value.copy(adaptedOnly = !_filterState.value.adaptedOnly)
    }

    fun updateSortOption(option: BookSortOption) {
        _filterState.value = _filterState.value.copy(sortOption = option)
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun saveBook(book: Book, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val result = if (book.id.isBlank()) {
                repository.addBook(book).map { Unit }
            } else {
                repository.updateBook(book)
            }
            result.onSuccess {
                _statusMessage.value = if (book.id.isBlank()) {
                    "\"${book.title.trim()}\" added to your archive."
                } else {
                    "Updated \"${book.title.trim()}\"."
                }
                onSaved()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not save book."
            }
        }
    }

    fun updateBookRating(book: Book, newRating: Int) {
        viewModelScope.launch {
            repository.updateRating(book.id, newRating).onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not update rating."
            }
        }
    }

    fun updateBookProgress(book: Book, newPage: Int) {
        viewModelScope.launch {
            val clampedPage = newPage.coerceIn(0, book.totalPages)
            val wasCompleted = book.readingStatusEnum() == ReadingStatus.COMPLETED
            val newStatus = when {
                clampedPage >= book.totalPages -> ReadingStatus.COMPLETED
                clampedPage > 0 -> ReadingStatus.READING
                else -> ReadingStatus.WANT_TO_READ
            }
            val newTimesRead = if (!wasCompleted && newStatus == ReadingStatus.COMPLETED && book.timesRead == 0) {
                1
            } else {
                book.timesRead
            }
            repository.updateProgress(
                bookId = book.id,
                currentPage = clampedPage,
                totalPages = book.totalPages,
                status = newStatus,
                timesRead = newTimesRead
            ).onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not update progress."
            }
        }
    }

    fun adjustTimesRead(book: Book, delta: Int, resetPagesForReread: Boolean = false) {
        viewModelScope.launch {
            val nextTimes = (book.timesRead + delta).coerceIn(0, 999)
            val nextPage = if (resetPagesForReread) 0 else book.currentPage
            val nextStatus = when {
                resetPagesForReread -> ReadingStatus.READING
                nextTimes > 0 && book.readingStatusEnum() == ReadingStatus.WANT_TO_READ -> ReadingStatus.COMPLETED
                else -> book.readingStatusEnum()
            }
            repository.updateProgress(
                bookId = book.id,
                currentPage = nextPage,
                totalPages = book.totalPages,
                status = nextStatus,
                timesRead = nextTimes
            ).onSuccess {
                if (delta > 0) {
                    _statusMessage.value = "Logged read #${nextTimes} for \"${book.title}\"."
                }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not update read count."
            }
        }
    }

    fun verifyBookAdaptationWithAi(book: Book) {
        viewModelScope.launch {
            _adaptationLookupLoading.value = true
            val aiResult = aiRepository.checkAdaptation(book.title, book.author)
            _adaptationLookupLoading.value = false
            aiResult.onSuccess { check ->
                repository.updateAdaptation(book.id, check.adaptationType, check.adaptationDetails)
                    .onSuccess {
                        _statusMessage.value = "Adaptation status updated: ${check.adaptationType.label}"
                    }
                    .onFailure { err ->
                        _statusMessage.value = err.localizedMessage ?: "Could not save adaptation status."
                    }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "AI adaptation check failed."
            }
        }
    }

    fun lookupAdaptationForEditor(
        title: String,
        author: String,
        onResult: (AdaptationCheckResult) -> Unit
    ) {
        viewModelScope.launch {
            _adaptationLookupLoading.value = true
            val aiResult = aiRepository.checkAdaptation(title, author)
            _adaptationLookupLoading.value = false
            aiResult.onSuccess { check ->
                onResult(check)
                _statusMessage.value = "AI detected: ${check.adaptationType.label}"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "AI adaptation check failed."
            }
        }
    }

    fun clearBarcodeLookupError() {
        _barcodeLookupError.value = null
    }

    fun lookupBookByBarcode(
        rawBarcode: String,
        baseBook: Book? = null,
        onPopulated: (Book) -> Unit
    ) {
        viewModelScope.launch {
            _barcodeLookupLoading.value = true
            _barcodeLookupError.value = null
            val lookupResult = bookLookupRepository.lookupByBarcode(rawBarcode)
            lookupResult.onSuccess { found ->
                val adaptationCheck = if (found.title.isNotBlank()) {
                    aiRepository.checkAdaptation(found.title, found.author).getOrNull()
                } else {
                    null
                }
                val populated = (baseBook ?: Book()).copy(
                    title = found.title,
                    author = found.author.ifBlank { baseBook?.author.orEmpty() },
                    genre = found.genre.ifBlank { baseBook?.genre.orEmpty() },
                    publicationYear = if (found.publicationYear > 0) found.publicationYear else (baseBook?.publicationYear ?: 0),
                    totalPages = if (found.totalPages > 0) found.totalPages else (baseBook?.totalPages ?: 320),
                    adaptationType = adaptationCheck?.adaptationType?.name
                        ?: baseBook?.adaptationType
                        ?: AdaptationType.NONE.name,
                    adaptationDetails = adaptationCheck?.adaptationDetails?.ifBlank { baseBook?.adaptationDetails.orEmpty() }
                        ?: baseBook?.adaptationDetails.orEmpty(),
                    notes = baseBook?.notes?.ifBlank { found.notes } ?: found.notes
                )
                _barcodeLookupLoading.value = false
                _statusMessage.value = "Loaded \"${found.title}\" (${found.source})."
                onPopulated(populated)
            }.onFailure { err ->
                _barcodeLookupLoading.value = false
                _barcodeLookupError.value = err.localizedMessage ?: "Could not find book for barcode $rawBarcode."
            }
        }
    }

    fun deleteBook(book: Book, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteBook(book.id).onSuccess {
                _statusMessage.value = "Removed \"${book.title}\" from your library."
                onDeleted()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not delete book."
            }
        }
    }
}
