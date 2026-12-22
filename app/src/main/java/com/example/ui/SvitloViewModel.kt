package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccentColorOption
import com.example.data.AppSettings
import com.example.data.AppThemeMode
import com.example.data.BackgroundMode
import com.example.data.CardDensity
import com.example.data.CustomizationManager
import com.example.data.ExtendedPreferencesStore
import com.example.data.ExtendedUiState
import com.example.data.HapticLevel
import com.example.data.MotionProfile
import com.example.data.PowerPalettePreset
import com.example.data.PowerRepository
import com.example.data.SettingsRepository
import com.example.data.StylePreset
import com.example.data.UiCustomizationState
import com.example.data.WarningRepository
import com.example.notifications.PowerNotificationScheduler
import com.example.notifications.ScheduleNotificationEvaluator
import com.example.model.ALL_QUEUES
import com.example.model.AirAlertStatus
import com.example.model.AirTargetTelemetry
import com.example.model.DEFAULT_WARNING_CHANNELS
import com.example.model.GopAlert
import com.example.model.KYIV_ZONE
import com.example.model.ParsedChannelData
import com.example.model.ScheduleDay
import com.example.model.WarningChannelConfig
import com.example.model.WarningPost
import com.example.widget.SvitloAppWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class SvitloUiState(
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isOfflineFallback: Boolean = false,
    val errorMessage: String? = null,
    val channelData: ParsedChannelData? = null,
    val selectedQueues: List<String> = listOf("1.1"),
    val selectedDay: ScheduleDay = ScheduleDay.TODAY,
    val dismissedEmergencyPostId: String? = null,
    val gopAlert: GopAlert? = null,
    val lastSyncLabel: String? = null
)

data class WarningsUiState(
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isOfflineFallback: Boolean = false,
    val errorMessage: String? = null,
    val airAlertStatus: AirAlertStatus = AirAlertStatus.Unknown,
    val posts: List<WarningPost> = emptyList(),
    val sitrepMarkdown: String? = null,
    val targets: List<AirTargetTelemetry> = emptyList(),
    val channels: List<WarningChannelConfig> = DEFAULT_WARNING_CHANNELS,
    val importantOnlyFilter: Boolean = false,
    val mapAutoRefreshEnabled: Boolean = false,
    val lastSyncLabel: String? = null
)

class SvitloViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PowerRepository(application.applicationContext)
    private val warningRepository = WarningRepository(application.applicationContext)
    private val settingsRepository = SettingsRepository(application.applicationContext)
    private val customizationManager = CustomizationManager(application.applicationContext)
    private val extendedStore = ExtendedPreferencesStore(application.applicationContext)

    val settingsState: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings()
    )

    val uiCustomization: StateFlow<UiCustomizationState> = customizationManager.customizationFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UiCustomizationState()
    )

    val extendedUiState: StateFlow<ExtendedUiState> = extendedStore.stateFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ExtendedUiState()
    )

    private val isInitialLoading = MutableStateFlow(true)
    private val isRefreshing = MutableStateFlow(false)
    private val isOfflineFallback = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val selectedDay = MutableStateFlow(ScheduleDay.TODAY)

    private val warningsInitialLoading = MutableStateFlow(true)
    private val warningsRefreshing = MutableStateFlow(false)
    private val warningsOfflineFallback = MutableStateFlow(false)
    private val warningsErrorMessage = MutableStateFlow<String?>(null)
    private val importantOnlyFilter = MutableStateFlow(false)
    private val mapAutoRefreshEnabled = MutableStateFlow(false)

    private val syncTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    private data class LoadingFlags(
        val initialLoading: Boolean,
        val refreshing: Boolean,
        val offlineFallback: Boolean,
        val error: String?,
        val day: ScheduleDay
    )

    private val flagsFlow = combine(
        isInitialLoading,
        isRefreshing,
        isOfflineFallback,
        errorMessage,
        selectedDay
    ) { initLoad, refreshing, offline, err, day ->
        LoadingFlags(initLoad, refreshing, offline, err, day)
    }

    val uiState: StateFlow<SvitloUiState> = combine(
        repository.cachedChannelDataFlow,
        repository.selectedQueuesFlow,
        repository.dismissedEmergencyIdFlow,
        repository.gopAlertFlow,
        flagsFlow
    ) { cachedData, selectedSet, dismissedId, persistedGop, flags ->
        val alignedData = cachedData?.let { alignCachedDatesToToday(it) }
        val orderedSelected = ALL_QUEUES.filter { it in selectedSet }
        val syncLabel = alignedData?.fetchedAtMillis
            ?.takeIf { it > 0L }
            ?.let { millis ->
                val zdt = Instant.ofEpochMilli(millis).atZone(KYIV_ZONE)
                "Оновлено о ${zdt.format(syncTimeFormatter)}"
            }

        SvitloUiState(
            isInitialLoading = flags.initialLoading && alignedData == null,
            isRefreshing = flags.refreshing,
            isOfflineFallback = flags.offlineFallback,
            errorMessage = flags.error,
            channelData = alignedData,
            selectedQueues = orderedSelected,
            selectedDay = flags.day,
            dismissedEmergencyPostId = dismissedId,
            gopAlert = persistedGop ?: alignedData?.gopAlert,
            lastSyncLabel = syncLabel
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SvitloUiState()
    )

    private data class WarningsLoadingFlags(
        val initialLoading: Boolean,
        val refreshing: Boolean,
        val offlineFallback: Boolean,
        val error: String?,
        val importantOnly: Boolean,
        val mapAutoRefresh: Boolean
    )

    private val warningsFlagsFlow = combine(
        combine(
            warningsInitialLoading,
            warningsRefreshing,
            warningsOfflineFallback,
            warningsErrorMessage
        ) { initLoad, refreshing, offline, err ->
            listOf(initLoad, refreshing, offline, err)
        },
        importantOnlyFilter,
        mapAutoRefreshEnabled
    ) { base, importantOnly, mapAutoRefresh ->
        WarningsLoadingFlags(
            initialLoading = base[0] as Boolean,
            refreshing = base[1] as Boolean,
            offlineFallback = base[2] as Boolean,
            error = base[3] as String?,
            importantOnly = importantOnly,
            mapAutoRefresh = mapAutoRefresh
        )
    }

    val warningsUiState: StateFlow<WarningsUiState> = combine(
        warningRepository.cachedWarningFeedFlow,
        warningRepository.channelsFlow,
        warningsFlagsFlow
    ) { cachedFeed, channels, flags ->
        val syncLabel = cachedFeed?.fetchedAtMillis
            ?.takeIf { it > 0L }
            ?.let { millis ->
                val zdt = Instant.ofEpochMilli(millis).atZone(KYIV_ZONE)
                "Оновлено о ${zdt.format(syncTimeFormatter)}"
            }

        WarningsUiState(
            isInitialLoading = flags.initialLoading && cachedFeed == null,
            isRefreshing = flags.refreshing,
            isOfflineFallback = flags.offlineFallback,
            errorMessage = flags.error,
            airAlertStatus = cachedFeed?.airAlertStatus ?: AirAlertStatus.Unknown,
            posts = cachedFeed?.posts.orEmpty(),
            sitrepMarkdown = cachedFeed?.sitrepMarkdown,
            targets = cachedFeed?.targets.orEmpty(),
            channels = channels,
            importantOnlyFilter = flags.importantOnly,
            mapAutoRefreshEnabled = flags.mapAutoRefresh,
            lastSyncLabel = syncLabel
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WarningsUiState()
    )

    init {
        refresh(isUserTriggered = false)
        refreshWarnings(isUserTriggered = false)
        viewModelScope.launch {
            val currentSettings = settingsRepository.settingsFlow.first()
            if (currentSettings.notificationsEnabled &&
                PowerNotificationScheduler.hasNotificationPermission(getApplication())
            ) {
                PowerNotificationScheduler.schedulePeriodicChecks(
                    context = getApplication(),
                    triggerImmediateCheck = false
                )
            }
            if (currentSettings.autoSyncEnabled) {
                PowerNotificationScheduler.scheduleAutoSync(
                    context = getApplication(),
                    intervalMinutes = currentSettings.autoSyncIntervalMinutes
                )
            }
        }
    }

    fun refreshAll(isUserTriggered: Boolean = false) {
        refresh(isUserTriggered = isUserTriggered)
        if (!isUserTriggered) {
            refreshWarnings(isUserTriggered = false)
        }
    }

    fun refresh(isUserTriggered: Boolean = true) {
        if (isUserTriggered) {
            refreshWarnings(isUserTriggered = true)
        }
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            if (isUserTriggered) {
                errorMessage.value = null
            }

            val result = repository.fetchAndCacheLatest()
            result.fold(
                onSuccess = { parsed ->
                    isOfflineFallback.value = false
                    errorMessage.value = null
                    val appContext = getApplication<Application>()
                    val pendingGop = ScheduleNotificationEvaluator.findPendingGopNotification(
                        gopAlert = parsed.gopAlert,
                        alreadyNotifiedKeys = settingsState.value.notifiedEventKeys
                    )
                    if (pendingGop != null &&
                        settingsState.value.notificationsEnabled &&
                        PowerNotificationScheduler.hasNotificationPermission(appContext)
                    ) {
                        PowerNotificationScheduler.schedulePeriodicChecks(
                            context = appContext,
                            triggerImmediateCheck = true
                        )
                    }
                    SvitloAppWidgetProvider.updateAllWidgets(appContext)
                },
                onFailure = { throwable ->
                    val hasCache = uiState.value.channelData != null
                    isOfflineFallback.value = hasCache
                    errorMessage.value = mapErrorMessage(throwable)
                }
            )
            isInitialLoading.value = false
            isRefreshing.value = false
        }
    }

    fun toggleQueue(queue: String) {
        viewModelScope.launch {
            repository.toggleQueue(queue)
            SvitloAppWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun selectDay(day: ScheduleDay) {
        selectedDay.value = day
    }

    fun dismissEmergencyAlert(postId: String) {
        viewModelScope.launch {
            repository.dismissEmergencyAlert(postId)
        }
    }

    fun dismissGopAlert() {
        viewModelScope.launch {
            repository.dismissGopAlert()
        }
    }

    fun clearError() {
        errorMessage.value = null
    }

    fun refreshWarnings(isUserTriggered: Boolean = true) {
        if (warningsRefreshing.value) return
        viewModelScope.launch {
            warningsRefreshing.value = true
            if (isUserTriggered) {
                warningsErrorMessage.value = null
            }

            val result = warningRepository.fetchAndCacheWarnings()
            result.fold(
                onSuccess = {
                    warningsOfflineFallback.value = false
                    warningsErrorMessage.value = null
                    SvitloAppWidgetProvider.updateAllWidgets(getApplication())
                },
                onFailure = { throwable ->
                    val hasCache = warningsUiState.value.posts.isNotEmpty()
                    warningsOfflineFallback.value = hasCache
                    warningsErrorMessage.value = mapErrorMessage(throwable)
                }
            )
            warningsInitialLoading.value = false
            warningsRefreshing.value = false
        }
    }

    fun toggleImportantOnlyFilter() {
        importantOnlyFilter.value = !importantOnlyFilter.value
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoSyncEnabled(enabled)
            val appContext = getApplication<Application>()
            if (enabled) {
                PowerNotificationScheduler.scheduleAutoSync(
                    context = appContext,
                    intervalMinutes = settingsState.value.autoSyncIntervalMinutes
                )
            } else {
                PowerNotificationScheduler.cancelAutoSync(appContext)
            }
        }
    }

    fun setAutoSyncIntervalMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setAutoSyncIntervalMinutes(minutes)
            val appContext = getApplication<Application>()
            if (settingsState.value.autoSyncEnabled) {
                PowerNotificationScheduler.scheduleAutoSync(
                    context = appContext,
                    intervalMinutes = minutes
                )
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val appContext = getApplication<Application>()
            if (enabled) {
                if (PowerNotificationScheduler.hasNotificationPermission(appContext)) {
                    settingsRepository.setNotificationsEnabled(true)
                    PowerNotificationScheduler.schedulePeriodicChecks(
                        context = appContext,
                        triggerImmediateCheck = true
                    )
                } else {
                    settingsRepository.setNotificationsEnabled(false)
                    PowerNotificationScheduler.cancelChecks(appContext)
                }
            } else {
                settingsRepository.setNotificationsEnabled(false)
                PowerNotificationScheduler.cancelChecks(appContext)
            }
        }
    }

    fun setNotifyLeadMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setNotifyLeadMinutes(minutes)
            val appContext = getApplication<Application>()
            if (settingsState.value.notificationsEnabled &&
                PowerNotificationScheduler.hasNotificationPermission(appContext)
            ) {
                PowerNotificationScheduler.schedulePeriodicChecks(
                    context = appContext,
                    triggerImmediateCheck = true
                )
            }
        }
    }

    fun updatePreset(preset: StylePreset) {
        viewModelScope.launch {
            customizationManager.updatePreset(preset)
        }
    }

    fun updateAccentColor(accentColor: AccentColorOption) {
        viewModelScope.launch {
            customizationManager.updateAccentColor(accentColor)
        }
    }

    fun updateCustomHexColor(hex: String) {
        viewModelScope.launch {
            customizationManager.updateCustomHexColor(hex)
        }
    }

    fun updateBackgroundMode(mode: BackgroundMode) {
        viewModelScope.launch {
            customizationManager.updateBackgroundMode(mode)
        }
    }

    fun updateBgPrimaryHex(hex: String) {
        viewModelScope.launch {
            customizationManager.updateBgPrimaryHex(hex)
        }
    }

    fun updateBgSecondaryHex(hex: String) {
        viewModelScope.launch {
            customizationManager.updateBgSecondaryHex(hex)
        }
    }

    fun applyBackgroundGradientPreset(primaryHex: String, secondaryHex: String) {
        viewModelScope.launch {
            customizationManager.applyBackgroundGradientPreset(primaryHex, secondaryHex)
        }
    }

    fun updatePowerOnColorHex(hex: String) {
        viewModelScope.launch {
            customizationManager.updatePowerOnColorHex(hex)
        }
    }

    fun updatePowerWarningColorHex(hex: String) {
        viewModelScope.launch {
            customizationManager.updatePowerWarningColorHex(hex)
        }
    }

    fun updatePowerOffColorHex(hex: String) {
        viewModelScope.launch {
            customizationManager.updatePowerOffColorHex(hex)
        }
    }

    fun updateCustomization(transform: (UiCustomizationState) -> UiCustomizationState) {
        viewModelScope.launch {
            customizationManager.updateCustomization(transform)
        }
    }

    fun updateMotionProfile(profile: MotionProfile) {
        viewModelScope.launch {
            extendedStore.updateMotionProfile(profile)
        }
    }

    fun updateCardDensity(density: CardDensity) {
        viewModelScope.launch {
            extendedStore.updateCardDensity(density)
        }
    }

    fun updateHapticLevel(level: HapticLevel) {
        viewModelScope.launch {
            extendedStore.updateHapticLevel(level)
        }
    }

    fun applyPowerPalettePreset(preset: PowerPalettePreset) {
        viewModelScope.launch {
            extendedStore.applyPalettePreset(preset)
        }
    }

    fun updateExtendedPowerOnHex(hex: String) {
        viewModelScope.launch {
            extendedStore.updatePowerOnHex(hex)
        }
    }

    fun updateExtendedPowerWarningHex(hex: String) {
        viewModelScope.launch {
            extendedStore.updatePowerWarningHex(hex)
        }
    }

    fun updateExtendedPowerOffHex(hex: String) {
        viewModelScope.launch {
            extendedStore.updatePowerOffHex(hex)
        }
    }

    fun setQueueAlias(queue: String, alias: String) {
        viewModelScope.launch {
            extendedStore.setQueueAlias(queue, alias)
        }
    }

    fun resetUiCustomization() {
        viewModelScope.launch {
            customizationManager.resetToDefaults()
            extendedStore.resetAppearanceDefaults()
        }
    }

    fun resetAllPreferences() {
        viewModelScope.launch {
            repository.saveSelectedQueues(setOf("1.1"))
            settingsRepository.resetUserPreferences()
            PowerNotificationScheduler.cancelChecks(getApplication())
            PowerNotificationScheduler.cancelAutoSync(getApplication())
            customizationManager.resetToDefaults()
            extendedStore.resetAllDefaults()
            SvitloAppWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun toggleMapAutoRefresh(enabled: Boolean) {
        mapAutoRefreshEnabled.value = enabled
    }

    fun refreshMapTelemetry() {
        if (warningsRefreshing.value) return
        viewModelScope.launch {
            warningsRefreshing.value = true
            val result = warningRepository.refreshSitrepOnly()
            result.fold(
                onSuccess = {
                    warningsOfflineFallback.value = false
                    warningsErrorMessage.value = null
                    SvitloAppWidgetProvider.updateAllWidgets(getApplication())
                },
                onFailure = { throwable ->
                    val hasCache = warningsUiState.value.sitrepMarkdown != null
                    warningsOfflineFallback.value = hasCache
                    warningsErrorMessage.value = mapErrorMessage(throwable)
                }
            )
            warningsInitialLoading.value = false
            warningsRefreshing.value = false
        }
    }

    fun toggleWarningChannel(username: String) {
        viewModelScope.launch {
            warningRepository.toggleChannelEnabled(username)
            refreshWarnings(isUserTriggered = true)
        }
    }

    suspend fun addCustomWarningChannel(rawUsername: String): Boolean {
        val added = warningRepository.addCustomChannel(rawUsername)
        if (added) {
            refreshWarnings(isUserTriggered = true)
        }
        return added
    }

    fun removeCustomWarningChannel(username: String) {
        viewModelScope.launch {
            warningRepository.removeCustomChannel(username)
            refreshWarnings(isUserTriggered = true)
        }
    }

    private fun alignCachedDatesToToday(
        data: ParsedChannelData,
        today: LocalDate = ZonedDateTime.now(KYIV_ZONE).toLocalDate()
    ): ParsedChannelData {
        val todayIso = today.toString()
        val tomorrowIso = today.plusDays(1).toString()

        val resolvedToday = when {
            data.todaySchedule?.dateIso == todayIso -> data.todaySchedule
            data.tomorrowSchedule?.dateIso == todayIso -> data.tomorrowSchedule
            else -> null
        }

        val resolvedTomorrow = when {
            data.tomorrowSchedule?.dateIso == tomorrowIso -> data.tomorrowSchedule
            else -> null
        }

        return data.copy(
            todaySchedule = resolvedToday,
            tomorrowSchedule = resolvedTomorrow
        )
    }

    private fun mapErrorMessage(throwable: Throwable): String {
        val msg = throwable.message.orEmpty()
        return when {
            msg.contains("UnknownHost", ignoreCase = true) ||
                msg.contains("ConnectException", ignoreCase = true) ||
                msg.contains("Unable to resolve host", ignoreCase = true) ->
                "Немає з'єднання з інтернетом. Перевірте мережу та спробуйте знову."
            msg.contains("timeout", ignoreCase = true) ->
                "Час очікування відповіді від Telegram вичерпано."
            msg.startsWith("HTTP ") ->
                "Помилка завантаження ($msg). Спробуйте оновити трохи пізніше."
            else ->
                "Не вдалося оновити графік з каналу."
        }
    }
}
