package com.example.model

import androidx.annotation.Keep
import com.example.i18n.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

data class LeagueInfo(
  val id: String,
  val nameEn: String,
  val nameAm: String,
  val countryEn: String,
  val countryAm: String,
  val shortCode: String,
) {
  fun displayName(language: AppLanguage): String =
    if (language == AppLanguage.AM) nameAm else nameEn

  fun displayCountry(language: AppLanguage): String =
    if (language == AppLanguage.AM) countryAm else countryEn
}

data class UpcomingMatch(
  val id: String,
  val leagueId: String,
  val homeTeam: String,
  val homeShort: String,
  val awayTeam: String,
  val awayShort: String,
  val kickoffEn: String,
  val kickoffAm: String,
  val stadium: String,
  val isSampleData: Boolean = true,
) {
  fun kickoffLabel(language: AppLanguage): String =
    if (language == AppLanguage.AM) kickoffAm else kickoffEn
}

object SampleFootballData {
  val leagues: List<LeagueInfo> = listOf(
    LeagueInfo(
      id = "premier_league",
      nameEn = "Premier League",
      nameAm = "ፕሪሚየር ሊግ",
      countryEn = "England",
      countryAm = "እንግሊዝ",
      shortCode = "EPL",
    ),
    LeagueInfo(
      id = "ethiopian_pl",
      nameEn = "Ethiopian Premier League",
      nameAm = "የኢትዮጵያ ፕሪሚየር ሊግ",
      countryEn = "Ethiopia",
      countryAm = "ኢትዮጵያ",
      shortCode = "ETH",
    ),
    LeagueInfo(
      id = "champions_league",
      nameEn = "UEFA Champions League",
      nameAm = "ቻምፒዮንስ ሊግ",
      countryEn = "Europe",
      countryAm = "አውሮፓ",
      shortCode = "UCL",
    ),
    LeagueInfo(
      id = "la_liga",
      nameEn = "La Liga",
      nameAm = "ላ ሊጋ",
      countryEn = "Spain",
      countryAm = "ስፔን",
      shortCode = "LAL",
    ),
    LeagueInfo(
      id = "serie_a",
      nameEn = "Serie A",
      nameAm = "ሴሪ አ",
      countryEn = "Italy",
      countryAm = "ጣሊያን",
      shortCode = "SER",
    ),
    LeagueInfo(
      id = "bundesliga",
      nameEn = "Bundesliga",
      nameAm = "ቡንደስሊጋ",
      countryEn = "Germany",
      countryAm = "ጀርመን",
      shortCode = "BUN",
    ),
  )

  fun leagueById(id: String): LeagueInfo? = leagues.firstOrNull { it.id == id }

  val upcomingMatches: List<UpcomingMatch> = listOf(
    UpcomingMatch(
      id = "epl_ars_che",
      leagueId = "premier_league",
      homeTeam = "Arsenal",
      homeShort = "ARS",
      awayTeam = "Chelsea",
      awayShort = "CHE",
      kickoffEn = "Sat • 17:30 EAT",
      kickoffAm = "ቅዳሜ • 11:30 ሰዓት",
      stadium = "Emirates Stadium",
    ),
    UpcomingMatch(
      id = "epl_liv_mci",
      leagueId = "premier_league",
      homeTeam = "Liverpool",
      homeShort = "LIV",
      awayTeam = "Man City",
      awayShort = "MCI",
      kickoffEn = "Sun • 19:30 EAT",
      kickoffAm = "እሁድ • 1:30 ምሽት",
      stadium = "Anfield",
    ),
    UpcomingMatch(
      id = "eth_stg_eco",
      leagueId = "ethiopian_pl",
      homeTeam = "St. George",
      homeShort = "STG",
      awayTeam = "Ethiopian Coffee",
      awayShort = "ECO",
      kickoffEn = "Sat • 16:00 EAT",
      kickoffAm = "ቅዳሜ • 10:00 ሰዓት",
      stadium = "Addis Ababa Stadium",
    ),
    UpcomingMatch(
      id = "eth_fas_haw",
      leagueId = "ethiopian_pl",
      homeTeam = "Fasil Kenema",
      homeShort = "FAS",
      awayTeam = "Hawassa City",
      awayShort = "HAW",
      kickoffEn = "Sun • 15:00 EAT",
      kickoffAm = "እሁድ • 9:00 ሰዓት",
      stadium = "Bahir Dar Stadium",
    ),
    UpcomingMatch(
      id = "ucl_rma_bay",
      leagueId = "champions_league",
      homeTeam = "Real Madrid",
      homeShort = "RMA",
      awayTeam = "Bayern Munich",
      awayShort = "BAY",
      kickoffEn = "Tue • 23:00 EAT",
      kickoffAm = "ማክሰኞ • 5:00 ምሽት",
      stadium = "Santiago Bernabeu",
    ),
    UpcomingMatch(
      id = "ucl_bar_psg",
      leagueId = "champions_league",
      homeTeam = "Barcelona",
      homeShort = "BAR",
      awayTeam = "Paris SG",
      awayShort = "PSG",
      kickoffEn = "Wed • 23:00 EAT",
      kickoffAm = "ረቡዕ • 5:00 ምሽት",
      stadium = "Estadi Olimpic",
    ),
    UpcomingMatch(
      id = "lal_rma_atm",
      leagueId = "la_liga",
      homeTeam = "Atletico Madrid",
      homeShort = "ATM",
      awayTeam = "Real Sociedad",
      awayShort = "RSO",
      kickoffEn = "Sat • 22:00 EAT",
      kickoffAm = "ቅዳሜ • 4:00 ምሽት",
      stadium = "Metropolitano",
    ),
    UpcomingMatch(
      id = "lal_bar_vil",
      leagueId = "la_liga",
      homeTeam = "Barcelona",
      homeShort = "BAR",
      awayTeam = "Villarreal",
      awayShort = "VIL",
      kickoffEn = "Sun • 20:15 EAT",
      kickoffAm = "እሁድ • 2:15 ምሽት",
      stadium = "Montjuic",
    ),
    UpcomingMatch(
      id = "ser_int_mil",
      leagueId = "serie_a",
      homeTeam = "Inter Milan",
      homeShort = "INT",
      awayTeam = "AC Milan",
      awayShort = "MIL",
      kickoffEn = "Sun • 22:45 EAT",
      kickoffAm = "እሁድ • 4:45 ምሽት",
      stadium = "San Siro",
    ),
    UpcomingMatch(
      id = "ser_juv_nap",
      leagueId = "serie_a",
      homeTeam = "Juventus",
      homeShort = "JUV",
      awayTeam = "Napoli",
      awayShort = "NAP",
      kickoffEn = "Sat • 20:00 EAT",
      kickoffAm = "ቅዳሜ • 2:00 ምሽት",
      stadium = "Allianz Stadium",
    ),
    UpcomingMatch(
      id = "bun_bvb_lev",
      leagueId = "bundesliga",
      homeTeam = "Dortmund",
      homeShort = "BVB",
      awayTeam = "Leverkusen",
      awayShort = "B04",
      kickoffEn = "Sat • 20:30 EAT",
      kickoffAm = "ቅዳሜ • 2:30 ምሽት",
      stadium = "Signal Iduna Park",
    ),
    UpcomingMatch(
      id = "bun_bay_rbl",
      leagueId = "bundesliga",
      homeTeam = "Bayern Munich",
      homeShort = "BAY",
      awayTeam = "RB Leipzig",
      awayShort = "RBL",
      kickoffEn = "Sun • 18:30 EAT",
      kickoffAm = "እሁድ • 12:30 ምሽት",
      stadium = "Allianz Arena",
    ),
  )
}

