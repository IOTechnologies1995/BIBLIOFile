package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AdaptationType
import com.example.data.BiblioDesignTheme
import com.example.ui.theme.LocalBiblioThemeSpec
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite

@Composable
fun BiblioCanvasBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val spec = LocalBiblioThemeSpec.current
    val bg = MaterialTheme.colorScheme.background
    val gridColor = spec.subtleGridColor
    val cyan = spec.cyanAccent

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .drawBehind {
                when (spec.designTheme) {
                    BiblioDesignTheme.CYBER -> {
                        val step = 36.dp.toPx()
                        var x = 0f
                        while (x < size.width) {
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                            x += step
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                            y += step
                        }
                        // Top cyan atmospheric glow
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(cyan.copy(alpha = 0.10f), Color.Transparent),
                                startY = 0f,
                                endY = size.height * 0.30f
                            )
                        )
                    }

                    BiblioDesignTheme.FRUTIGER_AERO -> {
                        // Luminous sky-cyan to ice-white glossy gradient with specular mist orbs
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFC5F2FA),
                                    Color(0xFFEAF7FA),
                                    Color(0xFFF6FBFD)
                                )
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(cyan.copy(alpha = 0.22f), Color.Transparent),
                                center = Offset(size.width * 0.85f, size.height * 0.12f),
                                radius = size.width * 0.65f
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.12f),
                            radius = size.width * 0.65f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(PureWhite.copy(alpha = 0.85f), Color.Transparent),
                                center = Offset(size.width * 0.15f, size.height * 0.35f),
                                radius = size.width * 0.55f
                            ),
                            center = Offset(size.width * 0.15f, size.height * 0.35f),
                            radius = size.width * 0.55f
                        )
                    }

                    BiblioDesignTheme.RETRO -> {
                        // Classic 90s workstation subtle dot matrix
                        val spacing = 14.dp.toPx()
                        var y = spacing
                        while (y < size.height) {
                            var x = spacing
                            while (x < size.width) {
                                drawCircle(gridColor, radius = 1.2f, center = Offset(x, y))
                                x += spacing
                            }
                            y += spacing
                        }
                    }

                    BiblioDesignTheme.MINIMALIST, BiblioDesignTheme.MATERIAL -> Unit
                }
            },
        content = content
    )
}

