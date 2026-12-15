package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal enum class MaterialYouProfileEmoji(
    val key: String,
    val label: String
) {
    CRAZY("🤪", "Goofy Wink"),
    COOL("😎", "Cool Shades"),
    STARSTRUCK("🤩", "Starstruck"),
    BLAZE("🔥", "Blaze"),
    HEADPHONES("🎧", "Studio Audio"),
    CINEMA("🎬", "Cinema Cut"),
    BOLT("⚡", "Volt Bolt"),
    FOX("🦊", "Tonal Fox"),
    PIXEL("👾", "Pixel Bot"),
    ROCKET("🚀", "Launch"),
    MUSIC("🎵", "Beat Note"),
    CAT("🐱", "Mochi Cat"),
    PANDA("🐼", "Zen Panda"),
    STAR("🌟", "Supernova"),
    HEART("💜", "Pulse Heart"),
    GAMEPAD("🎮", "Arcade Pad");

    companion object {
        fun fromKey(key: String): MaterialYouProfileEmoji =
            entries.firstOrNull { it.key == key } ?: CRAZY
    }
}

internal fun materialYouEmojiLabel(key: String): String =
    MaterialYouProfileEmoji.fromKey(key).label

/**
 * Custom Material You Expressive vector emoji artwork rendered in tonal geometric shapes
 * synchronized with the user's selected Material You Tone and Light/Dark theme.
 */
@Composable
fun MaterialYouProfileEmojiArtwork(
    emojiKey: String,
    colors: MaterialYouEmojiColors,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val spec = MaterialYouProfileEmoji.fromKey(emojiKey)

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = spec.label }
    ) {
        val s = this.size.minDimension / 64f
        when (spec) {
            MaterialYouProfileEmoji.CRAZY -> drawCrazyFace(s, colors)
            MaterialYouProfileEmoji.COOL -> drawCoolShadesFace(s, colors)
            MaterialYouProfileEmoji.STARSTRUCK -> drawStarstruckFace(s, colors)
            MaterialYouProfileEmoji.BLAZE -> drawBlazeIcon(s, colors)
            MaterialYouProfileEmoji.HEADPHONES -> drawHeadphonesIcon(s, colors)
            MaterialYouProfileEmoji.CINEMA -> drawCinemaIcon(s, colors)
            MaterialYouProfileEmoji.BOLT -> drawBoltIcon(s, colors)
            MaterialYouProfileEmoji.FOX -> drawFoxIcon(s, colors)
            MaterialYouProfileEmoji.PIXEL -> drawPixelBotIcon(s, colors)
            MaterialYouProfileEmoji.ROCKET -> drawRocketIcon(s, colors)
            MaterialYouProfileEmoji.MUSIC -> drawBeatNoteIcon(s, colors)
            MaterialYouProfileEmoji.CAT -> drawMochiCatIcon(s, colors)
            MaterialYouProfileEmoji.PANDA -> drawPandaIcon(s, colors)
            MaterialYouProfileEmoji.STAR -> drawSupernovaIcon(s, colors)
            MaterialYouProfileEmoji.HEART -> drawPulseHeartIcon(s, colors)
            MaterialYouProfileEmoji.GAMEPAD -> drawGamepadIcon(s, colors)
        }
    }
}

private fun DrawScope.drawScallopedShape(
    center: Offset,
    baseRadius: Float,
    waveAmp: Float,
    petals: Int,
    color: Color
) {
    val steps = 84
    val path = Path()
    for (i in 0..steps) {
        val theta = (2.0 * PI * i / steps).toFloat()
        val r = baseRadius + waveAmp * cos(petals * theta)
        val x = center.x + r * cos(theta)
        val y = center.y + r * sin(theta)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

private fun DrawScope.drawFourPointSparkle(
    center: Offset,
    radius: Float,
    color: Color,
    rotationDeg: Float = 0f
) {
    rotate(rotationDeg, pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y - radius)
            quadraticTo(center.x + radius * 0.2f, center.y - radius * 0.2f, center.x + radius, center.y)
            quadraticTo(center.x + radius * 0.2f, center.y + radius * 0.2f, center.x, center.y + radius)
            quadraticTo(center.x - radius * 0.2f, center.y + radius * 0.2f, center.x - radius, center.y)
            quadraticTo(center.x - radius * 0.2f, center.y - radius * 0.2f, center.x, center.y - radius)
            close()
        }
        drawPath(path = path, color = color)
    }
}

