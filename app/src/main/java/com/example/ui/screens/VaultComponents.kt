package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.VaultCategory
import com.example.data.VaultItemEntity
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.VaultViewModel
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultBlack
import com.example.ui.theme.VaultBorder
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultFlame
import com.example.ui.theme.VaultPurple
import com.example.ui.theme.VaultPurpleBright
import com.example.ui.theme.VaultSurface
import com.example.ui.theme.VaultSurfaceElevated

@Composable
fun PrivateLogoBadge(
  size: Dp = 56.dp,
  showGlow: Boolean = true,
  modifier: Modifier = Modifier,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .size(size)
        .then(
          if (showGlow) {
            Modifier.drawBehind {
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors = listOf(VaultPurple.copy(alpha = 0.35f), Color.Transparent),
                    radius = this.size.maxDimension * 0.85f,
                  )
              )
            }
          } else {
            Modifier
          }
        ),
  ) {
    Image(
      painter = painterResource(id = R.drawable.private_logo),
      contentDescription = "PRIVATE Logo",
      contentScale = ContentScale.Crop,
      modifier =
        Modifier.size(size)
          .clip(RoundedCornerShape(size * 0.28f))
          .border(1.dp, VaultBorder, RoundedCornerShape(size * 0.28f)),
    )
  }
}

@Composable
fun LanguageTogglePill(
  currentLanguage: AppLanguage,
  onSelectLanguage: (AppLanguage) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = VaultSurface,
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, VaultBorder),
    modifier = modifier.testTag("language_toggle_pill"),
  ) {
    Row(
      modifier = Modifier.padding(3.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LanguageOptionChip(
        label = "EN",
        selected = currentLanguage == AppLanguage.ENGLISH,
        onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
        testTag = "lang_chip_en",
      )
      LanguageOptionChip(
        label = "ગુજ",
        selected = currentLanguage == AppLanguage.GUJARATI,
        onClick = { onSelectLanguage(AppLanguage.GUJARATI) },
        testTag = "lang_chip_gu",
      )
    }
  }
}

@Composable
private fun LanguageOptionChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.clip(RoundedCornerShape(16.dp))
        .background(if (selected) VaultPurple else Color.Transparent)
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 6.dp)
        .testTag(testTag),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = if (selected) TextPrimary else TextSecondary,
    )
  }
}

@Composable
fun VaultCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  containerColor: Color = VaultSurface,
  borderColor: Color = VaultBorder,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(20.dp)
  Surface(
    color = containerColor,
    shape = shape,
    border = BorderStroke(1.dp, borderColor),
    modifier =
      modifier.clip(shape).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
  ) {
    Column(content = content)
  }
}

@Composable
fun EncryptedThumbnailImage(
  item: VaultItemEntity,
  viewModel: VaultViewModel,
  modifier: Modifier = Modifier,
) {
  var bitmap by remember(item.id) { mutableStateOf<ImageBitmap?>(null) }

  LaunchedEffect(item.id, item.thumbnailFileName) {
    val bytes = viewModel.loadThumbnailBytes(item)
    if (bytes != null) {
      bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }
  }

  val bmp = bitmap
  if (bmp != null) {
    Image(
      bitmap = bmp,
      contentDescription = item.displayName,
      contentScale = ContentScale.Crop,
      modifier = modifier,
    )
  } else {
    Box(
      contentAlignment = Alignment.Center,
      modifier = modifier.background(VaultSurfaceElevated),
    ) {
      Icon(
        imageVector = categoryIcon(VaultCategory.valueOf(item.category)),
        contentDescription = item.displayName,
        tint = categoryAccent(VaultCategory.valueOf(item.category)),
        modifier = Modifier.size(30.dp),
      )
    }
  }
}

fun categoryIcon(category: VaultCategory): ImageVector =
  when (category) {
    VaultCategory.PHOTOS -> Icons.Rounded.Image
    VaultCategory.VIDEOS -> Icons.Rounded.VideoLibrary
    VaultCategory.DOCUMENTS -> Icons.Rounded.Description
    VaultCategory.AUDIO -> Icons.Rounded.AudioFile
    VaultCategory.OTHER -> Icons.Rounded.FolderZip
  }

