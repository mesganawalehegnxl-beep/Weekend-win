package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.PublicProfile
import com.example.model.SampleFootballData
import com.example.ui.theme.BorderSubtle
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
fun LanguageTogglePill(
  currentLanguage: AppLanguage,
  onSelectLanguage: (AppLanguage) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = FloodlightSlate,
    shape = RoundedCornerShape(50),
    border = BorderStroke(1.dp, BorderSubtle),
    modifier = modifier.testTag("language_toggle_button"),
  ) {
    Row(
      modifier = Modifier.padding(3.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Filled.Language,
        contentDescription = null,
        tint = NeonGreen,
        modifier = Modifier
          .padding(start = 6.dp, end = 4.dp)
          .size(16.dp),
      )
      AppLanguage.entries.forEach { lang ->
        val selected = lang == currentLanguage
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) NeonGreen else PitchBlack.copy(alpha = 0f))
            .clickable { onSelectLanguage(lang) }
            .minimumInteractiveComponentSize()
            .padding(horizontal = 10.dp, vertical = 4.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = lang.shortLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (selected) OnNeonGreen else TextSecondary,
          )
        }
      }
    }
  }
}

@Composable
fun WeekendWinTopBar(
  currentLanguage: AppLanguage,
  onSelectLanguage: (AppLanguage) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  Surface(
    color = NightTurf,
    tonalElevation = 2.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.5.dp, NeonGreen.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .background(PitchBlack),
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_weekend_win_emblem_1796456564027),
            contentDescription = strings.appTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(38.dp),
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = strings.appTitle,
            style = MaterialTheme.typography.titleMedium,
            color = NeonGreen,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = strings.freeBadge,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      LanguageTogglePill(
        currentLanguage = currentLanguage,
        onSelectLanguage = onSelectLanguage,
      )
    }
  }
}

@Composable
fun SampleDataDisclaimerBanner(
  title: String,
  description: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = NeonGreenContainer.copy(alpha = 0.65f),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.35f)),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = Icons.Filled.Info,
        contentDescription = null,
        tint = NeonGreen,
        modifier = Modifier
          .padding(top = 2.dp)
          .size(18.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = NeonGreen,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = TextPrimary.copy(alpha = 0.9f),
        )
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  message: String,
  icon: ImageVector = Icons.Filled.SportsSoccer,
  modifier: Modifier = Modifier,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = FloodlightSlate),
    border = BorderStroke(1.dp, BorderSubtle),
    shape = RoundedCornerShape(18.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = NeonGreen.copy(alpha = 0.8f),
        modifier = Modifier.size(36.dp),
      )
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
fun ErrorStateCard(
  message: String,
  retryLabel: String,
  onRetry: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
    shape = RoundedCornerShape(18.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = Icons.Filled.WarningAmber,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(32.dp),
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = TextPrimary,
        textAlign = TextAlign.Center,
      )
      if (onRetry != null) {
        Spacer(modifier = Modifier.height(12.dp))
        Button(
          onClick = onRetry,
          colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = OnNeonGreen),
          modifier = Modifier.testTag("error_retry_button"),
        ) {
          Text(retryLabel)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberProfileBottomSheet(
  profile: PublicProfile,
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val league = SampleFootballData.leagueById(profile.favoriteLeagueId)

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
        .padding(horizontal = 20.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = strings.memberProfileTitle,
        style = MaterialTheme.typography.labelLarge,
        color = NeonGreen,
      )
      Spacer(modifier = Modifier.height(14.dp))
      PredictorAvatar(
        avatarUrl = profile.avatarUrl,
        displayName = profile.displayName,
        size = 74.dp,
        borderColor = NeonGreen,
      )
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = profile.displayName,
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
      )
      if (profile.username.isNotBlank()) {
        Text(
          text = "@${profile.username}",
          style = MaterialTheme.typography.labelLarge,
          color = NeonGreen,
        )
      }
      if (profile.favoriteClub.isNotBlank() || league != null) {
        Spacer(modifier = Modifier.height(6.dp))
        val subline = listOfNotNull(
          profile.favoriteClub.takeIf { it.isNotBlank() },
          league?.displayName(language),
        ).joinToString(" • ")
        Text(
          text = subline,
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          textAlign = TextAlign.Center,
        )
      }
      if (profile.bio.isNotBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = profile.bio,
          style = MaterialTheme.typography.bodyMedium,
          color = TextPrimary.copy(alpha = 0.9f),
          textAlign = TextAlign.Center,
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MemberStatChip(strings.statsPredictions, profile.totalPredictions.toString(), Modifier.weight(1f))
        MemberStatChip(strings.statsWeeklyXp, profile.weeklyPoints.toString(), Modifier.weight(1f))
        MemberStatChip(strings.statsMonthlyXp, profile.monthlyPoints.toString(), Modifier.weight(1f))
        MemberStatChip(strings.statsPosts, profile.postsCount.toString(), Modifier.weight(1f))
      }

      Spacer(modifier = Modifier.height(20.dp))
    }
  }
}

@Composable
private fun MemberStatChip(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    color = TurfSurfaceHigh,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, BorderSubtle),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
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
      )
    }
  }
}
