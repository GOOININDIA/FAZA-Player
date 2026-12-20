package com.example.editor

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class EditorToolCategory(val label: String) {
    PRESETS("Presets"),
    CROP("Crop"),
    LIGHT("Light"),
    COLOR("Color"),
    CURVES("Curves"),
    HSL("Mix"),
    WHEELS("Grading"),
    BLUR("Blur"),
    EFFECTS("Effects"),
    DETAIL("Detail"),
    OPTICS("Optics"),
    PROFILES("Profiles"),
    PORTRAIT("Portrait"),
    RETOUCH("Remove"),
    MASKS("Masking"),
    OVERLAYS("Overlays")
}

enum class CropPresetGroup {
    GENERAL,
    RATIOS,
    INSTAGRAM,
    TIKTOK
}

enum class CropAspectPreset(
    val label: String,
    val ratio: Float?,
    val group: CropPresetGroup = CropPresetGroup.GENERAL
) {
    FREE("Free", null, CropPresetGroup.GENERAL),
    ORIGINAL("Original", -1f, CropPresetGroup.GENERAL),

    // Standard Ratios
    RATIO_16_10("16×10", 16f / 10f, CropPresetGroup.RATIOS),
    RATIO_16_9("16×9", 16f / 9f, CropPresetGroup.RATIOS),
    RATIO_11_8_5("11×8.5", 11f / 8.5f, CropPresetGroup.RATIOS),
    RATIO_7_5("7×5", 7f / 5f, CropPresetGroup.RATIOS),
    RATIO_5_4("5×4", 5f / 4f, CropPresetGroup.RATIOS),
    RATIO_4_3("4×3", 4f / 3f, CropPresetGroup.RATIOS),
    RATIO_3_2("3×2", 3f / 2f, CropPresetGroup.RATIOS),
    RATIO_2_1("2×1", 2f, CropPresetGroup.RATIOS),
    SQUARE_1_1("1×1", 1f, CropPresetGroup.RATIOS),
    RATIO_3_4("3×4", 3f / 4f, CropPresetGroup.RATIOS),
    RATIO_9_16("9×16", 9f / 16f, CropPresetGroup.RATIOS),

    // Instagram
    IG_SQUARE("Square", 1f, CropPresetGroup.INSTAGRAM),
    IG_STORY("Story", 9f / 16f, CropPresetGroup.INSTAGRAM),
    IG_PORTRAIT("Portrait", 4f / 5f, CropPresetGroup.INSTAGRAM),
    IG_LANDSCAPE("Landscape", 1.91f, CropPresetGroup.INSTAGRAM),
    IG_PROFILE("Profile Photo", 1f, CropPresetGroup.INSTAGRAM),

    // TikTok
    TIKTOK("TikTok", 9f / 16f, CropPresetGroup.TIKTOK)
}

enum class WhiteBalancePreset(
    val label: String,
    val temperature: Float,
    val tint: Float
) {
    AS_SHOT("As Shot", 0f, 0f),
    AUTO("Auto", 0f, 0f),
    CUSTOM("Custom", 0f, 0f),
    DAYLIGHT("Daylight", 8f, 2f),
    CLOUDY("Cloudy", 22f, 6f),
    SHADE("Shade", 34f, 8f),
    TUNGSTEN("Tungsten", -32f, -4f),
    FLUORESCENT("Fluorescent", -14f, 22f)
}

enum class BokehStyle(val label: String) {
    CIRCLE("Circle"),
    BUBBLE("Bubble"),
    FIVE_BLADE("5-blade"),
    RING("Ring")
}

enum class GlowStyle(val label: String) {
    BLOOM("Bloom"),
    DIFFUSION("Diffusion"),
    HALATION("Halation"),
    MOTION("Motion"),
    STREAK("Streak")
}

