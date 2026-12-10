package com.example

import com.example.i18n.AmharicStrings
import com.example.i18n.AppLanguage
import com.example.i18n.EnglishStrings
import com.example.i18n.strings
import com.example.model.SampleFootballData
import com.example.model.UsernameUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekendWinUnitTest {

  @Test
  fun usernameUtils_validatesHandleRules() {
    assertTrue(UsernameUtils.isValid("abebe_10"))
    assertTrue(UsernameUtils.isValid("abc"))
    assertTrue(UsernameUtils.isValid("a".repeat(24)))

    assertFalse(UsernameUtils.isValid("ab"))
    assertFalse(UsernameUtils.isValid("a".repeat(25)))
    assertFalse(UsernameUtils.isValid("Abebe"))
    assertFalse(UsernameUtils.isValid("abebe-10"))
    assertFalse(UsernameUtils.isValid("abebe 10"))
  }

  @Test
  fun usernameUtils_sanitizeAndGenerateDefaultProduceValidHandles() {
    val sanitized = UsernameUtils.sanitizeInput("Abebe!@# 123_FC")
    assertEquals("abebe123_fc", sanitized)
    assertTrue(UsernameUtils.isValid(sanitized))

    val fromEmail = UsernameUtils.generateDefault("Abebe Bikila", "abebe.b@example.com", "UID987654")
    assertTrue(UsernameUtils.isValid(fromEmail))

    val fromBlank = UsernameUtils.generateDefault("", null, "X")
    assertTrue(UsernameUtils.isValid(fromBlank))
  }

  @Test
  fun sampleFootballData_hasAllSixLeaguesAndSampleFixtures() {
    assertEquals(6, SampleFootballData.leagues.size)
    val matchIds = SampleFootballData.upcomingMatches.map { it.id }
    assertEquals(matchIds.size, matchIds.toSet().size)

    SampleFootballData.leagues.forEach { league ->
      val leagueMatches = SampleFootballData.upcomingMatches.filter { it.leagueId == league.id }
      assertTrue("League ${league.id} should have sample fixtures", leagueMatches.isNotEmpty())
      leagueMatches.forEach { match ->
        assertTrue("Match ${match.id} must be explicitly labeled sample data", match.isSampleData)
      }
    }
  }

  @Test
  fun appStrings_allEnglishAndAmharicValuesArePopulated() {
    val en = AppLanguage.EN.strings()
    val am = AppLanguage.AM.strings()
    assertEquals(EnglishStrings, en)
    assertEquals(AmharicStrings, am)

    assertTrue(en.appTitle.isNotBlank())
    assertTrue(am.appTitle.isNotBlank())
    assertTrue(en.usernameLabel.isNotBlank())
    assertTrue(am.usernameLabel.isNotBlank())
    assertTrue(en.editPost.isNotBlank())
    assertTrue(am.editPost.isNotBlank())
    assertTrue(en.yourRankLabel.isNotBlank())
    assertTrue(am.yourRankLabel.isNotBlank())
  }
}