private fun DrawScope.drawCrazyFace(s: Float, colors: MaterialYouEmojiColors) {
    // 10-lobe soft Material You expressive face
    drawScallopedShape(
        center = Offset(32f * s, 32f * s),
        baseRadius = 21.5f * s,
        waveAmp = 2.0f * s,
        petals = 10,
        color = colors.shapeSurface
    )
    // Playful big left eye + winking right arch
    drawCircle(color = colors.ink, radius = 3.4f * s, center = Offset(23.5f * s, 26f * s))
    drawCircle(color = colors.highlight, radius = 1.2f * s, center = Offset(22.4f * s, 24.8f * s))
    val wink = Path().apply {
        moveTo(36f * s, 27.5f * s)
        quadraticTo(40.5f * s, 22.5f * s, 44.5f * s, 27.5f * s)
    }
    drawPath(wink, color = colors.ink, style = Stroke(width = 3.2f * s, cap = StrokeCap.Round))

    // Cheeky asymmetric grin + playful tongue pill
    val smile = Path().apply {
        moveTo(21f * s, 36.5f * s)
        quadraticTo(32f * s, 45f * s, 43f * s, 35.5f * s)
    }
    drawPath(smile, color = colors.ink, style = Stroke(width = 3.2f * s, cap = StrokeCap.Round))
    drawRoundRect(
        color = colors.accentPrimary,
        topLeft = Offset(32.5f * s, 38.5f * s),
        size = Size(8.5f * s, 9.5f * s),
        cornerRadius = CornerRadius(4.25f * s, 4.25f * s)
    )
    // Orbiting Material You sparkle
    drawFourPointSparkle(
        center = Offset(52f * s, 14f * s),
        radius = 5.5f * s,
        color = colors.accentSecondary,
        rotationDeg = 10f
    )
}

private fun DrawScope.drawCoolShadesFace(s: Float, colors: MaterialYouEmojiColors) {
    // Squircle face backdrop
    drawRoundRect(
        color = colors.shapeSurface,
        topLeft = Offset(10f * s, 10f * s),
        size = Size(44f * s, 44f * s),
        cornerRadius = CornerRadius(20f * s, 20f * s)
    )
    // Geometric visor sunglasses (two sleek lenses + bridge)
    drawRoundRect(
        color = colors.ink,
        topLeft = Offset(14.5f * s, 22f * s),
        size = Size(16f * s, 11.5f * s),
        cornerRadius = CornerRadius(4.5f * s, 4.5f * s)
    )
    drawRoundRect(
        color = colors.ink,
        topLeft = Offset(33.5f * s, 22f * s),
        size = Size(16f * s, 11.5f * s),
        cornerRadius = CornerRadius(4.5f * s, 4.5f * s)
    )
    drawLine(
        color = colors.ink,
        start = Offset(29.5f * s, 25.5f * s),
        end = Offset(34.5f * s, 25.5f * s),
        strokeWidth = 3f * s,
        cap = StrokeCap.Round
    )
    // Crisp diagonal lens reflections
    drawLine(
        color = colors.accentSecondary,
        start = Offset(18f * s, 29.5f * s),
        end = Offset(23f * s, 24.5f * s),
        strokeWidth = 2.2f * s,
        cap = StrokeCap.Round
    )
    drawLine(
        color = colors.accentSecondary,
        start = Offset(37f * s, 29.5f * s),
        end = Offset(42f * s, 24.5f * s),
        strokeWidth = 2.2f * s,
        cap = StrokeCap.Round
    )
    // Confident smirk
    val smirk = Path().apply {
        moveTo(24f * s, 42f * s)
        quadraticTo(33.5f * s, 45.5f * s, 41.5f * s, 39.5f * s)
    }
    drawPath(smirk, color = colors.ink, style = Stroke(width = 3.2f * s, cap = StrokeCap.Round))
}