enum class EditorColorProfile(
    val id: String,
    val label: String,
    val badgeArgb: Long,
    val contrastBoost: Float = 0f,
    val vibranceBoost: Float = 0f,
    val saturationBoost: Float = 0f,
    val shadowLift: Float = 0f,
    val warmShift: Float = 0f,
    val isMonochrome: Boolean = false
) {
    STANDARD("standard", "Color Standard", 0xFF3B82F6),
    VIVID("vivid", "FAZA Vivid", 0xFFEC4899, contrastBoost = 16f, vibranceBoost = 28f, saturationBoost = 12f),
    LANDSCAPE("landscape", "Landscape", 0xFF0EA5E9, contrastBoost = 12f, vibranceBoost = 24f, warmShift = -4f),
    PORTRAIT("portrait", "Portrait", 0xFFF472B6, contrastBoost = -4f, vibranceBoost = 10f, shadowLift = 12f, warmShift = 8f),
    NEUTRAL("neutral", "Neutral", 0xFF94A3B8, contrastBoost = -10f, saturationBoost = -10f),
    FLAT("flat", "Flat Log", 0xFF64748B, contrastBoost = -24f, saturationBoost = -16f, shadowLift = 18f),
    MODERN_MATTE("modern_matte", "Modern Matte", 0xFFF59E0B, contrastBoost = 8f, saturationBoost = -10f, shadowLift = 20f, warmShift = 10f),
    MONOCHROME("monochrome", "Monochrome", 0xFF9CA3AF, contrastBoost = 14f, isMonochrome = true),
    BW_PUNCH("bw_punch", "B&W Punch", 0xFF4B5563, contrastBoost = 36f, isMonochrome = true);

    companion object {
        fun fromId(id: String?): EditorColorProfile =
            entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

enum class ToneCurveChannel(val label: String) {
    MASTER("RGB"),
    RED("Red"),
    GREEN("Green"),
    BLUE("Blue")
}

/**
 * 5-node curve control values (x fixed at 0, 64, 128, 192, 255; y mutable in 0f..255f).
 */
data class CurveNodes(
    val y0: Float = 0f,
    val y1: Float = 64f,
    val y2: Float = 128f,
    val y3: Float = 192f,
    val y4: Float = 255f
) {
    fun asList(): List<Float> = listOf(y0, y1, y2, y3, y4)

    fun withNode(index: Int, value: Float): CurveNodes {
        val clamped = value.coerceIn(0f, 255f)
        return when (index) {
            0 -> copy(y0 = clamped)
            1 -> copy(y1 = clamped)
            2 -> copy(y2 = clamped)
            3 -> copy(y3 = clamped)
            4 -> copy(y4 = clamped)
            else -> this
        }
    }

    fun isIdentity(): Boolean =
        kotlin.math.abs(y0 - 0f) < 0.5f &&
            kotlin.math.abs(y1 - 64f) < 0.5f &&
            kotlin.math.abs(y2 - 128f) < 0.5f &&
            kotlin.math.abs(y3 - 192f) < 0.5f &&
            kotlin.math.abs(y4 - 255f) < 0.5f

    fun toJson(): JSONObject = JSONObject().apply {
        put("y0", y0.toDouble())
        put("y1", y1.toDouble())
        put("y2", y2.toDouble())
        put("y3", y3.toDouble())
        put("y4", y4.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): CurveNodes {
            if (obj == null) return CurveNodes()
            return CurveNodes(
                y0 = obj.optDouble("y0", 0.0).toFloat().coerceIn(0f, 255f),
                y1 = obj.optDouble("y1", 64.0).toFloat().coerceIn(0f, 255f),
                y2 = obj.optDouble("y2", 128.0).toFloat().coerceIn(0f, 255f),
                y3 = obj.optDouble("y3", 192.0).toFloat().coerceIn(0f, 255f),
                y4 = obj.optDouble("y4", 255.0).toFloat().coerceIn(0f, 255f)
            )
        }
    }
}

data class ToneCurvesState(
    val master: CurveNodes = CurveNodes(),
    val red: CurveNodes = CurveNodes(),
    val green: CurveNodes = CurveNodes(),
    val blue: CurveNodes = CurveNodes()
) {
    fun forChannel(channel: ToneCurveChannel): CurveNodes = when (channel) {
        ToneCurveChannel.MASTER -> master
        ToneCurveChannel.RED -> red
        ToneCurveChannel.GREEN -> green
        ToneCurveChannel.BLUE -> blue
    }

    fun updateChannel(channel: ToneCurveChannel, nodes: CurveNodes): ToneCurvesState = when (channel) {
        ToneCurveChannel.MASTER -> copy(master = nodes)
        ToneCurveChannel.RED -> copy(red = nodes)
        ToneCurveChannel.GREEN -> copy(green = nodes)
        ToneCurveChannel.BLUE -> copy(blue = nodes)
    }

    fun isIdentity(): Boolean =
        master.isIdentity() && red.isIdentity() && green.isIdentity() && blue.isIdentity()

    fun toJson(): JSONObject = JSONObject().apply {
        put("master", master.toJson())
        put("red", red.toJson())
        put("green", green.toJson())
        put("blue", blue.toJson())
    }

    companion object {
        fun fromJson(obj: JSONObject?): ToneCurvesState {
            if (obj == null) return ToneCurvesState()
            return ToneCurvesState(
                master = CurveNodes.fromJson(obj.optJSONObject("master")),
                red = CurveNodes.fromJson(obj.optJSONObject("red")),
                green = CurveNodes.fromJson(obj.optJSONObject("green")),
                blue = CurveNodes.fromJson(obj.optJSONObject("blue"))
            )
        }
    }
}

enum class HslColorBand(val label: String, val centerHueDeg: Float, val previewColorArgb: Long) {
    RED("Red", 0f, 0xFFEF4444),
    ORANGE("Orange", 30f, 0xFFF97316),
    YELLOW("Yellow", 60f, 0xFFEAB308),
    GREEN("Green", 120f, 0xFF22C55E),
    AQUA("Aqua", 180f, 0xFF06B6D4),
    BLUE("Blue", 230f, 0xFF3B82F6),
    PURPLE("Purple", 275f, 0xFFA855F7),
    MAGENTA("Magenta", 320f, 0xFFEC4899)
}

data class HslBandAdjustment(
    val hue: Float = 0f,        // -100..100
    val saturation: Float = 0f, // -100..100
    val luminance: Float = 0f   // -100..100
) {
    fun isZero(): Boolean =
        kotlin.math.abs(hue) < 0.1f &&
            kotlin.math.abs(saturation) < 0.1f &&
            kotlin.math.abs(luminance) < 0.1f

    fun toJson(): JSONObject = JSONObject().apply {
        put("hue", hue.toDouble())
        put("sat", saturation.toDouble())
        put("lum", luminance.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): HslBandAdjustment {
            if (obj == null) return HslBandAdjustment()
            return HslBandAdjustment(
                hue = obj.optDouble("hue", 0.0).toFloat().coerceIn(-100f, 100f),
                saturation = obj.optDouble("sat", 0.0).toFloat().coerceIn(-100f, 100f),
                luminance = obj.optDouble("lum", 0.0).toFloat().coerceIn(-100f, 100f)
            )
        }
    }
}

data class ColorWheelsState(
    val shadowsHue: Float = 210f,
    val shadowsSat: Float = 0f,       // 0..100
    val shadowsLum: Float = 0f,       // -100..100
    val midtonesHue: Float = 35f,
    val midtonesSat: Float = 0f,      // 0..100
    val midtonesLum: Float = 0f,      // -100..100
    val highlightsHue: Float = 45f,
    val highlightsSat: Float = 0f,    // 0..100
    val highlightsLum: Float = 0f,    // -100..100
    val splitBalance: Float = 0f      // -100..100
) {
    fun isNeutral(): Boolean =
        shadowsSat < 0.5f && kotlin.math.abs(shadowsLum) < 0.5f &&
            midtonesSat < 0.5f && kotlin.math.abs(midtonesLum) < 0.5f &&
            highlightsSat < 0.5f && kotlin.math.abs(highlightsLum) < 0.5f

    fun toJson(): JSONObject = JSONObject().apply {
        put("shHue", shadowsHue.toDouble())
        put("shSat", shadowsSat.toDouble())
        put("shLum", shadowsLum.toDouble())
        put("midHue", midtonesHue.toDouble())
        put("midSat", midtonesSat.toDouble())
        put("midLum", midtonesLum.toDouble())
        put("hiHue", highlightsHue.toDouble())
        put("hiSat", highlightsSat.toDouble())
        put("hiLum", highlightsLum.toDouble())
        put("bal", splitBalance.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): ColorWheelsState {
            if (obj == null) return ColorWheelsState()
            return ColorWheelsState(
                shadowsHue = obj.optDouble("shHue", 210.0).toFloat(),
                shadowsSat = obj.optDouble("shSat", 0.0).toFloat(),
                shadowsLum = obj.optDouble("shLum", 0.0).toFloat(),
                midtonesHue = obj.optDouble("midHue", 35.0).toFloat(),
                midtonesSat = obj.optDouble("midSat", 0.0).toFloat(),
                midtonesLum = obj.optDouble("midLum", 0.0).toFloat(),
                highlightsHue = obj.optDouble("hiHue", 45.0).toFloat(),
                highlightsSat = obj.optDouble("hiSat", 0.0).toFloat(),
                highlightsLum = obj.optDouble("hiLum", 0.0).toFloat(),
                splitBalance = obj.optDouble("bal", 0.0).toFloat()
            )
        }
    }
}

enum class MaskType(val label: String) {
    SUBJECT("Select Subject"),
    SKY("Select Sky"),
    BACKGROUND("Select Background"),
    BRUSH("Brush"),
    LINEAR_GRADIENT("Linear Gradient"),
    RADIAL_GRADIENT("Radial Gradient"),
    COLOR_RANGE("Color Range"),
    LUMINANCE_RANGE("Luminance Range")
}

data class NormalizedPoint(val x: Float, val y: Float)

data class BrushStroke(
    val points: List<NormalizedPoint>,
    val radiusNorm: Float = 0.06f,
    val feather: Float = 0.5f,
    val erase: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("radius", radiusNorm.toDouble())
        put("feather", feather.toDouble())
        put("erase", erase)
        val arr = JSONArray()
        points.forEach { pt ->
            arr.put(JSONObject().put("x", pt.x.toDouble()).put("y", pt.y.toDouble()))
        }
        put("points", arr)
    }

    companion object {
        fun fromJson(obj: JSONObject): BrushStroke {
            val arr = obj.optJSONArray("points") ?: JSONArray()
            val pts = buildList {
                for (i in 0 until arr.length()) {
                    val p = arr.optJSONObject(i) ?: continue
                    add(NormalizedPoint(p.optDouble("x", 0.5).toFloat(), p.optDouble("y", 0.5).toFloat()))
                }
            }
            return BrushStroke(
                points = pts,
                radiusNorm = obj.optDouble("radius", 0.06).toFloat(),
                feather = obj.optDouble("feather", 0.5).toFloat(),
                erase = obj.optBoolean("erase", false)
            )
        }
    }
}

data class SelectiveMask(
    val id: String = UUID.randomUUID().toString(),
    val type: MaskType,
    val name: String,
    val enabled: Boolean = true,
    val inverted: Boolean = false,
    // Geometry for Linear/Radial
    val startX: Float = 0.5f,
    val startY: Float = 0.15f,
    val endX: Float = 0.5f,
    val endY: Float = 0.80f,
    val radiusX: Float = 0.34f,
    val radiusY: Float = 0.34f,
    val feather: Float = 0.45f,
    // Color Range & Luminance Range targeting
    val targetHue: Float = 45f,      // 0..360
    val targetSat: Float = 0.6f,     // 0..1
    val targetLuma: Float = 0.55f,   // 0..1
    val rangeRefine: Float = 38f,    // 5..100
    val lumMin: Float = 0.35f,       // 0..1
    val lumMax: Float = 0.88f,       // 0..1
    // Brush strokes
    val brushStrokes: List<BrushStroke> = emptyList(),
    // Local adjustments
    val exposure: Float = 0f,     // -2..2
    val contrast: Float = 0f,     // -100..100
    val highlights: Float = 0f,   // -100..100
    val shadows: Float = 0f,      // -100..100
    val saturation: Float = 0f,   // -100..100
    val temperature: Float = 0f,  // -100..100
    val clarity: Float = 0f,      // -100..100
    val sharpness: Float = 0f,    // 0..100
    val blur: Float = 0f          // 0..100
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type.name)
        put("name", name)
        put("enabled", enabled)
        put("inverted", inverted)
        put("sx", startX.toDouble())
        put("sy", startY.toDouble())
        put("ex", endX.toDouble())
        put("ey", endY.toDouble())
        put("rx", radiusX.toDouble())
        put("ry", radiusY.toDouble())
        put("feather", feather.toDouble())
        put("tHue", targetHue.toDouble())
        put("tSat", targetSat.toDouble())
        put("tLum", targetLuma.toDouble())
        put("rRef", rangeRefine.toDouble())
        put("lMin", lumMin.toDouble())
        put("lMax", lumMax.toDouble())
        put("exp", exposure.toDouble())
        put("con", contrast.toDouble())
        put("hi", highlights.toDouble())
        put("sh", shadows.toDouble())
        put("sat", saturation.toDouble())
        put("temp", temperature.toDouble())
        put("clar", clarity.toDouble())
        put("sharp", sharpness.toDouble())
        put("blur", blur.toDouble())
        val arr = JSONArray()
        brushStrokes.forEach { arr.put(it.toJson()) }
        put("strokes", arr)
    }

    companion object {
        fun fromJson(obj: JSONObject): SelectiveMask {
            val type = runCatching { MaskType.valueOf(obj.optString("type")) }.getOrDefault(MaskType.RADIAL_GRADIENT)
            val arr = obj.optJSONArray("strokes") ?: JSONArray()
            val strokes = buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(BrushStroke.fromJson(it)) }
                }
            }
            return SelectiveMask(
                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                type = type,
                name = obj.optString("name").ifBlank { type.label },
                enabled = obj.optBoolean("enabled", true),
                inverted = obj.optBoolean("inverted", false),
                startX = obj.optDouble("sx", 0.5).toFloat(),
                startY = obj.optDouble("sy", 0.15).toFloat(),
                endX = obj.optDouble("ex", 0.5).toFloat(),
                endY = obj.optDouble("ey", 0.80).toFloat(),
                radiusX = obj.optDouble("rx", 0.34).toFloat(),
                radiusY = obj.optDouble("ry", 0.34).toFloat(),
                feather = obj.optDouble("feather", 0.45).toFloat(),
                targetHue = obj.optDouble("tHue", 45.0).toFloat().coerceIn(0f, 360f),
                targetSat = obj.optDouble("tSat", 0.6).toFloat().coerceIn(0f, 1f),
                targetLuma = obj.optDouble("tLum", 0.55).toFloat().coerceIn(0f, 1f),
                rangeRefine = obj.optDouble("rRef", 38.0).toFloat().coerceIn(5f, 100f),
                lumMin = obj.optDouble("lMin", 0.35).toFloat().coerceIn(0f, 1f),
                lumMax = obj.optDouble("lMax", 0.88).toFloat().coerceIn(0f, 1f),
                brushStrokes = strokes,
                exposure = obj.optDouble("exp", 0.0).toFloat(),
                contrast = obj.optDouble("con", 0.0).toFloat(),
                highlights = obj.optDouble("hi", 0.0).toFloat(),
                shadows = obj.optDouble("sh", 0.0).toFloat(),
                saturation = obj.optDouble("sat", 0.0).toFloat(),
                temperature = obj.optDouble("temp", 0.0).toFloat(),
                clarity = obj.optDouble("clar", 0.0).toFloat(),
                sharpness = obj.optDouble("sharp", 0.0).toFloat(),
                blur = obj.optDouble("blur", 0.0).toFloat()
            )
        }
    }
}

