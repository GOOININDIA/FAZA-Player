package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FazaDatabase
import com.example.data.model.ThemeMode
import com.example.editz.billing.StubBillingRepository
import com.example.editz.data.EditzFileStorage
import com.example.editz.data.EditzProjectRepository
import com.example.editz.engine.EditzImageProcessor
import com.example.editz.model.CropAspectRatio
import com.example.editz.model.EditzToolTab
import com.example.editz.model.ShapeKind
import com.example.editz.model.StickerAsset
import com.example.editz.ui.FazaEditzHost
import com.example.editz.viewmodel.EditzEditorViewModel
import com.example.editz.viewmodel.EditzExportViewModel
import com.example.statussaver.StatusSaverViewModel
import com.example.ui.statussaver.StatusSaverScreen
import com.example.ui.theme.FazaPlayerTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class RuntimeCujRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mainActivity_bootsWithHiltAndRendersRootUiWithoutCrash() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
            .create()
            .start()
            .resume()
        val activity = controller.get()
        assertNotNull(activity)
        controller.pause().stop().destroy()
    }

    @Test
    fun fazaDatabase_inMemoryEditzProjectDao_persistsAndQueries() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, FazaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val storage = EditzFileStorage(context)
            val repo = EditzProjectRepository(db.editzProjectDao(), storage)
            val processor = EditzImageProcessor(context)
            val vm = EditzEditorViewModel(repo, processor, StubBillingRepository())
            vm.createBlankProject()
            // Wait briefly for coroutine on IO/Main
            Thread.sleep(250)
            val latest = repo.getLatestActiveProject()
            assertNotNull(latest)
            assertEquals("Canvas Edit", latest?.title)
        } finally {
            db.close()
        }
    }

    @Test
    fun statusSaverScreen_disclaimerSourcePickerTabsAndInfoWorkCleanly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("faza_status_saver_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        val vm = StatusSaverViewModel(app)
        var backCalled = false

        composeRule.setContent {
            FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                StatusSaverScreen(
                    viewModel = vm,
                    onBack = { backCalled = true }
                )
            }
        }
        composeRule.waitForIdle()

        // 1. Disclaimer dialog appears on first launch
        composeRule.onNodeWithTag("status_disclaimer_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("status_disclaimer_proceed_button").performClick()
        composeRule.waitForIdle()

        // 2. Main screen top bar + tabs + options strip visible
        composeRule.onNodeWithTag("status_source_pill_button").assertIsDisplayed()
        composeRule.onNodeWithTag("status_tab_recent").assertIsDisplayed()
        composeRule.onNodeWithTag("status_tab_saved").assertIsDisplayed()
        composeRule.onNodeWithTag("status_auto_scanner_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("status_connect_folders_chip").assertIsDisplayed()

        // 3. Switch to Business Status Saver via source picker dialog
        composeRule.onNodeWithTag("status_source_pill_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("status_source_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("status_source_radio_whatsapp_business").performClick()
        composeRule.onNodeWithTag("status_source_dialog_done").performClick()
        composeRule.waitForIdle()

        // 4. Open Info dialog & close it
        composeRule.onNodeWithTag("status_saver_info_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("status_info_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()

        // 5. Switch to Saved tab & toggle Folders panel
        composeRule.onNodeWithTag("status_tab_saved").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("status_connect_folders_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("status_folder_access_panel").assertIsDisplayed()

        // 6. Back callback works
        composeRule.onNodeWithTag("status_saver_back_button").performClick()
        composeRule.waitForIdle()
        assertTrue(backCalled)
    }

    @Test
    fun fazaEditzHost_fullEditingAndExportFlowRendersWithoutError() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, FazaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val storage = EditzFileStorage(context)
            val repo = EditzProjectRepository(db.editzProjectDao(), storage)
            val processor = EditzImageProcessor(context)
            val billing = StubBillingRepository()
            val editorVm = EditzEditorViewModel(repo, processor, billing)
            val exportVm = EditzExportViewModel(processor, storage, billing)

            composeRule.setContent {
                FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                    FazaEditzHost(
                        editorViewModel = editorVm,
                        exportViewModel = exportVm,
                        onBackToWork = {}
                    )
                }
            }
            composeRule.waitForIdle()

            // Create blank canvas from empty state
            composeRule.onNodeWithTag("editz_empty_blank_canvas").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("FAZA Editz").assertIsDisplayed()

            // Switch through tools and exercise layers, text, stickers, shapes, crop, undo/redo
            composeRule.onNodeWithTag("editz_tool_text").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("editz_add_text_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("editz_text_input").performTextReplacement("FAZA Studio")
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("editz_tool_stickers").performScrollTo().performClick()
            composeRule.waitForIdle()
            editorVm.addStickerLayer(StickerAsset.SPARKLES)
            editorVm.addShapeLayer(ShapeKind.CIRCLE)
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("editz_tool_crop").performScrollTo().performClick()
            composeRule.waitForIdle()
            editorVm.setCropAspectRatio(CropAspectRatio.SQUARE)
            editorVm.rotate90(true)
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("editz_tool_filters").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("editz_tool_layers").performScrollTo().performClick()
            composeRule.waitForIdle()

            // Undo & Redo
            composeRule.onNodeWithTag("editz_undo_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("editz_redo_button").performClick()
            composeRule.waitForIdle()

            // Open Export screen
            composeRule.onNodeWithTag("editz_export_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("editz_save_gallery_button").assertIsDisplayed()
            composeRule.onNodeWithTag("editz_share_button").assertIsDisplayed()
            composeRule.onNodeWithTag("editz_export_back").performClick()
            composeRule.waitForIdle()

            assertEquals(EditzToolTab.LAYERS, editorVm.uiState.value.activeTool)
        } finally {
            db.close()
        }
    }
}
