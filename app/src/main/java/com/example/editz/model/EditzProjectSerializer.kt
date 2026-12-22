package com.example.editz.model

import org.json.JSONArray
import org.json.JSONObject

object EditzProjectSerializer {

    fun toJson(project: EditzProject): String {
        val root = JSONObject().apply {
            put("id", project.id)
            put("title", project.title)
            put("baseImagePath", project.baseImagePath ?: JSONObject.NULL)
            put("isBlankCanvas", project.isBlankCanvas)
            put("sourceWidth", project.sourceWidth)
            put("sourceHeight", project.sourceHeight)
            put("updatedAtMs", project.updatedAtMs)
            put("cropTransform", JSONObject().apply {
                put("left", project.cropTransform.left.toDouble())
                put("top", project.cropTransform.top.toDouble())
                put("right", project.cropTransform.right.toDouble())
                put("bottom", project.cropTransform.bottom.toDouble())
                put("aspectRatio", project.cropTransform.aspectRatio.name)
                put("rotationDegrees", project.cropTransform.rotationDegrees)
                put("flipHorizontal", project.cropTransform.flipHorizontal)
                put("flipVertical", project.cropTransform.flipVertical)
            })
            put("adjustments", JSONObject().apply {
                put("brightness", project.adjustments.brightness.toDouble())
                put("contrast", project.adjustments.contrast.toDouble())
                put("saturation", project.adjustments.saturation.toDouble())
                put("warmth", project.adjustments.warmth.toDouble())
                put("sharpness", project.adjustments.sharpness.toDouble())
                put("vignette", project.adjustments.vignette.toDouble())
            })
            put("filterStack", JSONArray().apply {
                project.filterStack.forEach { filter ->
                    put(JSONObject().apply {
                        put("id", filter.id)
                        put("type", filter.type.name)
                        put("intensity", filter.intensity.toDouble())
                    })
                }
            })
            put("layers", JSONArray().apply {
                project.layers.forEach { layer ->
                    put(layerToJson(layer))
                }
            })
        }
        return root.toString()
    }

    fun fromJson(json: String): EditzProject? = runCatching {
        val root = JSONObject(json)
        val cropJson = root.optJSONObject("cropTransform")
        val crop = if (cropJson != null) {
            CropTransformState(
                left = cropJson.optDouble("left", 0.0).toFloat(),
                top = cropJson.optDouble("top", 0.0).toFloat(),
                right = cropJson.optDouble("right", 1.0).toFloat(),
                bottom = cropJson.optDouble("bottom", 1.0).toFloat(),
                aspectRatio = enumOrDefault(cropJson.optString("aspectRatio"), CropAspectRatio.FREE),
                rotationDegrees = cropJson.optInt("rotationDegrees", 0),
                flipHorizontal = cropJson.optBoolean("flipHorizontal", false),
                flipVertical = cropJson.optBoolean("flipVertical", false)
            )
        } else {
            CropTransformState()
        }

        val adjJson = root.optJSONObject("adjustments")
        val adjustments = if (adjJson != null) {
            EditzAdjustments(
                brightness = adjJson.optDouble("brightness", 0.0).toFloat(),
                contrast = adjJson.optDouble("contrast", 0.0).toFloat(),
                saturation = adjJson.optDouble("saturation", 1.0).toFloat(),
                warmth = adjJson.optDouble("warmth", 0.0).toFloat(),
                sharpness = adjJson.optDouble("sharpness", 0.0).toFloat(),
                vignette = adjJson.optDouble("vignette", 0.0).toFloat()
            )
        } else {
            EditzAdjustments()
        }

        val filtersArray = root.optJSONArray("filterStack") ?: JSONArray()
        val filters = buildList {
            for (i in 0 until filtersArray.length()) {
                val item = filtersArray.optJSONObject(i) ?: continue
                val type = runCatching { EditzFilterType.valueOf(item.optString("type")) }.getOrNull() ?: continue
                add(
                    AppliedFilter(
                        id = item.optString("id"),
                        type = type,
                        intensity = item.optDouble("intensity", 1.0).toFloat().coerceIn(0f, 1f)
                    )
                )
            }
        }

        val layersArray = root.optJSONArray("layers") ?: JSONArray()
        val layers = buildList {
            for (i in 0 until layersArray.length()) {
                val item = layersArray.optJSONObject(i) ?: continue
                jsonToLayer(item)?.let(::add)
            }
        }

        val rawBasePath = if (root.isNull("baseImagePath")) null else root.optString("baseImagePath").takeIf { it.isNotBlank() }

        EditzProject(
            id = root.getString("id"),
            title = root.optString("title", "Untitled Edit"),
            baseImagePath = rawBasePath,
            isBlankCanvas = root.optBoolean("isBlankCanvas", false),
            sourceWidth = root.optInt("sourceWidth", 1080),
            sourceHeight = root.optInt("sourceHeight", 1080),
            cropTransform = crop,
            adjustments = adjustments,
            filterStack = filters,
            layers = layers,
            updatedAtMs = root.optLong("updatedAtMs", System.currentTimeMillis())
        )
    }.getOrNull()