enum class SpotToolMode(val label: String) {
    CONTENT_REMOVE("Remove"),
    BLEMISH_HEAL("Blemish Heal"),
    CLONE_STAMP("Clone"),
    RED_EYE("Red-Eye Fix")
}

data class SpotEdit(
    val id: String = UUID.randomUUID().toString(),
    val mode: SpotToolMode,
    val targetX: Float,
    val targetY: Float,
    val sourceX: Float = 0.5f,
    val sourceY: Float = 0.5f,
    val radiusNorm: Float = 0.04f,
    val intensity: Float = 1.0f
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("mode", mode.name)
        put("tx", targetX.toDouble())
        put("ty", targetY.toDouble())
        put("sx", sourceX.toDouble())
        put("sy", sourceY.toDouble())
        put("r", radiusNorm.toDouble())
        put("int", intensity.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject): SpotEdit {
            val mode = runCatching { SpotToolMode.valueOf(obj.optString("mode")) }.getOrDefault(SpotToolMode.BLEMISH_HEAL)
            return SpotEdit(
                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                mode = mode,
                targetX = obj.optDouble("tx", 0.5).toFloat(),
                targetY = obj.optDouble("ty", 0.5).toFloat(),
                sourceX = obj.optDouble("sx", 0.4).toFloat(),
                sourceY = obj.optDouble("sy", 0.4).toFloat(),
                radiusNorm = obj.optDouble("r", 0.04).toFloat(),
                intensity = obj.optDouble("int", 1.0).toFloat()
            )
        }
    }
}

