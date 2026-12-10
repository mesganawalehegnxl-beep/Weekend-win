package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.CommunityPost
import com.example.model.PostComment
import com.example.model.PublicProfile
import com.example.model.SampleFootballData
import com.example.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.MemberProfileBottomSheet
import com.example.ui.components.PredictorAvatar
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralError
import com.example.ui.theme.FloodlightSlate
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.NightTurf
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurfSurfaceHigh

@Composable
fun CommunityScreen(
  language: AppLanguage,
  currentUserId: String,
  selectedLeagueFilter: String,
  onSelectLeagueFilter: (String) -> Unit,
  postsState: UiState<List<CommunityPost>>,
  leaderboardState: UiState<List<PublicProfile>>,
  likedPostIds: Set<String>,
  activeCommentPostId: String?,
  commentsState: UiState<List<PostComment>>,
  isBusy: Boolean,
  onCreatePost: (leagueId: String, title: String, content: String, matchTag: String, onDone: () -> Unit) -> Unit,
  onEditPost: (postId: String, leagueId: String, title: String, content: String, matchTag: String, onDone: () -> Unit) -> Unit,
  onToggleLike: (String) -> Unit,
  onDeletePost: (String) -> Unit,
  onOpenComments: (String?) -> Unit,
  onAddComment: (postId: String, text: String, onDone: () -> Unit) -> Unit,
  onDeleteComment: (postId: String, commentId: String) -> Unit,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var showCreateDialog by remember { mutableStateOf(false) }
  var postToEdit by remember { mutableStateOf<CommunityPost?>(null) }
  var postIdToDelete by remember { mutableStateOf<String?>(null) }
  var selectedMemberProfile by remember { mutableStateOf<PublicProfile?>(null) }

  val profilesById = remember(leaderboardState) {
    val list = (leaderboardState as? UiState.Success)?.data ?: emptyList()
    list.associateBy { it.userId }
  }

  val openAuthorProfile: (userId: String, username: String, displayName: String, avatarUrl: String) -> Unit =
    { uid, username, displayName, avatarUrl ->
      selectedMemberProfile = profilesById[uid] ?: PublicProfile(
        userId = uid,
        username = username,
        displayName = displayName,
        avatarUrl = avatarUrl,
      )
    }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(PitchBlack),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 720.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.communityTitle,
              style = MaterialTheme.typography.headlineMedium,
              color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = strings.communitySubtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
          Button(
            onClick = { showCreateDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = OnNeonGreen),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("create_post_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.createPost, style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      // League Topic Filter Row
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = selectedLeagueFilter == "all",
              onClick = { onSelectLeagueFilter("all") },
              label = { Text(strings.allLeagues) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = NeonGreen,
                selectedLabelColor = OnNeonGreen,
                containerColor = FloodlightSlate,
                labelColor = TextSecondary,
              ),
            )
          }
          item {
            FilterChip(
              selected = selectedLeagueFilter == "general",
              onClick = { onSelectLeagueFilter("general") },
              label = { Text(strings.generalTopic) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = NeonGreen,
                selectedLabelColor = OnNeonGreen,
                containerColor = FloodlightSlate,
                labelColor = TextSecondary,
              ),
            )
          }
          items(SampleFootballData.leagues, key = { it.id }) { league ->
            FilterChip(
              selected = selectedLeagueFilter == league.id,
              onClick = { onSelectLeagueFilter(league.id) },
              label = { Text(league.displayName(language)) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = NeonGreen,
                selectedLabelColor = OnNeonGreen,
                containerColor = FloodlightSlate,
                labelColor = TextSecondary,
              ),
            )
          }
        }
      }

      when (postsState) {
        UiState.Loading -> {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(color = NeonGreen)
            }
          }
        }
        is UiState.Error -> {
          item {
            ErrorStateCard(
              message = postsState.message,
              retryLabel = strings.retry,
              onRetry = onRetry,
            )
          }
        }
        is UiState.Success -> {
          val filtered = if (selectedLeagueFilter == "all") {
            postsState.data
          } else {
            postsState.data.filter { it.leagueId == selectedLeagueFilter }
          }

          if (filtered.isEmpty()) {
            item {
              EmptyStateCard(
                message = strings.noPostsYet,
                icon = Icons.Filled.Forum,
              )
            }
          } else {
            items(filtered, key = { it.id }) { post ->
              CommunityPostCard(
                post = post,
                language = language,
                isLiked = likedPostIds.contains(post.id),
                isAuthor = post.authorId == currentUserId,
                onAuthorClick = {
                  openAuthorProfile(
                    post.authorId,
                    post.authorUsername,
                    post.authorName,
                    post.authorAvatarUrl,
                  )
                },
                onToggleLike = { onToggleLike(post.id) },
                onOpenComments = { onOpenComments(post.id) },
                onEdit = { postToEdit = post },
                onDelete = { postIdToDelete = post.id },
              )
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { showCreateDialog = true },
      containerColor = NeonGreen,
      contentColor = OnNeonGreen,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(18.dp)
        .testTag("community_fab_new_post"),
    ) {
      Icon(Icons.Filled.Add, contentDescription = strings.createPost)
    }
  }

  if (showCreateDialog) {
    PostEditorDialog(
      language = language,
      dialogTitle = strings.newPostTitle,
      confirmLabel = strings.publishPost,
      initialLeagueId = if (selectedLeagueFilter == "all") "general" else selectedLeagueFilter,
      initialTitle = "",
      initialContent = "",
      initialMatchTag = "",
      isBusy = isBusy,
      onDismiss = { showCreateDialog = false },
      onConfirm = { leagueId, title, content, matchTag ->
        onCreatePost(leagueId, title, content, matchTag) {
          showCreateDialog = false
        }
      },
    )
  }

  val editingPost = postToEdit
  if (editingPost != null) {
    PostEditorDialog(
      language = language,
      dialogTitle = strings.editPost,
      confirmLabel = strings.updatePost,
      initialLeagueId = editingPost.leagueId,
      initialTitle = editingPost.title,
      initialContent = editingPost.content,
      initialMatchTag = editingPost.matchTag,
      isBusy = isBusy,
      onDismiss = { postToEdit = null },
      onConfirm = { leagueId, title, content, matchTag ->
        onEditPost(editingPost.id, leagueId, title, content, matchTag) {
          postToEdit = null
        }
      },
    )
  }

  val deletingId = postIdToDelete
  if (deletingId != null) {
    AlertDialog(
      onDismissRequest = { postIdToDelete = null },
      containerColor = NightTurf,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = { Text(strings.deletePostConfirmTitle) },
      text = { Text(strings.deletePostConfirmBody) },
      confirmButton = {
        Button(
          onClick = {
            onDeletePost(deletingId)
            postIdToDelete = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = CoralError, contentColor = TextPrimary),
          modifier = Modifier.testTag("confirm_delete_post_button"),
        ) {
          Text(strings.delete)
        }
      },
      dismissButton = {
        TextButton(onClick = { postIdToDelete = null }) {
          Text(strings.cancel, color = TextSecondary)
        }
      },
    )
  }

  if (activeCommentPostId != null) {
    val activePost = (postsState as? UiState.Success)?.data?.firstOrNull { it.id == activeCommentPostId }
    CommentsBottomSheet(
      post = activePost,
      currentUserId = currentUserId,
      commentsState = commentsState,
      isBusy = isBusy,
      onDismiss = { onOpenComments(null) },
      onAuthorClick = openAuthorProfile,
      onRetry = onRetry,
      onSendComment = { text, clearInput ->
        onAddComment(activeCommentPostId, text, clearInput)
      },
      onDeleteComment = { commentId ->
        onDeleteComment(activeCommentPostId, commentId)
      },
    )
  }

  val memberProfile = selectedMemberProfile
  if (memberProfile != null) {
    MemberProfileBottomSheet(
      profile = memberProfile,
      language = language,
      onDismiss = { selectedMemberProfile = null },
    )
  }
}