@Composable
fun BiblioSurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    highlightAccent: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val spec = LocalBiblioThemeSpec.current
    val shape = RoundedCornerShape(spec.cardCornerRadius)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val borderColor = if (highlightAccent) spec.cyanAccent else spec.borderColor
    val borderWidth = if (highlightAccent && spec.borderWidth < 1.5.dp) 1.5.dp else spec.borderWidth

    Box(
        modifier = modifier
            .then(
                if (spec.useHardShadow) {
                    Modifier.padding(end = 4.dp, bottom = 4.dp).drawBehind {
                        drawRect(
                            color = PureBlack,
                            topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                            size = size
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        val cardModifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(surfaceColor)
            .drawBehind {
                if (spec.useGlassSheen) {
                    // Glossy Frutiger Aero top acrylic highlight
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                PureWhite.copy(alpha = 0.92f),
                                spec.cyanAccent.copy(alpha = 0.08f),
                                PureWhite.copy(alpha = 0.65f)
                            )
                        ),
                        cornerRadius = CornerRadius(spec.cardCornerRadius.toPx())
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                PureWhite.copy(alpha = 0.70f),
                                PureWhite.copy(alpha = 0.05f)
                            ),
                            startY = 0f,
                            endY = size.height * 0.42f
                        ),
                        size = Size(size.width, size.height * 0.42f)
                    )
                }
                if (spec.useCyberGrid) {
                    // Sharp HUD corner brackets
                    val bracketLen = 10.dp.toPx()
                    val stroke = 2.dp.toPx()
                    val accent = spec.cyanAccent.copy(alpha = if (highlightAccent) 0.95f else 0.55f)
                    drawLine(accent, Offset(0f, 0f), Offset(bracketLen, 0f), stroke)
                    drawLine(accent, Offset(0f, 0f), Offset(0f, bracketLen), stroke)
                    drawLine(accent, Offset(size.width - bracketLen, size.height), Offset(size.width, size.height), stroke)
                    drawLine(accent, Offset(size.width, size.height - bracketLen), Offset(size.width, size.height), stroke)
                }
            }
            .border(BorderStroke(borderWidth, borderColor), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

        Surface(
            color = Color.Transparent,
            shadowElevation = if (spec.designTheme == BiblioDesignTheme.MATERIAL) 2.dp else 0.dp,
            shape = shape,
            modifier = cardModifier
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun BiblioPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val spec = LocalBiblioThemeSpec.current
    val shape = RoundedCornerShape(spec.buttonCornerRadius)

    Box(
        modifier = modifier.then(
            if (spec.useHardShadow) {
                Modifier.padding(end = 3.dp, bottom = 3.dp).drawBehind {
                    drawRect(
                        color = PureBlack,
                        topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                        size = size
                    )
                }
            } else {
                Modifier
            }
        )
    ) {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            border = if (spec.useHardShadow) BorderStroke(2.dp, PureBlack)
            else if (spec.useGlassSheen) BorderStroke(1.dp, PureWhite.copy(alpha = 0.8f))
            else null,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(8.dp))
            }
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun BiblioSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val spec = LocalBiblioThemeSpec.current
    val shape = RoundedCornerShape(spec.buttonCornerRadius)
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        border = BorderStroke(
            width = if (spec.useHardShadow) 2.dp else 1.dp,
            color = if (spec.useHardShadow) PureBlack else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(6.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun StarRatingRow(
    rating: Int,
    onRate: ((Int) -> Unit)? = null,
    starSize: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val spec = LocalBiblioThemeSpec.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (onRate != null) 0.dp else 2.dp)
    ) {
        for (star in 1..5) {
            val filled = star <= rating
            if (onRate != null) {
                IconButton(
                    onClick = { onRate(if (star == rating) 0 else star) },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("star_rating_$star")
                ) {
                    Icon(
                        imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Rate $star out of 5 stars",
                        tint = if (filled) spec.cyanAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(starSize)
                    )
                }
            } else {
                Icon(
                    imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = if (star == 1) "Rated $rating out of 5 stars" else null,
                    tint = if (filled) spec.cyanAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.size(starSize)
                )
            }
        }
    }
}

@Composable
fun AdaptationBadge(
    adaptationType: AdaptationType,
    modifier: Modifier = Modifier
) {
    val spec = LocalBiblioThemeSpec.current
    val isAdapted = adaptationType != AdaptationType.NONE
    val containerColor = if (isAdapted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (isAdapted) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val icon = when (adaptationType) {
        AdaptationType.FILM -> Icons.Filled.Movie
        AdaptationType.TV -> Icons.Filled.LiveTv
        AdaptationType.BOTH -> Icons.Filled.Theaters
        AdaptationType.NONE -> Icons.Filled.MenuBook
    }
    val shape = RoundedCornerShape(
        when (spec.designTheme) {
            BiblioDesignTheme.RETRO -> 0.dp
            BiblioDesignTheme.CYBER -> 2.dp
            BiblioDesignTheme.MINIMALIST -> 4.dp
            BiblioDesignTheme.MATERIAL -> 8.dp
            BiblioDesignTheme.FRUTIGER_AERO -> 999.dp
        }
    )

    Row(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .border(
                width = if (spec.useHardShadow) 1.5.dp else 0.8.dp,
                color = if (isAdapted) spec.cyanAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = shape
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = adaptationType.label,
            tint = contentColor,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = adaptationType.shortBadge,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun ReadingProgressBar(
    currentPage: Int,
    totalPages: Int,
    modifier: Modifier = Modifier
) {
    val spec = LocalBiblioThemeSpec.current
    val fraction = if (totalPages > 0) (currentPage.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f) else 0f
    val percent = (fraction * 100f).toInt()
    val corner = if (spec.useHardShadow || spec.useCyberGrid) 0.dp else 999.dp

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "p. $currentPage / $totalPages",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = spec.monoFont,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = spec.monoFont,
                color = spec.cyanAccent,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(if (spec.useHardShadow) 10.dp else 7.dp)
                .clip(RoundedCornerShape(corner))
                .then(
                    if (spec.useHardShadow) Modifier.border(1.5.dp, PureBlack) else Modifier
                ),
            color = spec.cyanAccent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
fun ThemePreviewThumbnail(
    theme: BiblioDesignTheme,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val previewSpec = com.example.ui.theme.themeSpecFor(theme)
    val cs = previewSpec.colorScheme
    val shape = RoundedCornerShape(previewSpec.cardCornerRadius)

    Box(
        modifier = modifier
            .size(width = 76.dp, height = 56.dp)
            .clip(shape)
            .background(cs.background)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) previewSpec.cyanAccent else cs.outline,
                shape = shape
            )
            .drawBehind {
                if (previewSpec.useCyberGrid) {
                    drawLine(previewSpec.cyanAccent.copy(alpha = 0.25f), Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), 1f)
                    drawLine(previewSpec.cyanAccent.copy(alpha = 0.25f), Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height), 1f)
                }
                if (previewSpec.useGlassSheen) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(PureWhite.copy(alpha = 0.75f), Color.Transparent),
                            endY = size.height * 0.5f
                        )
                    )
                }
                // Mini card silhouette inside thumbnail
                val pad = 8.dp.toPx()
                val rectW = size.width - pad * 2
                val rectH = size.height - pad * 2
                if (previewSpec.useHardShadow) {
                    drawRect(PureBlack, Offset(pad + 3.dp.toPx(), pad + 3.dp.toPx()), Size(rectW, rectH))
                }
                drawRoundRect(
                    color = cs.surface,
                    topLeft = Offset(pad, pad),
                    size = Size(rectW, rectH),
                    cornerRadius = CornerRadius(previewSpec.cardCornerRadius.toPx() * 0.45f)
                )
                drawRoundRect(
                    color = previewSpec.borderColor,
                    topLeft = Offset(pad, pad),
                    size = Size(rectW, rectH),
                    cornerRadius = CornerRadius(previewSpec.cardCornerRadius.toPx() * 0.45f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                // Cyan accent bar inside mini card
                drawRoundRect(
                    color = previewSpec.cyanAccent,
                    topLeft = Offset(pad + 5.dp.toPx(), pad + 6.dp.toPx()),
                    size = Size(rectW * 0.55f, 5.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
                // Grey ink line
                drawRoundRect(
                    color = cs.onSurface.copy(alpha = 0.55f),
                    topLeft = Offset(pad + 5.dp.toPx(), pad + 16.dp.toPx()),
                    size = Size(rectW * 0.78f, 3.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
                drawRoundRect(
                    color = cs.onSurfaceVariant.copy(alpha = 0.45f),
                    topLeft = Offset(pad + 5.dp.toPx(), pad + 23.dp.toPx()),
                    size = Size(rectW * 0.42f, 3.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
            }
    )
}