data class TextOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.5f,
    val scale: Float = 1.0f,
    val rotationDeg: Float = 0f,
    val colorArgb: Long = 0xFFFFFFFF,
    val pillBackgroundArgb: Long = 0x66000000,
    val bold: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("text", text)
        put("x", xNorm.toDouble())
        put("y", yNorm.toDouble())
        put("s", scale.toDouble())
        put("rot", rotationDeg.toDouble())
        put("col", colorArgb)
        put("bg", pillBackgroundArgb)
        put("bold", bold)
    }

    companion object {
        fun fromJson(obj: JSONObject): TextOverlayItem = TextOverlayItem(
            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
            text = obj.optString("text", "FAZA"),
            xNorm = obj.optDouble("x", 0.5).toFloat(),
            yNorm = obj.optDouble("y", 0.5).toFloat(),
            scale = obj.optDouble("s", 1.0).toFloat(),
            rotationDeg = obj.optDouble("rot", 0.0).toFloat(),
            colorArgb = obj.optLong("col", 0xFFFFFFFF),
            pillBackgroundArgb = obj.optLong("bg", 0x66000000),
            bold = obj.optBoolean("bold", true)
        )
    }
}

data class StickerOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val glyph: String,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.5f,
    val scale: Float = 1.0f,
    val rotationDeg: Float = 0f
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("glyph", glyph)
        put("x", xNorm.toDouble())
        put("y", yNorm.toDouble())
        put("s", scale.toDouble())
        put("rot", rotationDeg.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject): StickerOverlayItem = StickerOverlayItem(
            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
            glyph = obj.optString("glyph", "✨"),
            xNorm = obj.optDouble("x", 0.5).toFloat(),
            yNorm = obj.optDouble("y", 0.5).toFloat(),
            scale = obj.optDouble("s", 1.0).toFloat(),
            rotationDeg = obj.optDouble("rot", 0.0).toFloat()
        )
    }
}

enum class FrameBorderStyle(val label: String, val frameColorArgb: Long) {
    NONE("None", 0x00000000),
    CLASSIC_WHITE("Gallery White", 0xFFF7F7F5),
    DARK_GALLERY("Dark Matte", 0xFF14151B),
    POLAROID("Polaroid", 0xFFFAF9F6),
    CRIMSON_STUDIO("FAZA Crimson", 0xFFB31242),
    WARM_CREAM("Warm Cream", 0xFFF3ECE0)
}

enum class BackgroundRemovalMode(val label: String) {
    OFF("Original BG"),
    TRANSPARENT("Transparent PNG"),
    STUDIO_DARK("Studio Dark"),
    PURE_WHITE("Clean White"),
    SOFT_BOKEH("Soft Bokeh")
}

