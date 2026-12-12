package com.deon.notestocopy.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.deon.notestocopy.data.Category
import com.deon.notestocopy.data.Note
import com.deon.notestocopy.data.NotesRepository
import com.deon.notestocopy.data.SortOrder
import com.deon.notestocopy.data.ThemeMode
import com.deon.notestocopy.data.UpdateChecker
import com.deon.notestocopy.data.UpdateDownloader
import com.deon.notestocopy.data.UpdateInfo
import com.deon.notestocopy.data.UserPreferences
import com.deon.notestocopy.data.ViewStyle
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** In-app update UI state. Dialogs are hosted at the app level. */
sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class Available(val info: UpdateInfo) : UpdateUiState
    data class Downloading(val info: UpdateInfo, val progress: Float?) : UpdateUiState
    data class ReadyToInstall(val info: UpdateInfo, val file: File) : UpdateUiState
    data class NeedsInstallPermission(val info: UpdateInfo, val file: File) : UpdateUiState
    data class Error(val message: String, val info: UpdateInfo? = null) : UpdateUiState
}

/**
 * MVVM view model: exposes Room + DataStore state as StateFlows and routes
 * every user action to the repository.
 */
class NotesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = NotesRepository(application)

    val notes: StateFlow<List<Note>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<Category>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val preferences: StateFlow<UserPreferences> = repository.preferences.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState

    init {
        viewModelScope.launch { repository.ensureDefaultCategories() }
        viewModelScope.launch { autoCheckForUpdates() }
    }

    fun noteById(id: Long) = repository.noteById(id)

    fun saveNote(note: Note, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch { onSaved(repository.saveNote(note)) }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch { repository.deleteNote(note) }
    }

    fun duplicateNote(note: Note, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.duplicateNote(note)
            onDone()
        }
    }

    fun toggleFavorite(note: Note) {
        viewModelScope.launch { repository.setFavorite(note, !note.isFavorite) }
    }

    fun togglePinned(note: Note) {
        viewModelScope.launch { repository.setPinned(note, !note.isPinned) }
    }

    /** Persist a drag-reorder; also switches sorting to Custom order. */
    fun reorderNotes(orderedIds: List<Long>) {
        viewModelScope.launch { repository.reorderNotes(orderedIds) }
    }

    fun saveCategory(category: Category, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch { onSaved(repository.saveCategory(category)) }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch { repository.deleteCategory(category) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.preferences.setThemeMode(mode) }
    }

    fun setViewStyle(style: ViewStyle) {
        viewModelScope.launch { repository.preferences.setViewStyle(style) }
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { repository.preferences.setSortOrder(order) }
    }

    fun addSampleNotes(onDone: (Int) -> Unit) {
        viewModelScope.launch { onDone(repository.addSampleNotes()) }
    }

    fun exportBackup(onReady: (String) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                onReady(repository.exportBackupJson())
            } catch (e: Exception) {
                onError(e.message ?: "Export failed")
            }
        }
    }

    fun importBackup(
        json: String,
        onDone: (NotesRepository.ImportResult) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                onDone(repository.importBackupJson(json))
            } catch (e: Exception) {
                onError(e.message ?: "Import failed")
            }
        }
    }

    // ---- In-app update ----

    /**
     * Automatic check on launch, at most once per day. Silent when there is
     * no update or the check fails; only a newer version surfaces a dialog.
     */
    private suspend fun autoCheckForUpdates() {
        val prefs = repository.preferences.preferences.first()
        val now = System.currentTimeMillis()
        if (now - prefs.lastUpdateCheckAt < AUTO_CHECK_INTERVAL_MS) return
        repository.preferences.setLastUpdateCheckAt(now)
        try {
            val info = UpdateChecker.fetch()
            if (UpdateChecker.isNewer(info, installedVersionCode())) {
                _updateState.value = UpdateUiState.Available(info)
            }
        } catch (e: Exception) {
            // Silent: offline or update endpoint not published yet.
        }
    }

    /** Manual check from Settings, with a clear result either way. */
    fun checkForUpdates() {
        if (_updateState.value is UpdateUiState.Checking ||
            _updateState.value is UpdateUiState.Downloading
        ) return
        _updateState.value = UpdateUiState.Checking
        viewModelScope.launch {
            repository.preferences.setLastUpdateCheckAt(System.currentTimeMillis())
            try {
                val info = UpdateChecker.fetch()
                _updateState.value =
                    if (UpdateChecker.isNewer(info, installedVersionCode())) {
                        UpdateUiState.Available(info)
                    } else {
                        UpdateUiState.UpToDate
                    }
            } catch (e: Exception) {
                _updateState.value = UpdateUiState.Error(
                    "Couldn't check for updates. Check your internet connection and try again."
                )
            }
        }
    }

    /** Download + verify the update APK; UI then launches the installer. */
    fun downloadUpdate(info: UpdateInfo) {
        _updateState.value = UpdateUiState.Downloading(info, null)
        viewModelScope.launch {
            try {
                val file = UpdateDownloader(getApplication()).download(info) { progress ->
                    _updateState.value = UpdateUiState.Downloading(info, progress)
                }
                _updateState.value = UpdateUiState.ReadyToInstall(info, file)
            } catch (e: Exception) {
                _updateState.value = UpdateUiState.Error(
                    e.message ?: "Download failed. Please try again.",
                    info
                )
            }
        }
    }

    fun onInstallPermissionNeeded(info: UpdateInfo, file: File) {
        _updateState.value = UpdateUiState.NeedsInstallPermission(info, file)
    }

    /** Back to Ready so the install is retried after the settings visit. */
    fun retryInstall(info: UpdateInfo, file: File) {
        _updateState.value = UpdateUiState.ReadyToInstall(info, file)
    }

    fun dismissUpdate() {
        _updateState.value = UpdateUiState.Idle
    }

    private fun installedVersionCode(): Long =
        UpdateChecker.installedVersionCode(getApplication())

    private companion object {
        const val AUTO_CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000
    }
}
