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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.MatchPrediction
import com.example.model.SampleFootballData
import com.example.model.UiState
import com.example.model.UpcomingMatch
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
fun LeaguesScreen(
  language: AppLanguage,
  predictionsState: UiState<List<MatchPrediction>>,
  onSelectMatchToPredict: (UpcomingMatch) -> Unit,
  onOpenLeagueCommunity: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var selectedLeagueId by remember { mutableStateOf(SampleFootballData.leagues.first().id) }

  val selectedLeague = remember(selectedLeagueId) {
    SampleFootballData.leagueById(selectedLeagueId) ?: SampleFootballData.leagues.first()
  }

  val leagueMatches = remember(selectedLeagueId) {
    SampleFootballData.upcomingMatches.filter { it.leagueId == selectedLeagueId }
  }

  val predictionsMap = remember(predictionsState) {
    val list = (predictionsState as? UiState.Success)?.data ?: emptyList()
    list.associateBy { it.matchId }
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
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Column {
          Text(
            text = strings.leaguesTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = strings.leaguesSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }
      }

      // League Section Selector Cards
      item {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          items(SampleFootballData.leagues, key = { it.id }) { league ->
            val selected = league.id == selectedLeagueId
            val count = SampleFootballData.upcomingMatches.count { it.leagueId == league.id }
            Card(
              colors = CardDefaults.cardColors(
                containerColor = if (selected) NeonGreenContainer else FloodlightSlate,
              ),
              border = BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) NeonGreen else BorderSubtle,
              ),
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier
                .width(172.dp)
                .clickable { selectedLeagueId = league.id }
                .testTag("league_section_card_${league.id}"),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    color = if (selected) NeonGreen else PitchBlack,
                    shape = RoundedCornerShape(8.dp),
                  ) {
                    Text(
                      text = league.shortCode,
                      style = MaterialTheme.typography.labelMedium,
                      color = if (selected) OnNeonGreen else NeonGreen,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                  Icon(
                    imageVector = Icons.Filled.Public,
                    contentDescription = null,
                    tint = if (selected) NeonGreen else TextSecondary,
                    modifier = Modifier.size(16.dp),
                  )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = league.displayName(language),
                  style = MaterialTheme.typography.titleSmall,
                  color = TextPrimary,
                  maxLines = 2,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "${league.displayCountry(language)} • $count",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (selected) NeonGreen else TextSecondary,
                )
              }
            }
          }
        }
      }

      // Selected League Header & Community Jump
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = FloodlightSlate),
          border = BorderStroke(1.dp, BorderSubtle),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = selectedLeague.displayName(language),
                  style = MaterialTheme.typography.titleLarge,
                  color = NeonGreen,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "${leagueMatches.size} ${strings.fixturesCountLabel}",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary,
                )
              }
              OutlinedButton(
                onClick = { onOpenLeagueCommunity(selectedLeague.id) },
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("league_community_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Forum,
                  contentDescription = null,
                  tint = NeonGreen,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = strings.discussLeaguePosts,
                  style = MaterialTheme.typography.labelMedium,
                  color = NeonGreen,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                  contentDescription = null,
                  tint = NeonGreen,
                  modifier = Modifier.size(14.dp),
                )
              }
            }
          }
        }
      }

      item {
        SampleDataDisclaimerBanner(
          title = strings.sampleDataBannerTitle,
          description = strings.sampleDataBannerDesc,
        )
      }

      items(leagueMatches, key = { it.id }) { match ->
        MatchPredictionCard(
          match = match,
          existingPrediction = predictionsMap[match.id],
          language = language,
          onPredictClick = { onSelectMatchToPredict(match) },
        )
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}
