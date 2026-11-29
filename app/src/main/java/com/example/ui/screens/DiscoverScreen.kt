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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Book
import com.example.data.BookRecommendation
import com.example.data.UiState
import com.example.ui.components.AdaptationBadge
import com.example.ui.components.BiblioPrimaryButton
import com.example.ui.components.BiblioSecondaryButton
import com.example.ui.components.BiblioSurfaceCard
import com.example.ui.theme.LocalBiblioThemeSpec

private val MOOD_PRESETS = listOf(
    "Similar to my 5★ favorites",
    "Books with acclaimed Film/TV adaptations",
    "Hidden gems under 300 pages",
    "High-rereadability modern classics",
    "Mind-bending sci-fi & thrillers"
)

@Composable
fun DiscoverScreen(
    libraryBooks: List<Book>,
    moodPrompt: String,
    recommendationsState: UiState<List<BookRecommendation>>,
    addedTitles: Set<String>,
    onMoodPromptChange: (String) -> Unit,
    onGenerateClick: (String?) -> Unit,
    onAddRecommendation: (BookRecommendation) -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = LocalBiblioThemeSpec.current
    val existingTitlesLower = libraryBooks.map { it.title.trim().lowercase() }.toSet()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // AI Curator Header Banner
            item(key = "discover_banner") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(spec.cardCornerRadius))
                        .border(spec.borderWidth, spec.borderColor, RoundedCornerShape(spec.cardCornerRadius))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_biblio_hero),
                        contentDescription = stringResource(R.string.discover_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = spec.cyanAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(R.string.discover_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = if (libraryBooks.isEmpty()) {
                                "Generate starter picks or catalog books first to personalize results."
                            } else {
                                "Personalizing from ${libraryBooks.size} cataloged volume(s) & ratings."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Prompt & Mood Presets Card
            item(key = "discover_controls") {
                BiblioSurfaceCard(contentPadding = PaddingValues(16.dp), highlightAccent = true) {
                    Text(
                        text = "Curate Your Next Reads",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MOOD_PRESETS.forEachIndexed { idx, preset ->
                            FilterChip(
                                selected = moodPrompt == preset,
                                onClick = { onMoodPromptChange(preset) },
                                label = { Text(preset) },
                                modifier = Modifier.testTag("mood_preset_$idx")
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = moodPrompt,
                        onValueChange = { onMoodPromptChange(it.take(300)) },
                        placeholder = { Text(stringResource(R.string.discover_prompt_hint)) },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(spec.buttonCornerRadius),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discover_prompt_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    val isLoading = recommendationsState is UiState.Loading
                    BiblioPrimaryButton(
                        text = if (isLoading) {
                            stringResource(R.string.discover_generating)
                        } else {
                            stringResource(R.string.discover_generate)
                        },
                        enabled = !isLoading,
                        onClick = { onGenerateClick(null) },
                        leadingIcon = {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        },
                        modifier = Modifier.testTag("generate_recommendations_button")
                    )
                }
            }

            // Results Area
            when (recommendationsState) {
                UiState.Idle -> {
                    item(key = "idle_tip") {
                        BiblioSurfaceCard(contentPadding = PaddingValues(18.dp)) {
                            Text(
                                text = "How BIBLIOFile Curates",
                                style = MaterialTheme.typography.titleMedium,
                                color = spec.cyanAccent
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Gemini analyzes your 1–5 star ratings, reread frequency, genres, and optional mood prompt to recommend 5 books you don't own yet—complete with film and TV adaptation status.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                UiState.Loading -> {
                    item(key = "loading_recs") {
                        BiblioSurfaceCard(contentPadding = PaddingValues(28.dp)) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = spec.cyanAccent)
                                Text(
                                    text = stringResource(R.string.discover_generating),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "error_recs") {
                        BiblioSurfaceCard(contentPadding = PaddingValues(18.dp)) {
                            Text(
                                text = "Recommendation Error",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = recommendationsState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            BiblioSecondaryButton(
                                text = "Retry",
                                onClick = { onGenerateClick(null) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("retry_recommendations_button")
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    items(recommendationsState.data, key = { "${it.title}_${it.author}" }) { rec ->
                        val lower = rec.title.trim().lowercase()
                        val alreadyInLibrary = lower in existingTitlesLower || lower in addedTitles
                        RecommendationCard(
                            rec = rec,
                            alreadyInLibrary = alreadyInLibrary,
                            onAddClick = { onAddRecommendation(rec) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendationCard(
    rec: BookRecommendation,
    alreadyInLibrary: Boolean,
    onAddClick: () -> Unit
) {
    val spec = LocalBiblioThemeSpec.current
    BiblioSurfaceCard(
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.testTag("recommendation_card_${rec.title.lowercase().replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = buildString {
                    append(rec.genre.uppercase())
                    if (rec.publicationYear > 0) append("  •  ${rec.publicationYear}")
                    append("  •  ~${rec.estimatedPages}p")
                },
                style = MaterialTheme.typography.labelSmall,
                fontFamily = spec.monoFont,
                color = spec.cyanAccent,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            AdaptationBadge(adaptationType = rec.adaptationType)
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = rec.title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "by ${rec.author}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(10.dp))
        Text(
            text = rec.matchReason,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (rec.adaptationDetails.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Screen Adaptation: ${rec.adaptationDetails}",
                style = MaterialTheme.typography.bodySmall,
                color = spec.cyanAccent,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(Modifier.height(12.dp))
        if (alreadyInLibrary) {
            BiblioSecondaryButton(
                text = stringResource(R.string.discover_added),
                onClick = {},
                enabled = false,
                leadingIcon = {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            BiblioPrimaryButton(
                text = stringResource(R.string.discover_add_to_library),
                onClick = onAddClick,
                leadingIcon = {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier.testTag("add_rec_button_${rec.title.lowercase().replace(" ", "_")}")
            )
        }
    }
}
