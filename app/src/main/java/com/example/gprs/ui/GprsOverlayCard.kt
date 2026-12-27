package com.example.gprs.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gprs.engine.GprsFormatters
import com.example.gprs.engine.GprsThemeColors
import com.example.gprs.model.GprsCoordFormat
import com.example.gprs.model.GprsLocationData
import com.example.gprs.model.GprsMapPosition
import com.example.gprs.model.GprsSettings
import com.example.gprs.model.GprsTemplate
import com.example.gprs.model.GprsTemplateLayout

@Composable
fun rememberGprsThemeColors(): GprsThemeColors {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.45f
    return remember(cs, isDark) {
        GprsThemeColors(
            primary = cs.primary.toArgb(),
            onPrimary = cs.onPrimary.toArgb(),
            primaryContainer = cs.primaryContainer.toArgb(),
            surface = cs.surfaceContainerLow.toArgb(),
            onSurface = cs.onSurface.toArgb(),
            onSurfaceVariant = cs.onSurfaceVariant.toArgb(),
            outline = cs.outlineVariant.toArgb(),
            isDark = isDark
        )
    }
}

@Composable
fun GprsLiveOverlayCard(
    location: GprsLocationData,
    compassDegrees: Float?,
    template: GprsTemplate,
    settings: GprsSettings,
    miniMapBitmap: Bitmap?,
    modifier: Modifier = Modifier,
    compactPreview: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    val alpha = template.overlayAlpha.coerceIn(0.45f, 1.0f)
    val textScale = (if (compactPreview) 0.88f else 1.0f) * template.textScale.coerceIn(0.8f, 1.25f)
    val showMap = template.showMap && settings.mapVisible
    val hasAccentStripe = template.layout in setOf(
        GprsTemplateLayout.MODERN_GLASS,
        GprsTemplateLayout.FIELD_REPORT,
        GprsTemplateLayout.COORDS_FOCUS,
        GprsTemplateLayout.FULL_TELEMETRY
    )

    Surface(
        shape = RoundedCornerShape(if (compactPreview) 16.dp else 20.dp),
        color = cs.surfaceContainerLow.copy(alpha = alpha),
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (hasAccentStripe) Modifier.padding(start = 0.dp) else Modifier),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasAccentStripe) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(if (compactPreview) 84.dp else 108.dp)
                        .background(cs.primary)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = if (compactPreview) 10.dp else 12.dp, vertical = if (compactPreview) 9.dp else 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showMap && template.mapPosition == GprsMapPosition.LEFT) {
                    GprsMiniMapThumb(
                        bitmap = miniMapBitmap,
                        sizeFraction = template.mapSize.fraction,
                        compact = compactPreview
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    // Badge + watermark row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = cs.primary
                        ) {
                            Text(
                                text = template.customHeader.ifBlank { template.badgeText },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (9.5f * textScale).sp,
                                    letterSpacing = 0.4.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = cs.onPrimary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (template.showWatermark && settings.watermarkText.isNotBlank()) {
                            Text(
                                text = settings.watermarkText.take(22),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = (9.5f * textScale).sp),
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Headline
                    val headline = when (template.layout) {
                        GprsTemplateLayout.DATE_TIME_HERO -> GprsFormatters.formatTimeOnly(location.timestampMs)
                        GprsTemplateLayout.WEATHER_CARD -> {
                            val w = location.weather
                            if (w != null) "${String.format("%.1f", w.temperatureC)}°C • ${w.conditionLabel}"
                            else GprsFormatters.locationHeadline(location)
                        }
                        else -> GprsFormatters.locationHeadline(location)
                    }
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = ((if (template.layout == GprsTemplateLayout.DATE_TIME_HERO) 18f else 14f) * textScale).sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Address
                    if (template.showAddress) {
                        val addressText = when (template.layout) {
                            GprsTemplateLayout.DATE_TIME_HERO -> GprsFormatters.formatDateOnly(location.timestampMs)
                            else -> location.address.ifBlank {
                                if (location.isAvailable) "Resolving street address…" else "Enable location for live address"
                            }
                        }
                        Text(
                            text = addressText,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = (11f * textScale).sp),
                            color = cs.onSurface.copy(alpha = 0.88f),
                            maxLines = if (compactPreview) 1 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Coordinates
                    if (template.showCoords) {
                        val coordText = if (location.isAvailable) {
                            GprsFormatters.formatCoordinates(location.latitude, location.longitude, settings.coordFormat)
                        } else {
                            "Lat/Lon unavailable"
                        }
                        Text(
                            text = coordText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = ((if (template.layout == GprsTemplateLayout.COORDS_FOCUS) 12f else 10f) * textScale).sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = cs.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Telemetry chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (template.showAltitude && location.altitudeM != null) {
                            GprsInlineMetric(
                                icon = Icons.Rounded.Terrain,
                                text = GprsFormatters.formatAltitude(location.altitudeM),
                                scale = textScale
                            )
                        }
                        if (template.showCompass && compassDegrees != null) {
                            GprsInlineMetric(
                                icon = Icons.Rounded.Explore,
                                text = GprsFormatters.formatCompass(compassDegrees),
                                scale = textScale
                            )
                        }
                        if (template.showAccuracy && location.accuracyM != null) {
                            GprsInlineMetric(
                                icon = Icons.Rounded.MyLocation,
                                text = GprsFormatters.formatAccuracy(location.accuracyM),
                                scale = textScale
                            )
                        }
                    }

                    // Weather & Date/Time line
                    if ((template.showWeather && location.weather != null) || template.showDateTime) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (template.showWeather && location.weather != null) {
                                GprsInlineMetric(
                                    icon = Icons.Rounded.WbSunny,
                                    text = "${String.format("%.0f", location.weather.temperatureC)}°C ${location.weather.conditionLabel}",
                                    scale = textScale
                                )
                            }
                            if (template.showDateTime) {
                                GprsInlineMetric(
                                    icon = Icons.Rounded.Schedule,
                                    text = GprsFormatters.formatDateTime(location.timestampMs),
                                    scale = textScale
                                )
                            }
                        }
                    }
                }

                if (showMap && template.mapPosition == GprsMapPosition.RIGHT) {
                    GprsMiniMapThumb(
                        bitmap = miniMapBitmap,
                        sizeFraction = template.mapSize.fraction,
                        compact = compactPreview
                    )
                }
            }
        }
    }
}

@Composable
private fun GprsInlineMetric(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    scale: Float
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size((11.5f * scale).dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = (9.5f * scale).sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GprsMiniMapThumb(
    bitmap: Bitmap?,
    sizeFraction: Float,
    compact: Boolean
) {
    val cs = MaterialTheme.colorScheme
    val sizeDp = when {
        compact -> (52f + sizeFraction * 36f).dp
        else -> (62f + sizeFraction * 68f).dp
    }
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(14.dp))
            .background(cs.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Mini GPS map preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = "Location pin",
                    tint = cs.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = androidx.compose.ui.graphics.Color.Transparent,
            border = BorderStroke(1.5.dp, cs.primary.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxSize()
        ) {}
    }
}
