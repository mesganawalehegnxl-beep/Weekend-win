package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WeekendWinRepository
import com.example.model.CommunityPost
import com.example.model.MatchPrediction
import com.example.model.PostComment
import com.example.model.PublicProfile
import com.example.model.UiState
import com.example.model.UpcomingMatch
import com.example.model.UsernameUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
  private val repository: WeekendWinRepository,
  private val currentUserId: String,
  private val initialDisplayName: String,
  private val initialEmail: String?,
  private val initialPhotoUrl: String?,
  private val initialLanguageCode: String,
) : ViewModel() {

  private val retryTrigger = MutableStateFlow(0)

  private fun <T> retryableUiState(
    tagLabel: String,
    sourceFactory: () -> Flow<T>,
  ): StateFlow<UiState<T>> =
    retryTrigger
      .flatMapLatest {
        sourceFactory()
          .map<T, UiState<T>> { UiState.Success(it) }
          .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing $tagLabel", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load $tagLabel"))
          }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val userProfile: StateFlow<UiState<PublicProfile?>> =
    retryableUiState("profile") { repository.observePublicProfile(currentUserId) }

  val predictions: StateFlow<UiState<List<MatchPrediction>>> =
    retryableUiState("predictions") { repository.observePredictions(currentUserId) }

  val leaderboard: StateFlow<UiState<List<PublicProfile>>> =
    retryableUiState("leaderboard") { repository.observeLeaderboard(currentUserId) }

  val posts: StateFlow<UiState<List<CommunityPost>>> =
    retryableUiState("posts") { repository.observePosts(currentUserId) }

  val likedPostIds: StateFlow<Set<String>> =
    retryTrigger
      .flatMapLatest {
        repository.observeLikedPostIds(currentUserId)
          .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing liked posts", firestoreError ?: error)
            emit(emptySet())
          }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptySet(),
      )

  private val _activeCommentPostId = MutableStateFlow<String?>(null)
  val activeCommentPostId: StateFlow<String?> = _activeCommentPostId.asStateFlow()

  val activeComments: StateFlow<UiState<List<PostComment>>> =
    combine(_activeCommentPostId, retryTrigger) { postId, _ -> postId }
      .flatMapLatest { postId ->
        if (postId.isNullOrBlank()) {
          flowOf<UiState<List<PostComment>>>(UiState.Success(emptyList()))
        } else {
          repository.observeComments(currentUserId, postId)
            .map<List<PostComment>, UiState<List<PostComment>>> { UiState.Success(it) }
            .catch { error ->
              val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
              if (firestoreError == null && error is CancellationException) throw error
              val rootError = firestoreError ?: error
              Log.w(TAG, "Error observing comments", rootError)
              emit(UiState.Error(rootError.message ?: "Failed to load comments"))
            }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Success(emptyList()),
      )

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val events: SharedFlow<String> = _events.asSharedFlow()

  init {
    bootstrapUser()
  }

  private fun bootstrapUser() {
    viewModelScope.launch {
      val result = repository.ensureUserInitialized(
        uid = currentUserId,
        displayName = initialDisplayName,
        email = initialEmail,
        photoUrl = initialPhotoUrl,
        preferredLanguage = initialLanguageCode,
      )
      if (result.isFailure) {
        Log.w(TAG, "User bootstrap warning: ${result.exceptionOrNull()?.message}")
      }
    }
  }

  fun retryAll() {
    bootstrapUser()
    retryTrigger.value += 1
  }

  fun openCommentsForPost(postId: String?) {
    _activeCommentPostId.value = postId
  }

  private fun currentAuthorMetadata(): Triple<String, String, String> {
    val profile = (userProfile.value as? UiState.Success)?.data
    val username = profile?.username?.takeIf { UsernameUtils.isValid(it) }
      ?: UsernameUtils.generateDefault(initialDisplayName, initialEmail, currentUserId)
    val authorName = profile?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
    val avatarUrl = profile?.avatarUrl ?: initialPhotoUrl.orEmpty()
    return Triple(username, authorName, avatarUrl)
  }

  fun submitPrediction(
    match: UpcomingMatch,
    leagueName: String,
    kickoffLabel: String,
    homeScore: Int,
    awayScore: Int,
    note: String,
    successMessage: String,
    onDone: () -> Unit,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.submitPrediction(
        match = match,
        leagueName = leagueName,
        kickoffLabel = kickoffLabel,
        homeScore = homeScore,
        awayScore = awayScore,
        note = note,
      )
      _isBusy.value = false
      result.fold(
        onSuccess = {
          _events.tryEmit(successMessage)
          onDone()
        },
        onFailure = { error ->
          _events.tryEmit(error.localizedMessage ?: "Failed to submit prediction")
        },
      )
    }
  }

  fun createPost(
    leagueId: String,
    title: String,
    content: String,
    matchTag: String,
    successMessage: String,
    onDone: () -> Unit,
  ) {
    val (authorUsername, authorName, avatarUrl) = currentAuthorMetadata()
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.createPost(
        authorUsername = authorUsername,
        authorName = authorName,
        authorAvatarUrl = avatarUrl,
        leagueId = leagueId,
        title = title,
        content = content,
        matchTag = matchTag,
      )
      _isBusy.value = false
      result.fold(
        onSuccess = {
          _events.tryEmit(successMessage)
          onDone()
        },
        onFailure = { error ->
          _events.tryEmit(error.localizedMessage ?: "Failed to publish post")
        },
      )
    }
  }

  fun editPost(
    postId: String,
    leagueId: String,
    title: String,
    content: String,
    matchTag: String,
    successMessage: String,
    onDone: () -> Unit,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.editPost(
        postId = postId,
        leagueId = leagueId,
        title = title,
        content = content,
        matchTag = matchTag,
      )
      _isBusy.value = false
      result.fold(
        onSuccess = {
          _events.tryEmit(successMessage)
          onDone()
        },
        onFailure = { error ->
          _events.tryEmit(error.localizedMessage ?: "Failed to update post")
        },
      )
    }
  }

  fun deletePost(postId: String, successMessage: String) {
    viewModelScope.launch {
      val result = repository.deletePost(postId)
      result.fold(
        onSuccess = { _events.tryEmit(successMessage) },
        onFailure = { error -> _events.tryEmit(error.localizedMessage ?: "Failed to delete post") },
      )
    }
  }

  fun togglePostLike(postId: String) {
    val currentlyLiked = likedPostIds.value.contains(postId)
    viewModelScope.launch {
      val result = repository.togglePostLike(postId, currentlyLiked)
      if (result.isFailure) {
        _events.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Failed to update like")
      }
    }
  }

  fun addComment(postId: String, text: String, onDone: () -> Unit) {
    val (authorUsername, authorName, avatarUrl) = currentAuthorMetadata()
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.addComment(
        postId = postId,
        authorUsername = authorUsername,
        authorName = authorName,
        authorAvatarUrl = avatarUrl,
        text = text,
      )
      _isBusy.value = false
      result.fold(
        onSuccess = { onDone() },
        onFailure = { error ->
          _events.tryEmit(error.localizedMessage ?: "Failed to post comment")
        },
      )
    }
  }

  fun deleteComment(postId: String, commentId: String) {
    viewModelScope.launch {
      val result = repository.deleteComment(postId, commentId)
      if (result.isFailure) {
        _events.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Failed to delete comment")
      }
    }
  }

  fun updateProfile(
    username: String,
    displayName: String,
    bio: String,
    favoriteClub: String,
    favoriteLeagueId: String,
    avatarUrl: String,
    successMessage: String,
    onDone: () -> Unit,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.updateProfile(
        username = username,
        displayName = displayName,
        bio = bio,
        favoriteClub = favoriteClub,
        favoriteLeagueId = favoriteLeagueId,
        avatarUrl = avatarUrl,
      )
      _isBusy.value = false
      result.fold(
        onSuccess = {
          _events.tryEmit(successMessage)
          onDone()
        },
        onFailure = { error ->
          _events.tryEmit(error.localizedMessage ?: "Failed to update profile")
        },
      )
    }
  }

  fun syncLanguagePreference(languageCode: String) {
    viewModelScope.launch {
      repository.updatePreferredLanguage(languageCode)
    }
  }

  private companion object {
    const val TAG = "DashboardVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
