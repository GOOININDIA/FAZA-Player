package com.example.gprs.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.media.ExifInterface
import android.text.TextPaint
import android.text.TextUtils
import com.example.gprs.model.GprsCoordFormat
import com.example.gprs.model.GprsCropAspect
import com.example.gprs.model.GprsLocationData
import com.example.gprs.model.GprsMapPosition
import com.example.gprs.model.GprsOverlayPosition
import com.example.gprs.model.GprsSettings
import com.example.gprs.model.GprsTemplate
import com.example.gprs.model.GprsTemplateLayout
import kotlin.math.min
import kotlin.math.roundToInt

data class GprsThemeColors(
    val primary: Int,
    val onPrimary: Int,
    val primaryContainer: Int,
    val surface: Int,
    val onSurface: Int,
    val onSurfaceVariant: Int,
    val outline: Int,
    val isDark: Boolean
)

object GprsStampRenderer {

    fun decodeOrientedBitmap(path: String, maxLongEdgePx: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, boundsOpts)
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sample = 1
        val longEdge = maxOf(rawW, rawH)
        while (longEdge / sample > maxLongEdgePx * 2) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(path, decodeOpts) ?: return null

        val orientation = runCatching {
            ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        }

        val oriented = if (!matrix.isIdentity) {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                .also { if (it != decoded) decoded.recycle() }
        } else decoded

