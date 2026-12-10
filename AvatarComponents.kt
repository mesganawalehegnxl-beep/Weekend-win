package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.AcidLime
import com.example.ui.theme.GoldTrophy
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenContainer
import com.example.ui.theme.TurfSurfaceHigh
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class PresetAvatarOption(
  val key: String,
  val label: String,
  val icon: ImageVector,
  val tint: Color,
  val bg: Color,
)

val PresetAvatars = listOf(
  PresetAvatarOption("preset:neon_shield", "Shield", Icons.Filled.Shield, NeonGreen, NeonGreenContainer),
  PresetAvatarOption("preset:golden_boot", "Trophy", Icons.Filled.EmojiEvents, GoldTrophy, Color(0xFF2D2510)),
  PresetAvatarOption("preset:addis_star", "Star", Icons.Filled.AutoAwesome, AcidLime, Color(0xFF1F2B10)),
  PresetAvatarOption("preset:pitch_captain", "Captain", Icons.Filled.MilitaryTech, Color(0xFF4ADE80), Color(0xFF102A1A)),
  PresetAvatarOption("preset:tactical_eye", "Strike", Icons.Filled.Bolt, Color(0xFF80FF72), Color(0xFF132D13)),
  PresetAvatarOption("preset:trophy_king", "Pitch", Icons.Filled.SportsSoccer, Color(0xFFE2F5E2), TurfSurfaceHigh),
)

@Composable
fun PredictorAvatar(
  avatarUrl: String,
  displayName: String,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier,
  borderColor: Color = NeonGreen.copy(alpha = 0.6f),
) {
  val preset = PresetAvatars.firstOrNull { it.key == avatarUrl }
  val decodedBase64Bitmap = remember(avatarUrl) {
    if (avatarUrl.startsWith("data:image/")) {
      try {
        val base64Part = avatarUrl.substringAfter("base64,", "")
        if (base64Part.isNotBlank()) {
          val bytes = Base64.decode(base64Part, Base64.DEFAULT)
          BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } else {
          null
        }
      } catch (_: Exception) {
        null
      }
    } else {
      null
    }
  }

  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .border(1.5.dp, borderColor, CircleShape)
      .background(preset?.bg ?: TurfSurfaceHigh),
    contentAlignment = Alignment.Center,
  ) {
    when {
      decodedBase64Bitmap != null -> {
        Image(
          bitmap = decodedBase64Bitmap,
          contentDescription = displayName,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      avatarUrl.startsWith("http://") || avatarUrl.startsWith("https://") -> {
        AsyncImage(
          model = avatarUrl,
          contentDescription = displayName,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      preset != null -> {
        Icon(
          imageVector = preset.icon,
          contentDescription = displayName,
          tint = preset.tint,
          modifier = Modifier.size(size * 0.56f),
        )
      }
      else -> {
        Icon(
          imageVector = Icons.Filled.SportsSoccer,
          contentDescription = displayName,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(size * 0.54f),
        )
      }
    }
  }
}

suspend fun compressImageUriToDataUrl(context: Context, uri: Uri): String? =
  withContext(Dispatchers.IO) {
    try {
      val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOptions)
      }
      val maxDim = maxOf(boundsOptions.outWidth, boundsOptions.outHeight).coerceAtLeast(1)
      var sampleSize = 1
      while (maxDim / sampleSize > 256) {
        sampleSize *= 2
      }
      val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOptions)
      } ?: return@withContext null

      val targetSize = 128
      val scaled = Bitmap.createScaledBitmap(decoded, targetSize, targetSize, true)
      if (scaled != decoded) decoded.recycle()

      val out = ByteArrayOutputStream()
      scaled.compress(Bitmap.CompressFormat.JPEG, 68, out)
      scaled.recycle()
      val bytes = out.toByteArray()
      val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
      val dataUrl = "data:image/jpeg;base64,$encoded"
      if (dataUrl.length <= 58000) dataUrl else null
    } catch (_: Exception) {
      null
    }
  }
