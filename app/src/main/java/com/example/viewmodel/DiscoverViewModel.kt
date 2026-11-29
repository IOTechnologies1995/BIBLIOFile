package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiBookRepository
import com.example.data.Book
import com.example.data.BookRecommendation
import com.example.data.LibraryRepository
import com.example.data.ReadingStatus
import com.example.data.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DiscoverViewModel(
    private val aiRepository: AiBookRepository,
    private val libraryRepository: LibraryRepository
) : ViewModel() {

    private val _recommendationsState = MutableStateFlow<UiState<List<BookRecommendation>>>(UiState.Idle)
    val recommendationsState: StateFlow<UiState<List<BookRecommendation>>> = _recommendationsState.asStateFlow()

    private val _moodPrompt = MutableStateFlow("")
    val moodPrompt: StateFlow<String> = _moodPrompt.asStateFlow()

    private val _addedTitles = MutableStateFlow<Set<String>>(emptySet())
    val addedTitles: StateFlow<Set<String>> = _addedTitles.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun updateMoodPrompt(prompt: String) {
        _moodPrompt.value = prompt
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun generateRecommendations(currentLibrary: List<Book>, overridePrompt: String? = null) {
        val activePrompt = overridePrompt ?: _moodPrompt.value
        if (overridePrompt != null) {
            _moodPrompt.value = overridePrompt
        }
        viewModelScope.launch {
            _recommendationsState.value = UiState.Loading
            val result = aiRepository.generateRecommendations(currentLibrary, activePrompt)
            result.onSuccess { list ->
                _recommendationsState.value = UiState.Success(list)
            }.onFailure { err ->
                _recommendationsState.value = UiState.Error(
                    err.localizedMessage ?: "Failed to generate recommendations. Please check your connection and try again."
                )
            }
        }
    }

    fun addRecommendationToLibrary(rec: BookRecommendation) {
        viewModelScope.launch {
            val newBook = Book(
                title = rec.title,
                author = rec.author,
                genre = rec.genre,
                publicationYear = rec.publicationYear,
                totalPages = rec.estimatedPages.coerceIn(1, 20000),
                currentPage = 0,
                status = ReadingStatus.WANT_TO_READ.name,
                rating = 0,
                timesRead = 0,
                adaptationType = rec.adaptationType.name,
                adaptationDetails = rec.adaptationDetails,
                notes = "Recommended by BIBLIOFile AI: ${rec.matchReason}".take(2000)
            )
            libraryRepository.addBook(newBook).onSuccess {
                _addedTitles.value = _addedTitles.value + rec.title.lowercase()
                _feedbackMessage.value = "Added \"${rec.title}\" to Want to Read."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not add book to library."
            }
        }
    }
}
