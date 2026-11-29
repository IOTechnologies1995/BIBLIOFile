package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Book
import com.example.ui.components.AdaptationBadge
import com.example.ui.components.BiblioPrimaryButton
import com.example.ui.components.BiblioSecondaryButton
import com.example.ui.components.BiblioSurfaceCard
import com.example.ui.components.ReadingProgressBar
import com.example.ui.components.StarRatingRow
import com.example.ui.theme.LocalBiblioThemeSpec

@Composable
fun BookDetailScreen(
    book: Book,
    isCheckingAdaptation: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onUpdateProgress: (Int) -> Unit,
    onUpdateRating: (Int) -> Unit,
    onAdjustTimesRead: (delta: Int, resetPages: Boolean) -> Unit,
    onVerifyAdaptationAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val spec = LocalBiblioThemeSpec.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var customPageText by remember(book.currentPage) { mutableStateOf(book.currentPage.toString()) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.detail_delete_confirm_title)) },
            text = { Text(stringResource(R.string.detail_delete_confirm_body, book.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                    modifier = Modifier.testTag("confirm_delete_book_button")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.editor_cancel))
                }
            }
        )
    }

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
            // Top action bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.detail_back)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("detail_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.detail_edit),
                            tint = spec.cyanAccent
                        )
                    }
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.testTag("detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.detail_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Dossier Header Card
            BiblioSurfaceCard(
                contentPadding = PaddingValues(18.dp),
                highlightAccent = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = book.readingStatusEnum().label.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = spec.cyanAccent,
                        fontWeight = FontWeight.Bold
                    )
                    AdaptationBadge(adaptationType = book.adaptationTypeEnum())
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append("by ${book.author}")
                        if (book.publicationYear > 0) append("  •  ${book.publicationYear}")
                        if (book.genre.isNotBlank()) append("  •  ${book.genre}")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Reading Progress Card
            BiblioSurfaceCard(contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = stringResource(R.string.detail_progress_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                ReadingProgressBar(
                    currentPage = book.currentPage,
                    totalPages = book.totalPages
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BiblioSecondaryButton(
                        text = "-10p",
                        onClick = { onUpdateProgress((book.currentPage - 10).coerceAtLeast(0)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("progress_minus_10")
                    )
                    BiblioSecondaryButton(
                        text = "+10p",
                        onClick = { onUpdateProgress((book.currentPage + 10).coerceAtMost(book.totalPages)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("progress_plus_10")
                    )
                    BiblioSecondaryButton(
                        text = "+25p",
                        onClick = { onUpdateProgress((book.currentPage + 25).coerceAtMost(book.totalPages)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("progress_plus_25")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customPageText,
                        onValueChange = { input ->
                            customPageText = input.filter { it.isDigit() }.take(5)
                        },
                        label = { Text("Set Page (0–${book.totalPages})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(spec.buttonCornerRadius),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_page_input")
                    )
                    BiblioPrimaryButton(
                        text = "Update",
                        onClick = {
                            val parsed = customPageText.toIntOrNull() ?: book.currentPage
                            onUpdateProgress(parsed.coerceIn(0, book.totalPages))
                        },
                        modifier = Modifier
                            .width(116.dp)
                            .testTag("apply_page_button")
                    )
                }
                if (book.currentPage < book.totalPages) {
                    Spacer(Modifier.height(10.dp))
                    BiblioSecondaryButton(
                        text = "Mark Completed (${book.totalPages}p)",
                        onClick = { onUpdateProgress(book.totalPages) },
                        leadingIcon = {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mark_completed_button")
                    )
                }
            }

            // 1–5 Star Rating Card
            BiblioSurfaceCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.detail_rating_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (book.rating > 0) "${book.rating} / 5" else "Unrated",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = spec.monoFont,
                        color = spec.cyanAccent
                    )
                }
                Spacer(Modifier.height(8.dp))
                StarRatingRow(
                    rating = book.rating,
                    onRate = onUpdateRating,
                    starSize = 30.dp
                )
            }

            // Reread Counter Card
            BiblioSurfaceCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Repeat,
                            contentDescription = null,
                            tint = spec.cyanAccent
                        )
                        Text(
                            text = stringResource(R.string.detail_reread_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onAdjustTimesRead(-1, false) },
                            enabled = book.timesRead > 0,
                            modifier = Modifier.testTag("reread_decrement_button")
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "Decrease times read")
                        }
                        Text(
                            text = book.timesRead.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontFamily = spec.monoFont,
                            color = spec.cyanAccent,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(
                            onClick = { onAdjustTimesRead(1, false) },
                            modifier = Modifier.testTag("reread_increment_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Increase times read")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                BiblioSecondaryButton(
                    text = "Start Fresh Reread (+1 Read & Reset Page)",
                    onClick = { onAdjustTimesRead(1, true) },
                    leadingIcon = {
                        Icon(Icons.Filled.Repeat, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("start_fresh_reread_button")
                )
            }

            // Film & TV Adaptation Dossier Card
            BiblioSurfaceCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.detail_adaptation_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    AdaptationBadge(adaptationType = book.adaptationTypeEnum())
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = book.adaptationDetails.ifBlank {
                        if (book.hasScreenAdaptation()) {
                            "Marked as ${book.adaptationTypeEnum().label}. Tap below to fetch details with AI."
                        } else {
                            "No film or TV adaptation recorded yet. Tap below to verify with Gemini AI."
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                BiblioPrimaryButton(
                    text = if (isCheckingAdaptation) "Checking Screen Adaptations..." else stringResource(R.string.detail_verify_adaptation_ai),
                    enabled = !isCheckingAdaptation,
                    onClick = onVerifyAdaptationAi,
                    leadingIcon = {
                        if (isCheckingAdaptation) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    },
                    modifier = Modifier.testTag("verify_adaptation_ai_button")
                )
            }

            // Archival Notes
            if (book.notes.isNotBlank()) {
                BiblioSurfaceCard(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = stringResource(R.string.detail_notes_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = book.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
