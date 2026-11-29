package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Book
import com.example.data.BookSortOption
import com.example.data.ReadingStatus
import com.example.data.UiState
import com.example.ui.components.AdaptationBadge
import com.example.ui.components.BiblioPrimaryButton
import com.example.ui.components.BiblioSurfaceCard
import com.example.ui.components.ReadingProgressBar
import com.example.ui.components.StarRatingRow
import com.example.ui.theme.LocalBiblioThemeSpec
import com.example.viewmodel.LibraryFilterState

@Composable
fun LibraryScreen(
    allBooksState: UiState<List<Book>>,
    filteredBooksState: UiState<List<Book>>,
    filterState: LibraryFilterState,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (ReadingStatus?) -> Unit,
    onToggleAdaptedOnly: () -> Unit,
    onSortChange: (BookSortOption) -> Unit,
    onBookClick: (Book) -> Unit,
    onQuickReread: (Book) -> Unit,
    onAddBookClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = LocalBiblioThemeSpec.current
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val allBooks = (allBooksState as? UiState.Success)?.data.orEmpty()
    val totalVolumes = allBooks.size
    val completedCount = allBooks.count { it.readingStatusEnum() == ReadingStatus.COMPLETED }
    val totalReads = allBooks.sumOf { it.timesRead }
    val adaptedCount = allBooks.count { it.hasScreenAdaptation() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Telemetry stat strip
            item(key = "telemetry_strip") {
                BiblioSurfaceCard(
                    contentPadding = PaddingValues(14.dp),
                    highlightAccent = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TelemetryCell(
                            label = stringResource(R.string.library_stat_books),
                            value = totalVolumes.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryCell(
                            label = stringResource(R.string.library_stat_finished),
                            value = completedCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryCell(
                            label = stringResource(R.string.library_stat_rereads),
                            value = totalReads.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryCell(
                            label = stringResource(R.string.library_stat_adapted),
                            value = adaptedCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Search + Sort row
            item(key = "search_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = filterState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(stringResource(R.string.library_search_hint)) },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = "Search library")
                        },
                        trailingIcon = {
                            if (filterState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.testTag("clear_search_button")
                                ) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(spec.buttonCornerRadius),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("library_search_input")
                    )

                    Box {
                        IconButton(
                            onClick = { sortMenuExpanded = true },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(spec.buttonCornerRadius))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(spec.borderWidth, spec.borderColor, RoundedCornerShape(spec.buttonCornerRadius))
                                .testTag("sort_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Sort,
                                contentDescription = "Sort books",
                                tint = spec.cyanAccent
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            BookSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            fontWeight = if (option == filterState.sortOption) FontWeight.Bold else FontWeight.Normal,
                                            color = if (option == filterState.sortOption) spec.cyanAccent else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        onSortChange(option)
                                        sortMenuExpanded = false
                                    },
                                    modifier = Modifier.testTag("sort_option_${option.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Filter Chips row
            item(key = "filter_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterState.statusFilter == null,
                        onClick = { onStatusFilterChange(null) },
                        label = { Text(stringResource(R.string.library_filter_all)) },
                        modifier = Modifier.testTag("filter_all_chip")
                    )
                    ReadingStatus.entries.forEach { status ->
                        FilterChip(
                            selected = filterState.statusFilter == status,
                            onClick = {
                                onStatusFilterChange(if (filterState.statusFilter == status) null else status)
                            },
                            label = { Text(status.label) },
                            modifier = Modifier.testTag("filter_status_${status.name.lowercase()}")
                        )
                    }
                    FilterChip(
                        selected = filterState.adaptedOnly,
                        onClick = onToggleAdaptedOnly,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Movie,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(stringResource(R.string.library_filter_adapted)) },
                        modifier = Modifier.testTag("filter_adapted_only_chip")
                    )
                }
            }

            // Book Catalog List
            when (filteredBooksState) {
                is UiState.Loading, UiState.Idle -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = spec.cyanAccent)
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "error") {
                        BiblioSurfaceCard(contentPadding = PaddingValues(20.dp)) {
                            Text(
                                text = "Could not load library",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = filteredBooksState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (filteredBooksState.data.isEmpty()) {
                        item(key = "empty_state") {
                            EmptyLibraryCard(
                                isFiltered = totalVolumes > 0,
                                onAddBookClick = onAddBookClick
                            )
                        }
                    } else {
                        items(filteredBooksState.data, key = { it.id }) { book ->
                            BookCatalogCard(
                                book = book,
                                onClick = { onBookClick(book) },
                                onQuickReread = { onQuickReread(book) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val spec = LocalBiblioThemeSpec.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontFamily = spec.monoFont,
            color = spec.cyanAccent,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BookCatalogCard(
    book: Book,
    onClick: () -> Unit,
    onQuickReread: () -> Unit
) {
    val spec = LocalBiblioThemeSpec.current
    val status = book.readingStatusEnum()
    val adaptation = book.adaptationTypeEnum()

    BiblioSurfaceCard(
        onClick = onClick,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.testTag("book_card_${book.id}")
    ) {
        // Top line: Status badge + Adaptation badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = buildString {
                    append(status.label.uppercase())
                    if (book.genre.isNotBlank()) {
                        append("  •  ")
                        append(book.genre.uppercase())
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = spec.cyanAccent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            AdaptationBadge(adaptationType = adaptation)
        }

        Spacer(Modifier.height(8.dp))

        // Title & Author
        Text(
            text = book.title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = buildString {
                append(book.author)
                if (book.publicationYear > 0) {
                    append(" (${book.publicationYear})")
                }
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(12.dp))

        // Reading progress bar
        ReadingProgressBar(
            currentPage = book.currentPage,
            totalPages = book.totalPages
        )

        Spacer(Modifier.height(12.dp))

        // Bottom metadata row: Rating (1-5) + Times Read + Quick +1 Reread
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StarRatingRow(rating = book.rating, starSize = 18.dp)
                Text(
                    text = if (book.rating > 0) "${book.rating}/5" else "Unrated",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = spec.monoFont,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Repeat,
                    contentDescription = "Times read",
                    tint = spec.cyanAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${book.timesRead}x read",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = spec.monoFont,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = onQuickReread,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("quick_reread_${book.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Increment times read for ${book.title}",
                        tint = spec.cyanAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    isFiltered: Boolean,
    onAddBookClick: () -> Unit
) {
    val spec = LocalBiblioThemeSpec.current
    BiblioSurfaceCard(
        contentPadding = PaddingValues(20.dp),
        highlightAccent = true
    ) {
        if (!isFiltered) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_shelf),
                contentDescription = stringResource(R.string.library_empty_title),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(spec.cardCornerRadius))
            )
            Spacer(Modifier.height(16.dp))
        }
        Text(
            text = if (isFiltered) "No matching books" else stringResource(R.string.library_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (isFiltered) {
                "Try clearing your search or status/adaptation filter to see all cataloged volumes."
            } else {
                stringResource(R.string.library_empty_subtitle)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!isFiltered) {
            Spacer(Modifier.height(16.dp))
            BiblioPrimaryButton(
                text = stringResource(R.string.library_add_book),
                onClick = onAddBookClick,
                leadingIcon = {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier.testTag("empty_add_book_button")
            )
        }
    }
}
