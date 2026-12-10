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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.PublicProfile
import com.example.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.MemberProfileBottomSheet
import com.example.ui.components.PredictorAvatar
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BronzeMedal
import com.example.ui.theme.FloodlightSlate
import com.example.ui.theme.GoldTrophy
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.NightTurf
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.SilverMedal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurfSurfaceHigh

enum class LeaderboardPeriod {
  WEEKLY,
  MONTHLY,
}

@Composable
fun LeaderboardScreen(
  language: AppLanguage,
  currentUserId: String,
  leaderboardState: UiState<List<PublicProfile>>,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var period by remember { mutableStateOf(LeaderboardPeriod.WEEKLY) }
  var selectedMemberProfile by remember { mutableStateOf<PublicProfile?>(null) }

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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Column {
          Text(
            text = strings.leaderboardTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = strings.leaderboardSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }
      }

      // Weekly / Monthly Toggle Bar
      item {
        Surface(
          color = FloodlightSlate,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, BorderSubtle),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(4.dp),
          ) {
            PeriodTabButton(
              label = strings.weeklyTab,
              selected = period == LeaderboardPeriod.WEEKLY,
              onClick = { period = LeaderboardPeriod.WEEKLY },
              modifier = Modifier
                .weight(1f)
                .testTag("weekly_leaderboard_tab"),
            )
            PeriodTabButton(
              label = strings.monthlyTab,
              selected = period == LeaderboardPeriod.MONTHLY,
              onClick = { period = LeaderboardPeriod.MONTHLY },
              modifier = Modifier
                .weight(1f)
                .testTag("monthly_leaderboard_tab"),
            )
          }
        }
      }

      when (leaderboardState) {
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
              message = leaderboardState.message,
              retryLabel = strings.retry,
              onRetry = onRetry,
            )
          }
        }
        is UiState.Success -> {
          val sorted = leaderboardState.data.sortedWith(
            compareByDescending<PublicProfile> {
              if (period == LeaderboardPeriod.WEEKLY) it.weeklyPoints else it.monthlyPoints
            }.thenByDescending { it.totalPredictions }
          )

          if (sorted.isEmpty()) {
            item {
              EmptyStateCard(
                message = strings.leaderboardEmptyTip,
                icon = Icons.Filled.Leaderboard,
              )
            }
          } else {
            val myIndex = sorted.indexOfFirst { it.userId == currentUserId }
            if (myIndex >= 0) {
              val myProfile = sorted[myIndex]
              val myPoints = if (period == LeaderboardPeriod.WEEKLY) myProfile.weeklyPoints else myProfile.monthlyPoints
              item {
                YourRankSummaryCard(
                  rank = myIndex + 1,
                  profile = myProfile,
                  points = myPoints,
                  onClick = { selectedMemberProfile = myProfile },
                )
              }
            }

            // Top 3 Spotlight Card
            item {
              TopThreePodiumCard(
                topThree = sorted.take(3),
                period = period,
                currentUserId = currentUserId,
                onSelectProfile = { selectedMemberProfile = it },
              )
            }

            itemsIndexed(sorted, key = { _, item -> item.userId }) { index, profile ->
              val rank = index + 1
              val points = if (period == LeaderboardPeriod.WEEKLY) profile.weeklyPoints else profile.monthlyPoints
              val isCurrentUser = profile.userId == currentUserId
              LeaderboardRowCard(
                rank = rank,
                profile = profile,
                points = points,
                isCurrentUser = isCurrentUser,
                onClick = { selectedMemberProfile = profile },
              )
            }

            if (sorted.size < 3) {
              item {
                EmptyStateCard(
                  message = strings.leaderboardEmptyTip,
                  icon = Icons.Filled.EmojiEvents,
                )
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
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
private fun PeriodTabButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(if (selected) NeonGreen else Color.Transparent)
      .clickable(onClick = onClick)
      .padding(vertical = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = if (selected) OnNeonGreen else TextSecondary,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun YourRankSummaryCard(
  rank: Int,
  profile: PublicProfile,
  points: Long,
  onClick: () -> Unit,
) {
  val strings = LocalAppStrings.current
  Card(
    colors = CardDefaults.cardColors(containerColor = NeonGreenContainer.copy(alpha = 0.85f)),
    border = BorderStroke(1.5.dp, NeonGreen),
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("your_rank_summary_card"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        PredictorAvatar(
          avatarUrl = profile.avatarUrl,
          displayName = profile.displayName,
          size = 44.dp,
          borderColor = NeonGreen,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = "${strings.yourRankLabel}: #$rank",
            style = MaterialTheme.typography.titleMedium,
            color = NeonGreen,
            fontWeight = FontWeight.Bold,
          )
          val handleText = if (profile.username.isNotBlank()) "@${profile.username} • " else ""
          Text(
            text = "$handleText${profile.totalPredictions} ${strings.predictionsCountShort} • ${profile.postsCount} ${strings.postsCountShort}",
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      Surface(
        color = NeonGreen,
        shape = RoundedCornerShape(12.dp),
      ) {
        Text(
          text = "$points ${strings.xpUnit}",
          style = MaterialTheme.typography.labelLarge,
          color = OnNeonGreen,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@Composable
private fun TopThreePodiumCard(
  topThree: List<PublicProfile>,
  period: LeaderboardPeriod,
  currentUserId: String,
  onSelectProfile: (PublicProfile) -> Unit,
) {
  val strings = LocalAppStrings.current
  Card(
    colors = CardDefaults.cardColors(containerColor = NightTurf),
    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.4f)),
    shape = RoundedCornerShape(22.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.Bottom,
    ) {
      topThree.forEachIndexed { index, profile ->
        val rank = index + 1
        val medalColor = when (rank) {
          1 -> GoldTrophy
          2 -> SilverMedal
          else -> BronzeMedal
        }
        val pts = if (period == LeaderboardPeriod.WEEKLY) profile.weeklyPoints else profile.monthlyPoints
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onSelectProfile(profile) }
            .padding(vertical = 4.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.EmojiEvents,
            contentDescription = "Rank $rank",
            tint = medalColor,
            modifier = Modifier.size(if (rank == 1) 28.dp else 22.dp),
          )
          Spacer(modifier = Modifier.height(6.dp))
          PredictorAvatar(
            avatarUrl = profile.avatarUrl,
            displayName = profile.displayName,
            size = if (rank == 1) 62.dp else 50.dp,
            borderColor = medalColor,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = profile.displayName,
            style = MaterialTheme.typography.labelLarge,
            color = if (profile.userId == currentUserId) NeonGreen else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (profile.username.isNotBlank()) {
            Text(
              text = "@${profile.username}",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = "$pts ${strings.xpUnit}",
            style = MaterialTheme.typography.labelMedium,
            color = medalColor,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun LeaderboardRowCard(
  rank: Int,
  profile: PublicProfile,
  points: Long,
  isCurrentUser: Boolean,
  onClick: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val rankColor = when (rank) {
    1 -> GoldTrophy
    2 -> SilverMedal
    3 -> BronzeMedal
    else -> TextSecondary
  }

  Card(
    colors = CardDefaults.cardColors(
      containerColor = if (isCurrentUser) NeonGreenContainer.copy(alpha = 0.7f) else FloodlightSlate,
    ),
    border = BorderStroke(
      width = if (isCurrentUser) 1.5.dp else 1.dp,
      color = if (isCurrentUser) NeonGreen else BorderSubtle,
    ),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("leaderboard_row_${profile.userId}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(TurfSurfaceHigh),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "#$rank",
          style = MaterialTheme.typography.labelLarge,
          color = rankColor,
          fontWeight = FontWeight.Bold,
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      PredictorAvatar(
        avatarUrl = profile.avatarUrl,
        displayName = profile.displayName,
        size = 42.dp,
      )

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = profile.displayName,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (isCurrentUser) {
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
              color = NeonGreen,
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = strings.youTag,
                style = MaterialTheme.typography.labelSmall,
                color = OnNeonGreen,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
          }
        }
        if (profile.username.isNotBlank()) {
          Text(
            text = "@${profile.username}",
            style = MaterialTheme.typography.labelSmall,
            color = NeonGreen.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = "${profile.totalPredictions} ${strings.predictionsCountShort} • ${profile.postsCount} ${strings.postsCountShort}" +
            if (profile.favoriteClub.isNotBlank()) " • ${profile.favoriteClub}" else "",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      Surface(
        color = PitchBlack,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f)),
      ) {
        Text(
          text = "$points ${strings.xpUnit}",
          style = MaterialTheme.typography.labelLarge,
          color = NeonGreen,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }
  }
}
