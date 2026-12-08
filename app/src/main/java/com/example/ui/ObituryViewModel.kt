package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ContactNumberEntry
import com.example.data.FamilyMemberEntry
import com.example.data.NoticeCategory
import com.example.data.NoticeDraft
import com.example.data.NoticeLanguage
import com.example.data.NoticeRepository
import com.example.data.ObituryDatabase
import com.example.data.VenueLocation
import com.example.notice.NoticeTemplateEngine
import com.example.notice.PhotoStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AppScreen {
    data object Home : AppScreen
    data object PublicNotices : AppScreen
    data object SavedNotices : AppScreen
    data object AdminConsole : AppScreen
    data class QuickSignIn(val reason: String) : AppScreen
    data object PaymentDeposit : AppScreen
    data object NoticeForm : AppScreen
    data class MapPicker(val locationId: String) : AppScreen
    data object NoticePreview : AppScreen
}

class ObituryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: NoticeRepository = NoticeRepository(
        ObituryDatabase.getInstance(application).noticeDao()
    )

    val savedNotices: StateFlow<List<NoticeDraft>> = repository.allNotices.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Home)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _preferredLanguage = MutableStateFlow(NoticeLanguage.ENGLISH)
    val preferredLanguage: StateFlow<NoticeLanguage> = _preferredLanguage.asStateFlow()

    private val _currentDraft = MutableStateFlow(NoticeDraft.createBlank(NoticeCategory.OBITUARY))
    val currentDraft: StateFlow<NoticeDraft> = _currentDraft.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _publicBoardInitialCategory = MutableStateFlow<NoticeCategory?>(null)
    val publicBoardInitialCategory: StateFlow<NoticeCategory?> = _publicBoardInitialCategory.asStateFlow()

    private var returnScreenAfterMap: AppScreen = AppScreen.NoticeForm
    private var pendingCategoryAfterUnlock: NoticeCategory? = null
    private var returnToPublicAfterSignIn: Boolean = false

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setPreferredLanguage(language: NoticeLanguage) {
        _preferredLanguage.value = language
    }

    fun selectTab(isSavedTab: Boolean) {
        _currentScreen.value = if (isSavedTab) AppScreen.SavedNotices else AppScreen.Home
    }

    fun selectPublicTab(initialCategory: NoticeCategory? = null) {
        _publicBoardInitialCategory.value = initialCategory
        _currentScreen.value = AppScreen.PublicNotices
    }

    fun openAdminConsole() {
        _currentScreen.value = AppScreen.AdminConsole
    }

    fun openQuickSignIn(
        reason: String,
        targetCategory: NoticeCategory? = null,
        openPublicAfter: Boolean = false
    ) {
        if (targetCategory != null) pendingCategoryAfterUnlock = targetCategory
        returnToPublicAfterSignIn = openPublicAfter
        _currentScreen.value = AppScreen.QuickSignIn(reason)
    }

    fun openPaymentDeposit(targetCategory: NoticeCategory? = null) {
        if (targetCategory != null) pendingCategoryAfterUnlock = targetCategory
        _currentScreen.value = AppScreen.PaymentDeposit
    }

    fun onSignedInDetected(hasCreatorAccess: Boolean) {
        if (_currentScreen.value is AppScreen.QuickSignIn) {
            val pendingCat = pendingCategoryAfterUnlock
            when {
                returnToPublicAfterSignIn -> {
                    returnToPublicAfterSignIn = false
                    _currentScreen.value = AppScreen.PublicNotices
                }
                pendingCat != null && hasCreatorAccess -> {
                    pendingCategoryAfterUnlock = null
                    startNewNotice(pendingCat)
                }
                pendingCat != null && !hasCreatorAccess -> {
                    _currentScreen.value = AppScreen.PaymentDeposit
                }
                else -> {
                    _currentScreen.value = AppScreen.Home
                }
            }
        }
    }

    fun onPaymentUnlocked() {
        if (_currentScreen.value is AppScreen.PaymentDeposit) {
            val pendingCat = pendingCategoryAfterUnlock
            pendingCategoryAfterUnlock = null
            if (pendingCat != null) {
                startNewNotice(pendingCat)
            } else {
                _currentScreen.value = AppScreen.Home
            }
            _snackbarMessage.value = "₹100 payment verified! Your 5-month service is now active across all 6 categories."
        }
    }

    fun startNewNotice(category: NoticeCategory) {
        pendingCategoryAfterUnlock = null
        _currentDraft.value = NoticeDraft.createBlank(category, _preferredLanguage.value)
        _currentScreen.value = AppScreen.NoticeForm
    }

    fun openSavedNoticePreview(draft: NoticeDraft) {
        _currentDraft.value = draft
        _currentScreen.value = AppScreen.NoticePreview
    }

    fun editSavedNotice(draft: NoticeDraft) {
        _currentDraft.value = draft
        _currentScreen.value = AppScreen.NoticeForm
    }

    fun duplicateSavedNotice(draft: NoticeDraft) {
        viewModelScope.launch {
            val newId = repository.duplicateNotice(draft)
            val duplicated = repository.getNoticeById(newId)
            if (duplicated != null) {
                _currentDraft.value = duplicated
                _snackbarMessage.value = "Notice duplicated. You can now edit it."
                _currentScreen.value = AppScreen.NoticeForm
            }
        }
    }

    fun deleteSavedNotice(id: Long) {
        viewModelScope.launch {
            repository.deleteNotice(id)
            _snackbarMessage.value = "Saved notice deleted."
        }
    }

    fun updateDraft(transform: (NoticeDraft) -> NoticeDraft) {
        _currentDraft.value = transform(_currentDraft.value)
    }

    fun prefillCurrentDraftFrom(source: NoticeDraft) {
        _currentDraft.value = _currentDraft.value.prefillFrom(source)
        _snackbarMessage.value = "Details copied from \"${source.deceasedName.ifBlank { source.category.displayTitle }}\"."
    }

    fun attachPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                PhotoStorageHelper.copyPhotoToInternalStorage(getApplication(), uri)
            }
            if (saved != null) {
                _currentDraft.value = _currentDraft.value.copy(
                    photoPath = saved.filePath,
                    photoIsLandscape = saved.isLandscape
                )
                _snackbarMessage.value = "Photograph attached."
            } else {
                _snackbarMessage.value = "Could not load selected photograph."
            }
        }
    }

    fun applyCustomizedPhoto(saved: com.example.notice.SavedPhotoResult) {
        _currentDraft.value = _currentDraft.value.copy(
            photoPath = saved.filePath,
            photoIsLandscape = saved.isLandscape
        )
        _snackbarMessage.value = "Customized photograph applied."
    }

    fun removePhoto() {
        _currentDraft.value = _currentDraft.value.copy(photoPath = null, photoIsLandscape = false)
    }

    fun addFamilyMember() {
        updateDraft { draft ->
            draft.copy(familyMembers = draft.familyMembers + FamilyMemberEntry())
        }
    }

    fun updateFamilyMember(id: String, relationship: String, names: String) {
        updateDraft { draft ->
            draft.copy(
                familyMembers = draft.familyMembers.map {
                    if (it.id == id) it.copy(relationship = relationship, names = names) else it
                }
            )
        }
    }

    fun removeFamilyMember(id: String) {
        updateDraft { draft ->
            draft.copy(familyMembers = draft.familyMembers.filterNot { it.id == id })
        }
    }

    fun addContactNumber() {
        updateDraft { draft ->
            draft.copy(contacts = draft.contacts + ContactNumberEntry())
        }
    }

    fun updateContactNumber(id: String, person: String, phone: String) {
        updateDraft { draft ->
            draft.copy(
                contacts = draft.contacts.map {
                    if (it.id == id) it.copy(contactPerson = person, phoneNumber = phone) else it
                }
            )
        }
    }

    fun removeContactNumber(id: String) {
        updateDraft { draft ->
            draft.copy(contacts = draft.contacts.filterNot { it.id == id })
        }
    }

    fun addLocationSlot(roleLabel: String = "Additional Venue") {
        updateDraft { draft ->
            draft.copy(locations = draft.locations + VenueLocation(roleLabel = roleLabel))
        }
    }

    fun updateLocation(updated: VenueLocation) {
        updateDraft { draft ->
            draft.copy(
                locations = draft.locations.map { if (it.id == updated.id) updated else it }
            )
        }
    }

    fun removeLocation(id: String) {
        updateDraft { draft ->
            draft.copy(locations = draft.locations.filterNot { it.id == id })
        }
    }

    fun openLocationPicker(locationId: String) {
        returnScreenAfterMap = _currentScreen.value
        _currentScreen.value = AppScreen.MapPicker(locationId)
    }

    fun savePickedLocation(location: VenueLocation) {
        updateLocation(location)
        // Also convenience-fill corresponding ceremony text field if blank
        updateDraft { draft ->
            val roleLower = location.roleLabel.lowercase()
            val formattedVenue = listOf(location.venueName, location.completeAddress)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(", ")
            if (formattedVenue.isEmpty()) return@updateDraft draft
            when {
                (roleLower.contains("kriya") || roleLower.contains("ghat") || roleLower.contains("cremation") || roleLower.contains("shadmos") || roleLower.contains("ceremony")) &&
                    draft.ceremonyVenue.isBlank() -> draft.copy(ceremonyVenue = formattedVenue)
                roleLower.contains("assembly") && draft.assemblyAddress.isBlank() ->
                    draft.copy(assemblyAddress = formattedVenue)
                roleLower.contains("mourning") && draft.mourningVenue.isBlank() ->
                    draft.copy(mourningVenue = formattedVenue)
                else -> draft
            }
        }
        _currentScreen.value = returnScreenAfterMap
        _snackbarMessage.value = "Venue location saved with Google Maps link & QR code."
    }

    fun openNoticePreview() {
        _currentScreen.value = AppScreen.NoticePreview
    }

    fun openEditDetailsFromPreview() {
        _currentScreen.value = AppScreen.NoticeForm
    }

    fun applyManualTextEdits(
        topInvocation: String,
        heading: String,
        bodyText: String,
        familyText: String,
        contactsText: String,
        quoteText: String
    ) {
        _currentDraft.value = _currentDraft.value.copy(
            isCustomTextEdited = true,
            customTopInvocation = topInvocation,
            customHeading = heading,
            customBodyText = bodyText,
            customFamilyText = familyText,
            customContactsText = contactsText,
            customQuoteText = quoteText
        )
        _snackbarMessage.value = "Notice wording updated."
    }

    fun resetManualTextEdits() {
        _currentDraft.value = _currentDraft.value.copy(isCustomTextEdited = false)
        _snackbarMessage.value = "Restored template wording from form details."
    }

    fun getDraftPreparedForTextEditing(): NoticeDraft {
        return NoticeTemplateEngine.draftWithEditableTextPopulated(_currentDraft.value)
    }

    fun saveCurrentDraft(showConfirmation: Boolean = true) {
        viewModelScope.launch {
            val savedId = repository.saveNotice(_currentDraft.value)
            _currentDraft.value = _currentDraft.value.copy(id = savedId)
            if (showConfirmation) {
                _snackbarMessage.value = "Notice saved to My Saved Notices."
            }
        }
    }

    fun navigateBack() {
        when (_currentScreen.value) {
            is AppScreen.MapPicker -> _currentScreen.value = returnScreenAfterMap
            AppScreen.NoticePreview -> _currentScreen.value = AppScreen.NoticeForm
            AppScreen.NoticeForm -> _currentScreen.value = AppScreen.Home
            AppScreen.SavedNotices -> _currentScreen.value = AppScreen.Home
            AppScreen.PublicNotices -> _currentScreen.value = AppScreen.Home
            AppScreen.AdminConsole -> _currentScreen.value = AppScreen.Home
            is AppScreen.QuickSignIn -> {
                returnToPublicAfterSignIn = false
                pendingCategoryAfterUnlock = null
                _currentScreen.value = AppScreen.Home
            }
            AppScreen.PaymentDeposit -> {
                pendingCategoryAfterUnlock = null
                _currentScreen.value = AppScreen.Home
            }
            AppScreen.Home -> Unit
        }
    }
}