@Composable
private fun CommunityPostCard(
  post: CommunityPost,
  language: AppLanguage,
  isLiked: Boolean,
  isAuthor: Boolean,
  onAuthorClick: () -> Unit,
  onToggleLike: () -> Unit,
  onOpenComments: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val leagueLabel = SampleFootballData.leagueById(post.leagueId)?.displayName(language)
    ?: if (post.leagueId == "general") strings.generalTopic else post.leagueId

  Card(
    colors = CardDefaults.cardColors(containerColor = FloodlightSlate),
    border = BorderStroke(1.dp, BorderSubtle),
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("community_post_card_${post.id}"),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onAuthorClick)
            .padding(vertical = 2.dp),
        ) {
          PredictorAvatar(
            avatarUrl = post.authorAvatarUrl,
            displayName = post.authorName,
            size = 40.dp,
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = post.authorName,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
              )
              if (post.authorUsername.isNotBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "@${post.authorUsername}",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                )
              }
            }
            Text(
              text = leagueLabel,
              style = MaterialTheme.typography.labelSmall,
              color = NeonGreen,
            )
          }
        }
        if (isAuthor) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onEdit,
              modifier = Modifier.testTag("edit_post_${post.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = strings.editPost,
                tint = NeonGreen,
              )
            }
            IconButton(
              onClick = onDelete,
              modifier = Modifier.testTag("delete_post_${post.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = strings.delete,
                tint = CoralError,
              )
            }
          }
        }
      }

      if (post.matchTag.isNotBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
          color = NeonGreenContainer,
          shape = RoundedCornerShape(50),
          border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.35f)),
        ) {
          Text(
            text = post.matchTag,
            style = MaterialTheme.typography.labelSmall,
            color = NeonGreen,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = post.title,
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = post.content,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )

      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider(color = BorderSubtle)
      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(
          onClick = onToggleLike,
          modifier = Modifier.testTag("like_post_${post.id}"),
        ) {
          Icon(
            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = "Like",
            tint = if (isLiked) NeonGreen else TextSecondary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = post.likesCount.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = if (isLiked) NeonGreen else TextSecondary,
          )
        }

        TextButton(
          onClick = onOpenComments,
          modifier = Modifier.testTag("comment_post_${post.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.ChatBubbleOutline,
            contentDescription = strings.commentsTitle,
            tint = TextSecondary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "${post.commentsCount} ${strings.commentsTitle}",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary,
          )
        }
      }
    }
  }
}

