package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class CompanionMood {
    /** Resting hands on the rim of a card/sheet/cloud, blinking smoothly. */
    PEEKING,

    /** Covering eyes with both hands when typing passwords or PINs. */
    COVERING_EYES,

    /** Tilted eyebrows & one hand lowered on a validation error or denied permission. */
    WORRIED_PEEK,

    /** Joyful open smile with raised waving hands for completion & milestones. */
    CELEBRATING
}

/**
 * Interactive pure-Compose Canvas mascot ("FAZA Buddy") inspired directly by the Pomi video:
 * soft 3D gradient spheres, twin hair buns with a tiny daisy hairclip, animated blinking eyes,
 * cute paws gripping the top rim of rounded cards/sheets, and responsive mood choreography.
 */
@Composable
fun FazaCompanionMascot(
    mood: CompanionMood,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    shirtColor: Color = Color(0xFFF6C644),
    contentDescription: String? = "FAZA Companion"
) {
    val infiniteTransition = rememberInfiniteTransition(label = "companion_idle")
    val breathBob by infiniteTransition.animateFloat(
        initialValue = -1.5f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "companion_breath_bob"
    )
    val blinkOpen by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4200
                1f at 0
                1f at 3600
                0.08f at 3720
                1f at 3880
                1f at 4200
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "companion_blink"
    )
    val waveAngle by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "companion_wave"
    )

    val coverFactor by animateFloatAsState(
        targetValue = when (mood) {
            CompanionMood.COVERING_EYES -> 1f
            CompanionMood.WORRIED_PEEK -> 0.35f
            else -> 0f
        },
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "companion_cover_factor"
    )
    val celebrateFactor by animateFloatAsState(
        targetValue = if (mood == CompanionMood.CELEBRATING) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "companion_celebrate_factor"
    )
    val headTilt by animateFloatAsState(
        targetValue = when (mood) {
            CompanionMood.WORRIED_PEEK -> -5f
            CompanionMood.CELEBRATING -> 2.5f
            else -> 0f
        },
        animationSpec = spring(
            dampingRatio = 0.75f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "companion_tilt"
    )

    val semanticsMod = if (!contentDescription.isNullOrBlank()) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = breathBob.dp.toPx()
                rotationZ = headTilt
            }
            .then(semanticsMod)
    ) {
        val w = this.size.width
        val h = this.size.height
        val u = minOf(w, h) / 140f

        val cx = w * 0.5f
        val headCy = h * (0.56f - celebrateFactor * 0.05f)

        val hairDark = Color(0xFF472515)
        val hairMid = Color(0xFF6B3C23)
        val hairHighlight = Color(0xFF8C5636)
        val skinLight = Color(0xFFFDE0C8)
        val skinMid = Color(0xFFF6C8A6)
        val skinShadow = Color(0xFFE3AA84)
        val cheekColor = Color(0xFFFF8F85)
        val eyeIris = Color(0xFF231915)

        // 0. Shoulders / Sweater when celebrating
        if (celebrateFactor > 0.04f) {
            val torsoTop = headCy + 26f * u
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(shirtColor, shirtColor.copy(alpha = 0.85f)),
                    startY = torsoTop,
                    endY = h
                ),
                topLeft = Offset(cx - 28f * u, torsoTop),
                size = Size(56f * u, (h - torsoTop).coerceAtLeast(10f)),
                cornerRadius = CornerRadius(24f * u, 24f * u),
                alpha = celebrateFactor
            )
            // Raised waving arms
            rotate(degrees = -18f + waveAngle * 0.7f, pivot = Offset(cx - 26f * u, torsoTop + 6f * u)) {
                drawRoundRect(
                    color = shirtColor,
                    topLeft = Offset(cx - 44f * u, torsoTop - 22f * u),
                    size = Size(16f * u, 34f * u),
                    cornerRadius = CornerRadius(8f * u, 8f * u),
                    alpha = celebrateFactor
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(skinLight, skinMid)),
                    radius = 9.5f * u,
                    center = Offset(cx - 36f * u, torsoTop - 24f * u),
                    alpha = celebrateFactor
                )
            }
            rotate(degrees = 18f - waveAngle, pivot = Offset(cx + 26f * u, torsoTop + 6f * u)) {
                drawRoundRect(
                    color = shirtColor,
                    topLeft = Offset(cx + 28f * u, torsoTop - 24f * u),
                    size = Size(16f * u, 36f * u),
                    cornerRadius = CornerRadius(8f * u, 8f * u),
                    alpha = celebrateFactor
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(skinLight, skinMid)),
                    radius = 9.5f * u,
                    center = Offset(cx + 36f * u, torsoTop - 26f * u),
                    alpha = celebrateFactor
                )
            }
        }

        // 1. Twin Space Buns (behind head)
        val bunRadius = 21f * u
        val leftBunCenter = Offset(cx - 33f * u, headCy - 30f * u)
        val rightBunCenter = Offset(cx + 33f * u, headCy - 30f * u)
        listOf(leftBunCenter, rightBunCenter).forEach { center ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(hairHighlight, hairMid, hairDark),
                    center = Offset(center.x - 5f * u, center.y - 6f * u),
                    radius = bunRadius * 1.35f
                ),
                radius = bunRadius,
                center = center
            )
        }

        // Cute white & gold daisy hairclip on left bun
        drawDaisyClip(
            center = Offset(leftBunCenter.x + 8f * u, leftBunCenter.y + 8f * u),
            petalRadius = 3.8f * u,
            orbit = 4.5f * u
        )

        // 2. Ears peeking on sides
        drawCircle(
            brush = Brush.radialGradient(listOf(skinMid, skinShadow)),
            radius = 8.5f * u,
            center = Offset(cx - 42f * u, headCy + 2f * u)
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(skinMid, skinShadow)),
            radius = 8.5f * u,
            center = Offset(cx + 42f * u, headCy + 2f * u)
        )

        // 3. Hair Crown Back
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(hairHighlight, hairMid, hairDark),
                center = Offset(cx - 10f * u, headCy - 20f * u),
                radius = 54f * u
            ),
            radius = 43.5f * u,
            center = Offset(cx, headCy - 4f * u)
        )

        // 4. Soft Rounded Face
        val faceWidth = 82f * u
        val faceHeight = 72f * u
        val faceTopLeft = Offset(cx - faceWidth / 2f, headCy - faceHeight / 2f + 4f * u)
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(skinLight, skinMid, skinShadow),
                center = Offset(cx - 8f * u, headCy - 6f * u),
                radius = 56f * u
            ),
            topLeft = faceTopLeft,
            size = Size(faceWidth, faceHeight),
            cornerRadius = CornerRadius(36f * u, 36f * u)
        )

        // 5. Parted Front Bangs
        val leftBang = Path().apply {
            moveTo(cx - 42f * u, headCy + 2f * u)
            cubicTo(cx - 44f * u, headCy - 38f * u, cx - 8f * u, headCy - 45f * u, cx + 2f * u, headCy - 34f * u)
            cubicTo(cx - 8f * u, headCy - 18f * u, cx - 28f * u, headCy - 10f * u, cx - 42f * u, headCy + 2f * u)
            close()
        }
        val rightBang = Path().apply {
            moveTo(cx + 42f * u, headCy + 2f * u)
            cubicTo(cx + 44f * u, headCy - 38f * u, cx + 8f * u, headCy - 45f * u, cx - 2f * u, headCy - 34f * u)
            cubicTo(cx + 8f * u, headCy - 18f * u, cx + 28f * u, headCy - 10f * u, cx + 42f * u, headCy + 2f * u)
            close()
        }
        drawPath(leftBang, Brush.verticalGradient(listOf(hairHighlight, hairMid, hairDark)))
        drawPath(rightBang, Brush.verticalGradient(listOf(hairHighlight, hairMid, hairDark)))

        // 6. Rosy Cheeks
        val cheekAlpha = if (mood == CompanionMood.CELEBRATING) 0.56f else 0.42f
        drawOval(
            color = cheekColor.copy(alpha = cheekAlpha),
            topLeft = Offset(cx - 32f * u, headCy + 8f * u),
            size = Size(14f * u, 8.5f * u)
        )
        drawOval(
            color = cheekColor.copy(alpha = cheekAlpha),
            topLeft = Offset(cx + 18f * u, headCy + 8f * u),
            size = Size(14f * u, 8.5f * u)
        )

        // 7. Expressive Shiny Eyes (or Happy Arcs when Celebrating)
        val eyeY = headCy + 1.5f * u
        val leftEyeX = cx - 16f * u
        val rightEyeX = cx + 16f * u

        if (celebrateFactor > 0.5f) {
            // Happy crescent smiling eyes
            listOf(leftEyeX, rightEyeX).forEach { ex ->
                val arcPath = Path().apply {
                    moveTo(ex - 7f * u, eyeY + 2f * u)
                    quadraticTo(ex, eyeY - 7f * u, ex + 7f * u, eyeY + 2f * u)
                }
                drawPath(
                    path = arcPath,
                    color = eyeIris,
                    style = Stroke(width = 3.2f * u, cap = StrokeCap.Round)
                )
            }
        } else {
            val eyeH = (16f * u * blinkOpen).coerceAtLeast(2.2f * u)
            val eyeW = 14f * u
            listOf(leftEyeX, rightEyeX).forEach { ex ->
                if (blinkOpen > 0.25f) {
                    // Sclera & dark iris
                    drawOval(
                        color = eyeIris,
                        topLeft = Offset(ex - eyeW / 2f, eyeY - eyeH / 2f),
                        size = Size(eyeW, eyeH)
                    )
                    // Crisp 3D catchlight sparkles
                    drawCircle(
                        color = Color.White,
                        radius = 3.2f * u,
                        center = Offset(ex - 2.3f * u, eyeY - 2.8f * u)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = 1.5f * u,
                        center = Offset(ex + 2.8f * u, eyeY + 2.8f * u)
                    )
                } else {
                    drawLine(
                        color = eyeIris,
                        start = Offset(ex - 6f * u, eyeY),
                        end = Offset(ex + 6f * u, eyeY),
                        strokeWidth = 2.6f * u,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // 8. Eyebrows (tilted up in center on WORRIED_PEEK)
        val browY = headCy - 12.5f * u
        val worryLift = if (mood == CompanionMood.WORRIED_PEEK) 3.5f * u else 0f
        val leftBrow = Path().apply {
            moveTo(leftEyeX - 6f * u, browY + (if (mood == CompanionMood.WORRIED_PEEK) 2f * u else 0f))
            quadraticTo(leftEyeX, browY - 3f * u - worryLift, leftEyeX + 6.5f * u, browY - worryLift)
        }
        val rightBrow = Path().apply {
            moveTo(rightEyeX - 6.5f * u, browY - worryLift)
            quadraticTo(rightEyeX, browY - 3f * u - worryLift, rightEyeX + 6f * u, browY + (if (mood == CompanionMood.WORRIED_PEEK) 2f * u else 0f))
        }
        drawPath(leftBrow, hairDark, style = Stroke(width = 2.6f * u, cap = StrokeCap.Round))
        drawPath(rightBrow, hairDark, style = Stroke(width = 2.6f * u, cap = StrokeCap.Round))

        // 9. Nose & Mouth
        drawOval(
            color = skinShadow.copy(alpha = 0.72f),
            topLeft = Offset(cx - 2.6f * u, headCy + 8.5f * u),
            size = Size(5.2f * u, 3.6f * u)
        )
        when (mood) {
            CompanionMood.WORRIED_PEEK -> {
                val sadMouth = Path().apply {
                    moveTo(cx - 6.5f * u, headCy + 19f * u)
                    quadraticTo(cx, headCy + 15f * u, cx + 6.5f * u, headCy + 19f * u)
                }
                drawPath(sadMouth, hairDark, style = Stroke(width = 2.4f * u, cap = StrokeCap.Round))
            }
            CompanionMood.CELEBRATING -> {
                val mouthPath = Path().apply {
                    moveTo(cx - 9f * u, headCy + 15f * u)
                    quadraticTo(cx, headCy + 26f * u, cx + 9f * u, headCy + 15f * u)
                    close()
                }
                drawPath(mouthPath, Color(0xFF9C2D3C))
                drawOval(
                    color = Color(0xFFFF7A8A),
                    topLeft = Offset(cx - 4.5f * u, headCy + 18.5f * u),
                    size = Size(9f * u, 4f * u)
                )
            }
            else -> {
                val smile = Path().apply {
                    moveTo(cx - 6.5f * u, headCy + 16.5f * u)
                    quadraticTo(cx, headCy + 21.5f * u, cx + 6.5f * u, headCy + 16.5f * u)
                }
                drawPath(smile, Color(0xFF7B3D2F), style = Stroke(width = 2.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }

        // 10. Foreground Paws / Hands (gripping sheet rim in PEEKING or raised over eyes in COVERING_EYES)
        if (celebrateFactor < 0.5f) {
            val restHandY = h * 0.875f
            val coverHandY = eyeY + 1.5f * u
            val leftHandY = restHandY + (coverHandY - restHandY) * coverFactor
            val rightHandY = restHandY + (coverHandY - restHandY) * (if (mood == CompanionMood.WORRIED_PEEK) 0.1f else coverFactor)
            val leftHandX = cx - (34f - 17f * coverFactor) * u
            val rightHandX = cx + (34f - 17f * (if (mood == CompanionMood.WORRIED_PEEK) 0f else coverFactor)) * u

            if (coverFactor > 0.45f) {
                // Hands covering eyes with tiny finger ridges
                drawCoveringHand(
                    center = Offset(leftHandX, leftHandY),
                    u = u,
                    skinLight = skinLight,
                    skinMid = skinMid,
                    skinShadow = skinShadow,
                    tiltDeg = -14f
                )
                drawCoveringHand(
                    center = Offset(rightHandX, rightHandY),
                    u = u,
                    skinLight = skinLight,
                    skinMid = skinMid,
                    skinShadow = skinShadow,
                    tiltDeg = 14f
                )
            } else {
                // Paws gripping the top edge of the card/sheet cleanly
                drawGrippingPaw(
                    center = Offset(leftHandX, leftHandY),
                    u = u,
                    skinLight = skinLight,
                    skinMid = skinMid,
                    skinShadow = skinShadow
                )
                drawGrippingPaw(
                    center = Offset(rightHandX, rightHandY),
                    u = u,
                    skinLight = skinLight,
                    skinMid = skinMid,
                    skinShadow = skinShadow
                )
            }
        }
    }
}

private fun DrawScope.drawDaisyClip(center: Offset, petalRadius: Float, orbit: Float) {
    for (i in 0 until 5) {
        val angle = (2.0 * PI * i / 5.0).toFloat()
        val px = center.x + orbit * cos(angle)
        val py = center.y + orbit * sin(angle)
        drawCircle(
            color = Color.White,
            radius = petalRadius,
            center = Offset(px, py)
        )
    }
    drawCircle(
        color = Color(0xFFF6C644),
        radius = petalRadius * 0.95f,
        center = center
    )
}

private fun DrawScope.drawGrippingPaw(
    center: Offset,
    u: Float,
    skinLight: Color,
    skinMid: Color,
    skinShadow: Color
) {
    val w = 22f * u
    val h = 15f * u
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(skinLight, skinMid)),
        topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
        size = Size(w, h),
        cornerRadius = CornerRadius(h / 2f, h / 2f)
    )
    // Little finger creases on the paw
    listOf(-4.5f * u, 0f, 4.5f * u).forEach { dx ->
        drawLine(
            color = skinShadow.copy(alpha = 0.55f),
            start = Offset(center.x + dx, center.y + 1.5f * u),
            end = Offset(center.x + dx, center.y + h * 0.44f),
            strokeWidth = 1.4f * u,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawCoveringHand(
    center: Offset,
    u: Float,
    skinLight: Color,
    skinMid: Color,
    skinShadow: Color,
    tiltDeg: Float
) {
    rotate(degrees = tiltDeg, pivot = center) {
        val w = 26f * u
        val h = 22f * u
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(skinLight, skinMid)),
            topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
            size = Size(w, h),
            cornerRadius = CornerRadius(11f * u, 11f * u)
        )
        listOf(-5f * u, 0f, 5f * u).forEach { dx ->
            drawLine(
                color = skinShadow.copy(alpha = 0.48f),
                start = Offset(center.x + dx, center.y - h * 0.42f),
                end = Offset(center.x + dx, center.y + h * 0.1f),
                strokeWidth = 1.5f * u,
                cap = StrokeCap.Round
            )
        }
    }
}