private fun DrawScope.drawStarstruckFace(s: Float, colors: MaterialYouEmojiColors) {
    drawCircle(
        color = colors.shapeSurface,
        radius = 22.5f * s,
        center = Offset(32f * s, 32f * s)
    )
    drawFourPointSparkle(
        center = Offset(23f * s, 26.5f * s),
        radius = 6.2f * s,
        color = colors.accentPrimary
    )
    drawFourPointSparkle(
        center = Offset(41f * s, 26.5f * s),
        radius = 6.2f * s,
        color = colors.accentSecondary
    )
    // Wide joyful pill smile
    val smile = Path().apply {
        moveTo(21f * s, 38f * s)
        quadraticTo(32f * s, 48.5f * s, 43f * s, 38f * s)
    }
    drawPath(smile, color = colors.ink, style = Stroke(width = 3.5f * s, cap = StrokeCap.Round))
}

private fun DrawScope.drawBlazeIcon(s: Float, colors: MaterialYouEmojiColors) {
    val outerFlame = Path().apply {
        moveTo(33f * s, 8f * s)
        cubicTo(45f * s, 17f * s, 50f * s, 27f * s, 49f * s, 38f * s)
        cubicTo(48f * s, 48.5f * s, 41f * s, 55f * s, 32f * s, 55f * s)
        cubicTo(21.5f * s, 55f * s, 15f * s, 47f * s, 15f * s, 37.5f * s)
        cubicTo(15f * s, 29f * s, 20f * s, 23f * s, 23f * s, 19.5f * s)
        cubicTo(22.5f * s, 24.5f * s, 25.5f * s, 26.5f * s, 27.5f * s, 26.5f * s)
        cubicTo(26f * s, 19f * s, 29f * s, 12f * s, 33f * s, 8f * s)
        close()
    }
    drawPath(outerFlame, color = colors.accentPrimary)

    val innerCore = Path().apply {
        moveTo(32.5f * s, 27f * s)
        cubicTo(39f * s, 32.5f * s, 41f * s, 38.5f * s, 40f * s, 44.5f * s)
        cubicTo(39f * s, 50f * s, 36f * s, 53f * s, 32f * s, 53f * s)
        cubicTo(27.5f * s, 53f * s, 24f * s, 49f * s, 24f * s, 43.5f * s)
        cubicTo(24f * s, 37.5f * s, 28f * s, 32f * s, 32.5f * s, 27f * s)
        close()
    }
    drawPath(innerCore, color = colors.shapeSurface)
    drawCircle(color = colors.accentSecondary, radius = 4f * s, center = Offset(32f * s, 44.5f * s))
}

private fun DrawScope.drawHeadphonesIcon(s: Float, colors: MaterialYouEmojiColors) {
    // Soft tonal circle badge behind
    drawCircle(color = colors.shapeSurface, radius = 22f * s, center = Offset(32f * s, 32f * s))

    val band = Path().apply {
        moveTo(15.5f * s, 34f * s)
        cubicTo(15.5f * s, 15.5f * s, 48.5f * s, 15.5f * s, 48.5f * s, 34f * s)
    }
    drawPath(
        band,
        color = colors.accentPrimary,
        style = Stroke(width = 4.6f * s, cap = StrokeCap.Round)
    )
    // Left & right chunky M3 pill earcups
    drawRoundRect(
        color = colors.ink,
        topLeft = Offset(11.5f * s, 30f * s),
        size = Size(9.5f * s, 17f * s),
        cornerRadius = CornerRadius(4.75f * s, 4.75f * s)
    )
    drawRoundRect(
        color = colors.ink,
        topLeft = Offset(43f * s, 30f * s),
        size = Size(9.5f * s, 17f * s),
        cornerRadius = CornerRadius(4.75f * s, 4.75f * s)
    )
    // Inner acoustic rings
    drawRoundRect(
        color = colors.accentSecondary,
        topLeft = Offset(14.5f * s, 34f * s),
        size = Size(3.5f * s, 9f * s),
        cornerRadius = CornerRadius(2f * s, 2f * s)
    )
    drawRoundRect(
        color = colors.accentSecondary,
        topLeft = Offset(46f * s, 34f * s),
        size = Size(3.5f * s, 9f * s),
        cornerRadius = CornerRadius(2f * s, 2f * s)
    )
}

