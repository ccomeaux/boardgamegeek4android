package com.boardgamegeek.ui.viewmodel

import android.app.Application
import androidx.lifecycle.*
import androidx.palette.graphics.Palette
import com.boardgamegeek.extensions.getIconColor
import com.boardgamegeek.extensions.isOlderThan
import com.boardgamegeek.livedata.Event
import com.boardgamegeek.livedata.EventLiveData
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionStatus
import com.boardgamegeek.model.PrivateInfo
import com.boardgamegeek.provider.BggContract
import com.boardgamegeek.repository.GameCollectionRepository
import com.boardgamegeek.util.RemoteConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlin.time.Duration.Companion.minutes

@HiltViewModel
class GameCollectionItemViewModel @Inject constructor(
    application: Application,
    private val gameCollectionRepository: GameCollectionRepository,
) : AndroidViewModel(application) {
    private val isItemRefreshing = AtomicBoolean(false)
    private val isImageRefreshing = AtomicBoolean(false)
    private val forceRefresh = AtomicBoolean(false)
    private val refreshMinutes = RemoteConfig.getInt(RemoteConfig.KEY_REFRESH_GAME_COLLECTION_MINUTES)

    private val _internalId = MutableLiveData<Long>()

    private val _isEditMode = MutableLiveData<Boolean>()
    val isEditMode: LiveData<Boolean>
        get() = _isEditMode.distinctUntilChanged()

    private val _isEdited = MutableLiveData<Boolean>()
    val isEdited: LiveData<Boolean>
        get() = _isEdited.distinctUntilChanged()

    private val _isItemRefreshing = MutableLiveData<Boolean>()
    private val _isImageRefreshing = MutableLiveData<Boolean>()
    val isRefreshing = MediatorLiveData<Boolean>()

    private val _error = EventLiveData()
    val error: LiveData<Event<String>>
        get() = _error

    init {
        _isEditMode.value = false
        _isEdited.value = false
        isRefreshing.addSource(_isItemRefreshing) { isRefreshing.value = (it || _isImageRefreshing.value ?: false) }
        isRefreshing.addSource(_isImageRefreshing) { isRefreshing.value = (it || _isItemRefreshing.value ?: false) }
    }

    fun setInternalId(id: Long) {
        if (_internalId.value != id) _internalId.value = id
    }

    fun enableEditMode() {
        _isEditMode.value = true
    }

    fun doneEditing() {
        _isEditMode.value = false
        attemptUpload()
    }

    val item: LiveData<CollectionItem?> = _internalId.switchMap { internalId ->
        liveData {
            val flow = gameCollectionRepository.loadCollectionItemFlow(internalId)
            emitSource(
                flow.distinctUntilChanged()
                .onEach {
                    if (latestValue == null) attemptUpload()
                    attemptRefresh(it)
                    refreshImage()
                }
                .asLiveData()
            )
        }
    }

    fun refresh() {
        if (_isEditMode.value == false) {
            forceRefresh.set(true)
            attemptRefresh(item.value)
        }
    }

    private fun attemptRefresh(collectionItem: CollectionItem?) {
        viewModelScope.launch {
            collectionItem?.let {
                if (forceRefresh.get() || it.syncTimestamp.isOlderThan(refreshMinutes.minutes)) {
                    if (isItemRefreshing.compareAndSet(false, true)) {
                        try {
                            _isItemRefreshing.value = true
                            gameCollectionRepository.refreshCollectionItem(it.gameId, it.collectionId, it.subtype)?.let { errorMessage ->
                                _error.setMessage(errorMessage)
                            }
                        } catch (e: Exception) {
                            _error.setMessage(e)
                        } finally {
                            isItemRefreshing.set(false)
                            _isItemRefreshing.value = false
                        }
                        forceRefresh.set(false)
                    }
                }
            }
        }
    }

    private fun refreshImage() {
        viewModelScope.launch {
            item.value?.let {
                if (it.doesHeroImageNeedUpdating()) {
                    if (isImageRefreshing.compareAndSet(false, true)) {
                        try {
                            _isImageRefreshing.value = true
                            gameCollectionRepository.refreshHeroImage(it)
                        } finally {
                            isImageRefreshing.set(false)
                            _isImageRefreshing.value = false
                        }
                    }
                }
            }
        }
    }

    val acquiredFrom = liveData {
        emit(gameCollectionRepository.loadAcquiredFrom())
    }

    val inventoryLocation = liveData {
        emit(gameCollectionRepository.loadInventoryLocation())
    }

    private val _iconColor = MutableLiveData<Int>()
    val iconColor: LiveData<Int>
        get() = _iconColor

    fun updateGameColors(palette: Palette?) {
        palette?.let { _iconColor.value = it.getIconColor() }
    }

    fun updatePrivateInfo(info: PrivateInfo) {
        val itemModified = item.value?.let {
            info.priceCurrency != it.pricePaidCurrency ||
                    info.pricePaid != it.pricePaid ||
                    info.currentValueCurrency != it.currentValueCurrency ||
                    info.currentValue != it.currentValue ||
                    info.quantity != it.quantity ||
                    info.acquisitionDate != it.acquisitionDate ||
                    info.acquiredFrom != it.acquiredFrom ||
                    info.inventoryLocation != it.inventoryLocation
        } ?: false
        if (itemModified) {
            _isEdited.value = true
            viewModelScope.launch {
                gameCollectionRepository.updatePrivateInfo(
                    getInternalId(),
                    info.priceCurrency,
                    info.pricePaid,
                    info.currentValueCurrency,
                    info.currentValue,
                    info.quantity,
                    info.acquisitionDate,
                    info.acquiredFrom,
                    info.inventoryLocation
                )
            }
        }
    }

    fun toggleStatus(status: CollectionStatus) {
        viewModelScope.launch {
            item.value?.let { originalItem ->
                _isEdited.value = true
                val statuses = originalItem.statuses.copy()
                if (!statuses.first.remove(status))
                    statuses.first.add(status)
                gameCollectionRepository.updateStatus(
                    originalItem.internalId,
                    statuses.first,
                    statuses.second,
                )
            }
        }
    }

    fun updateWishlistPriority(priority: Int) {
        viewModelScope.launch {
            item.value?.let { originalItem ->
                _isEdited.value = true
                gameCollectionRepository.updateStatus(
                    originalItem.internalId,
                    originalItem.statuses.first,
                    priority,
                )
            }
        }
    }

    fun updateRating(rating: Double) {
        val currentRating = item.value?.rating ?: 0.0
        if (rating != currentRating) {
            _isEdited.value = true
            viewModelScope.launch {
                gameCollectionRepository.updateRating(getInternalId(), rating)
            }
        }
    }

    fun updateComment(text: String) {
        updateText(text, item.value?.comment) { gameCollectionRepository.updateComment(getInternalId(), it) }
    }

    fun updatePrivateComment(text: String) {
        updateText(text, item.value?.privateComment) { gameCollectionRepository.updatePrivateComment(getInternalId(), it) }
    }

    fun updateWishlistComment(text: String) {
        updateText(text, item.value?.wishListComment) { gameCollectionRepository.updateWishlistComment(getInternalId(), it) }
    }

    fun updateCondition(text: String) {
        updateText(text, item.value?.conditionText) { gameCollectionRepository.updateCondition(getInternalId(), it) }
    }

    fun updateHasParts(text: String) {
        updateText(text, item.value?.hasPartsList) { gameCollectionRepository.updateHasParts(getInternalId(), it) }
    }

    fun updateWantParts(text: String) {
        updateText(text, item.value?.wantPartsList) { gameCollectionRepository.updateWantParts(getInternalId(), it) }
    }

    private fun updateText(text: String, originalText: String?, update: suspend (String) -> Unit) {
        if (text != originalText) {
            _isEdited.value = true
            viewModelScope.launch {
                update(text)
            }
        }
    }

    fun delete() {
        _isEdited.value = false
        viewModelScope.launch {
            // TODO send a notification message
            if (gameCollectionRepository.markAsDeleted(getInternalId()) > 0) {
                item.value?.gameId?.let { gameCollectionRepository.enqueueUploadRequest(it) }
            }
        }
    }

    fun update() {
        _isEditMode.value = false
        attemptUpload()
    }

    private fun attemptUpload() {
        item.value?.let {
            if (it.isDirty && _isEditMode.value == false && _isEdited.value == true) {
                gameCollectionRepository.enqueueUploadRequest(it.gameId)
                _isEdited.value = false
            }
        }
    }

    fun reset() {
        _isEditMode.value = false
        _isEdited.value = false
        viewModelScope.launch {
            // TODO send a notification message
            gameCollectionRepository.resetTimestamps(getInternalId())
            refresh()
        }
    }

    private fun getInternalId() = _internalId.value ?: BggContract.INVALID_ID.toLong()
}
