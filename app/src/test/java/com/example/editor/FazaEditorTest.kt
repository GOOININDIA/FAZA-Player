package com.example.editor

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ThemeMode
import com.example.photos.PhotoAlbum
import com.example.photos.PhotoItem
import com.example.photos.PhotoOutputFormat
import com.example.photos.PhotoSourceInfo
import com.example.ui.editor.FazaEditorGalleryScreen
import com.example.ui.editor.FazaEditorWorkspaceScreen
import com.example.ui.editor.StudioSliderRow
import com.example.ui.theme.FazaPlayerTheme
import com.example.util.PhotoAccessLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1000dp-h1200dp")
class FazaEditorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun editorEditState_jsonRoundTripPreservesAllParameters() {
        val original = EditorEditState(
            aspectPreset = CropAspectPreset.RATIO_16_9,
            cropLeft = 0.1f,
            cropTop = 0.15f,
            cropRight = 0.9f,
            cropBottom = 0.85f,
            rotationSteps90 = 1,
            flipHorizontal = true,
            straightenDeg = -4.5f,
            exposure = 0.75f,
            contrast = 22f,
            highlights = -35f,
            shadows = 40f,
            wbPreset = WhiteBalancePreset.DAYLIGHT,
            temperature = 18f,
            vibrance = 28f,
            toneCurves = ToneCurvesState(
                master = CurveNodes(y0 = 8f, y1 = 56f, y2 = 136f, y3 = 205f, y4 = 250f)
            ),
            hslBands = mapOf(
                HslColorBand.BLUE to HslBandAdjustment(hue = -15f, saturation = 30f, luminance = -10f)
            ),
            colorWheels = ColorWheelsState(
                shadowsHue = 205f,
                shadowsSat = 25f,
                highlightsHue = 42f,
                highlightsSat = 32f
            ),
            clarity = 25f,
            vignette = -30f,
            smoothSkin = 35f,
            activePresetId = "cinematic_1",
            presetIntensity = 75f,
            bgRemovalMode = BackgroundRemovalMode.STUDIO_DARK,
            frameStyle = FrameBorderStyle.POLAROID,
            masks = listOf(
                SelectiveMask(
                    type = MaskType.RADIAL_GRADIENT,
                    name = "Radial 1",
                    exposure = 0.4f
                )
            ),
            spotEdits = listOf(
                SpotEdit(
                    mode = SpotToolMode.BLEMISH_HEAL,
                    targetX = 0.5f,
                    targetY = 0.5f,
                    sourceX = 0.4f,
                    sourceY = 0.5f
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(text = "FAZA Studio")
            ),
            stickerOverlays = listOf(
                StickerOverlayItem(glyph = "✨")
            )
        )

        val json = original.toJson()
        val decoded = EditorEditState.fromJson(json)

        assertTrue(decoded.hasAnyEdits())
        assertEquals(original.aspectPreset, decoded.aspectPreset)
        assertEquals(original.cropLeft, decoded.cropLeft, 0.001f)
        assertEquals(original.rotationSteps90, decoded.rotationSteps90)
        assertEquals(original.flipHorizontal, decoded.flipHorizontal)
        assertEquals(original.exposure, decoded.exposure, 0.001f)
        assertEquals(original.wbPreset, decoded.wbPreset)
        assertEquals(original.toneCurves.master.y2, decoded.toneCurves.master.y2, 0.01f)
        assertEquals(30f, decoded.hslBands[HslColorBand.BLUE]?.saturation ?: 0f, 0.01f)
        assertEquals(25f, decoded.colorWheels.shadowsSat, 0.01f)
        assertEquals(original.activePresetId, decoded.activePresetId)
        assertEquals(original.bgRemovalMode, decoded.bgRemovalMode)
        assertEquals(original.frameStyle, decoded.frameStyle)
        assertEquals(1, decoded.masks.size)
        assertEquals(1, decoded.spotEdits.size)
        assertEquals("FAZA Studio", decoded.textOverlays.first().text)
        assertEquals("✨", decoded.stickerOverlays.first().glyph)
    }

