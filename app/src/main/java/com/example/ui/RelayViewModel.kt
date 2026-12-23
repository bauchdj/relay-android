package com.example.ui

import android.app.Application
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.RelayDatabase
import com.example.data.db.ShareBatchWithDetails
import com.example.data.db.ShareGroupWithDestinations
import com.example.data.db.StepStatus
import com.example.data.media.MediaStager
import com.example.data.media.StagedMedia
import com.example.data.repository.DestinationSlot
import com.example.data.repository.RelayRepository
import com.example.share.IncomingSharePayload
import com.example.share.ShareIntentLauncher
import com.example.share.ShareLaunchResult
import com.example.share.ShareTargetApp
import com.example.share.ShareTargetDiscovery
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ComposeUiState(
    val draftMedia: List<StagedMedia> = emptyList(),
    val caption: String = "",
    val autoCopyCaption: Boolean = true,
    val selectedSlots: List<DestinationSlot> = emptyList(),
    val activeGroupId: Long? = null,
    val searchQuery: String = "",
    val discoveredApps: List<ShareTargetApp> = emptyList(),
    val isDiscoveringApps: Boolean = false,
    val isStaging: Boolean = false,
    val stagingCompleted: Int = 0,
    val stagingTotal: Int = 0,
    val isStartingQueue: Boolean = false
) {
    val canStartQueue: Boolean
        get() = draftMedia.isNotEmpty() && selectedSlots.isNotEmpty() && !isStaging && !isStartingQueue

    val filteredApps: List<ShareTargetApp>
        get() {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) return discoveredApps
            return discoveredApps.filter {
                it.appName.lowercase().contains(q) ||
                    it.activityLabel.lowercase().contains(q) ||
                    it.packageName.lowercase().contains(q)
            }
        }
}

sealed interface RelayUiEvent {
    data class ShowMessage(val message: String) : RelayUiEvent
    data class OpenQueue(val batchId: Long) : RelayUiEvent
    data object OpenShareTab : RelayUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class RelayViewModel(application: Application) : AndroidViewModel(application) {

    private val database = RelayDatabase.getInstance(application)
    private val mediaStager = MediaStager(application)
    private val repository = RelayRepository(
        groupDao = database.shareGroupDao(),
        batchDao = database.shareBatchDao(),
        mediaStager = mediaStager
    )
    private val discovery = ShareTargetDiscovery(application)

    private val _composeState = MutableStateFlow(ComposeUiState())
    val composeState: StateFlow<ComposeUiState> = _composeState.asStateFlow()

    val groups: StateFlow<List<ShareGroupWithDestinations>> = repository.groups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val batches: StateFlow<List<ShareBatchWithDetails>> = repository.batches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeBatchId = MutableStateFlow<Long?>(null)
    val activeBatchId: StateFlow<Long?> = _activeBatchId.asStateFlow()

    val activeBatch: StateFlow<ShareBatchWithDetails?> = _activeBatchId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.observeBatch(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _selectedStepId = MutableStateFlow<Long?>(null)
    val selectedStepId: StateFlow<Long?> = _selectedStepId.asStateFlow()

    private val _awaitingReturnStepId = MutableStateFlow<Long?>(null)
    val awaitingReturnStepId: StateFlow<Long?> = _awaitingReturnStepId.asStateFlow()

    private val _returnedFromExternalApp = MutableStateFlow(false)
    val returnedFromExternalApp: StateFlow<Boolean> = _returnedFromExternalApp.asStateFlow()

    private val _events = MutableSharedFlow<RelayUiEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<RelayUiEvent> = _events.asSharedFlow()

    init {
        refreshShareTargets()
    }

    fun refreshShareTargets() {
        viewModelScope.launch {
            _composeState.update { it.copy(isDiscoveringApps = true) }
            val apps = discovery.discoverShareTargets()
            _composeState.update {
                it.copy(
                    discoveredApps = apps,
                    isDiscoveringApps = false
                )
            }
        }
    }

    fun loadAppIcon(packageName: String, activityName: String): Drawable? {
        return discovery.loadAppIcon(packageName, activityName)
    }

    fun addPickedUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _composeState.update {
                it.copy(isStaging = true, stagingCompleted = 0, stagingTotal = uris.size)
            }
            val staged = repository.stageDraftUris(uris) { done, total ->
                _composeState.update {
                    it.copy(stagingCompleted = done, stagingTotal = total)
                }
            }
            _composeState.update { state ->
                state.copy(
                    draftMedia = state.draftMedia + staged,
                    isStaging = false,
                    stagingCompleted = 0,
                    stagingTotal = 0
                )
            }
            if (staged.size < uris.size) {
                emitMessage("Some selected items couldn't be read and were skipped.")
            } else if (staged.isNotEmpty()) {
                emitMessage("Added ${staged.size} ${if (staged.size == 1) "item" else "items"} to your batch.")
            }
        }
    }

