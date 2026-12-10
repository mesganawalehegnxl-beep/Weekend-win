package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CommunityPost
import com.example.model.MatchPrediction
import com.example.model.PostComment
import com.example.model.PublicProfile
import com.example.model.UpcomingMatch
import com.example.model.UsernameUtils
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

class WeekendWinRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private val initMutex = Mutex()

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  private fun <T> Flow<T>.logFirestoreErrors(
    operationType: OperationType,
    path: String,
    expectedUid: String,
  ): Flow<T> =
    catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val exceptionToLog = firestoreError ?: (error as? Exception)
      if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
        handleFirestoreError(exceptionToLog, operationType, path)
      }
      throw error
    }

  suspend fun ensureUserInitialized(
    uid: String,
    displayName: String,
    email: String?,
    photoUrl: String?,
    preferredLanguage: String,
  ): Result<Unit> = initMutex.withLock {
    val privateUserPath = "users/$uid"
    try {
      val currentUid = requireUserId()
      check(currentUid == uid) { "Signed-in user changed; refusing cross-user write." }
      val safeName = displayName.trim().ifBlank { "Predictor" }.take(50)
      val safeLang = if (preferredLanguage == "am") "am" else "en"
      val defaultUsername = UsernameUtils.generateDefault(safeName, email, uid)

      val userRef = db.collection("users").document(uid)
      val userSnap = userRef.get().await()
      if (!userSnap.exists()) {
        val privatePayload = mapOf(
          "userId" to uid,
          "username" to defaultUsername,
          "displayName" to safeName,
          "email" to email?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
          "favoriteLeagueId" to "premier_league",
          "preferredLanguage" to safeLang,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        userRef.set(privatePayload).await()
      } else if (userSnap.getString("username").isNullOrBlank()) {
        userRef.update(
          mapOf(
            "username" to defaultUsername,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }

      val profileRef = db.collection("public_profiles").document(uid)
      val profileSnap = profileRef.get().await()
      if (!profileSnap.exists()) {
        val safeAvatar = photoUrl?.trim()?.take(60000)?.takeIf { it.isNotEmpty() } ?: "preset:neon_shield"
        val publicPayload = mapOf(
          "userId" to uid,
          "username" to defaultUsername,
          "displayName" to safeName,
          "bio" to "Weekend Win Predictor",
          "favoriteClub" to "",
          "favoriteLeagueId" to "premier_league",
          "avatarUrl" to safeAvatar,
          "weeklyPoints" to 0L,
          "monthlyPoints" to 0L,
          "totalPredictions" to 0L,
          "postsCount" to 0L,
          "visibility" to "PUBLIC",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        profileRef.set(publicPayload).await()
      } else if (profileSnap.getString("username").isNullOrBlank()) {
        profileRef.update(
          mapOf(
            "username" to defaultUsername,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, privateUserPath)
      Result.failure(e)
    }
  }

  private suspend fun ensureProfileDocumentReady(uid: String) {
    val profileSnap = db.collection("public_profiles").document(uid).get().await()
    if (!profileSnap.exists()) {
      val user = auth.currentUser
      ensureUserInitialized(
        uid = uid,
        displayName = user?.displayName ?: "Predictor",
        email = user?.email,
        photoUrl = user?.photoUrl?.toString(),
        preferredLanguage = "en",
      ).getOrThrow()
    }
  }

  fun observePublicProfile(uid: String): Flow<PublicProfile?> = flow {
    val currentUid = requireUserId()
    check(currentUid == uid)
    val path = "public_profiles/$uid"
    emitAll(
      db.collection("public_profiles").document(uid)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .logFirestoreErrors(OperationType.GET, path, uid)
    )
  }

  fun observeLeaderboard(uid: String): Flow<List<PublicProfile>> = flow {
    val currentUid = requireUserId()
    check(currentUid == uid)
    val path = "public_profiles"
    emitAll(
      db.collection("public_profiles")
        .whereEqualTo("visibility", "PUBLIC")
        .limit(100)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logFirestoreErrors(OperationType.LIST, path, uid)
    )
  }

  fun observePredictions(uid: String): Flow<List<MatchPrediction>> = flow {
    val currentUid = requireUserId()
    check(currentUid == uid)
    val path = "users/$uid/predictions"
    emitAll(
      db.collection("users").document(uid).collection("predictions")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(MatchPrediction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(OperationType.LIST, path, uid)
    )
  }

  fun observePosts(uid: String): Flow<List<CommunityPost>> = flow {
    val currentUid = requireUserId()
    check(currentUid == uid)
    val path = "posts"
    emitAll(
      db.collection("posts")
        .whereEqualTo("visibility", "PUBLIC")
        .limit(100)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(OperationType.LIST, path, uid)
    )
  }

  fun observeLikedPostIds(uid: String): Flow<Set<String>> = flow {
    val currentUid = requireUserId()
    check(currentUid == uid)
    val path = "users/$uid/liked_posts"
    emitAll(
      db.collection("users").document(uid).collection("liked_posts")
        .snapshots()
        .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
        .logFirestoreErrors(OperationType.LIST, path, uid)
    )
  }

  fun observeComments(uid: String, postId: String): Flow<List<PostComment>> = flow {
    val currentUid = requireUserId()
    check(currentUid == uid)
    val path = "posts/$postId/comments"
    emitAll(
      db.collection("posts").document(postId).collection("comments")
        .whereEqualTo("visibility", "PUBLIC")
        .limit(100)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(OperationType.LIST, path, uid)
    )
  }

  suspend fun submitPrediction(
    match: UpcomingMatch,
    leagueName: String,
    kickoffLabel: String,
    homeScore: Int,
    awayScore: Int,
    note: String,
  ): Result<Unit> {
    var path = "users/unauthenticated/predictions/${match.id}"
    return try {
      val uid = requireUserId()
      ensureProfileDocumentReady(uid)
      val boundedHome = homeScore.coerceIn(0, 20).toLong()
      val boundedAway = awayScore.coerceIn(0, 20).toLong()
      val cleanNote = note.trim().take(160)
      val predRef = db.collection("users").document(uid).collection("predictions").document(match.id)
      val profileRef = db.collection("public_profiles").document(uid)
      path = predRef.path

      val existing = predRef.get().await()
      if (existing.exists()) {
        val updatePayload = mapOf(
          "predictedHomeScore" to boundedHome,
          "predictedAwayScore" to boundedAway,
          "note" to cleanNote,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        predRef.update(updatePayload).await()
      } else {
        val createPayload = mapOf(
          "userId" to uid,
          "matchId" to match.id,
          "leagueId" to match.leagueId,
          "leagueName" to leagueName.take(60).ifBlank { match.leagueId },
          "homeTeam" to match.homeTeam.take(60),
          "awayTeam" to match.awayTeam.take(60),
          "kickoffLabel" to kickoffLabel.take(60),
          "predictedHomeScore" to boundedHome,
          "predictedAwayScore" to boundedAway,
          "note" to cleanNote,
          "status" to "SUBMITTED",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        val batch = db.batch()
        batch.set(predRef, createPayload)
        batch.update(
          profileRef,
          mapOf(
            "weeklyPoints" to FieldValue.increment(10L),
            "monthlyPoints" to FieldValue.increment(10L),
            "totalPredictions" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        batch.commit().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun createPost(
    authorUsername: String,
    authorName: String,
    authorAvatarUrl: String,
    leagueId: String,
    title: String,
    content: String,
    matchTag: String,
  ): Result<Unit> {
    var path = "posts"
    return try {
      val uid = requireUserId()
      ensureProfileDocumentReady(uid)
      val cleanTitle = title.trim().take(100)
      val cleanContent = content.trim().take(1000)
      require(cleanTitle.isNotEmpty()) { "Post headline cannot be empty." }
      require(cleanContent.isNotEmpty()) { "Post content cannot be empty." }

      val postRef = db.collection("posts").document()
      val profileRef = db.collection("public_profiles").document(uid)
      path = postRef.path

      val validUsername = authorUsername.takeIf { UsernameUtils.isValid(it) }
      val payload = mapOf(
        "authorId" to uid,
        "authorUsername" to validUsername,
        "authorName" to authorName.trim().ifBlank { "Predictor" }.take(50),
        "authorAvatarUrl" to authorAvatarUrl.take(60000).takeIf { it.isNotBlank() },
        "leagueId" to leagueId.trim().ifBlank { "general" }.take(40),
        "title" to cleanTitle,
        "content" to cleanContent,
        "matchTag" to matchTag.trim().take(80).takeIf { it.isNotEmpty() },
        "likesCount" to 0L,
        "commentsCount" to 0L,
        "visibility" to "PUBLIC",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }

      val batch = db.batch()
      batch.set(postRef, payload)
      batch.update(
        profileRef,
        mapOf(
          "postsCount" to FieldValue.increment(1L),
          "weeklyPoints" to FieldValue.increment(5L),
          "monthlyPoints" to FieldValue.increment(5L),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun editPost(
    postId: String,
    leagueId: String,
    title: String,
    content: String,
    matchTag: String,
  ): Result<Unit> {
    val path = "posts/$postId"
    return try {
      requireUserId()
      require(postId.isNotBlank())
      val cleanTitle = title.trim().take(100)
      val cleanContent = content.trim().take(1000)
      require(cleanTitle.isNotEmpty()) { "Post headline cannot be empty." }
      require(cleanContent.isNotEmpty()) { "Post content cannot be empty." }

      db.collection("posts").document(postId).update(
        mapOf(
          "leagueId" to leagueId.trim().ifBlank { "general" }.take(40),
          "title" to cleanTitle,
          "content" to cleanContent,
          "matchTag" to matchTag.trim().take(80),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deletePost(postId: String): Result<Unit> {
    val path = "posts/$postId"
    return try {
      requireUserId()
      require(postId.isNotBlank())
      db.collection("posts").document(postId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun togglePostLike(postId: String, currentlyLiked: Boolean): Result<Unit> {
    val path = "posts/$postId"
    return try {
      val uid = requireUserId()
      require(postId.isNotBlank())
      val postRef = db.collection("posts").document(postId)
      val markerRef = db.collection("users").document(uid).collection("liked_posts").document(postId)
      val batch = db.batch()
      if (currentlyLiked) {
        batch.delete(markerRef)
        batch.update(
          postRef,
          mapOf(
            "likesCount" to FieldValue.increment(-1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      } else {
        batch.set(
          markerRef,
          mapOf(
            "userId" to uid,
            "postId" to postId,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        batch.update(
          postRef,
          mapOf(
            "likesCount" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun addComment(
    postId: String,
    authorUsername: String,
    authorName: String,
    authorAvatarUrl: String,
    text: String,
  ): Result<Unit> {
    var path = "posts/$postId/comments"
    return try {
      val uid = requireUserId()
      val cleanText = text.trim().take(500)
      require(cleanText.isNotEmpty()) { "Comment cannot be empty." }
      val postRef = db.collection("posts").document(postId)
      val commentRef = postRef.collection("comments").document()
      path = commentRef.path

      val validUsername = authorUsername.takeIf { UsernameUtils.isValid(it) }
      val commentPayload = mapOf(
        "postId" to postId,
        "authorId" to uid,
        "authorUsername" to validUsername,
        "authorName" to authorName.trim().ifBlank { "Predictor" }.take(50),
        "authorAvatarUrl" to authorAvatarUrl.take(60000).takeIf { it.isNotBlank() },
        "text" to cleanText,
        "visibility" to "PUBLIC",
        "createdAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }

      val batch = db.batch()
      batch.set(commentRef, commentPayload)
      batch.update(
        postRef,
        mapOf(
          "commentsCount" to FieldValue.increment(1L),
          "lastCommentId" to commentRef.id,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteComment(postId: String, commentId: String): Result<Unit> {
    val path = "posts/$postId/comments/$commentId"
    return try {
      requireUserId()
      require(postId.isNotBlank() && commentId.isNotBlank())
      val postRef = db.collection("posts").document(postId)
      val commentRef = postRef.collection("comments").document(commentId)
      val postSnap = postRef.get().await()
      val currentCount = postSnap.getLong("commentsCount") ?: 0L

      val batch = db.batch()
      batch.delete(commentRef)
      if (currentCount > 0L) {
        batch.update(
          postRef,
          mapOf(
            "commentsCount" to FieldValue.increment(-1L),
            "lastCommentId" to commentId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun updateProfile(
    username: String,
    displayName: String,
    bio: String,
    favoriteClub: String,
    favoriteLeagueId: String,
    avatarUrl: String,
  ): Result<Unit> {
    var path = "public_profiles"
    return try {
      val uid = requireUserId()
      ensureProfileDocumentReady(uid)

      val cleanUsername = UsernameUtils.sanitizeInput(username)
      require(UsernameUtils.isValid(cleanUsername)) {
        "Username must be 3–24 lowercase letters, numbers, or underscores."
      }
      val cleanName = displayName.trim().ifBlank { "Predictor" }.take(50)
      val cleanBio = bio.trim().take(200)
      val cleanClub = favoriteClub.trim().take(50)
      val cleanLeague = favoriteLeagueId.trim().ifBlank { "premier_league" }.take(40)
      val cleanAvatar = avatarUrl.trim().take(60000)

      val profileRef = db.collection("public_profiles").document(uid)
      val userRef = db.collection("users").document(uid)
      path = profileRef.path

      val batch = db.batch()
      batch.update(
        profileRef,
        mapOf(
          "username" to cleanUsername,
          "displayName" to cleanName,
          "bio" to cleanBio,
          "favoriteClub" to cleanClub,
          "favoriteLeagueId" to cleanLeague,
          "avatarUrl" to cleanAvatar,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      if (userRef.get().await().exists()) {
        batch.update(
          userRef,
          mapOf(
            "username" to cleanUsername,
            "displayName" to cleanName,
            "favoriteLeagueId" to cleanLeague,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updatePreferredLanguage(languageCode: String): Result<Unit> {
    var path = "users"
    return try {
      val uid = auth.currentUser?.uid ?: return Result.success(Unit)
      val safeLang = if (languageCode == "am") "am" else "en"
      val userRef = db.collection("users").document(uid)
      path = userRef.path
      if (userRef.get().await().exists()) {
        userRef.update(
          mapOf(
            "preferredLanguage" to safeLang,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }
}