data class EditorEditState(
    // Geometry & Transform
    val aspectPreset: CropAspectPreset = CropAspectPreset.ORIGINAL,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f,
    val rotationSteps90: Int = 0, // 0..3
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val straightenDeg: Float = 0f,   // -45..45
    val perspectiveX: Float = 0f,    // -45..45 (Horizontal)
    val perspectiveY: Float = 0f,    // -45..45 (Vertical)
    val expandCropEnabled: Boolean = false,
    val lockAspectRatio: Boolean = true,
    val constrainCrop: Boolean = true,
    val geometryDistortion: Float = 0f, // -100..100
    val geometryAspect: Float = 0f,     // -100..100
    val geometryScale: Float = 100f,    // 50..200
    val geometryOffsetX: Float = 0f,    // -100..100
    val geometryOffsetY: Float = 0f,    // -100..100
    val resizeWidth: Int = 0,        // 0 = keep natural cropped width
    val resizeHeight: Int = 0,

    // Light & Exposure
    val exposure: Float = 0f,        // -2.0..2.0
    val brightness: Float = 0f,      // -100..100
    val contrast: Float = 0f,        // -100..100
    val highlights: Float = 0f,      // -100..100
    val shadows: Float = 0f,         // -100..100
    val whites: Float = 0f,          // -100..100
    val blacks: Float = 0f,          // -100..100
    val hdrMode: Boolean = false,

    // Color & White Balance
    val wbPreset: WhiteBalancePreset = WhiteBalancePreset.AS_SHOT,
    val bwEnabled: Boolean = false,
    val temperature: Float = 0f,     // -100..100
    val tint: Float = 0f,            // -100..100
    val vibrance: Float = 0f,        // -100..100
    val saturation: Float = 0f,      // -100..100
    val hueShift: Float = 0f,        // -180..180
    val colorBalanceR: Float = 0f,   // -100..100
    val colorBalanceG: Float = 0f,   // -100..100
    val colorBalanceB: Float = 0f,   // -100..100

    // Professional Color Grading
    val toneCurves: ToneCurvesState = ToneCurvesState(),
    val hslBands: Map<HslColorBand, HslBandAdjustment> = emptyMap(),
    val colorWheels: ColorWheelsState = ColorWheelsState(),

    // Effects, Blur, Detail, Optics & Profiles
    val clarity: Float = 0f,             // -100..100
    val texture: Float = 0f,             // -100..100
    val dehaze: Float = 0f,              // -100..100
    val glowStyle: GlowStyle = GlowStyle.BLOOM,
    val glowAmount: Float = 0f,          // 0..100
    val sharpening: Float = 0f,          // 0..150
    val sharpeningRadius: Float = 1.0f,  // 0.5..3.0
    val sharpeningDetail: Float = 25f,   // 0..100
    val sharpeningMasking: Float = 0f,   // 0..100
    val noiseReduction: Float = 0f,      // 0..100
    val noiseDetail: Float = 50f,        // 0..100
    val noiseContrast: Float = 0f,       // 0..100
    val colorNoiseReduction: Float = 0f, // 0..100
    val colorNoiseDetail: Float = 50f,   // 0..100
    val colorNoiseSmoothness: Float = 50f, // 0..100
    val grain: Float = 0f,               // 0..100
    val vignette: Float = 0f,            // -100..100
    val blur: Float = 0f,                // 0..100
    val backgroundBlur: Float = 0f,      // 0..100 (Lens Blur amount)
    val bokehStyle: BokehStyle = BokehStyle.CIRCLE,
    val blurFocusSubject: Boolean = true,
    val blurFocusX: Float = 0.5f,
    val blurFocusY: Float = 0.5f,
    val blurFocusRange: Float = 0.35f,
    val lensCorrection: Float = 0f,      // -50..50
    val chromaticAberration: Float = 0f, // 0..100
    val removeChromaticAberration: Boolean = false,
    val enableLensCorrections: Boolean = false,

    // Color Profile + Filter Preset + Intensity
    val activeProfileId: String = EditorColorProfile.STANDARD.id,
    val profileAmount: Float = 100f,     // 0..200
    val activePresetId: String? = null,
    val presetIntensity: Float = 100f,   // 0..100

    // Portrait & Retouching
    val smoothSkin: Float = 0f,          // 0..100
    val faceEnhancement: Float = 0f,     // 0..100
    val eyeEnhancement: Float = 0f,      // 0..100
    val teethWhitening: Float = 0f,      // 0..100
    val portraitLighting: Float = 0f,    // 0..100
    val detailEnhancement: Float = 0f,   // 0..100
    val naturalBeauty: Float = 0f,       // 0..100

    // Selective Masks, Retouch Spots, BG Removal
    val masks: List<SelectiveMask> = emptyList(),
    val spotEdits: List<SpotEdit> = emptyList(),
    val bgRemovalMode: BackgroundRemovalMode = BackgroundRemovalMode.OFF,

    // Overlays & Frames
    val textOverlays: List<TextOverlayItem> = emptyList(),
    val stickerOverlays: List<StickerOverlayItem> = emptyList(),
    val frameStyle: FrameBorderStyle = FrameBorderStyle.NONE,
    val frameThickness: Float = 24f,     // 8..80
    val frameCornerRadius: Float = 0f    // 0..60
) {
    fun hasAnyEdits(): Boolean = this != EditorEditState()

    fun hasGeometryTransform(): Boolean =
        cropLeft > 0.002f || cropTop > 0.002f || cropRight < 0.998f || cropBottom < 0.998f ||
            rotationSteps90 % 4 != 0 || flipHorizontal || flipVertical ||
            kotlin.math.abs(straightenDeg) > 0.1f ||
            kotlin.math.abs(perspectiveX) > 0.1f ||
            kotlin.math.abs(perspectiveY) > 0.1f ||
            kotlin.math.abs(geometryDistortion) > 0.5f ||
            kotlin.math.abs(geometryAspect) > 0.5f ||
            kotlin.math.abs(geometryScale - 100f) > 0.5f ||
            kotlin.math.abs(geometryOffsetX) > 0.5f ||
            kotlin.math.abs(geometryOffsetY) > 0.5f

    fun toJson(): JSONObject = JSONObject().apply {
        put("aspect", aspectPreset.name)
        put("cl", cropLeft.toDouble())
        put("ct", cropTop.toDouble())
        put("cr", cropRight.toDouble())
        put("cb", cropBottom.toDouble())
        put("rot90", rotationSteps90)
        put("fh", flipHorizontal)
        put("fv", flipVertical)
        put("str", straightenDeg.toDouble())
        put("px", perspectiveX.toDouble())
        put("py", perspectiveY.toDouble())
        put("expandCrop", expandCropEnabled)
        put("lockAspect", lockAspectRatio)
        put("constrainCrop", constrainCrop)
        put("gDist", geometryDistortion.toDouble())
        put("gAsp", geometryAspect.toDouble())
        put("gScale", geometryScale.toDouble())
        put("gOffX", geometryOffsetX.toDouble())
        put("gOffY", geometryOffsetY.toDouble())
        put("rw", resizeWidth)
        put("rh", resizeHeight)

        put("exp", exposure.toDouble())
        put("bri", brightness.toDouble())
        put("con", contrast.toDouble())
        put("hi", highlights.toDouble())
        put("sh", shadows.toDouble())
        put("wh", whites.toDouble())
        put("bl", blacks.toDouble())
        put("hdrMode", hdrMode)

        put("wb", wbPreset.name)
        put("bw", bwEnabled)
        put("temp", temperature.toDouble())
        put("tint", tint.toDouble())
        put("vib", vibrance.toDouble())
        put("sat", saturation.toDouble())
        put("hue", hueShift.toDouble())
        put("cbr", colorBalanceR.toDouble())
        put("cbg", colorBalanceG.toDouble())
        put("cbb", colorBalanceB.toDouble())

        put("curves", toneCurves.toJson())
        val hslObj = JSONObject()
        hslBands.forEach { (band, adj) ->
            if (!adj.isZero()) hslObj.put(band.name, adj.toJson())
        }
        put("hsl", hslObj)
        put("wheels", colorWheels.toJson())

        put("clar", clarity.toDouble())
        put("tex", texture.toDouble())
        put("dehaze", dehaze.toDouble())
        put("glowStyle", glowStyle.name)
        put("glowAmt", glowAmount.toDouble())
        put("sharp", sharpening.toDouble())
        put("sharpRad", sharpeningRadius.toDouble())
        put("sharpDet", sharpeningDetail.toDouble())
        put("sharpMask", sharpeningMasking.toDouble())
        put("nr", noiseReduction.toDouble())
        put("nrDet", noiseDetail.toDouble())
        put("nrCon", noiseContrast.toDouble())
        put("cnr", colorNoiseReduction.toDouble())
        put("cnrDet", colorNoiseDetail.toDouble())
        put("cnrSmo", colorNoiseSmoothness.toDouble())
        put("grain", grain.toDouble())
        put("vig", vignette.toDouble())
        put("blur", blur.toDouble())
        put("bgBlur", backgroundBlur.toDouble())
        put("bokeh", bokehStyle.name)
        put("blurSubj", blurFocusSubject)
        put("blurFx", blurFocusX.toDouble())
        put("blurFy", blurFocusY.toDouble())
        put("blurRng", blurFocusRange.toDouble())
        put("lens", lensCorrection.toDouble())
        put("ca", chromaticAberration.toDouble())
        put("remCa", removeChromaticAberration)
        put("enLens", enableLensCorrections)

        put("profId", activeProfileId)
        put("profAmt", profileAmount.toDouble())
        put("presetId", activePresetId ?: "")
        put("presetInt", presetIntensity.toDouble())

        put("skin", smoothSkin.toDouble())
        put("face", faceEnhancement.toDouble())
        put("eye", eyeEnhancement.toDouble())
        put("teeth", teethWhitening.toDouble())
        put("plight", portraitLighting.toDouble())
        put("detail", detailEnhancement.toDouble())
        put("beauty", naturalBeauty.toDouble())

        put("masks", JSONArray().apply { masks.forEach { put(it.toJson()) } })
        put("spots", JSONArray().apply { spotEdits.forEach { put(it.toJson()) } })
        put("bgMode", bgRemovalMode.name)
        put("texts", JSONArray().apply { textOverlays.forEach { put(it.toJson()) } })
        put("stickers", JSONArray().apply { stickerOverlays.forEach { put(it.toJson()) } })
        put("frameStyle", frameStyle.name)
        put("frameThick", frameThickness.toDouble())
        put("frameRad", frameCornerRadius.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): EditorEditState {
            if (obj == null) return EditorEditState()
            val hslMap = mutableMapOf<HslColorBand, HslBandAdjustment>()
            obj.optJSONObject("hsl")?.let { hslObj ->
                HslColorBand.entries.forEach { band ->
                    hslObj.optJSONObject(band.name)?.let { adjObj ->
                        hslMap[band] = HslBandAdjustment.fromJson(adjObj)
                    }
                }
            }
            val maskList = buildList {
                val arr = obj.optJSONArray("masks") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(SelectiveMask.fromJson(it)) }
                }
            }
            val spotList = buildList {
                val arr = obj.optJSONArray("spots") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(SpotEdit.fromJson(it)) }
                }
            }
            val textList = buildList {
                val arr = obj.optJSONArray("texts") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(TextOverlayItem.fromJson(it)) }
                }
            }
            val stickerList = buildList {
                val arr = obj.optJSONArray("stickers") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(StickerOverlayItem.fromJson(it)) }
                }
            }
            return EditorEditState(
                aspectPreset = runCatching { CropAspectPreset.valueOf(obj.optString("aspect")) }
                    .getOrDefault(CropAspectPreset.ORIGINAL),
                cropLeft = obj.optDouble("cl", 0.0).toFloat().coerceIn(0f, 0.9f),
                cropTop = obj.optDouble("ct", 0.0).toFloat().coerceIn(0f, 0.9f),
                cropRight = obj.optDouble("cr", 1.0).toFloat().coerceIn(0.1f, 1f),
                cropBottom = obj.optDouble("cb", 1.0).toFloat().coerceIn(0.1f, 1f),
                rotationSteps90 = obj.optInt("rot90", 0) % 4,
                flipHorizontal = obj.optBoolean("fh", false),
                flipVertical = obj.optBoolean("fv", false),
                straightenDeg = obj.optDouble("str", 0.0).toFloat().coerceIn(-45f, 45f),
                perspectiveX = obj.optDouble("px", 0.0).toFloat().coerceIn(-45f, 45f),
                perspectiveY = obj.optDouble("py", 0.0).toFloat().coerceIn(-45f, 45f),
                expandCropEnabled = obj.optBoolean("expandCrop", false),
                lockAspectRatio = obj.optBoolean("lockAspect", true),
                constrainCrop = obj.optBoolean("constrainCrop", true),
                geometryDistortion = obj.optDouble("gDist", 0.0).toFloat().coerceIn(-100f, 100f),
                geometryAspect = obj.optDouble("gAsp", 0.0).toFloat().coerceIn(-100f, 100f),
                geometryScale = obj.optDouble("gScale", 100.0).toFloat().coerceIn(50f, 200f),
                geometryOffsetX = obj.optDouble("gOffX", 0.0).toFloat().coerceIn(-100f, 100f),
                geometryOffsetY = obj.optDouble("gOffY", 0.0).toFloat().coerceIn(-100f, 100f),
                resizeWidth = obj.optInt("rw", 0).coerceAtLeast(0),
                resizeHeight = obj.optInt("rh", 0).coerceAtLeast(0),
                exposure = obj.optDouble("exp", 0.0).toFloat().coerceIn(-2f, 2f),
                brightness = obj.optDouble("bri", 0.0).toFloat().coerceIn(-100f, 100f),
                contrast = obj.optDouble("con", 0.0).toFloat().coerceIn(-100f, 100f),
                highlights = obj.optDouble("hi", 0.0).toFloat().coerceIn(-100f, 100f),
                shadows = obj.optDouble("sh", 0.0).toFloat().coerceIn(-100f, 100f),
                whites = obj.optDouble("wh", 0.0).toFloat().coerceIn(-100f, 100f),
                blacks = obj.optDouble("bl", 0.0).toFloat().coerceIn(-100f, 100f),
                hdrMode = obj.optBoolean("hdrMode", false),
                wbPreset = runCatching { WhiteBalancePreset.valueOf(obj.optString("wb")) }
                    .getOrDefault(WhiteBalancePreset.AS_SHOT),
                bwEnabled = obj.optBoolean("bw", false),
                temperature = obj.optDouble("temp", 0.0).toFloat().coerceIn(-100f, 100f),
                tint = obj.optDouble("tint", 0.0).toFloat().coerceIn(-100f, 100f),
                vibrance = obj.optDouble("vib", 0.0).toFloat().coerceIn(-100f, 100f),
                saturation = obj.optDouble("sat", 0.0).toFloat().coerceIn(-100f, 100f),
                hueShift = obj.optDouble("hue", 0.0).toFloat().coerceIn(-180f, 180f),
                colorBalanceR = obj.optDouble("cbr", 0.0).toFloat().coerceIn(-100f, 100f),
                colorBalanceG = obj.optDouble("cbg", 0.0).toFloat().coerceIn(-100f, 100f),
                colorBalanceB = obj.optDouble("cbb", 0.0).toFloat().coerceIn(-100f, 100f),
                toneCurves = ToneCurvesState.fromJson(obj.optJSONObject("curves")),
                hslBands = hslMap,
                colorWheels = ColorWheelsState.fromJson(obj.optJSONObject("wheels")),
                clarity = obj.optDouble("clar", 0.0).toFloat().coerceIn(-100f, 100f),
                texture = obj.optDouble("tex", 0.0).toFloat().coerceIn(-100f, 100f),
                dehaze = obj.optDouble("dehaze", 0.0).toFloat().coerceIn(-100f, 100f),
                glowStyle = runCatching { GlowStyle.valueOf(obj.optString("glowStyle")) }
                    .getOrDefault(GlowStyle.BLOOM),
                glowAmount = obj.optDouble("glowAmt", 0.0).toFloat().coerceIn(0f, 100f),
                sharpening = obj.optDouble("sharp", 0.0).toFloat().coerceIn(0f, 150f),
                sharpeningRadius = obj.optDouble("sharpRad", 1.0).toFloat().coerceIn(0.5f, 3.0f),
                sharpeningDetail = obj.optDouble("sharpDet", 25.0).toFloat().coerceIn(0f, 100f),
                sharpeningMasking = obj.optDouble("sharpMask", 0.0).toFloat().coerceIn(0f, 100f),
                noiseReduction = obj.optDouble("nr", 0.0).toFloat().coerceIn(0f, 100f),
                noiseDetail = obj.optDouble("nrDet", 50.0).toFloat().coerceIn(0f, 100f),
                noiseContrast = obj.optDouble("nrCon", 0.0).toFloat().coerceIn(0f, 100f),
                colorNoiseReduction = obj.optDouble("cnr", 0.0).toFloat().coerceIn(0f, 100f),
                colorNoiseDetail = obj.optDouble("cnrDet", 50.0).toFloat().coerceIn(0f, 100f),
                colorNoiseSmoothness = obj.optDouble("cnrSmo", 50.0).toFloat().coerceIn(0f, 100f),
                grain = obj.optDouble("grain", 0.0).toFloat().coerceIn(0f, 100f),
                vignette = obj.optDouble("vig", 0.0).toFloat().coerceIn(-100f, 100f),
                blur = obj.optDouble("blur", 0.0).toFloat().coerceIn(0f, 100f),
                backgroundBlur = obj.optDouble("bgBlur", 0.0).toFloat().coerceIn(0f, 100f),
                bokehStyle = runCatching { BokehStyle.valueOf(obj.optString("bokeh")) }
                    .getOrDefault(BokehStyle.CIRCLE),
                blurFocusSubject = obj.optBoolean("blurSubj", true),
                blurFocusX = obj.optDouble("blurFx", 0.5).toFloat().coerceIn(0f, 1f),
                blurFocusY = obj.optDouble("blurFy", 0.5).toFloat().coerceIn(0f, 1f),
                blurFocusRange = obj.optDouble("blurRng", 0.35).toFloat().coerceIn(0.1f, 0.9f),
                lensCorrection = obj.optDouble("lens", 0.0).toFloat().coerceIn(-50f, 50f),
                chromaticAberration = obj.optDouble("ca", 0.0).toFloat().coerceIn(0f, 100f),
                removeChromaticAberration = obj.optBoolean("remCa", false),
                enableLensCorrections = obj.optBoolean("enLens", false),
                activeProfileId = obj.optString("profId").ifBlank { EditorColorProfile.STANDARD.id },
                profileAmount = obj.optDouble("profAmt", 100.0).toFloat().coerceIn(0f, 200f),
                activePresetId = obj.optString("presetId").takeIf { it.isNotBlank() },
                presetIntensity = obj.optDouble("presetInt", 100.0).toFloat().coerceIn(0f, 100f),
                smoothSkin = obj.optDouble("skin", 0.0).toFloat().coerceIn(0f, 100f),
                faceEnhancement = obj.optDouble("face", 0.0).toFloat().coerceIn(0f, 100f),
                eyeEnhancement = obj.optDouble("eye", 0.0).toFloat().coerceIn(0f, 100f),
                teethWhitening = obj.optDouble("teeth", 0.0).toFloat().coerceIn(0f, 100f),
                portraitLighting = obj.optDouble("plight", 0.0).toFloat().coerceIn(0f, 100f),
                detailEnhancement = obj.optDouble("detail", 0.0).toFloat().coerceIn(0f, 100f),
                naturalBeauty = obj.optDouble("beauty", 0.0).toFloat().coerceIn(0f, 100f),
                masks = maskList,
                spotEdits = spotList,
                bgRemovalMode = runCatching { BackgroundRemovalMode.valueOf(obj.optString("bgMode")) }
                    .getOrDefault(BackgroundRemovalMode.OFF),
                textOverlays = textList,
                stickerOverlays = stickerList,
                frameStyle = runCatching { FrameBorderStyle.valueOf(obj.optString("frameStyle")) }
                    .getOrDefault(FrameBorderStyle.NONE),
                frameThickness = obj.optDouble("frameThick", 24.0).toFloat().coerceIn(4f, 96f),
                frameCornerRadius = obj.optDouble("frameRad", 0.0).toFloat().coerceIn(0f, 80f)
            )
        }
    }
}