    fun handleIncomingShare(payload: IncomingSharePayload) {
        viewModelScope.launch {
            _composeState.update {
                it.copy(
                    caption = if (payload.caption.isNotBlank()) payload.caption else it.caption,
                    isStaging = true,
                    stagingCompleted = 0,
                    stagingTotal = payload.uris.size
                )
            }
            val staged = repository.stageDraftUris(payload.uris) { done, total ->
                _composeState.update { it.copy(stagingCompleted = done, stagingTotal = total) }
            }
            _composeState.update { state ->
                state.copy(
                    draftMedia = staged.ifEmpty { state.draftMedia },
                    isStaging = false,
                    stagingCompleted = 0,
                    stagingTotal = 0
                )
            }
            if (staged.isNotEmpty()) {
                emitMessage("Received ${staged.size} ${if (staged.size == 1) "item" else "items"} — pick apps to start your queue.")
                _events.emit(RelayUiEvent.OpenShareTab)
            }
        }
    }

    fun removeDraftMedia(mediaId: String) {
        val removed = _composeState.value.draftMedia.firstOrNull { it.id == mediaId }
        _composeState.update { state ->
            state.copy(draftMedia = state.draftMedia.filterNot { it.id == mediaId })
        }
        if (removed != null && removed.localPath.contains("/draft/")) {
            viewModelScope.launch {
                mediaStager.deleteFileSafely(removed.localPath)
            }
        }
    }

    fun clearDraftMedia() {
        val old = _composeState.value.draftMedia
        _composeState.update { it.copy(draftMedia = emptyList()) }
        viewModelScope.launch {
            old.filter { it.localPath.contains("/draft/") }.forEach {
                mediaStager.deleteFileSafely(it.localPath)
            }
        }
    }

    fun moveDraftMedia(fromIndex: Int, toIndex: Int) {
        _composeState.update { state ->
            val list = state.draftMedia.toMutableList()
            if (fromIndex in list.indices && toIndex in list.indices && fromIndex != toIndex) {
                val item = list.removeAt(fromIndex)
                list.add(toIndex, item)
            }
            state.copy(draftMedia = list)
        }
    }

    fun updateCaption(caption: String) {
        _composeState.update { it.copy(caption = caption) }
    }

    fun setAutoCopyCaption(enabled: Boolean) {
        _composeState.update { it.copy(autoCopyCaption = enabled) }
    }

    fun copyCaptionNow(customText: String? = null) {
        val text = customText ?: _composeState.value.caption
        if (ShareIntentLauncher.copyCaptionToClipboard(getApplication(), text)) {
            emitMessage("Caption copied to clipboard")
        } else {
            emitMessage("Add a caption first to copy")
        }
    }

    fun updateSearchQuery(query: String) {
        _composeState.update { it.copy(searchQuery = query) }
    }

    fun toggleAppInQueue(app: ShareTargetApp) {
        _composeState.update { state ->
            val existing = state.selectedSlots.firstOrNull {
                it.packageName == app.packageName && it.activityName == app.activityName && it.label == app.displayTitle()
            }
            val updated = if (existing != null) {
                state.selectedSlots.filterNot { it.id == existing.id }
            } else {
                state.selectedSlots + DestinationSlot(
                    label = app.displayTitle(),
                    packageName = app.packageName,
                    activityName = app.activityName,
                    appName = app.appName
                )
            }
            state.copy(selectedSlots = updated, activeGroupId = null)
        }
    }

    fun addCustomSlot(app: ShareTargetApp, label: String) {
        val cleanLabel = label.trim().ifBlank { app.displayTitle() }
        _composeState.update { state ->
            state.copy(
                selectedSlots = state.selectedSlots + DestinationSlot(
                    label = cleanLabel,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    appName = app.appName
                ),
                activeGroupId = null
            )
        }
        emitMessage("Added \"$cleanLabel\" to queue")
    }

    fun removeSlot(slotId: String) {
        _composeState.update { state ->
            state.copy(
                selectedSlots = state.selectedSlots.filterNot { it.id == slotId },
                activeGroupId = null
            )
        }
    }

    fun moveSlot(fromIndex: Int, toIndex: Int) {
        _composeState.update { state ->
            val list = state.selectedSlots.toMutableList()
            if (fromIndex in list.indices && toIndex in list.indices && fromIndex != toIndex) {
                val item = list.removeAt(fromIndex)
                list.add(toIndex, item)
            }
            state.copy(selectedSlots = list, activeGroupId = null)
        }
    }

