package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdaptationCheckResult
import com.example.data.AdaptationType
import com.example.data.Book
import com.example.data.ReadingStatus
import com.example.ui.components.BiblioPrimaryButton
import com.example.ui.components.BiblioSecondaryButton
import com.example.ui.components.BiblioSurfaceCard
import com.example.ui.components.StarRatingRow
import com.example.ui.theme.LocalBiblioThemeSpec

@Composable
fun BookEditorScreen(
    existingBook: Book?,
    prefilledDraft: Book? = null,
    isCheckingAdaptation: Boolean,
    onScanBarcodeClick: () -> Unit,
    onLookupAdaptation: (title: String, author: String, onResult: (AdaptationCheckResult) -> Unit) -> Unit,
    onSave: (Book) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onCancel)

    val spec = LocalBiblioThemeSpec.current
    val initialSource = prefilledDraft ?: existingBook
    val stateKey = Pair(existingBook?.id, prefilledDraft)

    var title by remember(stateKey) { mutableStateOf(initialSource?.title.orEmpty()) }
    var author by remember(stateKey) { mutableStateOf(initialSource?.author.orEmpty()) }
    var genre by remember(stateKey) { mutableStateOf(initialSource?.genre.orEmpty()) }
    var yearText by remember(stateKey) {
        mutableStateOf(if ((initialSource?.publicationYear ?: 0) > 0) initialSource?.publicationYear.toString() else "")
    }
    var totalPagesText by remember(stateKey) {
        mutableStateOf((initialSource?.totalPages ?: 320).toString())
    }
    var currentPageText by remember(stateKey) {
        mutableStateOf((initialSource?.currentPage ?: 0).toString())
    }
    var status by remember(stateKey) {
        mutableStateOf(initialSource?.readingStatusEnum() ?: ReadingStatus.WANT_TO_READ)
    }
    var rating by remember(stateKey) { mutableIntStateOf(initialSource?.rating ?: 0) }
    var timesReadText by remember(stateKey) {
        mutableStateOf((initialSource?.timesRead ?: 0).toString())
    }
    var adaptationType by remember(stateKey) {
        mutableStateOf(initialSource?.adaptationTypeEnum() ?: AdaptationType.NONE)
    }
    var adaptationDetails by remember(stateKey) {
        mutableStateOf(initialSource?.adaptationDetails.orEmpty())
    }
    var notes by remember(stateKey) { mutableStateOf(initialSource?.notes.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val fieldShape = RoundedCornerShape(spec.buttonCornerRadius)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("editor_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.editor_cancel)
                    )
                }
                Text(
                    text = if (existingBook == null) {
                        stringResource(R.string.editor_new_title)
                    } else {
                        stringResource(R.string.editor_edit_title)
                    },
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Quick UPC / ISBN Barcode Auto-Populate Card
            BiblioSurfaceCard(
                contentPadding = PaddingValues(14.dp),
                highlightAccent = true
            ) {
                BiblioPrimaryButton(
                    text = stringResource(R.string.scanner_scan_button),
                    onClick = onScanBarcodeClick,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("editor_scan_upc_button")
                )
            }

            // Core Bibliographic Fields
            BiblioSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                Text(text = "Book Details", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(200); validationError = null },
                    label = { Text("Book Title *") },
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_title_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it.take(150); validationError = null },
                    label = { Text("Author *") },
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_author_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = genre,
                        onValueChange = { genre = it.take(80) },
                        label = { Text("Genre") },
                        singleLine = true,
                        shape = fieldShape,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("editor_genre_input")
                    )
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Year") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = fieldShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_year_input")
                    )
                }
            }

            // Progress, Status, Rating & Rereads
            BiblioSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                Text(text = "Progress, Rating & Reads", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReadingStatus.entries.forEach { option ->
                        FilterChip(
                            selected = status == option,
                            onClick = {
                                status = option
                                if (option == ReadingStatus.COMPLETED) {
                                    currentPageText = totalPagesText
                                    if ((timesReadText.toIntOrNull() ?: 0) == 0) {
                                        timesReadText = "1"
                                    }
                                }
                            },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("editor_status_${option.name.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = currentPageText,
                        onValueChange = { currentPageText = it.filter(Char::isDigit).take(5) },
                        label = { Text("Current Page") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = fieldShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_current_page_input")
                    )
                    OutlinedTextField(
                        value = totalPagesText,
                        onValueChange = { totalPagesText = it.filter(Char::isDigit).take(5) },
                        label = { Text("Total Pages") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = fieldShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_total_pages_input")
                    )
                    OutlinedTextField(
                        value = timesReadText,
                        onValueChange = { timesReadText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Times Read") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = fieldShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_times_read_input")
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Rating: ${if (rating > 0) "$rating / 5 Stars" else "Unrated"}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StarRatingRow(
                    rating = rating,
                    onRate = { rating = it },
                    starSize = 28.dp
                )
            }

            // Film / TV Adaptation Section
            BiblioSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                Text(text = stringResource(R.string.detail_adaptation_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdaptationType.entries.forEach { option ->
                        FilterChip(
                            selected = adaptationType == option,
                            onClick = { adaptationType = option },
                            label = { Text(option.shortBadge) },
                            modifier = Modifier.testTag("editor_adaptation_${option.name.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = adaptationDetails,
                    onValueChange = { adaptationDetails = it.take(400) },
                    label = { Text("Adaptation Title, Year & Notes") },
                    minLines = 2,
                    maxLines = 3,
                    shape = fieldShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_adaptation_details_input")
                )
                Spacer(Modifier.height(10.dp))
                BiblioSecondaryButton(
                    text = if (isCheckingAdaptation) "Checking with AI..." else "Auto-Detect Adaptation with AI",
                    enabled = !isCheckingAdaptation && title.isNotBlank(),
                    onClick = {
                        onLookupAdaptation(title, author) { res ->
                            adaptationType = res.adaptationType
                            adaptationDetails = res.adaptationDetails
                        }
                    },
                    leadingIcon = {
                        if (isCheckingAdaptation) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_ai_adaptation_button")
                )
            }

            // Notes
            BiblioSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(2000) },
                    label = { Text(stringResource(R.string.detail_notes_title)) },
                    minLines = 3,
                    maxLines = 5,
                    shape = fieldShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_notes_input")
                )
            }

            // Save button
            BiblioPrimaryButton(
                text = stringResource(R.string.editor_save),
                onClick = {
                    val trimmedTitle = title.trim()
                    val trimmedAuthor = author.trim()
                    if (trimmedTitle.isEmpty()) {
                        validationError = "Please enter a book title."
                        return@BiblioPrimaryButton
                    }
                    if (trimmedAuthor.isEmpty()) {
                        validationError = "Please enter the author's name."
                        return@BiblioPrimaryButton
                    }
                    val total = (totalPagesText.toIntOrNull() ?: 320).coerceIn(1, 20000)
                    val current = (currentPageText.toIntOrNull() ?: 0).coerceIn(0, total)
                    val year = (yearText.toIntOrNull() ?: 0).coerceIn(0, 2100)
                    val reads = (timesReadText.toIntOrNull() ?: 0).coerceIn(0, 999)

                    val saved = Book(
                        id = existingBook?.id.orEmpty(),
                        userId = existingBook?.userId.orEmpty(),
                        title = trimmedTitle,
                        author = trimmedAuthor,
                        genre = genre.trim(),
                        publicationYear = year,
                        totalPages = total,
                        currentPage = current,
                        status = status.name,
                        rating = rating.coerceIn(0, 5),
                        timesRead = reads,
                        adaptationType = adaptationType.name,
                        adaptationDetails = adaptationDetails.trim(),
                        notes = notes.trim(),
                        createdAt = existingBook?.createdAt,
                        updatedAt = existingBook?.updatedAt
                    )
                    onSave(saved)
                },
                leadingIcon = {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier.testTag("editor_save_button")
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}
