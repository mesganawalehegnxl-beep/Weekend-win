package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthScreen
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.WeekendWinRepository
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.strings
import com.example.model.SampleFootballData
import com.example.model.UiState
import com.example.model.UpcomingMatch
import com.example.ui.components.PredictionBottomSheet
import com.example.ui.components.WeekendWinTopBar
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LeaguesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.NightTurf
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WeekendWinTheme
import com.example.viewmodel.DashboardViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private object Routes {
  const val HOME = "home"
  const val LEAGUES = "leagues"
  const val COMMUNITY = "community"
  const val LEADERBOARD = "leaderboard"
  const val PROFILE = "profile"
}

private data class NavTab(
  val route: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
  val labelProvider: @Composable () -> String,
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    val languageStore = com.example.i18n.LanguageStore(applicationContext)

    setContent {
      val language by languageStore.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)
      val scope = rememberCoroutineScope()
      val context = LocalContext.current
      val credentialManager = remember(context) { CredentialManager.create(context) }

      val onChangeLanguage: (AppLanguage) -> Unit = { newLang ->
        scope.launch { languageStore.setLanguage(newLang) }
      }

      CompositionLocalProvider(LocalAppStrings provides language.strings()) {
        WeekendWinTheme(isAmharic = language == AppLanguage.AM) {
          WeekendWinRoot(
            language = language,
            onLanguageChange = onChangeLanguage,
            credentialManager = credentialManager,
          )
        }
      }
    }
  }
}

@Composable
private fun WeekendWinRoot(
  language: AppLanguage,
  onLanguageChange: (AppLanguage) -> Unit,
  credentialManager: CredentialManager,
  auth: FirebaseAuth = Firebase.auth,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {},
      onUnauthenticated = {},
      scope = scope,
    )
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      language = language,
      onLanguageChange = onLanguageChange,
      onAuthSuccess = {},
    )
  } else {
    key(user.uid) {
      AuthenticatedDashboard(
        user = user,
        language = language,
        onLanguageChange = onLanguageChange,
        credentialManager = credentialManager,
      )
    }
  }
}