private fun DrawScope.drawCinemaIcon(s: Float, colors: MaterialYouEmojiColors) {
    // Clapper body
    drawRoundRect(
        color = colors.ink,
        topLeft = Offset(11f * s, 24f * s),
        size = Size(42f * s, 28f * s),
        cornerRadius = CornerRadius(9f * s, 9f * s)
    )
    // Angled top clapper bar
    rotate(-10f, pivot = Offset(14f * s, 22f * s)) {
        drawRoundRect(
            color = colors.accentPrimary,
            topLeft = Offset(11f * s, 14f * s),
            size = Size(42f * s, 9.5f * s),
            cornerRadius = CornerRadius(4.75f * s, 4.75f * s)
        )
        for (x in listOf(18f, 29f, 40f)) {
            drawLine(
                color = colors.highlight,
                start = Offset(x * s, 15.5f * s),
                end = Offset((x - 3f) * s, 22f * s),
                strokeWidth = 2.8f * s,
                cap = StrokeCap.Round
            )
        }
    }
    // Centered Material You play triangle badge
    drawCircle(color = colors.shapeSurface, radius = 9.5f * s, center = Offset(32f * s, 38.5f * s))
    val play = Path().apply {
        moveTo(29.5f * s, 34f * s)
        lineTo(37f * s, 38.5f * s)
        lineTo(29.5f * s, 43f * s)
        close()
    }
    drawPath(play, color = colors.accentPrimary)
}

private fun DrawScope.drawBoltIcon(s: Float, colors: MaterialYouEmojiColors) {
    drawRoundRect(
        color = colors.shapeSurface,
        topLeft = Offset(10f * s, 10f * s),
        size = Size(44f * s, 44f * s),
        cornerRadius = CornerRadius(18f * s, 18f * s)
    )
    val bolt = Path().apply {
        moveTo(35.5f * s, 13f * s)
        lineTo(19.5f * s, 34.5f * s)
        lineTo(31f * s, 34.5f * s)
        lineTo(28f * s, 51f * s)
        lineTo(44.5f * s, 28.5f * s)
        lineTo(33f * s, 28.5f * s)
        close()
    }
    drawPath(bolt, color = colors.accentPrimary)
    drawCircle(color = colors.accentSecondary, radius = 3f * s, center = Offset(46f * s, 17f * s))
    drawCircle(color = colors.accentSecondary, radius = 2.4f * s, center = Offset(17.5f * s, 46.5f * s))
}

