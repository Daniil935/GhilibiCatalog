package com.practicum.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.practicum.myapplication.domain.model.UserProfile
import com.practicum.myapplication.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

 data class ProfileDraft(
    val fullName: String = "",
    val avatarUri: String = "",
    val portfolioUrl: String = "",
    val favoriteFilm: String = "",
    val favoriteDirector: String = ""
)

data class PortfolioDownloadState(
    val isDownloading: Boolean = false,
    val downloadedUri: String? = null,
    val error: String? = null
)

class ProfileViewModel(
    private val repository: ProfileRepository
) : ViewModel() {

    val profile = repository.profile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserProfile()
    )

    private val _draft = MutableStateFlow(ProfileDraft())
    val draft: StateFlow<ProfileDraft> = _draft.asStateFlow()

    private val _draftReady = MutableStateFlow(false)
    val draftReady: StateFlow<Boolean> = _draftReady.asStateFlow()

    private val _downloadState = MutableStateFlow(PortfolioDownloadState())
    val downloadState: StateFlow<PortfolioDownloadState> = _downloadState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = repository.profile.first()
            _draft.value = ProfileDraft(
                fullName = saved.fullName,
                avatarUri = saved.avatarUri,
                portfolioUrl = saved.portfolioUrl,
                favoriteFilm = saved.favoriteFilm,
                favoriteDirector = saved.favoriteDirector
            )
            _draftReady.value = true
        }
    }

    fun updateFullName(value: String) { _draft.value = _draft.value.copy(fullName = value) }
    fun updateAvatarUri(value: String) { _draft.value = _draft.value.copy(avatarUri = value) }
    fun updatePortfolioUrl(value: String) { _draft.value = _draft.value.copy(portfolioUrl = value) }
    fun updateFavoriteFilm(value: String) { _draft.value = _draft.value.copy(favoriteFilm = value) }
    fun updateFavoriteDirector(value: String) { _draft.value = _draft.value.copy(favoriteDirector = value) }

    fun saveDraft(onSaved: () -> Unit) {
        val current = _draft.value
        viewModelScope.launch {
            repository.saveProfile(
                UserProfile(
                    fullName = current.fullName.trim(),
                    avatarUri = current.avatarUri,
                    portfolioUrl = current.portfolioUrl.trim(),
                    favoriteFilm = current.favoriteFilm.trim(),
                    favoriteDirector = current.favoriteDirector.trim()
                )
            )
            onSaved()
        }
    }

    fun downloadPortfolio() {
        val url = profile.value.portfolioUrl
        viewModelScope.launch {
            _downloadState.value = PortfolioDownloadState(isDownloading = true)
            try {
                val uri = repository.downloadPortfolio(url)
                _downloadState.value = PortfolioDownloadState(downloadedUri = uri)
            } catch (error: Exception) {
                _downloadState.value = PortfolioDownloadState(
                    error = error.message ?: "Не удалось скачать портфолио."
                )
            }
        }
    }

    fun showDownloadError(message: String) {
        _downloadState.value = PortfolioDownloadState(error = message)
    }

    fun clearDownloadState() {
        _downloadState.value = PortfolioDownloadState()
    }
}