@Composable
private fun PostEditorDialog(
  language: AppLanguage,
  dialogTitle: String,
  confirmLabel: String,
  initialLeagueId: String,
  initialTitle: String,
  initialContent: String,
  initialMatchTag: String,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (leagueId: String, title: String, content: String, matchTag: String) -> Unit,
) {
  val strings = LocalAppStrings.current
  var selectedLeague by remember(initialLeagueId) { mutableStateOf(initialLeagueId) }
  var title by remember(initialTitle) { mutableStateOf(initialTitle) }
  var content by remember(initialContent) { mutableStateOf(initialContent) }
  var matchTag by remember(initialMatchTag) { mutableStateOf(initialMatchTag) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = NightTurf,
    titleContentColor = NeonGreen,
    textContentColor = TextPrimary,
    title = { Text(dialogTitle, style = MaterialTheme.typography.headlineSmall) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = strings.selectLeagueLabel,
          style = MaterialTheme.typography.labelMedium,
          color = TextSecondary,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            FilterChip(
              selected = selectedLeague == "general",
              onClick = { selectedLeague = "general" },
              label = { Text(strings.generalTopic) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = NeonGreen,
                selectedLabelColor = OnNeonGreen,
              ),
            )
          }
          items(SampleFootballData.leagues, key = { it.id }) { league ->
            FilterChip(
              selected = selectedLeague == league.id,
              onClick = { selectedLeague = league.id },
              label = { Text(league.shortCode) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = NeonGreen,
                selectedLabelColor = OnNeonGreen,
              ),
            )
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = { if (it.length <= 100) title = it },
          label = { Text(strings.postHeadlineLabel) },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NeonGreen,
            unfocusedBorderColor = BorderSubtle,
            focusedLabelColor = NeonGreen,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("post_title_input"),
        )

        OutlinedTextField(
          value = matchTag,
          onValueChange = { if (it.length <= 80) matchTag = it },
          label = { Text(strings.postMatchTagLabel) },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NeonGreen,
            unfocusedBorderColor = BorderSubtle,
            focusedLabelColor = NeonGreen,
          ),
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = content,
          onValueChange = { if (it.length <= 1000) content = it },
          label = { Text(strings.postContentLabel) },
          minLines = 3,
          maxLines = 5,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NeonGreen,
            unfocusedBorderColor = BorderSubtle,
            focusedLabelColor = NeonGreen,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("post_content_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(selectedLeague, title, content, matchTag) },
        enabled = !isBusy && title.trim().isNotEmpty() && content.trim().isNotEmpty(),
        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = OnNeonGreen),
        modifier = Modifier.testTag("publish_post_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), color = OnNeonGreen, strokeWidth = 2.dp)
        } else {
          Text(confirmLabel)
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancel, color = TextSecondary)
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsBottomSheet(
  post: CommunityPost?,
  currentUserId: String,
  commentsState: UiState<List<PostComment>>,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onAuthorClick: (userId: String, username: String, displayName: String, avatarUrl: String) -> Unit,
  onRetry: () -> Unit,
  onSendComment: (text: String, onDone: () -> Unit) -> Unit,
  onDeleteComment: (String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var commentText by remember { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = NightTurf,
    contentColor = TextPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
      Text(
        text = strings.commentsTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = NeonGreen,
      )
      if (post != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = post.title,
          style = MaterialTheme.typography.titleSmall,
          color = TextSecondary,
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider(color = BorderSubtle)

      when (commentsState) {
        UiState.Loading -> {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(140.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(color = NeonGreen)
          }
        }
        is UiState.Error -> {
          ErrorStateCard(
            message = commentsState.message,
            retryLabel = strings.retry,
            onRetry = onRetry,
            modifier = Modifier.padding(vertical = 12.dp),
          )
        }
        is UiState.Success -> {
          if (commentsState.data.isEmpty()) {
            EmptyStateCard(
              message = strings.noCommentsYet,
              icon = Icons.Filled.ChatBubbleOutline,
              modifier = Modifier.padding(vertical = 14.dp),
            )
          } else {
            LazyColumn(
              modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
              contentPadding = PaddingValues(vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(commentsState.data, key = { it.id }) { comment ->
                Surface(
                  color = TurfSurfaceHigh,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, BorderSubtle),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                  ) {
                    PredictorAvatar(
                      avatarUrl = comment.authorAvatarUrl,
                      displayName = comment.authorName,
                      size = 34.dp,
                      modifier = Modifier.clickable {
                        onAuthorClick(
                          comment.authorId,
                          comment.authorUsername,
                          comment.authorName,
                          comment.authorAvatarUrl,
                        )
                      },
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(
                      modifier = Modifier
                        .weight(1f)
                        .clickable {
                          onAuthorClick(
                            comment.authorId,
                            comment.authorUsername,
                            comment.authorName,
                            comment.authorAvatarUrl,
                          )
                        },
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                          text = comment.authorName,
                          style = MaterialTheme.typography.labelMedium,
                          color = NeonGreen,
                        )
                        if (comment.authorUsername.isNotBlank()) {
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(
                            text = "@${comment.authorUsername}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                          )
                        }
                      }
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = comment.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                      )
                    }
                    if (comment.authorId == currentUserId) {
                      IconButton(onClick = { onDeleteComment(comment.id) }) {
                        Icon(
                          imageVector = Icons.Filled.DeleteOutline,
                          contentDescription = strings.delete,
                          tint = CoralError,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = commentText,
          onValueChange = { if (it.length <= 500) commentText = it },
          placeholder = { Text(strings.writeCommentHint) },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NeonGreen,
            unfocusedBorderColor = BorderSubtle,
            cursorColor = NeonGreen,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("comment_input_field"),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Button(
          onClick = {
            onSendComment(commentText) {
              commentText = ""
            }
          },
          enabled = !isBusy && commentText.trim().isNotEmpty(),
          colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = OnNeonGreen),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .height(52.dp)
            .testTag("send_comment_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.sendComment)
        }
      }
    }
  }
}