private fun DrawScope.drawFoxIcon(s: Float, colors: MaterialYouEmojiColors) {
    // Left & right geometric ears
    val leftEar = Path().apply {
        moveTo(14f * s, 28f * s)
        lineTo(16.5f * s, 12f * s)
        lineTo(29f * s, 22f * s)
        close()
    }
    val rightEar = Path().apply {
        moveTo(50f * s, 28f * s)
        lineTo(47.5f * s, 12f * s)
        lineTo(35f * s, 22f * s)
        close()
    }
    drawPath(leftEar, color = colors.accentPrimary)
    drawPath(rightEar, color = colors.accentPrimary)

    // Face diamond/shield
    val head = Path().apply {
        moveTo(12.5f * s, 29f * s)
        quadraticTo(32f * s, 18f * s, 51.5f * s, 29f * s)
        cubicTo(51.5f * s, 42f * s, 40f * s, 51f * s, 32f * s, 53f * s)
        cubicTo(24f * s, 51f * s, 12.5f * s, 42f * s, 12.5f * s, 29f * s)
        close()
    }
    drawPath(head, color = colors.accentPrimary)

    // Tonal cheeks
    val cheekLeft = Path().apply {
        moveTo(13.5f * s, 34f * s)
        quadraticTo(23f * s, 35f * s, 32f * s, 51.5f * s)
        cubicTo(23f * s, 49f * s, 15f * s, 42f * s, 13.5f * s, 34f * s)
        close()
    }
    val cheekRight = Path().apply {
        moveTo(50.5f * s, 34f * s)
        quadraticTo(41f * s, 35f * s, 32f * s, 51.5f * s)
        cubicTo(41f * s, 49f * s, 49f * s, 42f * s, 50.5f * s, 34f * s)
        close()
    }
    drawPath(cheekLeft, color = colors.shapeSurface)
    drawPath(cheekRight, color = colors.shapeSurface)

    // Expressive eyes & nose dot
    drawCircle(color = colors.ink, radius = 2.6f * s, center = Offset(23.5f * s, 33f * s))
    drawCircle(color = colors.ink, radius = 2.6f * s, center = Offset(40.5f * s, 33f * s))
    drawCircle(color = colors.ink, radius = 3.2f * s, center = Offset(32f * s, 45.5f * s))
}

private fun DrawScope.drawPixelBotIcon(s: Float, colors: MaterialYouEmojiColors) {
    // Antennae
    drawLine(
        color = colors.accentSecondary,
        start = Offset(22f * s, 19f * s),
        end = Offset(17f * s, 11.5f * s),
        strokeWidth = 3.5f * s,
        cap = StrokeCap.Round
    )
    drawLine(
        color = colors.accentSecondary,
        start = Offset(42f * s, 19f * s),
        end = Offset(47f * s, 11.5f * s),
        strokeWidth = 3.5f * s,
        cap = StrokeCap.Round
    )
    drawCircle(color = colors.accentPrimary, radius = 3f * s, center = Offset(16.5f * s, 11f * s))
    drawCircle(color = colors.accentPrimary, radius = 3f * s, center = Offset(47.5f * s, 11f * s))

    // Side ear tabs
    drawRoundRect(
        color = colors.accentSecondary,
        topLeft = Offset(9f * s, 27f * s),
        size = Size(7f * s, 14f * s),
        cornerRadius = CornerRadius(3.5f * s, 3.5f * s)
    )
    drawRoundRect(
        color = colors.accentSecondary,
        topLeft = Offset(48f * s, 27f * s),
        size = Size(7f * s, 14f * s),
        cornerRadius = CornerRadius(3.5f * s, 3.5f * s)
    )

    // Rounded pixel bot chassis
    drawRoundRect(
        color = colors.accentPrimary,
        topLeft = Offset(13.5f * s, 18.5f * s),
        size = Size(37f * s, 32f * s),
        cornerRadius = CornerRadius(12f * s, 12f * s)
    )
    // Visor screen
    drawRoundRect(
        color = colors.ink,
        topLeft = Offset(18.5f * s, 25f * s),
        size = Size(27f * s, 12.5f * s),
        cornerRadius = CornerRadius(6.25f * s, 6.25f * s)
    )
    // Bright pixel eyes + pill mouth
    drawRoundRect(
        color = colors.highlight,
        topLeft = Offset(23f * s, 28f * s),
        size = Size(5f * s, 6.5f * s),
        cornerRadius = CornerRadius(2.5f * s, 2.5f * s)
    )
    drawRoundRect(
        color = colors.highlight,
        topLeft = Offset(36f * s, 28f * s),
        size = Size(5f * s, 6.5f * s),
        cornerRadius = CornerRadius(2.5f * s, 2.5f * s)
    )
    drawRoundRect(
        color = colors.shapeSurface,
        topLeft = Offset(25f * s, 42f * s),
        size = Size(14f * s, 4f * s),
        cornerRadius = CornerRadius(2f * s, 2f * s)
    )
}

