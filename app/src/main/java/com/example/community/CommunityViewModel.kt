package com.example.community

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NoticeDraft
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CommunityViewModel(
    private val repository: CommunityRepository
) : ViewModel() {

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _postingCommentNoticeId = MutableStateFlow<String?>(null)
    val postingCommentNoticeId: StateFlow<String?> = _postingCommentNoticeId.asStateFlow()

    private val _statusFeedback = MutableStateFlow<String?>(null)
    val statusFeedback: StateFlow<String?> = _statusFeedback.asStateFlow()

    private val _commentsByNoticeId = MutableStateFlow<Map<String, List<NoticeComment>>>(emptyMap())
    val commentsByNoticeId: StateFlow<Map<String, List<NoticeComment>>> = _commentsByNoticeId.asStateFlow()

    private val commentListenerJobs = mutableMapOf<String, Job>()

    val appConfig: StateFlow<AppLiveConfig> = repository.observeAppConfig()
        .catch { e ->
            if (e is CancellationException) throw e
            emit(AppLiveConfig())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppLiveConfig()
        )

    val publicNotices: StateFlow<List<PublicNotice>> = repository.observePublicNotices()
        .catch { e ->
            if (e is CancellationException) throw e
            val msg = (e as? FirebaseFirestoreException)?.localizedMessage
                ?: e.localizedMessage
                ?: "Unable to load public notices right now."
            _statusFeedback.value = msg
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            publicNotices.collect { notices ->
                val allValidIds = notices.mapNotNull { it.documentId.takeIf(String::isNotBlank) }.toSet()
                // Clean up listeners for deleted notices
                val staleIds = commentListenerJobs.keys.filter { it !in allValidIds }
                staleIds.forEach { staleId ->
                    commentListenerJobs.remove(staleId)?.cancel()
                }
                if (staleIds.isNotEmpty()) {
                    _commentsByNoticeId.update { current -> current - staleIds.toSet() }
                }
                // Stream live comments for every visible/recent published notice
                notices.take(40).forEach { notice ->
                    if (notice.documentId.isNotBlank()) {
                        ensureObservingComments(notice.documentId)
                    }
                }
            }
        }
    }

    fun ensureObservingComments(noticeId: String) {
        if (noticeId.isBlank() || commentListenerJobs.containsKey(noticeId)) return
        val job = viewModelScope.launch {
            repository.observeComments(noticeId)
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
                .collect { comments ->
                    _commentsByNoticeId.update { current ->
                        current + (noticeId to comments)
                    }
                }
        }
        commentListenerJobs[noticeId] = job
    }

    fun clearFeedback() {
        _statusFeedback.value = null
    }

    fun addComment(
        noticeId: String,
        authorName: String,
        message: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        if (_postingCommentNoticeId.value != null) return
        ensureObservingComments(noticeId)
        viewModelScope.launch {
            _postingCommentNoticeId.value = noticeId
            val result = repository.addComment(noticeId, authorName, message)
            _postingCommentNoticeId.value = null
            if (result.isSuccess) {
                _statusFeedback.value = "Comment posted under notice."
                onComplete(true)
            } else {
                _statusFeedback.value = result.exceptionOrNull()?.localizedMessage
                    ?: "Could not post comment. Please try again."
                onComplete(false)
            }
        }
    }

    fun deleteComment(noticeId: String, commentId: String) {
        viewModelScope.launch {
            val result = repository.deleteComment(noticeId, commentId)
            _statusFeedback.value = if (result.isSuccess) {
                "Comment removed."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not remove comment."
            }
        }
    }

    fun publishNotice(
        draft: NoticeDraft,
        authorName: String,
        onResult: (Boolean, String) -> Unit
    ) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.publishNotice(draft, authorName)
            _busy.value = false
            if (result.isSuccess) {
                onResult(true, "Notice published in full to Live Public Daily Pages with comments open.")
            } else {
                onResult(
                    false,
                    result.exceptionOrNull()?.localizedMessage ?: "Failed to publish notice. Please try again."
                )
            }
        }
    }

    fun deleteNotice(noticeId: String) {
        viewModelScope.launch {
            val result = repository.deletePublicNotice(noticeId)
            _statusFeedback.value = if (result.isSuccess) {
                "Public notice removed."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not delete notice."
            }
        }
    }

    fun togglePinNotice(notice: PublicNotice) {
        viewModelScope.launch {
            val targetPinned = !notice.pinned
            val result = repository.setNoticePinned(notice.documentId, targetPinned)
            _statusFeedback.value = if (result.isSuccess) {
                if (targetPinned) "Notice pinned to the top of Live Public Daily Pages." else "Notice unpinned."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not update pin state."
            }
        }
    }

    fun editNotice(
        noticeId: String,
        heading: String,
        deceasedName: String,
        bodyText: String,
        cityOrArea: String,
        contactNumbers: String
    ) {
        viewModelScope.launch {
            val result = repository.updatePublicNotice(
                noticeId = noticeId,
                heading = heading,
                deceasedName = deceasedName,
                bodyText = bodyText,
                cityOrArea = cityOrArea,
                contactNumbers = contactNumbers
            )
            _statusFeedback.value = if (result.isSuccess) {
                "Published notice updated live for all users."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not update notice."
            }
        }
    }

    fun saveAdminConfig(config: AppLiveConfig) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.saveAppConfig(config)
            _busy.value = false
            _statusFeedback.value = if (result.isSuccess) {
                "Live app update & public alert published to all users."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not publish admin update."
            }
        }
    }
}
