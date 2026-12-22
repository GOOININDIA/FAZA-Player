# FAZA Editz — Photo Editing Studio (Work Section)

FAZA Editz is a native Kotlin + Jetpack Compose photo editing suite integrated into the **Work** tab of FAZA Player, styled using the application's dynamic Material 3 theme (`FazaPlayerTheme` / `MaterialTheme.colorScheme`).

---

## Package Structure & Screens

```
app/src/main/java/com/example/editz/
├── billing/
│   ├── ProFeatures.kt                # Optional Pro feature flags & developer TODOs for AdMob / Play Billing IDs
│   └── BillingRepository.kt          # BillingRepository interface + StubBillingRepository
├── data/
│   ├── EditzProjectDao.kt            # Room entity & DAO (editz_projects table in FazaDatabase v7)
│   ├── EditzFileStorage.kt           # App-internal photo import (EXIF normalized), MediaStore gallery save, FileProvider share
│   └── EditzProjectRepository.kt     # Reactive Flow project list + debounced auto-save & project loading
├── di/
│   └── EditzModule.kt                # Hilt DI module (SingletonComponent)
├── engine/
│   ├── UndoRedoStack.kt              # Pure-Kotlin 30-step undo/redo history stack
│   ├── AdjustmentMath.kt             # Pure-Kotlin 4x5 ColorMatrix math, vignette, sharpness, crop fitting, 2048px scaling
│   └── EditzImageProcessor.kt        # RenderScript-free Canvas/ColorMatrix/Convolution/RadialGradient/BlendMode renderer
├── model/
│   ├── EditzModels.kt                # Project, sealed EditzLayer (Image/Text/Sticker/Shape), 14 filters, fonts, stickers, export models
│   └── EditzProjectSerializer.kt     # Deterministic JSON serialization for Room persistence
├── ui/
│   ├── FazaEditzHost.kt              # Coordinates Editor <-> Export screen with BackHandler
│   ├── FazaEditzEditorScreen.kt      # Screen 1: Main editor workspace (Photo Picker, Undo/Redo, Canvas, Tool Panels, Saved Projects sheet)
│   ├── EditzCanvasStage.kt           # Interactive gesture canvas (drag/pinch/rotate selected layer + interactive Crop box overlay)
│   ├── EditzToolPanels.kt            # Modular panels for Layers, Adjustments, Filters, Crop & Rotate, Text, Stickers & Shapes
│   └── FazaEditzExportScreen.kt      # Screen 2: Export & Share (JPG/PNG, quality, resolution presets, Save to Gallery, Share Sheet)
└── viewmodel/
    ├── EditzEditorViewModel.kt       # @HiltViewModel for FazaEditzEditorScreen
    └── EditzExportViewModel.kt       # @HiltViewModel for FazaEditzExportScreen
```

---

## Implemented Features

1. **Gallery Import & Save Back**
   - Uses zero-permission **Android Photo Picker** (`ActivityResultContracts.PickVisualMedia`) to import a base photo or add Image layers.
   - Normalizes EXIF orientation and copies source images into `filesDir/faza_editz/projects/<projectId>/`.
   - Saves finished edits back to the device Gallery (`MediaStore.Images.Media` in `Pictures/FAZA Editz`).
2. **Layered Canvas**
   - Supports **Image**, **Text**, **Sticker**, and **Shape** layers.
   - Per-layer opacity slider, blend modes (`Normal`, `Multiply`, `Screen`, `Overlay`, `Darken`, `Lighten`, `Add`), visibility toggle, lock toggle, reorder up/down, delete, and touch gestures (pan, pinch zoom, rotate).
3. **Live Adjustments**
   - Brightness, Contrast, Saturation, Warmth, Sharpness (3×3 unsharp mask), and Radial Vignette sliders rendered off the main thread (`Dispatchers.Default`).
   - Fast interactive preview while scrubbing, settling to crisp `<= 2048px` on the long edge.
4. **14 Built-in Non-Destructive Filters**
   - Vintage, B&W, Cool, Warm, Film Grain, Sepia, Vivid, Matte Fade, Noir, Golden, Teal & Orange, Pastel, Crisp, Emerald.
   - Applied as an ordered, non-destructive filter stack with per-filter intensity sliders, reordering, and removal.
5. **Crop, Rotate & Flip**
   - Interactive draggable crop handles with Free, `1:1`, `4:5`, and `16:9` aspect ratios, ±90° rotation, and Horizontal/Vertical flips.