object UsernameUtils {
  private val validUsernameRegex = Regex("^[a-z0-9_]{3,24}$")

  fun isValid(username: String): Boolean = validUsernameRegex.matches(username)

  fun generateDefault(displayName: String?, email: String?, uid: String): String {
    val rawSeed = email?.substringBefore('@')?.takeIf { it.isNotBlank() }
      ?: displayName?.takeIf { it.isNotBlank() }
      ?: "predictor"
    val sanitized = rawSeed
      .lowercase()
      .replace(Regex("[^a-z0-9_]+"), "_")
      .trim('_')
      .take(16)
      .ifBlank { "predictor" }
    val suffix = uid.lowercase().replace(Regex("[^a-z0-9]"), "").take(4).ifBlank { "ww" }
    val candidate = "${sanitized}_$suffix".take(24)
    return if (candidate.length >= 3) candidate else "user_$suffix".take(24)
  }

  fun sanitizeInput(raw: String): String =
    raw.lowercase().replace(Regex("[^a-z0-9_]"), "").take(24)
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val username: String = "",
  val displayName: String = "",
  val bio: String = "",
  val favoriteClub: String = "",
  val favoriteLeagueId: String = "premier_league",
  val avatarUrl: String = "preset:neon_shield",
  val weeklyPoints: Long = 0L,
  val monthlyPoints: Long = 0L,
  val totalPredictions: Long = 0L,
  val postsCount: Long = 0L,
  val visibility: String = "PUBLIC",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MatchPrediction(
  @DocumentId val id: String = "",
  val userId: String = "",
  val matchId: String = "",
  val leagueId: String = "",
  val leagueName: String = "",
  val homeTeam: String = "",
  val awayTeam: String = "",
  val kickoffLabel: String = "",
  val predictedHomeScore: Long = 0L,
  val predictedAwayScore: Long = 0L,
  val note: String = "",
  val status: String = "SUBMITTED",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
  @DocumentId val id: String = "",
  val authorId: String = "",
  val authorUsername: String = "",
  val authorName: String = "",
  val authorAvatarUrl: String = "",
  val leagueId: String = "general",
  val title: String = "",
  val content: String = "",
  val matchTag: String = "",
  val likesCount: Long = 0L,
  val commentsCount: Long = 0L,
  val lastCommentId: String = "",
  val visibility: String = "PUBLIC",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PostComment(
  @DocumentId val id: String = "",
  val postId: String = "",
  val authorId: String = "",
  val authorUsername: String = "",
  val authorName: String = "",
  val authorAvatarUrl: String = "",
  val text: String = "",
  val visibility: String = "PUBLIC",
  @ServerTimestamp val createdAt: Timestamp? = null,
)