private fun DrawScope.drawRocketIcon(s: Float, colors: MaterialYouEmojiColors) {
    // Side aerodynamic fins
    val leftFin = Path().apply {
        moveTo(21f * s, 29f * s)
        lineTo(12f * s, 37f * s)
        lineTo(12f * s, 44f * s)
        lineTo(22f * s, 40f * s)
        close()
    }
    val rightFin = Path().apply {
        moveTo(43f * s, 29f * s)
        lineTo(52f * s, 37f * s)
        lineTo(52f * s, 44f * s)
        lineTo(42f * s, 40f * s)
        close()
    }
    drawPath(leftFin, color = colors.accentSecondary)
    drawPath(rightFin, color = colors.accentSecondary)

    // Rocket capsule body
    val body = Path().apply {
        moveTo(32f * s, 8.5f * s)
        quadraticTo(20.5f * s, 19f * s, 20.5f * s, 38f * s)
        lineTo(43.5f * s, 38f * s)
        quadraticTo(43.5f * s, 19f * s, 32f * s, 8.5f * s)
        close()
    }
    drawPath(body, color = colors.accentPrimary)
    // Porthole + booster plume
    drawCircle(color = colors.shapeSurface, radius = 6f * s, center = Offset(32f * s, 25f * s))
    drawCircle(color = colors.ink, radius = 2.5f * s, center = Offset(32f * s, 25f * s))
    drawRoundRect(
        color = colors.accentSecondary,
        topLeft = Offset(27.5f * s, 41f * s),
        size = Size(9f * s, 13.5f * s),
        cornerRadius = CornerRadius(4.5f * s, 4.5f * s)
    )
}

private fun DrawScope.drawBeatNoteIcon(s: Float, colors: MaterialYouEmojiColors) {
    drawScallopedShape(
        center = Offset(32f * s, 32f * s),
        baseRadius = 21.5f * s,
        waveAmp = 2.5f * s,
        petals = 6,
        color = colors.shapeSurface
    )
    // Double eighth note beam + stems + circles
    drawRoundRect(
        color = colors.accentPrimary,
        topLeft = Offset(24.5f * s, 16.5f * s),
        size = Size(20.5f * s, 6f * s),
        cornerRadius = CornerRadius(3f * s, 3f * s)
    )
    drawLine(
        color = colors.accentPrimary,
        start = Offset(26.5f * s, 21f * s),
        end = Offset(26.5f * s, 41f * s),
        strokeWidth = 3.6f * s,
        cap = StrokeCap.Round
    )
    drawLine(
        color = colors.accentPrimary,
        start = Offset(43f * s, 20f * s),
        end = Offset(43f * s, 38.5f * s),
        strokeWidth = 3.6f * s,
        cap = StrokeCap.Round
    )
    drawCircle(color = colors.ink, radius = 5.6f * s, center = Offset(22.5f * s, 42f * s))
    drawCircle(color = colors.accentSecondary, radius = 5.6f * s, center = Offset(39f * s, 39.5f * s))
}