enum class PresetCategory(val label: String) {
    ALL("All"),
    CINEMATIC("Cinematic"),
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape"),
    NATURE("Nature"),
    VINTAGE("Vintage"),
    BW("B & W"),
    TEAL_ORANGE("Teal & Orange"),
    FILM("Film"),
    HDR("HDR"),
    CUSTOM("Custom")
}

data class EditorPreset(
    val id: String,
    val name: String,
    val category: PresetCategory,
    val previewColorArgb: Long,
    val isCustom: Boolean = false,
    // Delta adjustments scaled cleanly by presetIntensity (0..100%)
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val whites: Float = 0f,
    val blacks: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val vibrance: Float = 0f,
    val saturation: Float = 0f,
    val clarity: Float = 0f,
    val dehaze: Float = 0f,
    val grain: Float = 0f,
    val vignette: Float = 0f,
    val splitShadowsHue: Float = 210f,
    val splitShadowsSat: Float = 0f,
    val splitHighlightsHue: Float = 40f,
    val splitHighlightsSat: Float = 0f,
    val matteLift: Float = 0f // 0..35 black point lift for film/vintage looks
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("cat", category.name)
        put("col", previewColorArgb)
        put("custom", isCustom)
        put("exp", exposure.toDouble())
        put("con", contrast.toDouble())
        put("hi", highlights.toDouble())
        put("sh", shadows.toDouble())
        put("wh", whites.toDouble())
        put("bl", blacks.toDouble())
        put("temp", temperature.toDouble())
        put("tint", tint.toDouble())
        put("vib", vibrance.toDouble())
        put("sat", saturation.toDouble())
        put("clar", clarity.toDouble())
        put("dehaze", dehaze.toDouble())
        put("grain", grain.toDouble())
        put("vig", vignette.toDouble())
        put("shHue", splitShadowsHue.toDouble())
        put("shSat", splitShadowsSat.toDouble())
        put("hiHue", splitHighlightsHue.toDouble())
        put("hiSat", splitHighlightsSat.toDouble())
        put("matte", matteLift.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject): EditorPreset = EditorPreset(
            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = obj.optString("name", "Custom Look"),
            category = runCatching { PresetCategory.valueOf(obj.optString("cat")) }.getOrDefault(PresetCategory.CUSTOM),
            previewColorArgb = obj.optLong("col", 0xFF6366F1),
            isCustom = obj.optBoolean("custom", true),
            exposure = obj.optDouble("exp", 0.0).toFloat(),
            contrast = obj.optDouble("con", 0.0).toFloat(),
            highlights = obj.optDouble("hi", 0.0).toFloat(),
            shadows = obj.optDouble("sh", 0.0).toFloat(),
            whites = obj.optDouble("wh", 0.0).toFloat(),
            blacks = obj.optDouble("bl", 0.0).toFloat(),
            temperature = obj.optDouble("temp", 0.0).toFloat(),
            tint = obj.optDouble("tint", 0.0).toFloat(),
            vibrance = obj.optDouble("vib", 0.0).toFloat(),
            saturation = obj.optDouble("sat", 0.0).toFloat(),
            clarity = obj.optDouble("clar", 0.0).toFloat(),
            dehaze = obj.optDouble("dehaze", 0.0).toFloat(),
            grain = obj.optDouble("grain", 0.0).toFloat(),
            vignette = obj.optDouble("vig", 0.0).toFloat(),
            splitShadowsHue = obj.optDouble("shHue", 210.0).toFloat(),
            splitShadowsSat = obj.optDouble("shSat", 0.0).toFloat(),
            splitHighlightsHue = obj.optDouble("hiHue", 40.0).toFloat(),
            splitHighlightsSat = obj.optDouble("hiSat", 0.0).toFloat(),
            matteLift = obj.optDouble("matte", 0.0).toFloat()
        )
    }
}

