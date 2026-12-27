package com.example

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.data.model.ThemeMode
import com.example.ui.components.emojiModeLabel
import com.example.ui.components.nextInCycle
import com.example.ui.components.shortModeLabel
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeCycleTest {

    @Test
    fun nextInCycle_followsLightDarkAutoLightOrder() {
        assertEquals(ThemeMode.DARK, ThemeMode.LIGHT.nextInCycle())
        assertEquals(ThemeMode.SYSTEM, ThemeMode.DARK.nextInCycle())
        assertEquals(ThemeMode.LIGHT, ThemeMode.SYSTEM.nextInCycle())
    }

    @Test
    fun labels_matchExpectedEmojiAndShortText() {
        assertEquals("\u2600\uFE0F Light", ThemeMode.LIGHT.emojiModeLabel())
        assertEquals("\uD83C\uDF19 Dark", ThemeMode.DARK.emojiModeLabel())
        assertEquals("\u2699\uFE0F Auto", ThemeMode.SYSTEM.emojiModeLabel())
        assertEquals("Light", ThemeMode.LIGHT.shortModeLabel())
        assertEquals("Dark", ThemeMode.DARK.shortModeLabel())
        assertEquals("Auto", ThemeMode.SYSTEM.shortModeLabel())
    }

    @Test
    fun dataStore_persistsAllModesIncludingSystemAuto() = runBlocking {
        val tempFile = File.createTempFile("theme_mode_test_", ".preferences_pb")
        tempFile.deleteOnExit()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { tempFile }
            )
            val key = stringPreferencesKey("theme_mode")

            dataStore.edit { it[key] = ThemeMode.LIGHT.name }
            assertEquals(ThemeMode.LIGHT, ThemeMode.valueOf(dataStore.data.first()[key]!!))

            dataStore.edit { it[key] = ThemeMode.DARK.name }
            assertEquals(ThemeMode.DARK, ThemeMode.valueOf(dataStore.data.first()[key]!!))

            // Auto mode persists ThemeMode.SYSTEM rather than a resolved light/dark value.
            dataStore.edit { it[key] = ThemeMode.SYSTEM.name }
            assertEquals(ThemeMode.SYSTEM, ThemeMode.valueOf(dataStore.data.first()[key]!!))
        } finally {
            scope.cancel()
            tempFile.delete()
        }
    }
}