    @Test
    fun editorImageEngine_rendersNonDestructiveEditsCleanly() {
        val src = Bitmap.createBitmap(120, 90, Bitmap.Config.ARGB_8888).apply {
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val r = ((x * 255) / width).coerceIn(0, 255)
                    val g = ((y * 255) / height).coerceIn(0, 255)
                    val b = 140
                    setPixel(x, y, Color.rgb(r, g, b))
                }
            }
        }

        val autoAdjusted = EditorImageEngine.computeAutoAdjustments(src, EditorEditState())
        assertNotNull(autoAdjusted)

        val editedState = autoAdjusted.copy(
            cropLeft = 0.1f,
            cropTop = 0.1f,
            cropRight = 0.9f,
            cropBottom = 0.9f,
            rotationSteps90 = 1,
            clarity = 20f,
            vignette = -25f,
            activePresetId = BuiltInEditorPresets.all.first().id,
            presetIntensity = 80f,
            frameStyle = FrameBorderStyle.CLASSIC_WHITE,
            frameThickness = 12f,
            textOverlays = listOf(TextOverlayItem(text = "TEST"))
        )

        val output = EditorImageEngine.renderEditedBitmap(
            source = src,
            state = editedState,
            customPresets = emptyList(),
            applyCropGeometry = true
        )

        assertTrue("Rendered bitmap should have non-zero dimensions", output.width > 0 && output.height > 0)
        assertFalse("Rendered bitmap should not be recycled", output.isRecycled)
    }

    @Test
    fun galleryAndWorkspace_renderCleanlyAcrossCompactAndTabletViewports() {
        data class Viewport(val name: String, val w: Dp, val h: Dp, val fontScale: Float)
        val cases = listOf(
            Viewport("narrow_320_200pct", 320.dp, 533.dp, 2.0f),
            Viewport("tablet_840_100pct", 840.dp, 1000.dp, 1.0f)
        )

        var activeCase by mutableStateOf(cases.first())
        var showWorkspace by mutableStateOf(false)

        val sampleAlbum = PhotoAlbum(
            id = "camera",
            name = "Camera",
            photos = listOf(
                PhotoItem(
                    id = "1",
                    uriString = "content://media/external/images/media/1",
                    displayName = "IMG_2026_STUDIO.jpg",
                    albumId = "camera",
                    albumName = "Camera",
                    width = 4000,
                    height = 3000,
                    sizeBytes = 2_400_000L,
                    dateTakenSeconds = 1_700_000_000L,
                    dateModifiedSeconds = 1_700_000_000L,
                    mimeType = "image/jpeg"
                )
            )
        )
        val sampleBmp = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        val sampleInfo = PhotoSourceInfo(
            uri = Uri.parse("content://media/external/images/media/1"),
            displayName = "IMG_2026_STUDIO.jpg",
            originalWidth = 4000,
            originalHeight = 3000,
            originalSizeBytes = 2_400_000L,
            mimeType = "image/jpeg",
            detectedFormat = PhotoOutputFormat.JPG,
            exifOrientation = 1
        )

        composeRule.setContent {
            val vp = activeCase
            key(vp.name, showWorkspace) {
                CompositionLocalProvider(LocalDensity provides Density(2.0f, vp.fontScale)) {
                    FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                        Box(modifier = Modifier.size(vp.w, vp.h)) {
                            if (!showWorkspace) {
                                FazaEditorGalleryScreen(
                                    albums = listOf(sampleAlbum),
                                    isScanning = false,
                                    photoAccessLevel = PhotoAccessLevel.FULL,
                                    favoriteUris = emptySet(),
                                    savedProjects = emptyList(),
                                    recoverableDraft = null,
                                    onToggleFavorite = {},
                                    onDeleteProject = {},
                                    onResumeDraft = {},
                                    onDismissDraft = {},
                                    onRefreshScan = {},
                                    onOpenPhoto = {},
                                    onBack = {}
                                )
                            } else {
                                FazaEditorWorkspaceScreen(
                                    sourceInfo = sampleInfo,
                                    originalBitmap = sampleBmp,
                                    editedBitmap = sampleBmp,
                                    isLoadingSession = false,
                                    isRenderingPreview = false,
                                    editState = EditorEditState(),
                                    customPresets = emptyList(),
                                    canUndo = false,
                                    canRedo = false,
                                    exportState = EditorExportUiState.Idle,
                                    onUpdateState = { _, _ -> },
                                    onUndo = {},
                                    onRedo = {},
                                    onResetAll = {},
                                    onAutoAdjust = {},
                                    onSaveCustomPreset = {},
                                    onDeleteCustomPreset = {},
                                    onExport = { _, _, _, _, _, _ -> },
                                    onResetExportState = {},
                                    onBack = {}
                                )
                            }
                        }
                    }
                }
            }
        }

        assertTrue(
            "AI_STUDIO should not be present in EditorToolCategory",
            EditorToolCategory.entries.none { it.name == "AI_STUDIO" }
        )

        cases.forEach { vp ->
            composeRule.runOnIdle {
                activeCase = vp
                showWorkspace = false
            }
            composeRule.waitForIdle()

            val importBounds = composeRule.onNodeWithTag("faza_editor_import_button")
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            assertTrue("${vp.name}: import button height >= 48dp", (importBounds.bottom - importBounds.top) >= 48.dp)
            assertTrue("${vp.name}: import button within width", importBounds.right <= vp.w + 1.dp)

            composeRule.runOnIdle { showWorkspace = true }
            composeRule.waitForIdle()

            val exportBounds = composeRule.onNodeWithTag("faza_editor_export_button")
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            assertTrue("${vp.name}: export button height >= 48dp", (exportBounds.bottom - exportBounds.top) >= 48.dp)
            assertTrue("${vp.name}: export button within width", exportBounds.right <= vp.w + 1.dp)
            composeRule.onNodeWithTag("faza_editor_preview_image").assertIsDisplayed()
        }
    }

    @Test
    fun editorImageEngine_cropPreviewVsAppliedCropBounds() {
        val src = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)
        src.eraseColor(Color.DKGRAY)

        val state = EditorEditState(
            rotationSteps90 = 1,
            cropLeft = 0.25f,
            cropTop = 0.25f,
            cropRight = 0.75f,
            cropBottom = 0.75f
        )

        val cropPreview = EditorImageEngine.renderEditedBitmap(
            source = src,
            state = state,
            customPresets = emptyList(),
            applyCropGeometry = true,
            applyCropBounds = false
        )
        assertEquals(80, cropPreview.width)
        assertEquals(120, cropPreview.height)

        val cropped = EditorImageEngine.renderEditedBitmap(
            source = src,
            state = state,
            customPresets = emptyList(),
            applyCropGeometry = true,
            applyCropBounds = true
        )
        assertEquals(40, cropped.width)
        assertEquals(60, cropped.height)
    }

    @Test
    fun editorImageEngine_selectiveMaskBlurAltersMaskedRegionOnly() {
        val src = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)
        for (y in 0 until src.height) {
            for (x in 0 until src.width) {
                val c = if ((x + y) % 2 == 0) 240 else 20
                src.setPixel(x, y, Color.rgb(c, c, c))
            }
        }

        val stateWithMask = EditorEditState(
            masks = listOf(
                SelectiveMask(
                    type = MaskType.RADIAL_GRADIENT,
                    name = "Center Blur",
                    startX = 0.5f,
                    startY = 0.5f,
                    radiusX = 0.2f,
                    radiusY = 0.2f,
                    feather = 0f,
                    blur = 80f
                )
            )
        )

        val rendered = EditorImageEngine.renderEditedBitmap(
            source = src,
            state = stateWithMask,
            customPresets = emptyList(),
            applyCropGeometry = false
        )

        val origCenterRed = Color.red(src.getPixel(60, 40))
        val blurredCenterRed = Color.red(rendered.getPixel(60, 40))
        assertTrue(
            "Masked center pixel should be blurred toward average gray (was $origCenterRed, now $blurredCenterRed)",
            kotlin.math.abs(origCenterRed - blurredCenterRed) > 25
        )
        assertEquals(
            Color.red(src.getPixel(2, 2)),
            Color.red(rendered.getPixel(2, 2))
        )
    }

    @Test
    fun editorImageEngine_resolveExportDimensionsScalesProportionallyWhenOneSideZero() {
        val customW = EditorImageEngine.resolveExportDimensions(
            renderedW = 4000,
            renderedH = 3000,
            resolutionPreset = EditorExportResolution.CUSTOM,
            customWidth = 1920,
            customHeight = 0,
            stateResizeWidth = 0,
            stateResizeHeight = 0
        )
        assertEquals(1920 to 1440, customW)

        val customH = EditorImageEngine.resolveExportDimensions(
            renderedW = 4000,
            renderedH = 3000,
            resolutionPreset = EditorExportResolution.CUSTOM,
            customWidth = 0,
            customHeight = 1080,
            stateResizeWidth = 0,
            stateResizeHeight = 0
        )
        assertEquals(1440 to 1080, customH)

        val resizeHint = EditorImageEngine.resolveExportDimensions(
            renderedW = 4000,
            renderedH = 3000,
            resolutionPreset = EditorExportResolution.ORIGINAL,
            customWidth = 0,
            customHeight = 0,
            stateResizeWidth = 1000,
            stateResizeHeight = 0
        )
        assertEquals(1000 to 750, resizeHint)
    }

    @Test
    fun studioSliderRow_numericBadgeOpensDialogAppliesAndClampsExactValue() {
        var sliderVal by mutableFloatStateOf(0f)
        var finishedCount = 0

        composeRule.setContent {
            FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                StudioSliderRow(
                    label = "Contrast",
                    value = sliderVal,
                    valueRange = -100f..100f,
                    defaultValue = 0f,
                    onValueChange = { sliderVal = it },
                    onValueChangeFinished = { finishedCount++ }
                )
            }
        }

        composeRule.onNodeWithText("0").performClick()
        composeRule.onNodeWithText("Apply").assertIsDisplayed()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("42")
        composeRule.onNodeWithText("Apply").performClick()
        composeRule.waitForIdle()

        assertEquals(42f, sliderVal, 0.01f)
        assertEquals(1, finishedCount)
        composeRule.onNodeWithText("+42").assertIsDisplayed()

        // Entering out-of-range value should clamp to range max (100)
        composeRule.onNodeWithText("+42").performClick()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("250")
        composeRule.onNodeWithText("Apply").performClick()
        composeRule.waitForIdle()

        assertEquals(100f, sliderVal, 0.01f)
        assertEquals(2, finishedCount)
        composeRule.onNodeWithText("+100").assertIsDisplayed()
    }

    @Test
    fun editorImageEngine_createInteractiveDraftBitmapAndScaledBlurRender() {
        val large = Bitmap.createBitmap(1080, 540, Bitmap.Config.ARGB_8888)
        large.eraseColor(Color.rgb(90, 120, 150))

        val draft = EditorImageEngine.createInteractiveDraftBitmap(large, maxLongEdge = 420)
        assertEquals(420, draft.width)
        assertEquals(210, draft.height)
        assertFalse("Source bitmap must remain unrecycled", large.isRecycled)

        val small = Bitmap.createBitmap(300, 200, Bitmap.Config.ARGB_8888)
        val smallDraft = EditorImageEngine.createInteractiveDraftBitmap(small, maxLongEdge = 420)
        assertEquals(300, smallDraft.width)
        assertEquals(200, smallDraft.height)

        val renderedDraft = EditorImageEngine.renderEditedBitmap(
            source = draft,
            state = EditorEditState(exposure = 0.5f, blur = 25f),
            customPresets = emptyList(),
            applyCropGeometry = true,
            blurRadiusScale = 420f / 1080f
        )
        assertEquals(420, renderedDraft.width)
        assertEquals(210, renderedDraft.height)
        assertFalse(renderedDraft.isRecycled)
    }

    @Test
    fun fazaEditorViewModel_continuousEditCommitsSingleUndoOnFinish() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = FazaEditorViewModel(app)
        composeRule.waitForIdle()

        // Simulate multiple continuous slider steps during a drag
        vm.updateEditState(EditorEditState(exposure = 0.25f), recordUndo = false)
        vm.updateEditState(EditorEditState(exposure = 0.50f), recordUndo = false)
        vm.updateEditState(EditorEditState(exposure = 0.85f), recordUndo = false)
        composeRule.waitForIdle()

        assertEquals(0.85f, vm.editState.value.exposure, 0.001f)
        assertTrue("Pending continuous drag should enable Undo", vm.canUndo.value)

        // Releasing slider consolidates the drag into a single undo snapshot
        vm.finishContinuousEdit()
        composeRule.waitForIdle()
        assertEquals(0.85f, vm.editState.value.exposure, 0.001f)
        assertTrue(vm.canUndo.value)

        // Undoing once returns cleanly to initial default state (0f), not intermediate steps
        vm.undo()
        composeRule.waitForIdle()
        assertEquals(0f, vm.editState.value.exposure, 0.001f)
        assertFalse("After single undo, stack should be empty", vm.canUndo.value)
        assertTrue("Redo should now restore consolidated continuous edit", vm.canRedo.value)

        vm.redo()
        composeRule.waitForIdle()
        assertEquals(0.85f, vm.editState.value.exposure, 0.001f)
    }
}