object BuiltInEditorPresets {
    val all: List<EditorPreset> = listOf(
        EditorPreset(
            id = "cinema_teal_orange",
            name = "Teal & Orange",
            category = PresetCategory.TEAL_ORANGE,
            previewColorArgb = 0xFF0EA5E9,
            contrast = 18f, highlights = -18f, shadows = 16f, blacks = -8f,
            temperature = 8f, vibrance = 18f, clarity = 14f, vignette = -14f,
            splitShadowsHue = 198f, splitShadowsSat = 38f,
            splitHighlightsHue = 32f, splitHighlightsSat = 36f
        ),
        EditorPreset(
            id = "cinema_anamorphic",
            name = "Anamorphic",
            category = PresetCategory.CINEMATIC,
            previewColorArgb = 0xFF1E3A8A,
            contrast = 24f, highlights = -22f, shadows = 10f, blacks = -12f,
            temperature = -10f, saturation = -8f, clarity = 20f, dehaze = 12f, vignette = -24f,
            splitShadowsHue = 220f, splitShadowsSat = 28f,
            splitHighlightsHue = 45f, splitHighlightsSat = 18f
        ),
        EditorPreset(
            id = "cinema_golden_hour",
            name = "Golden Cinema",
            category = PresetCategory.CINEMATIC,
            previewColorArgb = 0xFFF59E0B,
            exposure = 0.12f, contrast = 14f, highlights = -14f, shadows = 20f,
            temperature = 28f, tint = 6f, vibrance = 20f, vignette = -10f,
            splitShadowsHue = 235f, splitShadowsSat = 14f,
            splitHighlightsHue = 38f, splitHighlightsSat = 34f
        ),
        EditorPreset(
            id = "portrait_studio",
            name = "Soft Studio",
            category = PresetCategory.PORTRAIT,
            previewColorArgb = 0xFFF472B6,
            exposure = 0.15f, contrast = 8f, highlights = -16f, shadows = 22f,
            temperature = 8f, tint = 5f, vibrance = 12f, clarity = -10f, matteLift = 10f
        ),
        EditorPreset(
            id = "portrait_warm_glow",
            name = "Warm Glow",
            category = PresetCategory.PORTRAIT,
            previewColorArgb = 0xFFFB7185,
            exposure = 0.18f, contrast = 10f, highlights = -12f, shadows = 18f,
            temperature = 18f, vibrance = 16f, vignette = -8f,
            splitHighlightsHue = 36f, splitHighlightsSat = 20f
        ),
        EditorPreset(
            id = "landscape_epic",
            name = "Epic Horizon",
            category = PresetCategory.LANDSCAPE,
            previewColorArgb = 0xFF0284C7,
            contrast = 20f, highlights = -26f, shadows = 24f, whites = 14f,
            vibrance = 26f, clarity = 28f, dehaze = 22f
        ),
        EditorPreset(
            id = "landscape_alpine",
            name = "Crisp Alpine",
            category = PresetCategory.LANDSCAPE,
            previewColorArgb = 0xFF38BDF8,
            contrast = 16f, highlights = -15f, shadows = 18f,
            temperature = -8f, vibrance = 20f, clarity = 24f, dehaze = 16f
        ),
        EditorPreset(
            id = "nature_emerald",
            name = "Lush Emerald",
            category = PresetCategory.NATURE,
            previewColorArgb = 0xFF10B981,
            contrast = 14f, highlights = -12f, shadows = 20f,
            temperature = -4f, tint = -10f, vibrance = 28f, saturation = 10f, clarity = 16f
        ),
        EditorPreset(
            id = "nature_meadow",
            name = "Sunlit Meadow",
            category = PresetCategory.NATURE,
            previewColorArgb = 0xFF84CC16,
            exposure = 0.10f, contrast = 12f, highlights = -10f, shadows = 18f,
            temperature = 14f, vibrance = 24f, clarity = 12f
        ),
        EditorPreset(
            id = "vintage_kodak_70",
            name = "70s Warm Fade",
            category = PresetCategory.VINTAGE,
            previewColorArgb = 0xFFD97706,
            contrast = -8f, highlights = -20f, shadows = 24f,
            temperature = 24f, tint = 8f, saturation = -18f, grain = 26f, vignette = -18f,
            splitShadowsHue = 45f, splitShadowsSat = 22f,
            splitHighlightsHue = 48f, splitHighlightsSat = 24f, matteLift = 22f
        ),
        EditorPreset(
            id = "vintage_polaroid",
            name = "Retro Instant",
            category = PresetCategory.VINTAGE,
            previewColorArgb = 0xFFA16207,
            contrast = 12f, highlights = -16f, shadows = 14f,
            temperature = 14f, tint = -8f, saturation = -14f, grain = 18f, vignette = -16f,
            splitShadowsHue = 165f, splitShadowsSat = 18f, matteLift = 16f
        ),
        EditorPreset(
            id = "bw_noir",
            name = "Noir Contrast",
            category = PresetCategory.BW,
            previewColorArgb = 0xFF6B7280,
            contrast = 42f, highlights = -10f, shadows = -16f, whites = 18f, blacks = -24f,
            saturation = -100f, clarity = 30f, grain = 18f, vignette = -26f
        ),
        EditorPreset(
            id = "bw_silver",
            name = "Silver Gelatin",
            category = PresetCategory.BW,
            previewColorArgb = 0xFF9CA3AF,
            contrast = 18f, highlights = -14f, shadows = 16f,
            saturation = -100f, clarity = 16f, grain = 12f, matteLift = 8f
        ),
        EditorPreset(
            id = "film_portra",
            name = "Portra 400",
            category = PresetCategory.FILM,
            previewColorArgb = 0xFFE879F9,
            exposure = 0.08f, contrast = 10f, highlights = -18f, shadows = 22f,
            temperature = 10f, tint = 4f, vibrance = 14f, saturation = -6f, grain = 16f, matteLift = 10f
        ),
        EditorPreset(
            id = "film_fuji",
            name = "Fuji Chrome",
            category = PresetCategory.FILM,
            previewColorArgb = 0xFF14B8A6,
            contrast = 20f, highlights = -14f, shadows = 10f,
            temperature = -6f, tint = -8f, vibrance = 22f, clarity = 14f, grain = 14f,
            splitShadowsHue = 178f, splitShadowsSat = 20f
        ),
        EditorPreset(
            id = "hdr_vivid",
            name = "HDR Vivid",
            category = PresetCategory.HDR,
            previewColorArgb = 0xFF8B5CF6,
            contrast = 22f, highlights = -42f, shadows = 44f, whites = 12f, blacks = -12f,
            vibrance = 34f, clarity = 42f, dehaze = 20f
        ),
        EditorPreset(
            id = "hdr_dramatic",
            name = "HDR Dramatic",
            category = PresetCategory.HDR,
            previewColorArgb = 0xFFEC4899,
            contrast = 32f, highlights = -50f, shadows = 46f, blacks = -18f,
            vibrance = 20f, saturation = -8f, clarity = 54f, dehaze = 28f, vignette = -20f
        )
    )