    private fun layerToJson(layer: EditzLayer): JSONObject {
        val obj = JSONObject().apply {
            put("id", layer.id)
            put("name", layer.name)
            put("opacity", layer.opacity.toDouble())
            put("blendMode", layer.blendMode.name)
            put("isVisible", layer.isVisible)
            put("isLocked", layer.isLocked)
            put("normalizedX", layer.normalizedX.toDouble())
            put("normalizedY", layer.normalizedY.toDouble())
            put("scale", layer.scale.toDouble())
            put("rotationDegrees", layer.rotationDegrees.toDouble())
        }
        when (layer) {
            is EditzLayer.ImageLayer -> {
                obj.put("kind", "IMAGE")
                obj.put("imagePath", layer.imagePath)
                obj.put("isBackgroundBase", layer.isBackgroundBase)
            }
            is EditzLayer.TextLayer -> {
                obj.put("kind", "TEXT")
                obj.put("text", layer.text)
                obj.put("fontFamily", layer.fontFamily.name)
                obj.put("textSizeSp", layer.textSizeSp.toDouble())
                obj.put("colorArgb", layer.colorArgb)
                obj.put("strokeWidthDp", layer.strokeWidthDp.toDouble())
                obj.put("strokeColorArgb", layer.strokeColorArgb)
                obj.put("hasShadow", layer.hasShadow)
                obj.put("shadowColorArgb", layer.shadowColorArgb)
                obj.put("textAlign", layer.textAlign.name)
            }
            is EditzLayer.StickerLayer -> {
                obj.put("kind", "STICKER")
                obj.put("sticker", layer.sticker.name)
                obj.put("tintArgb", layer.tintArgb ?: JSONObject.NULL)
            }
            is EditzLayer.ShapeLayer -> {
                obj.put("kind", "SHAPE")
                obj.put("shapeKind", layer.shapeKind.name)
                obj.put("fillColorArgb", layer.fillColorArgb)
                obj.put("strokeColorArgb", layer.strokeColorArgb)
                obj.put("strokeWidthDp", layer.strokeWidthDp.toDouble())
                obj.put("widthFraction", layer.widthFraction.toDouble())
                obj.put("heightFraction", layer.heightFraction.toDouble())
            }
        }
        return obj
    }

    private fun jsonToLayer(obj: JSONObject): EditzLayer? {
        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return null
        val name = obj.optString("name", "Layer")
        val opacity = obj.optDouble("opacity", 1.0).toFloat()
        val blendMode = enumOrDefault(obj.optString("blendMode"), LayerBlendMode.NORMAL)
        val isVisible = obj.optBoolean("isVisible", true)
        val isLocked = obj.optBoolean("isLocked", false)
        val normalizedX = obj.optDouble("normalizedX", 0.5).toFloat()
        val normalizedY = obj.optDouble("normalizedY", 0.5).toFloat()
        val scale = obj.optDouble("scale", 1.0).toFloat()
        val rotationDegrees = obj.optDouble("rotationDegrees", 0.0).toFloat()

        return when (obj.optString("kind")) {
            "IMAGE" -> EditzLayer.ImageLayer(
                id = id,
                name = name,
                imagePath = obj.optString("imagePath"),
                isBackgroundBase = obj.optBoolean("isBackgroundBase", false),
                opacity = opacity,
                blendMode = blendMode,
                isVisible = isVisible,
                isLocked = isLocked,
                normalizedX = normalizedX,
                normalizedY = normalizedY,
                scale = scale,
                rotationDegrees = rotationDegrees
            )
            "TEXT" -> EditzLayer.TextLayer(
                id = id,
                name = name,
                text = obj.optString("text", "FAZA Editz"),
                fontFamily = enumOrDefault(obj.optString("fontFamily"), EditzFontFamily.OUTFIT),
                textSizeSp = obj.optDouble("textSizeSp", 36.0).toFloat(),
                colorArgb = obj.optLong("colorArgb", 0xFFFFFFFF),
                strokeWidthDp = obj.optDouble("strokeWidthDp", 0.0).toFloat(),
                strokeColorArgb = obj.optLong("strokeColorArgb", 0xFF000000),
                hasShadow = obj.optBoolean("hasShadow", true),
                shadowColorArgb = obj.optLong("shadowColorArgb", 0x99000000),
                textAlign = enumOrDefault(obj.optString("textAlign"), EditzTextAlign.CENTER),
                opacity = opacity,
                blendMode = blendMode,
                isVisible = isVisible,
                isLocked = isLocked,
                normalizedX = normalizedX,
                normalizedY = normalizedY,
                scale = scale,
                rotationDegrees = rotationDegrees
            )
            "STICKER" -> EditzLayer.StickerLayer(
                id = id,
                name = name,
                sticker = enumOrDefault(obj.optString("sticker"), StickerAsset.SPARKLES),
                tintArgb = if (obj.isNull("tintArgb")) null else obj.optLong("tintArgb"),
                opacity = opacity,
                blendMode = blendMode,
                isVisible = isVisible,
                isLocked = isLocked,
                normalizedX = normalizedX,
                normalizedY = normalizedY,
                scale = scale,
                rotationDegrees = rotationDegrees
            )
            "SHAPE" -> EditzLayer.ShapeLayer(
                id = id,
                name = name,
                shapeKind = enumOrDefault(obj.optString("shapeKind"), ShapeKind.RECTANGLE),
                fillColorArgb = obj.optLong("fillColorArgb", 0x66B31242),
                strokeColorArgb = obj.optLong("strokeColorArgb", 0xFFFFFFFF),
                strokeWidthDp = obj.optDouble("strokeWidthDp", 4.0).toFloat(),
                widthFraction = obj.optDouble("widthFraction", 0.36).toFloat(),
                heightFraction = obj.optDouble("heightFraction", 0.24).toFloat(),
                opacity = opacity,
                blendMode = blendMode,
                isVisible = isVisible,
                isLocked = isLocked,
                normalizedX = normalizedX,
                normalizedY = normalizedY,
                scale = scale,
                rotationDegrees = rotationDegrees
            )
            else -> null
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String, fallback: T): T =
        runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
}
