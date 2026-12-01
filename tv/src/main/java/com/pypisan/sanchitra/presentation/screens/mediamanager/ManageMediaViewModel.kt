package com.pypisan.sanchitra.presentation.screens.mediamanager

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pypisan.sanchitra.data.entities.ChannelEntity
import com.pypisan.sanchitra.data.repositories.ChannelRepository
import com.pypisan.sanchitra.presentation.screens.mediamanager.StreamType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.text.ifEmpty
import kotlin.text.trim

@HiltViewModel
class ManageMediaViewModel @Inject constructor(
    val repository: ChannelRepository
) : ViewModel() {

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _importError = MutableStateFlow<String?>(null)
    val importError: StateFlow<String?> = _importError.asStateFlow()

    private val _importSuccess = MutableStateFlow<String?>(null)
    val importSuccess: StateFlow<String?> = _importSuccess.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    fun clearImportState() {
        _importError.value = null
        _importSuccess.value = null
    }

    fun importFromUrl(
        name: String,
        url: String,
        onSuccess: () -> Unit
    ) {
        if (_isImporting.value) return
        viewModelScope.launch {
            _isImporting.value = true
            _importError.value = null
            _importSuccess.value = null

            val network = name.ifBlank { "Web Playlist" }
            repository.importFromUrl(url, defaultNetwork = network)
                .onSuccess { count ->
                    val message = "Imported $count channels successfully! Go to TV"
                    _isImporting.value = false
                    _importSuccess.value = message
                    _events.emit(message)
                    onSuccess()
                }
                .onFailure { err ->
                    _isImporting.value = false
                    _importError.value = err.message ?: "Failed to import M3U URL"
                }
        }
    }

    fun importFromLocal(
        uri: Uri,
        onSuccess: () -> Unit
    ) {
        if (_isImporting.value) return
        viewModelScope.launch {
            _isImporting.value = true
            _importError.value = null

            repository.importFromUri(uri, defaultCategory = "Local Playlist")
                .onSuccess { count ->
                    _isImporting.value = false
                    _events.emit("Imported $count channels")
                    onSuccess()
                }
                .onFailure { err ->
                    _isImporting.value = false
                    _importError.value = err.message ?: "Failed to import local file"
                }
        }
    }

    fun testStream(
        testStreamData: TestStreamData,
        onSuccess: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isImporting.value = true

            repository.testLiveStream(testStreamData)
                .onSuccess { channelId ->
                    _isImporting.value = false
                    onSuccess(channelId) // Sends the saved ID back to the UI
                }
                .onFailure { err ->
                    _isImporting.value = false
                    _importError.value = err.message ?: "Failed to save test stream"
                }
        }
    }
}