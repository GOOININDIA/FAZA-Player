package com.example.editz.model

import androidx.annotation.DrawableRes
import androidx.annotation.FontRes
import androidx.compose.runtime.Immutable
import com.example.R
import com.example.editz.engine.AdjustmentMath
import java.util.UUID

enum class EditzToolTab(val label: String) {
    LAYERS("Layers"),
    ADJUST("Adjust"),
    FILTERS("Filters"),
    CROP("Crop"),
    TEXT("Text"),
    STICKERS("Stickers")
}

enum class LayerBlendMode(val label: String) {
    NORMAL("Normal"),
    MULTIPLY("Multiply"),
    SCREEN("Screen"),
    OVERLAY("Overlay"),
    DARKEN("Darken"),
    LIGHTEN("Lighten"),
    ADD("Add")
}

enum class CropAspectRatio(val label: String, val ratio: Float?) {
    FREE("Free", null),
    SQUARE("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    LANDSCAPE_16_9("16:9", 16f / 9f)
}

@Immutable
data class CropTransformState(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
    val aspectRatio: CropAspectRatio = CropAspectRatio.FREE,
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false
) {
    fun toNormalizedRect(): AdjustmentMath.NormalizedRect =
        AdjustmentMath.NormalizedRect(left, top, right, bottom)
}

@Immutable
data class EditzAdjustments(
    val brightness: Float = 0f,   // -1f..1f
    val contrast: Float = 0f,     // -1f..1f
    val saturation: Float = 1f,   // 0f..2f
    val warmth: Float = 0f,       // -1f..1f
    val sharpness: Float = 0f,    // 0f..1f
    val vignette: Float = 0f      // 0f..1f
) {
    val isDefault: Boolean
        get() = brightness == 0f &&
            contrast == 0f &&
            saturation == 1f &&
            warmth == 0f &&
            sharpness == 0f &&
            vignette == 0f
}

/**
 * 14 built-in non-destructive filters with pure-Kotlin color matrix coefficients + optional film grain / vignette boost.
 */
enum class EditzFilterType(
    val displayName: String,
    val previewAccentArgb: Long,
    val matrix: FloatArray,
    val grainStrength: Float = 0f
) {
    VINTAGE(
        displayName = "Vintage",
        previewAccentArgb = 0xFFD4A373,
        matrix = floatArrayOf(
            0.90f, 0.25f, 0.08f, 0f, 12f,
            0.12f, 0.82f, 0.08f, 0f, 6f,
            0.05f, 0.16f, 0.65f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f
        ),
        grainStrength = 0.08f
    ),
    BLACK_AND_WHITE(
        displayName = "B&W",
        previewAccentArgb = 0xFFB0B4BC,
        matrix = floatArrayOf(
            0.299f, 0.587f, 0.114f, 0f, 0f,
            0.299f, 0.587f, 0.114f, 0f, 0f,
            0.299f, 0.587f, 0.114f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    COOL(
        displayName = "Cool",
        previewAccentArgb = 0xFF60A5FA,
        matrix = floatArrayOf(
            0.90f, 0f, 0f, 0f, -8f,
            0f, 1.00f, 0f, 0f, 2f,
            0f, 0f, 1.16f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    WARM(
        displayName = "Warm",
        previewAccentArgb = 0xFFF59E0B,
        matrix = floatArrayOf(
            1.15f, 0f, 0f, 0f, 14f,
            0f, 1.03f, 0f, 0f, 4f,
            0f, 0f, 0.86f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    FILM_GRAIN(
        displayName = "Film Grain",
        previewAccentArgb = 0xFFA8A29E,
        matrix = floatArrayOf(
            1.04f, 0.02f, 0f, 0f, 4f,
            0.02f, 1.02f, 0f, 0f, 2f,
            0f, 0.02f, 0.96f, 0f, -2f,
            0f, 0f, 0f, 1f, 0f
        ),
        grainStrength = 0.24f
    ),
    SEPIA(
        displayName = "Sepia",
        previewAccentArgb = 0xFFB45309,
        matrix = floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    VIVID(
        displayName = "Vivid",
        previewAccentArgb = 0xFFEC4899,
        matrix = floatArrayOf(
            1.24f, -0.10f, -0.04f, 0f, -6f,
            -0.06f, 1.24f, -0.06f, 0f, -6f,
            -0.04f, -0.10f, 1.24f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    MATTE_FADE(
        displayName = "Matte Fade",
        previewAccentArgb = 0xFF9CA3AF,
        matrix = floatArrayOf(
            0.88f, 0.04f, 0.04f, 0f, 22f,
            0.02f, 0.88f, 0.04f, 0f, 22f,
            0.04f, 0.04f, 0.90f, 0f, 24f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    NOIR(
        displayName = "Noir",
        previewAccentArgb = 0xFF4B5563,
        matrix = floatArrayOf(
            0.38f, 0.72f, 0.14f, 0f, -26f,
            0.38f, 0.72f, 0.14f, 0f, -26f,
            0.38f, 0.72f, 0.14f, 0f, -26f,
            0f, 0f, 0f, 1f, 0f
        ),
        grainStrength = 0.12f
    ),
    GOLDEN_HOUR(
        displayName = "Golden",
        previewAccentArgb = 0xFFFBBF24,
        matrix = floatArrayOf(
            1.18f, 0.08f, 0f, 0f, 16f,
            0.04f, 1.04f, 0f, 0f, 8f,
            0f, 0f, 0.78f, 0f, -12f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    CYBER_TEAL(
        displayName = "Teal & Orange",
        previewAccentArgb = 0xFF14B8A6,
        matrix = floatArrayOf(
            1.14f, -0.05f, -0.08f, 0f, 6f,
            -0.02f, 1.05f, 0.06f, 0f, 2f,
            -0.06f, 0.10f, 1.12f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    PASTEL_BLOOM(
        displayName = "Pastel",
        previewAccentArgb = 0xFFF472B6,
        matrix = floatArrayOf(
            0.94f, 0.08f, 0.06f, 0f, 18f,
            0.04f, 0.92f, 0.08f, 0f, 16f,
            0.06f, 0.06f, 0.98f, 0f, 20f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    CRISP_DRAMA(
        displayName = "Crisp",
        previewAccentArgb = 0xFF8B5CF6,
        matrix = floatArrayOf(
            1.20f, -0.06f, -0.04f, 0f, -12f,
            -0.04f, 1.18f, -0.04f, 0f, -12f,
            -0.04f, -0.06f, 1.22f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    EMERALD_MIST(
        displayName = "Emerald",
        previewAccentArgb = 0xFF10B981,
        matrix = floatArrayOf(
            0.88f, 0.04f, 0f, 0f, -4f,
            0.04f, 1.12f, 0.04f, 0f, 8f,
            0f, 0.06f, 0.96f, 0f, 2f,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

@Immutable
data class AppliedFilter(
    val id: String = UUID.randomUUID().toString(),
    val type: EditzFilterType,
    val intensity: Float = 1f
)

/**
 * Bundled Google Fonts (SIL Open Font License 1.1) located in app/src/main/res/font/.
 */
enum class EditzFontFamily(
    val displayName: String,
    @FontRes val fontRes: Int,
    val licenseNote: String
) {
    OUTFIT("Outfit", R.font.outfit, "SIL OFL 1.1"),
    PLUS_JAKARTA("Jakarta", R.font.plus_jakarta_sans, "SIL OFL 1.1"),
    PLAYFAIR("Playfair", R.font.playfair_display, "SIL OFL 1.1"),
    BEBAS_NEUE("Bebas", R.font.bebas_neue, "SIL OFL 1.1"),
    PACIFICO("Pacifico", R.font.pacifico, "SIL OFL 1.1"),
    JETBRAINS_MONO("Mono", R.font.jetbrains_mono, "SIL OFL 1.1"),
    INSTRUMENT_SANS("Instrument", R.font.instrument_sans, "SIL OFL 1.1"),
    MULISH("Mulish", R.font.mulish, "SIL OFL 1.1")
}

enum class EditzTextAlign(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class ShapeKind(val label: String) {
    RECTANGLE("Rectangle"),
    CIRCLE("Circle"),
    LINE("Line")
}

/**
 * Original vector stickers created for FAZA Editz (bundled in res/drawable/).
 */
enum class StickerAsset(
    val displayName: String,
    @DrawableRes val drawableRes: Int
) {
    SPARKLES("Sparkles", R.drawable.ic_editz_sticker_sparkles),
    STAR_BURST("Star Burst", R.drawable.ic_editz_sticker_starburst),
    HEART("Heart", R.drawable.ic_editz_sticker_heart),
    CROWN("Crown", R.drawable.ic_editz_sticker_crown),
    BOLT("Bolt", R.drawable.ic_editz_sticker_bolt),
    SUN("Sun", R.drawable.ic_editz_sticker_sun),
    MOON("Moon", R.drawable.ic_editz_sticker_moon),
    CAMERA_BADGE("Camera", R.drawable.ic_editz_sticker_camera),
    FLAME("Flame", R.drawable.ic_editz_sticker_flame),
    SMILE("Smile", R.drawable.ic_editz_sticker_smile),
    MUSIC("Music", R.drawable.ic_editz_sticker_music),
    VERIFIED("Verified", R.drawable.ic_editz_sticker_verified)
}

@Immutable
sealed interface EditzLayer {
    val id: String
    val name: String
    val opacity: Float
    val blendMode: LayerBlendMode
    val isVisible: Boolean
    val isLocked: Boolean
    val normalizedX: Float
    val normalizedY: Float
    val scale: Float
    val rotationDegrees: Float

    fun withCommon(
        name: String = this.name,
        opacity: Float = this.opacity,
        blendMode: LayerBlendMode = this.blendMode,
        isVisible: Boolean = this.isVisible,
        isLocked: Boolean = this.isLocked,
        normalizedX: Float = this.normalizedX,
        normalizedY: Float = this.normalizedY,
        scale: Float = this.scale,
        rotationDegrees: Float = this.rotationDegrees
    ): EditzLayer

    @Immutable
    data class ImageLayer(
        override val id: String = UUID.randomUUID().toString(),
        override val name: String = "Image Layer",
        val imagePath: String,
        val isBackgroundBase: Boolean = false,
        override val opacity: Float = 1f,
        override val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
        override val isVisible: Boolean = true,
        override val isLocked: Boolean = false,
        override val normalizedX: Float = 0.5f,
        override val normalizedY: Float = 0.5f,
        override val scale: Float = 1f,
        override val rotationDegrees: Float = 0f
    ) : EditzLayer {
        override fun withCommon(
            name: String,
            opacity: Float,
            blendMode: LayerBlendMode,
            isVisible: Boolean,
            isLocked: Boolean,
            normalizedX: Float,
            normalizedY: Float,
            scale: Float,
            rotationDegrees: Float
        ): EditzLayer = copy(
            name = name,
            opacity = opacity.coerceIn(0f, 1f),
            blendMode = blendMode,
            isVisible = isVisible,
            isLocked = isLocked,
            normalizedX = normalizedX.coerceIn(-0.5f, 1.5f),
            normalizedY = normalizedY.coerceIn(-0.5f, 1.5f),
            scale = scale.coerceIn(0.15f, 6f),
            rotationDegrees = rotationDegrees
        )
    }

    @Immutable
    data class TextLayer(
        override val id: String = UUID.randomUUID().toString(),
        override val name: String = "Text",
        val text: String = "FAZA Editz",
        val fontFamily: EditzFontFamily = EditzFontFamily.OUTFIT,
        val textSizeSp: Float = 36f,
        val colorArgb: Long = 0xFFFFFFFF,
        val strokeWidthDp: Float = 0f,
        val strokeColorArgb: Long = 0xFF000000,
        val hasShadow: Boolean = true,
        val shadowColorArgb: Long = 0x99000000,
        val textAlign: EditzTextAlign = EditzTextAlign.CENTER,
        override val opacity: Float = 1f,
        override val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
        override val isVisible: Boolean = true,
        override val isLocked: Boolean = false,
        override val normalizedX: Float = 0.5f,
        override val normalizedY: Float = 0.5f,
        override val scale: Float = 1f,
        override val rotationDegrees: Float = 0f
    ) : EditzLayer {
        override fun withCommon(
            name: String,
            opacity: Float,
            blendMode: LayerBlendMode,
            isVisible: Boolean,
            isLocked: Boolean,
            normalizedX: Float,
            normalizedY: Float,
            scale: Float,
            rotationDegrees: Float
        ): EditzLayer = copy(
            name = name,
            opacity = opacity.coerceIn(0f, 1f),
            blendMode = blendMode,
            isVisible = isVisible,
            isLocked = isLocked,
            normalizedX = normalizedX.coerceIn(-0.5f, 1.5f),
            normalizedY = normalizedY.coerceIn(-0.5f, 1.5f),
            scale = scale.coerceIn(0.15f, 6f),
            rotationDegrees = rotationDegrees
        )
    }

    @Immutable
    data class StickerLayer(
        override val id: String = UUID.randomUUID().toString(),
        override val name: String,
        val sticker: StickerAsset,
        val tintArgb: Long? = null,
        override val opacity: Float = 1f,
        override val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
        override val isVisible: Boolean = true,
        override val isLocked: Boolean = false,
        override val normalizedX: Float = 0.5f,
        override val normalizedY: Float = 0.5f,
        override val scale: Float = 1f,
        override val rotationDegrees: Float = 0f
    ) : EditzLayer {
        override fun withCommon(
            name: String,
            opacity: Float,
            blendMode: LayerBlendMode,
            isVisible: Boolean,
            isLocked: Boolean,
            normalizedX: Float,
            normalizedY: Float,
            scale: Float,
            rotationDegrees: Float
        ): EditzLayer = copy(
            name = name,
            opacity = opacity.coerceIn(0f, 1f),
            blendMode = blendMode,
            isVisible = isVisible,
            isLocked = isLocked,
            normalizedX = normalizedX.coerceIn(-0.5f, 1.5f),
            normalizedY = normalizedY.coerceIn(-0.5f, 1.5f),
            scale = scale.coerceIn(0.15f, 6f),
            rotationDegrees = rotationDegrees
        )
    }

    @Immutable
    data class ShapeLayer(
        override val id: String = UUID.randomUUID().toString(),
        override val name: String,
        val shapeKind: ShapeKind,
        val fillColorArgb: Long = 0x66B31242,
        val strokeColorArgb: Long = 0xFFFFFFFF,
        val strokeWidthDp: Float = 4f,
        val widthFraction: Float = 0.36f,
        val heightFraction: Float = 0.24f,
        override val opacity: Float = 1f,
        override val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
        override val isVisible: Boolean = true,
        override val isLocked: Boolean = false,
        override val normalizedX: Float = 0.5f,
        override val normalizedY: Float = 0.5f,
        override val scale: Float = 1f,
        override val rotationDegrees: Float = 0f
    ) : EditzLayer {
        override fun withCommon(
            name: String,
            opacity: Float,
            blendMode: LayerBlendMode,
            isVisible: Boolean,
            isLocked: Boolean,
            normalizedX: Float,
            normalizedY: Float,
            scale: Float,
            rotationDegrees: Float
        ): EditzLayer = copy(
            name = name,
            opacity = opacity.coerceIn(0f, 1f),
            blendMode = blendMode,
            isVisible = isVisible,
            isLocked = isLocked,
            normalizedX = normalizedX.coerceIn(-0.5f, 1.5f),
            normalizedY = normalizedY.coerceIn(-0.5f, 1.5f),
            scale = scale.coerceIn(0.15f, 6f),
            rotationDegrees = rotationDegrees
        )
    }
}

@Immutable
data class EditzProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Untitled Edit",
    val baseImagePath: String? = null,
    val isBlankCanvas: Boolean = false,
    val sourceWidth: Int = 1080,
    val sourceHeight: Int = 1080,
    val cropTransform: CropTransformState = CropTransformState(),
    val adjustments: EditzAdjustments = EditzAdjustments(),
    val filterStack: List<AppliedFilter> = emptyList(),
    val layers: List<EditzLayer> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val hasMedia: Boolean
        get() = isBlankCanvas || baseImagePath != null || layers.isNotEmpty()
}

@Immutable
data class EditzProjectSummary(
    val id: String,
    val title: String,
    val baseImagePath: String?,
    val layerCount: Int,
    val updatedAtMs: Long
)

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    JPG("JPG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png")
}

enum class ExportResolution(val label: String, val maxLongEdgePx: Int?, val isProOnly: Boolean = false) {
    HD_720("720p", 720),
    FHD_1080("1080p", 1080),
    UHD_2048("2048px", 2048),
    ORIGINAL("Original", null, isProOnly = false)
}

@Immutable
data class ExportConfig(
    val format: ExportFormat = ExportFormat.JPG,
    val quality: Int = 92,
    val resolution: ExportResolution = ExportResolution.UHD_2048
)