6. **Text Tool**
   - Editable multi-line text with 8 bundled fonts, font size, fill color, stroke width & color, drop shadow toggle, and Left/Center/Right alignment.
7. **Stickers & Shapes**
   - 12 original bundled vector stickers (`res/drawable/ic_editz_sticker_*.xml`) with optional color tinting.
   - Rectangle, Circle, and Line shapes with customizable fill color, stroke color, and stroke width.
8. **30-Step Undo / Redo**
   - `UndoRedoStack` maintains up to 30 undo/redo transitions across layer, adjustment, filter, crop, text, sticker, and shape edits.
9. **Export & Share**
   - Export as **JPG** (10–100% quality) or lossless **PNG** at `720p`, `1080p`, `2048px`, or `Original` resolution, plus sharing via `FileProvider` and the Android Share Sheet.
10. **Auto-Save (Room + App Storage)**
    - Debounced auto-save to `FazaDatabase` (`editz_projects` table via `MIGRATION_6_7`) so active projects and history survive app restarts.

---

## Build Steps

1. Open the project in Android Studio (JDK 11+, Android SDK 36).
2. Build debug APK from the project root:
   ```bash
   ./gradlew :app:assembleDebug
   ```
3. Run unit & Robolectric tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

---

## Asset & Font Licenses

- **Fonts (`app/src/main/res/font/*.ttf`)**: Outfit, Plus Jakarta Sans, Playfair Display, Bebas Neue, Pacifico, JetBrains Mono, Instrument Sans, and Mulish — all licensed under the **SIL Open Font License 1.1 (OFL-1.1)**.
- **Vector Stickers (`app/src/main/res/drawable/ic_editz_sticker_*.xml`)**: Original vector drawables created specifically for FAZA Editz (Apache 2.0 / project license).

---

## Monetization & Developer TODOs

- `com.example.editz.billing.ProFeatures` and `StubBillingRepository` provide a clean optional gating hook with **no live AdMob or Play Billing IDs**.
- **TODOs for production monetization**:
  1. Add `com.android.billingclient:billing-ktx` and implement `BillingClient` queries/purchase flows inside `StubBillingRepository` (or a new `PlayBillingRepository` bound in `EditzBindingsModule`).
  2. Replace `ProFeatures.PLAY_BILLING_PRO_PRODUCT_ID` and `ProFeatures.ADMOB_BANNER_UNIT_ID` with your Play Console / AdMob IDs (loaded via secure config, never hardcoded secrets).
  3. Set `ProFeatures.ENABLE_PRO_GATING = true` and mark desired `ExportResolution` / filter tiers with `isProOnly = true`.

---

## Short Test Plan

| Area | Verification Steps | Expected Result |
| :--- | :--- | :--- |
| **Gallery Import** | Open **Work → FAZA Editz**, tap **Pick Photo**, choose an image via Photo Picker. | Image loads on canvas (<= 2048px preview), project auto-saves to Room, and survives app restart. |
| **Adjustments** | Open **Adjust** tab; scrub **Brightness**, **Contrast**, **Saturation**, **Warmth**, **Sharpness**, and **Vignette** sliders, then tap **Reset**. | Live preview updates smoothly without main-thread stutter; Reset restores neutral values. |
| **Filters Stack** | Open **Filters** tab; tap **Vintage** and **Film Grain**, adjust intensity sliders, reorder stack, then clear. | Both filters compose non-destructively in order and update the preview. |
| **Crop & Rotate** | Open **Crop** tab; switch between **Free**, **1:1**, **4:5**, **16:9**, drag corners, tap **+90°**, **Flip H**, **Flip V**. | Crop frame enforces selected aspect ratio and preview reflects rotation/flips accurately. |
| **Layers & Ordering** | Add Text, Sticker, Shape, and Image layers; toggle **Visibility**, **Lock**, **Opacity**, **Blend Mode**, move **Up/Down**, and **Delete**. | Locked layers resist drag/pinch; layer z-order updates on canvas; hidden layers disappear. |
| **Undo / Redo** | Perform 22 distinct edits (adjustments, stickers, text, shapes), tap **Undo** 20+ times, then **Redo**. | At least 20 steps undo and redo cleanly; pushing a new edit clears forward redo history. |
| **Export & Share** | Tap **Export**, test **JPG** (quality 85%, 1080p) and **PNG** (2048px), tap **Save to Gallery** and **Share**. | Saved image appears in `Pictures/FAZA Editz` in Gallery; Share opens Android chooser with valid image URI. |
