package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.MatchPrediction
import com.example.model.PublicProfile
import com.example.model.SampleFootballData
import com.example.model.UiState
import com.example.model.UpcomingMatch
import com.example.model.UsernameUtils
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.PredictorAvatar
import com.example.ui.components.PresetAvatars
import com.example.ui.components.compressImageUriToDataUrl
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
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
  language: AppLanguage,
  fallbackDisplayName: String,
  profileState: UiState<PublicProfile?>,
  predictionsState: UiState<List<MatchPrediction>>,
  isBusy: Boolean,
  onLanguageChange: (AppLanguage) -> Unit,
  onUpdateProfile: (
    username: String,
    displayName: String,
    bio: String,
    favoriteClub: String,
    favoriteLeagueId: String,
    avatarUrl: String,
    onDone: () -> Unit,
  ) -> Unit,
  onEditPredictionMatch: (UpcomingMatch) -> Unit,
  onRetry: () -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var showEditDialog by remember { mutableStateOf(false) }

  val profile = (profileState as? UiState.Success)?.data
  val displayName = profile?.displayName?.ifBlank { fallbackDisplayName } ?: fallbackDisplayName
  val currentUsername = profile?.username?.takeIf { UsernameUtils.isValid(it) }
    ?: UsernameUtils.generateDefault(displayName, null, profile?.userId ?: "ww")
  val avatarUrl = profile?.avatarUrl ?: "preset:neon_shield"
  val favoriteLeague = SampleFootballData.leagueById(profile?.favoriteLeagueId ?: "premier_league")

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
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = strings.profileTitle,
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
        )
      }

      // Profile Header Card
      when (profileState) {
        UiState.Loading -> {
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = FloodlightSlate),
              border = BorderStroke(1.dp, BorderSubtle),
              shape = RoundedCornerShape(22.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                CircularProgressIndicator(
                  color = NeonGreen,
                  modifier = Modifier.size(22.dp),
                  strokeWidth = 2.5.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = strings.loadingProfile,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
              }
            }
          }
        }
        is UiState.Error -> {
          item {
            ErrorStateCard(
              message = profileState.message,
              retryLabel = strings.retry,
              onRetry = onRetry,
            )
          }
        }
        is UiState.Success -> {
          val usernameHandle = profile?.username.orEmpty()
          val club = profile?.favoriteClub.orEmpty()
          val bioText = profile?.bio.orEmpty()
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = FloodlightSlate),
              border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f)),
              shape = RoundedCornerShape(22.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(18.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  PredictorAvatar(
                    avatarUrl = avatarUrl,
                    displayName = displayName,
                    size = 72.dp,
                    borderColor = NeonGreen,
                  )
                  Spacer(modifier = Modifier.width(16.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = displayName,
                      style = MaterialTheme.typography.titleLarge,
                      color = TextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (usernameHandle.isNotBlank()) {
                      Text(
                        text = "@$usernameHandle",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonGreen,
                      )
                    }
                    if (club.isNotBlank()) {
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = "${strings.favoriteClubLabel}: $club",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonGreen.copy(alpha = 0.9f),
                      )
                    }
                    if (favoriteLeague != null) {
                      Text(
                        text = favoriteLeague.displayName(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                      )
                    }
                  }
                }

                if (bioText.isNotBlank()) {
                  Spacer(modifier = Modifier.height(12.dp))
                  Text(
                    text = bioText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary.copy(alpha = 0.9f),
                  )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Stats Strip
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  StatTile(strings.statsPredictions, (profile?.totalPredictions ?: 0L).toString(), Modifier.weight(1f))
                  StatTile(strings.statsWeeklyXp, (profile?.weeklyPoints ?: 0L).toString(), Modifier.weight(1f))
                  StatTile(strings.statsMonthlyXp, (profile?.monthlyPoints ?: 0L).toString(), Modifier.weight(1f))
                  StatTile(strings.statsPosts, (profile?.postsCount ?: 0L).toString(), Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                  onClick = { showEditDialog = true },
                  colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = OnNeonGreen),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("edit_profile_button"),
                ) {
                  Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(strings.editProfile, style = MaterialTheme.typography.labelLarge)
                }
              }
            }
          }
        }
      }

      // Language Switcher Card
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = FloodlightSlate),
          border = BorderStroke(1.dp, BorderSubtle),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Language,
                contentDescription = null,
                tint = NeonGreen,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.languageSectionTitle,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              LanguageChoiceChip(
                label = strings.englishOption,
                selected = language == AppLanguage.EN,
                onClick = { onLanguageChange(AppLanguage.EN) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("profile_lang_en"),
              )
              LanguageChoiceChip(
                label = strings.amharicOption,
                selected = language == AppLanguage.AM,
                onClick = { onLanguageChange(AppLanguage.AM) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("profile_lang_am"),
              )
            }
          }
        }
      }

      // Prediction History Header
      item {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.History,
            contentDescription = null,
            tint = NeonGreen,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = strings.predictionHistoryTitle,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
          )
        }
      }

      when (predictionsState) {
        UiState.Loading -> {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(color = NeonGreen)
            }
          }
        }
        is UiState.Error -> {
          item {
            ErrorStateCard(
              message = predictionsState.message,
              retryLabel = strings.retry,
              onRetry = onRetry,
            )
          }
        }
        is UiState.Success -> {
          if (predictionsState.data.isEmpty()) {
            item {
              EmptyStateCard(
                message = strings.noPredictionsYet,
                icon = Icons.Filled.History,
              )
            }
          } else {
            items(predictionsState.data, key = { it.matchId }) { pred ->
              PredictionHistoryItemCard(
                prediction = pred,
                language = language,
                onEditClick = {
                  SampleFootballData.upcomingMatches.firstOrNull { it.id == pred.matchId }
                    ?.let(onEditPredictionMatch)
                },
              )
            }
          }
        }
      }

      // Sign Out Button
      item {
        OutlinedButton(
          onClick = onSignOut,
          border = BorderStroke(1.dp, CoralError.copy(alpha = 0.7f)),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("sign_out_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Logout,
            contentDescription = null,
            tint = CoralError,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = strings.signOut,
            style = MaterialTheme.typography.labelLarge,
            color = CoralError,
          )
        }
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  if (showEditDialog) {
    EditProfileDialog(
      language = language,
      initialUsername = currentUsername,
      initialName = displayName,
      initialBio = profile?.bio ?: "",
      initialClub = profile?.favoriteClub ?: "",
      initialLeagueId = profile?.favoriteLeagueId ?: "premier_league",
      initialAvatarUrl = avatarUrl,
      isBusy = isBusy,
      onDismiss = { showEditDialog = false },
      onSave = { username, name, bio, club, leagueId, avatar ->
        onUpdateProfile(username, name, bio, club, leagueId, avatar) {
          showEditDialog = false
        }
      },
    )
  }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    color = NightTurf,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, BorderSubtle),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        color = NeonGreen,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun LanguageChoiceChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = if (selected) NeonGreenContainer else NightTurf,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.5.dp, if (selected) NeonGreen else BorderSubtle),
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (selected) {
        Icon(
          imageVector = Icons.Filled.CheckCircle,
          contentDescription = null,
          tint = NeonGreen,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) NeonGreen else TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun PredictionHistoryItemCard(
  prediction: MatchPrediction,
  language: AppLanguage,
  onEditClick: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val leagueTitle = SampleFootballData.leagueById(prediction.leagueId)?.displayName(language)
    ?: prediction.leagueName

  Card(
    colors = CardDefaults.cardColors(containerColor = FloodlightSlate),
    border = BorderStroke(1.dp, BorderSubtle),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "$leagueTitle • ${strings.sampleFixtureBadge}",
          style = MaterialTheme.typography.labelSmall,
          color = NeonGreen,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "${prediction.homeTeam} vs ${prediction.awayTeam}",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
        )
        Text(
          text = "${prediction.kickoffLabel} • ${strings.upcomingStatus}",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
        if (prediction.note.isNotBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = prediction.note,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.width(10.dp))

      Column(horizontalAlignment = Alignment.End) {
        Surface(
          color = NeonGreenContainer,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.6f)),
          modifier = Modifier.clickable(onClick = onEditClick),
        ) {
          Text(
            text = "${prediction.predictedHomeScore} - ${prediction.predictedAwayScore}",
            style = MaterialTheme.typography.titleMedium,
            color = NeonGreen,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun EditProfileDialog(
  language: AppLanguage,
  initialUsername: String,
  initialName: String,
  initialBio: String,
  initialClub: String,
  initialLeagueId: String,
  initialAvatarUrl: String,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSave: (username: String, name: String, bio: String, club: String, leagueId: String, avatarUrl: String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var username by remember(initialUsername) { mutableStateOf(initialUsername) }
  var displayName by remember(initialName) { mutableStateOf(initialName) }
  var bio by remember(initialBio) { mutableStateOf(initialBio) }
  var favoriteClub by remember(initialClub) { mutableStateOf(initialClub) }
  var favoriteLeagueId by remember(initialLeagueId) { mutableStateOf(initialLeagueId) }
  var avatarUrl by remember(initialAvatarUrl) { mutableStateOf(initialAvatarUrl) }
  var isProcessingPhoto by remember { mutableStateOf(false) }

  val isUsernameValid = UsernameUtils.isValid(username)

  // Zero-permission Android Photo Picker per Play Policy
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      scope.launch {
        isProcessingPhoto = true
        val compressed = compressImageUriToDataUrl(context, uri)
        if (compressed != null) {
          avatarUrl = compressed
        }
        isProcessingPhoto = false
      }
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = NightTurf,
    titleContentColor = NeonGreen,
    textContentColor = TextPrimary,
    title = { Text(strings.editProfile, style = MaterialTheme.typography.headlineSmall) },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.verticalScroll(rememberScrollState()),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          PredictorAvatar(
            avatarUrl = avatarUrl,
            displayName = displayName,
            size = 58.dp,
            borderColor = NeonGreen,
          )
          OutlinedButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            enabled = !isProcessingPhoto,
            border = BorderStroke(1.dp, NeonGreen),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("pick_profile_photo_button"),
          ) {
            if (isProcessingPhoto) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), color = NeonGreen, strokeWidth = 2.dp)
            } else {
              Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.pickFromGallery, color = NeonGreen, style = MaterialTheme.typography.labelMedium)
          }
        }

        Text(
          text = strings.choosePresetAvatar,
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(PresetAvatars, key = { it.key }) { preset ->
            val selected = avatarUrl == preset.key
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(preset.bg)
                .border(
                  width = if (selected) 2.dp else 1.dp,
                  color = if (selected) NeonGreen else BorderSubtle,
                  shape = CircleShape,
                )
                .clickable { avatarUrl = preset.key },
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = preset.icon,
                contentDescription = preset.label,
                tint = preset.tint,
                modifier = Modifier.size(22.dp),
              )
            }
          }
        }

        OutlinedTextField(
          value = username,
          onValueChange = { username = UsernameUtils.sanitizeInput(it) },
          label = { Text(strings.usernameLabel) },
          prefix = { Text("@", color = NeonGreen) },
          isError = !isUsernameValid,
          supportingText = {
            Text(
              text = if (isUsernameValid) strings.usernameHelper else strings.usernameInvalidError,
              color = if (isUsernameValid) TextSecondary else CoralError,
            )
          },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NeonGreen,
            unfocusedBorderColor = BorderSubtle,
            focusedLabelColor = NeonGreen,
            errorBorderColor = CoralError,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_username_input"),
        )

        OutlinedTextField(
          value = displayName,
          onValueChange = { if (it.length <= 50) displayName = it },
          label = { Text(strings.displayNameLabel) },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NeonGreen,
            unfocusedBorderColor = BorderSubtle,
            focusedLabelColor = NeonGreen,
          ),
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = favoriteClub,
          onValueChange = { if (it.length <= 50) favoriteClub = it },
          label = { Text(strings.favoriteClubLabel) },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NeonGreen,
            unfocusedBorderColor = BorderSubtle,
            focusedLabelColor = NeonGreen,
          ),
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = bio,
          onValueChange = { if (it.length <= 200) bio = it },
          label = { Text(strings.bioLabel) },
          minLines = 2,
          maxLines = 3,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NeonGreen,
            unfocusedBorderColor = BorderSubtle,
            focusedLabelColor = NeonGreen,
          ),
          modifier = Modifier.fillMaxWidth(),
        )

        Text(
          text = strings.favoriteLeagueLabel,
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(SampleFootballData.leagues, key = { it.id }) { league ->
            FilterChip(
              selected = favoriteLeagueId == league.id,
              onClick = { favoriteLeagueId = league.id },
              label = { Text(league.displayName(language)) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = NeonGreen,
                selectedLabelColor = OnNeonGreen,
                containerColor = TurfSurfaceHigh,
                labelColor = TextSecondary,
              ),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(username, displayName, bio, favoriteClub, favoriteLeagueId, avatarUrl) },
        enabled = !isBusy && !isProcessingPhoto && isUsernameValid && displayName.trim().isNotEmpty(),
        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = OnNeonGreen),
        modifier = Modifier.testTag("save_profile_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), color = OnNeonGreen, strokeWidth = 2.dp)
        } else {
          Text(strings.save)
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