    fun applyGroupToComposer(groupWithDestinations: ShareGroupWithDestinations, navigateToShare: Boolean = false) {
        val slots = groupWithDestinations.orderedDestinations.map { dest ->
            DestinationSlot(
                label = dest.label,
                packageName = dest.packageName,
                activityName = dest.activityName,
                appName = dest.appName
            )
        }
        _composeState.update { state ->
            state.copy(
                selectedSlots = slots,
                activeGroupId = groupWithDestinations.group.id
            )
        }
        emitMessage("Loaded \"${groupWithDestinations.group.name}\" (${slots.size} targets)")
        if (navigateToShare) {
            viewModelScope.launch { _events.emit(RelayUiEvent.OpenShareTab) }
        }
    }

    fun clearSelectedSlots() {
        _composeState.update { it.copy(selectedSlots = emptyList(), activeGroupId = null) }
    }

    fun startQueue() {
        val state = _composeState.value
        if (!state.canStartQueue) return

        viewModelScope.launch {
            _composeState.update { it.copy(isStartingQueue = true) }
            val (batchId, promotedMedia) = repository.createBatchAndQueue(
                draftMedia = state.draftMedia,
                caption = state.caption,
                slots = state.selectedSlots
            )

            if (state.autoCopyCaption && state.caption.isNotBlank()) {
                ShareIntentLauncher.copyCaptionToClipboard(getApplication(), state.caption)
            }

            _composeState.update {
                it.copy(
                    draftMedia = promotedMedia,
                    isStartingQueue = false
                )
            }
            _activeBatchId.value = batchId
            _selectedStepId.value = null
            _awaitingReturnStepId.value = null
            _returnedFromExternalApp.value = false
            _events.emit(RelayUiEvent.OpenQueue(batchId))
        }
    }

    fun resetComposerForNewBatch() {
        _composeState.update {
            it.copy(
                draftMedia = emptyList(),
                caption = "",
                selectedSlots = emptyList(),
                activeGroupId = null
            )
        }
    }

    fun openExistingBatchQueue(batch: ShareBatchWithDetails) {
        val hasValidMedia = batch.orderedMedia.any { java.io.File(it.localPath).exists() }
        if (!hasValidMedia) {
            emitMessage("Some cached media files were removed from storage.")
            return
        }
        _activeBatchId.value = batch.batch.id
        _selectedStepId.value = batch.orderedSteps.firstOrNull { it.status == StepStatus.PENDING }?.id
            ?: batch.orderedSteps.firstOrNull()?.id
        _awaitingReturnStepId.value = null
        _returnedFromExternalApp.value = false
        viewModelScope.launch {
            _events.emit(RelayUiEvent.OpenQueue(batch.batch.id))
        }
    }

    fun loadBatchIntoComposer(batch: ShareBatchWithDetails) {
        val validMedia = batch.orderedMedia.mapNotNull { item ->
            val file = java.io.File(item.localPath)
            if (file.exists() && file.length() > 0L) {
                StagedMedia(
                    localPath = item.localPath,
                    displayName = item.displayName,
                    mimeType = item.mimeType,
                    sizeBytes = item.sizeBytes
                )
            } else null
        }
        if (validMedia.isEmpty()) {
            emitMessage("Cached media files for this batch are no longer available.")
            return
        }
        val slots = batch.orderedSteps.map { step ->
            DestinationSlot(
                label = step.label,
                packageName = step.packageName,
                activityName = step.activityName,
                appName = step.appName
            )
        }
        _composeState.update { state ->
            state.copy(
                draftMedia = validMedia,
                caption = batch.batch.caption,
                selectedSlots = slots,
                activeGroupId = null
            )
        }
        emitMessage("Loaded batch (${validMedia.size} items) into Share")
        viewModelScope.launch { _events.emit(RelayUiEvent.OpenShareTab) }
    }

    fun selectQueueStep(stepId: Long) {
        _selectedStepId.value = stepId
        _returnedFromExternalApp.value = false
    }

    fun onHostResumed() {
        if (_awaitingReturnStepId.value != null) {
            _returnedFromExternalApp.value = true
        }
    }

