package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.MatchPrediction
import com.example.model.PublicProfile
import com.example.model.SampleFootballData
import com.example.model.UiState
import com.example.model.UpcomingMatch
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.MatchPredictionCard
import com.example.ui.components.SampleDataDisclaimerBanner
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.FloodlightSlate
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.OnNeonGreen
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
  language: AppLanguage,
  profileState: UiState<PublicProfile?>,
  predictionsState: UiState<List<MatchPrediction>>,
  onSelectMatchToPredict: (UpcomingMatch) -> Unit,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var selectedLeagueId by remember { mutableStateOf("all") }

  val predictionsMap = remember(predictionsState) {
    val list = (predictionsState as? UiState.Success)?.data ?: emptyList()
    list.associateBy { it.matchId }
  }

  val filteredMatches = remember(selectedLeagueId) {
    if (selectedLeagueId == "all") {
      SampleFootballData.upcomingMatches
    } else {
      SampleFootballData.upcomingMatches.filter { it.leagueId == selectedLeagueId }
    }
  }

  val profile = (profileState as? UiState.Success)?.data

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
      // Hero Banner
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = FloodlightSlate),
          border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f)),
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(174.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_stadium_hero_1796456564527),
              contentDescription = strings.weekendMatchday,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp)),
            )
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    colors = listOf(
                      PitchBlack.copy(alpha = 0.35f),
                      PitchBlack.copy(alpha = 0.92f),
                    )
                  )
                )
            )
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  color = NeonGreen,
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = strings.weekendMatchday,
                    style = MaterialTheme.typography.labelMedium,
                    color = OnNeonGreen,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                  )
                }
                Surface(
                  color = PitchBlack.copy(alpha = 0.8f),
                  shape = RoundedCornerShape(50),
                  border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.5f)),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.EmojiEvents,
                      contentDescription = null,
                      tint = NeonGreen,
                      modifier = Modifier.height(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "${profile?.weeklyPoints ?: 0} ${strings.xpUnit}",
                      style = MaterialTheme.typography.labelMedium,
                      color = NeonGreen,
                    )
                  }
                }
              }

              Column {
                Text(
                  text = strings.upcomingMatches,
                  style = MaterialTheme.typography.headlineMedium,
                  color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = strings.exactScorePointsInfo,
                  style = MaterialTheme.typography.bodySmall,
                  color = NeonGreen,
                )
              }
            }
          }
        }
      }

      // Sample Data Clear Disclaimer
      item {
        SampleDataDisclaimerBanner(
          title = strings.sampleDataBannerTitle,
          description = strings.sampleDataBannerDesc,
        )
      }

      if (predictionsState is UiState.Loading) {
        item {
          Text(
            text = strings.loadingMatchesNotice,
            style = MaterialTheme.typography.bodySmall,
            color = NeonGreen,
            modifier = Modifier.padding(horizontal = 4.dp),
          )
        }
      }

      if (predictionsState is UiState.Error) {
        item {
          ErrorStateCard(
            message = predictionsState.message,
            retryLabel = strings.retry,
            onRetry = onRetry,
          )
        }
      }

      // League Quick Filter Chips
      item {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          item {
            FilterChip(
              selected = selectedLeagueId == "all",
              onClick = { selectedLeagueId = "all" },
              label = { Text(strings.allLeagues) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = NeonGreen,
                selectedLabelColor = OnNeonGreen,
                containerColor = FloodlightSlate,
                labelColor = TextSecondary,
              ),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selectedLeagueId == "all",
                borderColor = BorderSubtle,
                selectedBorderColor = NeonGreen,
              ),
              modifier = Modifier.testTag("home_league_chip_all"),
            )
          }
          items(SampleFootballData.leagues, key = { it.id }) { league ->
            val selected = selectedLeagueId == league.id
            FilterChip(
              selected = selected,
              onClick = { selectedLeagueId = league.id },
              label = { Text(league.displayName(language)) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = NeonGreen,
                selectedLabelColor = OnNeonGreen,
                containerColor = FloodlightSlate,
                labelColor = TextSecondary,
              ),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = BorderSubtle,
                selectedBorderColor = NeonGreen,
              ),
              modifier = Modifier.testTag("home_league_chip_${league.id}"),
            )
          }
        }
      }

      // Upcoming Matches List
      items(filteredMatches, key = { it.id }) { match ->
        MatchPredictionCard(
          match = match,
          existingPrediction = predictionsMap[match.id],
          language = language,
          onPredictClick = { onSelectMatchToPredict(match) },
        )
      }

      item {
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}