        return scaleDownIfNeeded(oriented, maxLongEdgePx)
    }

    fun scaleDownIfNeeded(bitmap: Bitmap, maxLongEdgePx: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = maxOf(w, h)
        if (longest <= maxLongEdgePx) return bitmap
        val ratio = maxLongEdgePx.toFloat() / longest.toFloat()
        val nw = (w * ratio).roundToInt().coerceAtLeast(1)
        val nh = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, nw, nh, true).also {
            if (it != bitmap) bitmap.recycle()
        }
    }

    fun transformBitmap(
        source: Bitmap,
        rotationDegrees: Int,
        cropAspect: GprsCropAspect,
        flipHorizontal: Boolean = false
    ): Bitmap {
        val normRot = ((rotationDegrees % 360) + 360) % 360
        val rotated = if (normRot != 0 || flipHorizontal) {
            val m = Matrix().apply {
                if (flipHorizontal) postScale(-1f, 1f)
                if (normRot != 0) postRotate(normRot.toFloat())
            }
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, m, true)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }

        val rw = cropAspect.ratioWidth
        val rh = cropAspect.ratioHeight
        if (rw == null || rh == null) return rotated

        val targetRatio = rw / rh
        val currentRatio = rotated.width.toFloat() / rotated.height.toFloat()
        val cropW: Int
        val cropH: Int
        if (currentRatio > targetRatio) {
            cropH = rotated.height
            cropW = (cropH * targetRatio).roundToInt().coerceAtLeast(1)
        } else {
            cropW = rotated.width
            cropH = (cropW / targetRatio).roundToInt().coerceAtLeast(1)
        }
        val x = ((rotated.width - cropW) / 2).coerceAtLeast(0)
        val y = ((rotated.height - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(rotated, x, y, cropW, cropH).also {
            if (it != rotated) rotated.recycle()
        }
    }

    fun renderStampedBitmap(
        base: Bitmap,
        location: GprsLocationData,
        compassDeg: Float?,
        template: GprsTemplate,
        settings: GprsSettings,
        themeColors: GprsThemeColors,
        miniMapBitmap: Bitmap?,
        note: String = "",
        timestampMs: Long = location.timestampMs
    ): Bitmap {
        val out = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val minDim = min(w, h)
        val margin = minDim * 0.032f
        val cornerRadius = minDim * 0.028f
        val scale = (minDim / 1080f) * template.textScale.coerceIn(0.75f, 1.35f)
        val cardWidth = w - margin * 2f

        val lines = buildInfoLines(location, compassDeg, template, settings.coordFormat, note, timestampMs)
        val showMap = template.showMap && miniMapBitmap != null && settings.mapVisible
        val mapSizePx = if (showMap) {
            (cardWidth * template.mapSize.fraction).coerceIn(minDim * 0.17f, minDim * 0.34f)
        } else 0f

        val pad = 26f * scale
        val gap = 22f * scale

        val titleSize = (if (template.layout == GprsTemplateLayout.DATE_TIME_HERO) 44f else 33f) * scale
        val bodySize = 23f * scale
        val metaSize = 19.5f * scale

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.onSurface
            textSize = titleSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.onSurface
            textSize = bodySize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.primary
            textSize = (if (template.layout == GprsTemplateLayout.COORDS_FOCUS) 30f else 22f) * scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.onSurfaceVariant
            textSize = metaSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val headerHeight = if (template.customHeader.isNotBlank() || template.showWatermark) {
            metaSize * 1.45f
        } else 0f

        val contentHeight = buildEstimatedTextHeight(
            headline = lines.headline,
            address = if (template.showAddress) lines.address else "",
            coords = if (template.showCoords) lines.coords else "",
            metaRows = lines.metaRows,
            headerHeight = headerHeight,
            titlePaint = titlePaint,
            bodyPaint = bodyPaint,
            monoPaint = monoPaint,
            metaPaint = metaPaint
        )

        val cardHeight = maxOf(
            if (showMap) mapSizePx + pad * 2f else 0f,
            contentHeight + pad * 2f
        ).coerceAtMost(h * 0.44f)

        val topY = if (template.overlayPosition == GprsOverlayPosition.TOP) {
            margin
        } else {
            h - margin - cardHeight
        }
        val cardRect = RectF(margin, topY, margin + cardWidth, topY + cardHeight)

        // Draw subtle drop shadow
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(if (themeColors.isDark) 110 else 68, 0, 0, 0)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(cardRect.left, cardRect.top + 4f * scale, cardRect.right, cardRect.bottom + 8f * scale),
            cornerRadius,
            cornerRadius,
            shadowPaint
        )

        // Draw card container using app's actual theme surface color
        val bgAlpha = (template.overlayAlpha.coerceIn(0.45f, 1.0f) * 255).toInt()
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(themeColors.surface, bgAlpha)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, bgPaint)

        // Draw accent stripe for Modern / Field Report / Coords Focus templates
        if (template.layout in setOf(
                GprsTemplateLayout.MODERN_GLASS,
                GprsTemplateLayout.FIELD_REPORT,
                GprsTemplateLayout.COORDS_FOCUS,
                GprsTemplateLayout.FULL_TELEMETRY
            )
        ) {
            val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = themeColors.primary
                style = Paint.Style.FILL
            }
            val stripeW = 9f * scale
            val clipPath = Path().apply {
                addRoundRect(cardRect, cornerRadius, cornerRadius, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawRect(cardRect.left, cardRect.top, cardRect.left + stripeW, cardRect.bottom, stripePaint)
            canvas.restore()
        }

        // Draw border stroke matching theme outline
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(themeColors.outline, 130)
            style = Paint.Style.STROKE
            strokeWidth = (2.2f * scale).coerceAtLeast(1.5f)
        }
        canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, borderPaint)

        // Map rect calculation
        var textLeft = cardRect.left + pad
        var textRight = cardRect.right - pad
        if (template.layout == GprsTemplateLayout.MODERN_GLASS ||
            template.layout == GprsTemplateLayout.FIELD_REPORT
        ) {
            textLeft += 8f * scale
        }

        if (showMap && miniMapBitmap != null) {
            val mapTop = cardRect.top + (cardRect.height() - mapSizePx) / 2f
            val mapLeft = if (template.mapPosition == GprsMapPosition.LEFT) {
                textLeft
            } else {
                textRight - mapSizePx
            }
            val mapRect = RectF(mapLeft, mapTop, mapLeft + mapSizePx, mapTop + mapSizePx)
            val mapRadius = (cornerRadius * 0.72f)
            val clip = Path().apply { addRoundRect(mapRect, mapRadius, mapRadius, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clip)
            canvas.drawBitmap(miniMapBitmap, null, mapRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()

            val mapBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(themeColors.primary, 150)
                style = Paint.Style.STROKE
                strokeWidth = 2.5f * scale
            }
            canvas.drawRoundRect(mapRect, mapRadius, mapRadius, mapBorder)

            if (template.mapPosition == GprsMapPosition.LEFT) {
                textLeft = mapRect.right + gap
            } else {
                textRight = mapRect.left - gap
            }
        }

        val availWidth = (textRight - textLeft).coerceAtLeast(100f)
        var cursorY = cardRect.top + pad

        // Header badge + watermark row
        if (headerHeight > 0f) {
            val badgeText = template.customHeader.ifBlank { template.badgeText }
            val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = themeColors.onPrimary
                textSize = metaSize * 0.80f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bPadH = 12f * scale
            val bWidth = badgePaint.measureText(badgeText) + bPadH * 2f
            val bHeight = metaSize * 1.18f
            val badgeRect = RectF(textLeft, cursorY, (textLeft + bWidth).coerceAtMost(textRight), cursorY + bHeight)
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = themeColors.primary }
            canvas.drawRoundRect(badgeRect, bHeight / 2f, bHeight / 2f, pillPaint)
            canvas.drawText(badgeText, badgeRect.left + bPadH, badgeRect.centerY() + badgePaint.textSize * 0.34f, badgePaint)

            if (template.showWatermark && settings.watermarkText.isNotBlank()) {
                val wmPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = withAlpha(themeColors.onSurfaceVariant, 210)
                    textSize = metaSize * 0.82f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText(
                    settings.watermarkText.take(26),
                    textRight,
                    badgeRect.centerY() + wmPaint.textSize * 0.32f,
                    wmPaint
                )
            }
            cursorY += bHeight + 12f * scale
        }

        // Headline
        val titleClipped = TextUtils.ellipsize(lines.headline, titlePaint, availWidth, TextUtils.TruncateAt.END).toString()
        cursorY += titlePaint.textSize * 0.88f
        canvas.drawText(titleClipped, textLeft, cursorY, titlePaint)
        cursorY += 10f * scale

        // Address
        if (template.showAddress && lines.address.isNotBlank()) {
            val addrLine = TextUtils.ellipsize(lines.address, bodyPaint, availWidth, TextUtils.TruncateAt.END).toString()
            cursorY += bodyPaint.textSize
            canvas.drawText(addrLine, textLeft, cursorY, bodyPaint)
            cursorY += 10f * scale
        }

        // Coordinates
        if (template.showCoords && lines.coords.isNotBlank()) {
            val coordClipped = TextUtils.ellipsize(lines.coords, monoPaint, availWidth, TextUtils.TruncateAt.END).toString()
            cursorY += monoPaint.textSize
            canvas.drawText(coordClipped, textLeft, cursorY, monoPaint)
            cursorY += 10f * scale
        }

        // Meta rows
        lines.metaRows.forEach { row ->
            if (cursorY + metaPaint.textSize <= cardRect.bottom - pad * 0.4f) {
                val clipped = TextUtils.ellipsize(row, metaPaint, availWidth, TextUtils.TruncateAt.END).toString()
                cursorY += metaPaint.textSize
                canvas.drawText(clipped, textLeft, cursorY, metaPaint)
                cursorY += 8f * scale
            }
        }

        // Top-right corner mini-watermark badge when overlay is hidden-watermark or Travel style
        if (template.showWatermark && settings.watermarkText.isNotBlank() && headerHeight <= 0f) {
            val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val tagTxt = settings.watermarkText.take(24)
            val tagW = tagPaint.measureText(tagTxt) + 28f * scale
            val tagH = 38f * scale
            val tagTop = if (template.overlayPosition == GprsOverlayPosition.TOP) h - margin - tagH else margin
            val tagRect = RectF(w - margin - tagW, tagTop, w - margin, tagTop + tagH)
            canvas.drawRoundRect(tagRect, tagH / 2f, tagH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(themeColors.primary, 200)
            })
            canvas.drawText(tagTxt, tagRect.left + 14f * scale, tagRect.centerY() + tagPaint.textSize * 0.34f, tagPaint)
        }

        return out
    }

    private data class StampInfoLines(
        val headline: String,
        val address: String,
        val coords: String,
        val metaRows: List<String>
    )

    private fun buildInfoLines(
        location: GprsLocationData,
        compassDeg: Float?,
        template: GprsTemplate,
        coordFormat: GprsCoordFormat,
        note: String,
        timestampMs: Long
    ): StampInfoLines {
        val headline = when (template.layout) {
            GprsTemplateLayout.DATE_TIME_HERO -> GprsFormatters.formatTimeOnly(timestampMs)
            GprsTemplateLayout.WEATHER_CARD -> {
                val w = location.weather
                if (w != null) "${String.format("%.1f", w.temperatureC)}°C • ${w.conditionLabel}"
                else GprsFormatters.locationHeadline(location)
            }
            else -> GprsFormatters.locationHeadline(location)
        }

        val address = when (template.layout) {
            GprsTemplateLayout.DATE_TIME_HERO -> GprsFormatters.formatDateOnly(timestampMs) +
                (if (location.locationName.isNotBlank()) " • ${location.locationName}" else "")
            else -> location.address.ifBlank {
                if (location.isAvailable) "Address unavailable offline" else "GPS signal not available"
            }
        }

        val coords = if (location.isAvailable) {
            GprsFormatters.formatCoordinates(location.latitude, location.longitude, coordFormat)
        } else {
            "Coordinates unavailable"
        }

        val metaRows = mutableListOf<String>()
        val telemetryRow = buildList {
            if (template.showAltitude && location.altitudeM != null) {
                add("Alt ${GprsFormatters.formatAltitude(location.altitudeM)}")
            }
            if (template.showCompass) {
                val heading = compassDeg ?: location.bearingDeg
                if (heading != null) add(GprsFormatters.formatCompass(heading))
            }
            if (template.showAccuracy && location.accuracyM != null) {
                add(GprsFormatters.formatAccuracy(location.accuracyM))
            }
            if (template.showSpeed && location.speedMps != null) {
                add(GprsFormatters.formatSpeedKmh(location.speedMps))
            }
        }.joinToString("  •  ")
        if (telemetryRow.isNotBlank()) metaRows.add(telemetryRow)

        val weatherDateRow = buildList {
            if (template.showWeather && location.weather != null) {
                val w = location.weather
                add("${String.format("%.0f", w.temperatureC)}°C ${w.conditionLabel} (${w.humidityPercent}% RH)")
            }
            if (template.showDateTime) {
                add(GprsFormatters.formatDateTime(timestampMs))
            }
        }.joinToString("  •  ")
        if (weatherDateRow.isNotBlank()) metaRows.add(weatherDateRow)

        if (note.isNotBlank()) {
            metaRows.add("Note: $note")
        }

        return StampInfoLines(headline, address, coords, metaRows)
    }

    private fun buildEstimatedTextHeight(
        headline: String,
        address: String,
        coords: String,
        metaRows: List<String>,
        headerHeight: Float,
        titlePaint: Paint,
        bodyPaint: Paint,
        monoPaint: Paint,
        metaPaint: Paint
    ): Float {
        var total = 0f
        if (headerHeight > 0f) total += headerHeight + 14f
        if (headline.isNotBlank()) total += titlePaint.textSize * 1.15f + 10f
        if (address.isNotBlank()) total += bodyPaint.textSize * 1.15f + 10f
        if (coords.isNotBlank()) total += monoPaint.textSize * 1.15f + 10f
        total += metaRows.size * (metaPaint.textSize * 1.25f + 6f)
        return total
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }
}