private fun DrawScope.drawMochiCatIcon(s: Float, colors: MaterialYouEmojiColors) {
    // Pointed rounded cat ears
    val leftEar = Path().apply {
        moveTo(14.5f * s, 28f * s)
        lineTo(17f * s, 12.5f * s)
        lineTo(29f * s, 20.5f * s)
        close()
    }
    val rightEar = Path().apply {
        moveTo(49.5f * s, 28f * s)
        lineTo(47f * s, 12.5f * s)
        lineTo(35f * s, 20.5f * s)
        close()
    }
    drawPath(leftEar, color = colors.shapeSurface)
    drawPath(rightEar, color = colors.shapeSurface)
    // Inner ear triangles
    val innerLeft = Path().apply {
        moveTo(17.5f * s, 24.5f * s)
        lineTo(19f * s, 16.5f * s)
        lineTo(25.5f * s, 21f * s)
        close()
    }
    val innerRight = Path().apply {
        moveTo(46.5f * s, 24.5f * s)
        lineTo(45f * s, 16.5f * s)
        lineTo(38.5f * s, 21f * s)
        close()
    }
    drawPath(innerLeft, color = colors.accentSecondary)
    drawPath(innerRight, color = colors.accentSecondary)

    // Plump oval cat face
    drawOval(
        color = colors.shapeSurface,
        topLeft = Offset(11.5f * s, 18.5f * s),
        size = Size(41f * s, 34f * s)
    )
    // Happy curved cat eyes
    val eyeL = Path().apply {
        moveTo(20f * s, 32f * s)
        quadraticTo(23.5f * s, 27.5f * s, 27f * s, 32f * s)
    }
    val eyeR = Path().apply {
        moveTo(37f * s, 32f * s)
        quadraticTo(40.5f * s, 27.5f * s, 44f * s, 32f * s)
    }
    drawPath(eyeL, color = colors.ink, style = Stroke(3f * s, cap = StrokeCap.Round))
    drawPath(eyeR, color = colors.ink, style = Stroke(3f * s, cap = StrokeCap.Round))

    // Cute nose & ":3" smile
    drawCircle(color = colors.accentPrimary, radius = 2.6f * s, center = Offset(32f * s, 36.5f * s))
    val mouth = Path().apply {
        moveTo(26f * s, 41f * s)
        quadraticTo(29f * s, 44.5f * s, 32f * s, 40.5f * s)
        quadraticTo(35f * s, 44.5f * s, 38f * s, 41f * s)
    }
    drawPath(mouth, color = colors.ink, style = Stroke(2.4f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Minimalist whiskers
    drawLine(colors.accentPrimary.copy(alpha = 0.7f), Offset(9.5f * s, 35f * s), Offset(16f * s, 36.5f * s), 2f * s, StrokeCap.Round)
    drawLine(colors.accentPrimary.copy(alpha = 0.7f), Offset(54.5f * s, 35f * s), Offset(48f * s, 36.5f * s), 2f * s, StrokeCap.Round)
}

private fun DrawScope.drawPandaIcon(s: Float, colors: MaterialYouEmojiColors) {
    // Round ear puffs
    drawCircle(color = colors.ink, radius = 8f * s, center = Offset(17.5f * s, 18.5f * s))
    drawCircle(color = colors.ink, radius = 8f * s, center = Offset(46.5f * s, 18.5f * s))

    // Soft round face
    drawOval(
        color = colors.highlight,
        topLeft = Offset(11.5f * s, 16.5f * s),
        size = Size(41f * s, 36f * s)
    )
    // Tonal panda eye patches
    rotate(-18f, pivot = Offset(23.5f * s, 32f * s)) {
        drawOval(
            color = colors.ink,
            topLeft = Offset(17.5f * s, 26f * s),
            size = Size(12f * s, 13.5f * s)
        )
    }
    rotate(18f, pivot = Offset(40.5f * s, 32f * s)) {
        drawOval(
            color = colors.ink,
            topLeft = Offset(34.5f * s, 26f * s),
            size = Size(12f * s, 13.5f * s)
        )
    }
    // Bright pupils + nose + calm smile
    drawCircle(color = colors.highlight, radius = 2.2f * s, center = Offset(24.5f * s, 31.5f * s))
    drawCircle(color = colors.highlight, radius = 2.2f * s, center = Offset(39.5f * s, 31.5f * s))
    drawOval(
        color = colors.accentPrimary,
        topLeft = Offset(28.5f * s, 38.5f * s),
        size = Size(7f * s, 4.5f * s)
    )
    val smile = Path().apply {
        moveTo(27.5f * s, 44.5f * s)
        quadraticTo(32f * s, 48.5f * s, 36.5f * s, 44.5f * s)
    }
    drawPath(smile, color = colors.ink, style = Stroke(2.4f * s, cap = StrokeCap.Round))
}

private fun DrawScope.drawSupernovaIcon(s: Float, colors: MaterialYouEmojiColors) {
    // 8-point Material You starburst
    val outer = Path()
    val cx = 32f * s
    val cy = 32f * s
    val pts = 16
    for (i in 0 until pts) {
        val r = if (i % 2 == 0) 24.5f * s else 14f * s
        val angle = -PI / 2.0 + (2.0 * PI * i / pts)
        val x = cx + r * cos(angle).toFloat()
        val y = cy + r * sin(angle).toFloat()
        if (i == 0) outer.moveTo(x, y) else outer.lineTo(x, y)
    }
    outer.close()
    drawPath(outer, color = colors.accentPrimary)

    drawFourPointSparkle(
        center = Offset(cx, cy),
        radius = 12.5f * s,
        color = colors.shapeSurface
    )
    drawCircle(color = colors.accentSecondary, radius = 4f * s, center = Offset(cx, cy))
}

private fun DrawScope.drawPulseHeartIcon(s: Float, colors: MaterialYouEmojiColors) {
    val heart = Path().apply {
        moveTo(32f * s, 52f * s)
        cubicTo(14f * s, 40.5f * s, 10.5f * s, 29f * s, 12.5f * s, 21f * s)
        cubicTo(14.5f * s, 13.5f * s, 25.5f * s, 12f * s, 32f * s, 20.5f * s)
        cubicTo(38.5f * s, 12f * s, 49.5f * s, 13.5f * s, 51.5f * s, 21f * s)
        cubicTo(53.5f * s, 29f * s, 50f * s, 40.5f * s, 32f * s, 52f * s)
        close()
    }
    drawPath(heart, color = colors.accentPrimary)
    // Glossy M3 highlight pill + accent sparkle
    rotate(-30f, pivot = Offset(22f * s, 23f * s)) {
        drawRoundRect(
            color = colors.shapeSurface.copy(alpha = 0.85f),
            topLeft = Offset(18.5f * s, 20.5f * s),
            size = Size(7f * s, 3.8f * s),
            cornerRadius = CornerRadius(1.9f * s, 1.9f * s)
        )
    }
    drawFourPointSparkle(
        center = Offset(50f * s, 13.5f * s),
        radius = 5f * s,
        color = colors.accentSecondary
    )
}

private fun DrawScope.drawGamepadIcon(s: Float, colors: MaterialYouEmojiColors) {
    // Sleek Material You controller body
    drawRoundRect(
        color = colors.ink,
        topLeft = Offset(10f * s, 19.5f * s),
        size = Size(44f * s, 26f * s),
        cornerRadius = CornerRadius(13f * s, 13f * s)
    )
    // D-pad cross on left
    drawRoundRect(
        color = colors.shapeSurface,
        topLeft = Offset(17f * s, 30.5f * s),
        size = Size(12f * s, 4f * s),
        cornerRadius = CornerRadius(2f * s, 2f * s)
    )
    drawRoundRect(
        color = colors.shapeSurface,
        topLeft = Offset(21f * s, 26.5f * s),
        size = Size(4f * s, 12f * s),
        cornerRadius = CornerRadius(2f * s, 2f * s)
    )
    // Action button dots on right
    drawCircle(color = colors.accentPrimary, radius = 3.2f * s, center = Offset(41.5f * s, 28.5f * s))
    drawCircle(color = colors.accentSecondary, radius = 3.2f * s, center = Offset(46.5f * s, 33.5f * s))
    drawCircle(color = colors.shapeSurface, radius = 2.6f * s, center = Offset(37f * s, 34f * s))
}
