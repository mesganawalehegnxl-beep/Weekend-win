package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.MatchPrediction
import com.example.model.SampleFootballData
import com.example.model.UpcomingMatch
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
fun MatchPredictionCard(
  match: UpcomingMatch,
  existingPrediction: MatchPrediction?,
  language: AppLanguage,
  onPredictClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val leagueName = SampleFootballData.leagueById(match.leagueId)?.displayName(language) ?: match.leagueId

  Card(
    colors = CardDefaults.cardColors(containerColor = FloodlightSlate),
    border = BorderStroke(
      width = 1.dp,
      color = if (existingPrediction != null) NeonGreen.copy(alpha = 0.55f) else BorderSubtle,
    ),
    shape = RoundedCornerShape(20.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      // Header row: League + Sample Fixture badge + UPCOMING pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = leagueName,
          style = MaterialTheme.typography.labelMedium,
          color = NeonGreen,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          color = TurfSurfaceHigh,
          shape = RoundedCornerShape(50),
          border = BorderStroke(1.dp, BorderSubtle),
        ) {
          Text(
            text = "${strings.sampleFixtureBadge} • ${strings.upcomingStatus}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Teams & VS (no fake live score!)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        TeamCrestColumn(
          shortCode = match.homeShort,
          teamName = match.homeTeam,
          modifier = Modifier.weight(1f),
        )

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(horizontal = 8.dp),
        ) {
          Surface(
            color = PitchBlack,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderSubtle),
          ) {
            Text(
              text = "VS",
              style = MaterialTheme.typography.titleSmall,
              color = NeonGreen,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Schedule,
              contentDescription = null,
              tint = TextSecondary,
              modifier = Modifier.size(12.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = match.kickoffLabel(language),
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
          }
        }

        TeamCrestColumn(
          shortCode = match.awayShort,
          teamName = match.awayTeam,
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Stadium + user prediction summary + action button
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(
          imageVector = Icons.Filled.Stadium,
          contentDescription = null,
          tint = TextSecondary,
          modifier = Modifier.size(13.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "${match.stadium} • ${strings.noLiveScoresNote}",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      if (existingPrediction != null) {
        Surface(
          color = NeonGreenContainer,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = NeonGreen,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  text = "${strings.yourPick}: ${existingPrediction.predictedHomeScore} - ${existingPrediction.predictedAwayScore}",
                  style = MaterialTheme.typography.titleSmall,
                  color = NeonGreen,
                  fontWeight = FontWeight.Bold,
                )
                if (existingPrediction.note.isNotBlank()) {
                  Text(
                    text = existingPrediction.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
            OutlinedButton(
              onClick = onPredictClick,
              border = BorderStroke(1.dp, NeonGreen),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("predict_button_${match.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = null,
                tint = NeonGreen,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.editPrediction, color = NeonGreen, style = MaterialTheme.typography.labelMedium)
            }
          }
        }
      } else {
        Button(
          onClick = onPredictClick,
          colors = ButtonDefaults.buttonColors(
            containerColor = NeonGreen,
            contentColor = OnNeonGreen,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("predict_button_${match.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.SportsSoccer,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = strings.predictFree,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun TeamCrestColumn(
  shortCode: String,
  teamName: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .background(NightTurf)
        .border(1.5.dp, NeonGreen.copy(alpha = 0.4f), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = shortCode,
        style = MaterialTheme.typography.labelLarge,
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = teamName,
      style = MaterialTheme.typography.titleSmall,
      color = TextPrimary,
      textAlign = TextAlign.Center,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PredictionBottomSheet(
  match: UpcomingMatch,
  existingPrediction: MatchPrediction?,
  language: AppLanguage,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (homeScore: Int, awayScore: Int, note: String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var homeScore by remember(match.id, existingPrediction) {
    mutableIntStateOf((existingPrediction?.predictedHomeScore ?: 1L).toInt().coerceIn(0, 20))
  }
  var awayScore by remember(match.id, existingPrediction) {
    mutableIntStateOf((existingPrediction?.predictedAwayScore ?: 1L).toInt().coerceIn(0, 20))
  }
  var note by remember(match.id, existingPrediction) {
    mutableStateOf(existingPrediction?.note ?: "")
  }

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
        text = strings.predictionSheetTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = NeonGreen,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "${match.homeTeam} vs ${match.awayTeam}",
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = strings.predictionRulesNote,
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(20.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ScoreStepperColumn(
          teamName = match.homeTeam,
          label = strings.homeScoreLabel,
          score = homeScore,
          onDecrement = { if (homeScore > 0) homeScore-- },
          onIncrement = { if (homeScore < 20) homeScore++ },
          tagPrefix = "home",
        )
        Text(
          text = ":",
          style = MaterialTheme.typography.displaySmall,
          color = NeonGreen,
        )
        ScoreStepperColumn(
          teamName = match.awayTeam,
          label = strings.awayScoreLabel,
          score = awayScore,
          onDecrement = { if (awayScore > 0) awayScore-- },
          onIncrement = { if (awayScore < 20) awayScore++ },
          tagPrefix = "away",
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      OutlinedTextField(
        value = note,
        onValueChange = { if (it.length <= 160) note = it },
        label = { Text(strings.tacticalNoteHint) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = NeonGreen,
          unfocusedBorderColor = BorderSubtle,
          focusedLabelColor = NeonGreen,
          cursorColor = NeonGreen,
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      )

      Spacer(modifier = Modifier.height(18.dp))

      Button(
        onClick = { onSubmit(homeScore, awayScore, note) },
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = OnNeonGreen),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("submit_prediction_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = OnNeonGreen,
            strokeWidth = 2.5.dp,
          )
        } else {
          Text(
            text = if (existingPrediction != null) strings.updatePrediction else strings.submitPrediction,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun ScoreStepperColumn(
  teamName: String,
  label: String,
  score: Int,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  tagPrefix: String,
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = teamName,
      style = MaterialTheme.typography.titleSmall,
      color = TextPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = TextSecondary,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
      FilledTonalIconButton(
        onClick = onDecrement,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
          containerColor = FloodlightSlate,
          contentColor = TextPrimary,
        ),
        modifier = Modifier
          .size(48.dp)
          .testTag("${tagPrefix}_score_minus"),
      ) {
        Icon(Icons.Filled.Remove, contentDescription = "Decrease $teamName score")
      }
      Box(
        modifier = Modifier
          .padding(horizontal = 12.dp)
          .size(56.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(PitchBlack)
          .border(1.5.dp, NeonGreen.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = score.toString(),
          style = MaterialTheme.typography.headlineMedium,
          color = NeonGreen,
          fontWeight = FontWeight.Bold,
        )
      }
      FilledTonalIconButton(
        onClick = onIncrement,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
          containerColor = NeonGreenContainer,
          contentColor = NeonGreen,
        ),
        modifier = Modifier
          .size(48.dp)
          .testTag("${tagPrefix}_score_plus"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Increase $teamName score")
      }
    }
  }
}