    fun launchQueueStep(stepId: Long, useSystemChooser: Boolean = false) {
        val details = activeBatch.value ?: return
        val step = details.orderedSteps.firstOrNull { it.id == stepId } ?: return

        if (_composeState.value.autoCopyCaption && details.batch.caption.isNotBlank()) {
            ShareIntentLauncher.copyCaptionToClipboard(getApplication(), details.batch.caption)
        }

        _selectedStepId.value = step.id
        _awaitingReturnStepId.value = step.id
        _returnedFromExternalApp.value = false

        val result = if (useSystemChooser) {
            ShareIntentLauncher.launchSystemChooser(
                context = getApplication(),
                mediaStager = mediaStager,
                mediaItems = details.orderedMedia,
                caption = details.batch.caption,
                chooserTitle = "Share to ${step.label}"
            )
        } else {
            ShareIntentLauncher.launchTargetShare(
                context = getApplication(),
                mediaStager = mediaStager,
                mediaItems = details.orderedMedia,
                caption = details.batch.caption,
                targetPackage = step.packageName,
                targetActivity = step.activityName,
                chooserTitle = "Share to ${step.label}"
            )
        }

        when (result) {
            ShareLaunchResult.LaunchedTarget -> {
                if (details.batch.caption.isNotBlank() && _composeState.value.autoCopyCaption) {
                    emitMessage("Caption copied — ready to paste in ${step.label}")
                }
            }
            ShareLaunchResult.OpenedChooserFallback -> {
                if (!useSystemChooser) {
                    emitMessage("App unavailable — opening system Share Sheet instead.")
                }
            }
            is ShareLaunchResult.Failed -> {
                _awaitingReturnStepId.value = null
                emitMessage(result.message)
            }
        }
    }

    fun markCurrentStepAndAdvance(stepId: Long, newStatus: String) {
        val details = activeBatch.value ?: return
        val batchId = details.batch.id
        viewModelScope.launch {
            repository.markStepStatus(batchId, stepId, newStatus)
            val ordered = details.orderedSteps
            val currentIdx = ordered.indexOfFirst { it.id == stepId }
            val nextPending = ordered
                .drop((currentIdx + 1).coerceAtLeast(0))
                .firstOrNull { it.id != stepId && it.status == StepStatus.PENDING }
                ?: ordered.firstOrNull { it.id != stepId && it.status == StepStatus.PENDING }

            _selectedStepId.value = nextPending?.id
            _awaitingReturnStepId.value = null
            _returnedFromExternalApp.value = false
        }
    }

    fun resendRemainingSteps() {
        val batchId = _activeBatchId.value ?: return
        viewModelScope.launch {
            repository.resetUnsentSteps(batchId)
            val updated = repository.getBatch(batchId)
            _selectedStepId.value = updated?.orderedSteps?.firstOrNull { it.status == StepStatus.PENDING }?.id
            _awaitingReturnStepId.value = null
            _returnedFromExternalApp.value = false
        }
    }

    fun restartEntireQueue() {
        val batchId = _activeBatchId.value ?: return
        viewModelScope.launch {
            repository.resetAllSteps(batchId)
            val updated = repository.getBatch(batchId)
            _selectedStepId.value = updated?.orderedSteps?.firstOrNull()?.id
            _awaitingReturnStepId.value = null
            _returnedFromExternalApp.value = false
        }
    }

    fun closeActiveQueue() {
        _awaitingReturnStepId.value = null
        _returnedFromExternalApp.value = false
    }

    // Group CRUD
    fun saveGroup(
        existingId: Long,
        name: String,
        colorKey: String,
        iconKey: String,
        slots: List<DestinationSlot>
    ) {
        viewModelScope.launch {
            repository.saveGroup(existingId, name, colorKey, iconKey, slots)
            emitMessage(if (existingId == 0L) "Group \"$name\" saved" else "Group \"$name\" updated")
        }
    }

    fun duplicateGroup(group: ShareGroupWithDestinations) {
        viewModelScope.launch {
            repository.duplicateGroup(group)
            emitMessage("Duplicated \"${group.group.name}\"")
        }
    }

    fun deleteGroup(group: ShareGroupWithDestinations) {
        viewModelScope.launch {
            repository.deleteGroup(group.group.id)
            if (_composeState.value.activeGroupId == group.group.id) {
                _composeState.update { it.copy(activeGroupId = null) }
            }
            emitMessage("Deleted \"${group.group.name}\"")
        }
    }

    // History CRUD
    fun deleteBatch(batchId: Long) {
        viewModelScope.launch {
            repository.deleteBatch(batchId)
            if (_activeBatchId.value == batchId) {
                _activeBatchId.value = null
            }
            emitMessage("Batch removed & storage freed")
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllBatches()
            _activeBatchId.value = null
            emitMessage("Cleared all saved batches")
        }
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch {
            _events.emit(RelayUiEvent.ShowMessage(message))
        }
    }
}

fun ShareTargetApp.displayTitle(): String {
    return if (activityLabel.isNotBlank() && !activityLabel.equals(appName, ignoreCase = true)) {
        "$appName • $activityLabel"
    } else {
        appName
    }
}
