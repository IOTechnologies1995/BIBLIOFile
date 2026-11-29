package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BiblioDesignTheme
import com.example.data.Book
import com.example.ui.components.BiblioSecondaryButton
import com.example.ui.components.BiblioSurfaceCard
import com.example.ui.components.ThemePreviewThumbnail
import com.example.ui.theme.LocalBiblioThemeSpec
import java.util.Locale

@Composable
fun ThemesProfileScreen(
    selectedTheme: BiblioDesignTheme,
    books: List<Book>,
    userName: String,
    userEmail: String,
    onSelectTheme: (BiblioDesignTheme) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = LocalBiblioThemeSpec.current
    val ratedBooks = books.filter { it.rating > 0 }
    val avgRating = if (ratedBooks.isEmpty()) 0.0 else ratedBooks.map { it.rating }.average()
    val totalPagesRead = books.sumOf { it.currentPage }
    val mostReadBook = books.maxByOrNull { it.timesRead }?.takeIf { it.timesRead > 0 }
    val adaptedRatio = if (books.isEmpty()) 0 else (books.count { it.hasScreenAdaptation() } * 100) / books.size

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Design Scheme Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = null,
                    tint = spec.cyanAccent,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.themes_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = stringResource(R.string.themes_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 5 Interactive UI Design Schemes
            BiblioDesignTheme.entries.forEach { theme ->
                val isSelected = selectedTheme == theme
                BiblioSurfaceCard(
                    onClick = { onSelectTheme(theme) },
                    highlightAccent = isSelected,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.testTag("theme_option_${theme.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ThemePreviewThumbnail(
                            theme = theme,
                            isSelected = isSelected
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = theme.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) spec.cyanAccent else MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Active theme",
                                        tint = spec.cyanAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = theme.subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = theme.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Archive Telemetry Summary
            BiblioSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = stringResource(R.string.profile_insights_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = spec.cyanAccent
                )
                Spacer(Modifier.height(10.dp))
                InsightRow("Average Rating", if (ratedBooks.isEmpty()) "—" else String.format(Locale.US, "%.1f / 5.0", avgRating))
                InsightRow("Pages Logged", totalPagesRead.toString())
                InsightRow("Screen-Adapted Library", "$adaptedRatio%")
                InsightRow(
                    "Most Reread Volume",
                    mostReadBook?.let { "${it.title} (${it.timesRead}x)" } ?: "—"
                )
            }

            // Google Account & Sign-Out Card
            BiblioSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = stringResource(R.string.profile_account_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = null,
                        tint = spec.cyanAccent,
                        modifier = Modifier.size(40.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userName.ifBlank { "BIBLIOFile Reader" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (userEmail.isNotBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                BiblioSecondaryButton(
                    text = stringResource(R.string.auth_sign_out),
                    onClick = onSignOut,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                )
            }
        }
    }
}

@Composable
private fun InsightRow(label: String, value: String) {
    val spec = LocalBiblioThemeSpec.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontFamily = spec.monoFont,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}