    fun findById(id: String?, customPresets: List<EditorPreset>): EditorPreset? {
        if (id.isNullOrBlank()) return null
        return all.firstOrNull { it.id == id } ?: customPresets.firstOrNull { it.id == id }
    }
}

data class EditorProjectRecord(
    val photoUriString: String,
    val displayName: String,
    val originalWidth: Int,
    val originalHeight: Int,
    val editState: EditorEditState,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("uri", photoUriString)
        put("name", displayName)
        put("w", originalWidth)
        put("h", originalHeight)
        put("state", editState.toJson())
        put("ts", updatedAtMillis)
    }

    companion object {
        fun fromJson(obj: JSONObject?): EditorProjectRecord? {
            if (obj == null) return null
            val uri = obj.optString("uri")
            if (uri.isBlank()) return null
            return EditorProjectRecord(
                photoUriString = uri,
                displayName = obj.optString("name", "Photo"),
                originalWidth = obj.optInt("w", 0),
                originalHeight = obj.optInt("h", 0),
                editState = EditorEditState.fromJson(obj.optJSONObject("state")),
                updatedAtMillis = obj.optLong("ts", System.currentTimeMillis())
            )
        }
    }
}

enum class EditorExportQuality(val label: String, val jpegQuality: Int) {
    LOW("Low", 55),
    MEDIUM("Medium", 75),
    HIGH("High", 90),
    MAXIMUM("Maximum", 100)
}

enum class EditorExportResolution(val label: String, val maxLongEdgePx: Int?) {
    ORIGINAL("Original", null),
    K4("4K", 3840),
    K2("2K", 2560),
    P1080("1080p", 1920),
    CUSTOM("Custom", null)
}

enum class EditorGalleryFilter(val label: String) {
    ALL("All Photos"),
    RECENT("Recent"),
    ALBUMS("Albums"),
    FAVORITES("Favorites"),
    PROJECTS("Edited")
}