fun categoryAccent(category: VaultCategory): Color =
  when (category) {
    VaultCategory.PHOTOS -> VaultPurpleBright
    VaultCategory.VIDEOS -> VaultFlame
    VaultCategory.DOCUMENTS -> VaultCyan
    VaultCategory.AUDIO -> VaultEmerald
    VaultCategory.OTHER -> VaultAmber
  }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportCategorySheet(
  onDismiss: () -> Unit,
  onPickPhotos: () -> Unit,
  onPickVideos: () -> Unit,
  onPickGalleryFolders: () -> Unit,
  onPickDocuments: () -> Unit,
  onPickAudio: () -> Unit,
  onPickOther: () -> Unit,
) {
  val strings = LocalStrings.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = VaultSurface,
    contentColor = TextPrimary,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = strings.importSheetTitle,
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
        modifier = Modifier.padding(bottom = 6.dp),
      )
      ImportOptionRow(
        icon = Icons.Rounded.Image,
        accent = VaultPurpleBright,
        title = strings.importPhotosAction,
        subtitle = strings.importPhotosDesc,
        testTag = "import_photos_option",
        onClick = {
          onPickPhotos()
          onDismiss()
        },
      )
      ImportOptionRow(
        icon = Icons.Rounded.VideoLibrary,
        accent = VaultFlame,
        title = strings.importVideosAction,
        subtitle = strings.importVideosDesc,
        testTag = "import_videos_option",
        onClick = {
          onPickVideos()
          onDismiss()
        },
      )
      ImportOptionRow(
        icon = Icons.Rounded.PhotoLibrary,
        accent = VaultPurple,
        title = strings.importGalleryFoldersAction,
        subtitle = strings.importGalleryFoldersDesc,
        testTag = "import_gallery_folders_option",
        onClick = {
          onPickGalleryFolders()
          onDismiss()
        },
      )
      ImportOptionRow(
        icon = Icons.Rounded.Description,
        accent = VaultCyan,
        title = strings.importDocumentsAction,
        subtitle = strings.importDocumentsDesc,
        testTag = "import_documents_option",
        onClick = {
          onPickDocuments()
          onDismiss()
        },
      )
      ImportOptionRow(
        icon = Icons.Rounded.AudioFile,
        accent = VaultEmerald,
        title = strings.importAudioAction,
        subtitle = strings.importAudioDesc,
        testTag = "import_audio_option",
        onClick = {
          onPickAudio()
          onDismiss()
        },
      )
      ImportOptionRow(
        icon = Icons.Rounded.FolderZip,
        accent = VaultAmber,
        title = strings.importOtherAction,
        subtitle = strings.importOtherDesc,
        testTag = "import_other_option",
        onClick = {
          onPickOther()
          onDismiss()
        },
      )
    }
  }
}

@Composable
fun ImportPickerFallbackDialog(
  onDismiss: () -> Unit,
  onTryFileBrowser: () -> Unit,
  onTryGalleryApp: () -> Unit,
) {
  val strings = LocalStrings.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = VaultSurface,
    titleContentColor = TextPrimary,
    textContentColor = TextSecondary,
    title = { Text(strings.pickerUnavailableTitle) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = strings.pickerUnavailableBody,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
        Button(
          onClick = {
            onDismiss()
            onTryFileBrowser()
          },
          colors = ButtonDefaults.buttonColors(containerColor = VaultPurple),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("fallback_file_browser_button"),
        ) {
          Text(strings.tryFileBrowserAction)
        }
        OutlinedButton(
          onClick = {
            onDismiss()
            onTryGalleryApp()
          },
          border = BorderStroke(1.dp, VaultBorder),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("fallback_gallery_app_button"),
        ) {
          Text(strings.tryGalleryAppAction, color = TextPrimary)
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.close, color = TextSecondary)
      }
    },
  )
}

@Composable
private fun ImportOptionRow(
  icon: ImageVector,
  accent: Color,
  title: String,
  subtitle: String,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    color = VaultSurfaceElevated,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, VaultBorder),
    modifier =
      Modifier.fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(44.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.16f)),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accent,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun BusyOverlayDialog(label: String) {
  Dialog(onDismissRequest = {}) {
    Surface(
      color = VaultSurface,
      shape = RoundedCornerShape(22.dp),
      border = BorderStroke(1.dp, VaultBorder),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CircularProgressIndicator(
          color = VaultPurple,
          modifier = Modifier.size(28.dp),
          strokeWidth = 3.dp,
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.bodyLarge,
          color = TextPrimary,
        )
      }
    }
  }
}

@Composable
fun OfflineEncryptionBadge(text: String) {
  Surface(
    color = VaultEmerald.copy(alpha = 0.12f),
    shape = RoundedCornerShape(50),
    border = BorderStroke(1.dp, VaultEmerald.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.Lock,
        contentDescription = null,
        tint = VaultEmerald,
        modifier = Modifier.size(14.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = VaultEmerald,
      )
    }
  }
}
