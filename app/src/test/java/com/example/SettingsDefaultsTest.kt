package com.example

import com.example.data.AppSettings
import com.example.data.AppThemeMode
import com.example.data.SettingsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SettingsDefaultsTest {

    @Test
    fun appSettings_defaultsDisableAutoSyncWith15MinInterval() {
        val defaults = AppSettings()
        assertEquals(AppThemeMode.SYSTEM, defaults.themeMode)
        assertFalse(defaults.notificationsEnabled)
        assertEquals(15, defaults.notifyLeadMinutes)
        assertFalse(defaults.autoSyncEnabled)
        assertEquals(SettingsRepository.DEFAULT_AUTO_SYNC_INTERVAL_MINUTES, defaults.autoSyncIntervalMinutes)
        assertEquals(5, SettingsRepository.MIN_AUTO_SYNC_INTERVAL_MINUTES)
        assertEquals(60, SettingsRepository.MAX_AUTO_SYNC_INTERVAL_MINUTES)
    }
}