@Composable
private fun AuthenticatedDashboard(
  user: FirebaseUser,
  language: AppLanguage,
  onLanguageChange: (AppLanguage) -> Unit,
  credentialManager: CredentialManager,
) {
  val strings = LocalAppStrings.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val viewModel: DashboardViewModel = viewModel(
    key = user.uid,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing from CreationExtras" }
        val databaseId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        val repository = WeekendWinRepository(db)
        DashboardViewModel(
          repository = repository,
          currentUserId = user.uid,
          initialDisplayName = user.displayName ?: "Predictor",
          initialEmail = user.email,
          initialPhotoUrl = user.photoUrl?.toString(),
          initialLanguageCode = language.code,
        )
      }
    },
  )

  val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
  val predictionsState by viewModel.predictions.collectAsStateWithLifecycle()
  val leaderboardState by viewModel.leaderboard.collectAsStateWithLifecycle()
  val postsState by viewModel.posts.collectAsStateWithLifecycle()
  val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
  val activeCommentPostId by viewModel.activeCommentPostId.collectAsStateWithLifecycle()
  val activeCommentsState by viewModel.activeComments.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  var matchToPredict by remember { mutableStateOf<UpcomingMatch?>(null) }
  var communityLeagueFilter by remember { mutableStateOf("all") }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  val handleLanguageChange: (AppLanguage) -> Unit = { newLang ->
    onLanguageChange(newLang)
    viewModel.syncLanguagePreference(newLang.code)
  }

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME

  val tabs = remember {
    listOf(
      NavTab(Routes.HOME, Icons.Filled.Home, Icons.Outlined.Home, "nav_home") {
        LocalAppStrings.current.navHome
      },
      NavTab(Routes.LEAGUES, Icons.Filled.Public, Icons.Outlined.Public, "nav_leagues") {
        LocalAppStrings.current.navLeagues
      },
      NavTab(Routes.COMMUNITY, Icons.Filled.Forum, Icons.Outlined.Forum, "nav_community") {
        LocalAppStrings.current.navCommunity
      },
      NavTab(Routes.LEADERBOARD, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_leaderboard") {
        LocalAppStrings.current.navLeaderboard
      },
      NavTab(Routes.PROFILE, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile") {
        LocalAppStrings.current.navProfile
      },
    )
  }

  val navigateToTab: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = PitchBlack,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        WeekendWinTopBar(
          currentLanguage = language,
          onSelectLanguage = handleLanguageChange,
        )
      },
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar(
            containerColor = NightTurf,
            contentColor = NeonGreen,
            modifier = Modifier.navigationBarsPadding(),
          ) {
            tabs.forEach { tab ->
              val selected = currentRoute == tab.route
              val label = tab.labelProvider()
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = {
                  Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = NeonGreen,
                  selectedTextColor = NeonGreen,
                  indicatorColor = NeonGreenContainer,
                  unselectedIconColor = TextSecondary,
                  unselectedTextColor = TextSecondary,
                ),
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useNavigationRail) {
          NavigationRail(
            containerColor = NightTurf,
            contentColor = NeonGreen,
          ) {
            tabs.forEach { tab ->
              val selected = currentRoute == tab.route
              val label = tab.labelProvider()
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = NeonGreen,
                  selectedTextColor = NeonGreen,
                  indicatorColor = NeonGreenContainer,
                  unselectedIconColor = TextSecondary,
                  unselectedTextColor = TextSecondary,
                ),
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f)) {
          NavHost(
            navController = navController,
            startDestination = Routes.HOME,
          ) {
            composable(Routes.HOME) {
              HomeScreen(
                language = language,
                profileState = profileState,
                predictionsState = predictionsState,
                onSelectMatchToPredict = { match -> matchToPredict = match },
                onRetry = viewModel::retryAll,
              )
            }
            composable(Routes.LEAGUES) {
              LeaguesScreen(
                language = language,
                predictionsState = predictionsState,
                onSelectMatchToPredict = { match -> matchToPredict = match },
                onOpenLeagueCommunity = { leagueId ->
                  communityLeagueFilter = leagueId
                  navigateToTab(Routes.COMMUNITY)
                },
              )
            }
            composable(Routes.COMMUNITY) {
              CommunityScreen(
                language = language,
                currentUserId = user.uid,
                selectedLeagueFilter = communityLeagueFilter,
                onSelectLeagueFilter = { communityLeagueFilter = it },
                postsState = postsState,
                leaderboardState = leaderboardState,
                likedPostIds = likedPostIds,
                activeCommentPostId = activeCommentPostId,
                commentsState = activeCommentsState,
                isBusy = isBusy,
                onCreatePost = { leagueId, title, content, matchTag, onDone ->
                  viewModel.createPost(
                    leagueId = leagueId,
                    title = title,
                    content = content,
                    matchTag = matchTag,
                    successMessage = strings.postCreatedToast,
                    onDone = onDone,
                  )
                },
                onEditPost = { postId, leagueId, title, content, matchTag, onDone ->
                  viewModel.editPost(
                    postId = postId,
                    leagueId = leagueId,
                    title = title,
                    content = content,
                    matchTag = matchTag,
                    successMessage = strings.postUpdatedToast,
                    onDone = onDone,
                  )
                },
                onToggleLike = { postId -> viewModel.togglePostLike(postId) },
                onDeletePost = { postId -> viewModel.deletePost(postId, strings.postDeletedToast) },
                onOpenComments = { postId -> viewModel.openCommentsForPost(postId) },
                onAddComment = { postId, text, onDone -> viewModel.addComment(postId, text, onDone) },
                onDeleteComment = { postId, commentId -> viewModel.deleteComment(postId, commentId) },
                onRetry = viewModel::retryAll,
              )
            }
            composable(Routes.LEADERBOARD) {
              LeaderboardScreen(
                language = language,
                currentUserId = user.uid,
                leaderboardState = leaderboardState,
                onRetry = viewModel::retryAll,
              )
            }
            composable(Routes.PROFILE) {
              ProfileScreen(
                language = language,
                fallbackDisplayName = user.displayName ?: "Predictor",
                profileState = profileState,
                predictionsState = predictionsState,
                isBusy = isBusy,
                onLanguageChange = handleLanguageChange,
                onUpdateProfile = { username, name, bio, club, leagueId, avatar, onDone ->
                  viewModel.updateProfile(
                    username = username,
                    displayName = name,
                    bio = bio,
                    favoriteClub = club,
                    favoriteLeagueId = leagueId,
                    avatarUrl = avatar,
                    successMessage = strings.profileUpdatedToast,
                    onDone = onDone,
                  )
                },
                onEditPredictionMatch = { match -> matchToPredict = match },
                onRetry = viewModel::retryAll,
                onSignOut = {
                  signOutUser(
                    credentialManager = credentialManager,
                    scope = scope,
                  )
                },
              )
            }
          }
        }
      }
    }
  }

  val activeMatch = matchToPredict
  if (activeMatch != null) {
    val existingPrediction = (predictionsState as? UiState.Success)?.data
      ?.firstOrNull { it.matchId == activeMatch.id }
    val leagueName = SampleFootballData.leagueById(activeMatch.leagueId)?.displayName(language)
      ?: activeMatch.leagueId

    PredictionBottomSheet(
      match = activeMatch,
      existingPrediction = existingPrediction,
      language = language,
      isBusy = isBusy,
      onDismiss = { matchToPredict = null },
      onSubmit = { homeScore, awayScore, note ->
        viewModel.submitPrediction(
          match = activeMatch,
          leagueName = leagueName,
          kickoffLabel = activeMatch.kickoffLabel(language),
          homeScore = homeScore,
          awayScore = awayScore,
          note = note,
          successMessage = strings.predictionSavedToast,
          onDone = { matchToPredict = null },
        )
      },
    )
  }
}
