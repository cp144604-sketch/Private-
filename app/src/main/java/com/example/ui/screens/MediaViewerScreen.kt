package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.data.VaultCategory
import com.example.data.VaultItemEntity
import com.example.data.VaultRepository
import com.example.i18n.LocalStrings
import com.example.ui.VaultViewModel
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultBlack
import com.example.ui.theme.VaultBorder
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultPurple
import com.example.ui.theme.VaultPurpleBright
import com.example.ui.theme.VaultRose
import com.example.ui.theme.VaultSurface
import com.example.ui.theme.VaultSurfaceElevated
import java.io.File
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaViewerScreen(
  item: VaultItemEntity,
  viewModel: VaultViewModel,
  onBack: () -> Unit,
  onExportItem: (VaultItemEntity) -> Unit,
  onItemDeleted: () -> Unit,
) {
  val strings = LocalStrings.current
  val context = LocalContext.current
  val category = runCatching { VaultCategory.valueOf(item.category) }.getOrDefault(VaultCategory.OTHER)

  var showDeleteDialog by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = VaultBlack,
    topBar = {
      TopAppBar(
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = VaultBlack.copy(alpha = 0.92f),
            titleContentColor = TextPrimary,
          ),
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close, tint = TextPrimary)
          }
        },
        title = {
          Text(
            text = item.displayName,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        actions = {
          IconButton(onClick = { onExportItem(item) }) {
            Icon(Icons.Rounded.Download, contentDescription = strings.exportFile, tint = TextPrimary)
          }
          IconButton(onClick = { showDeleteDialog = true }) {
            Icon(Icons.Rounded.Delete, contentDescription = strings.deleteFile, tint = VaultRose)
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding).navigationBarsPadding(),
      contentAlignment = Alignment.Center,
    ) {
      when {
        category == VaultCategory.PHOTOS -> PhotoViewerContent(item = item, viewModel = viewModel)
        category == VaultCategory.VIDEOS -> VideoPlayerContent(item = item, viewModel = viewModel)
        category == VaultCategory.AUDIO -> AudioPlayerContent(item = item, viewModel = viewModel)
        item.originalExtension.lowercase(Locale.US) == "pdf" ->
          PdfViewerContent(item = item, viewModel = viewModel)
        item.originalExtension.lowercase(Locale.US) in
          setOf("txt", "csv", "json", "md", "log", "xml") ->
          TextDocumentViewerContent(item = item, viewModel = viewModel)
        else ->
          GenericDocumentViewerContent(
            item = item,
            viewModel = viewModel,
            onOpenExternal = { file ->
              val uri =
                FileProvider.getUriForFile(
                  context,
                  "${context.packageName}.fileprovider",
                  file,
                )
              val intent =
                Intent(Intent.ACTION_VIEW).apply {
                  setDataAndType(uri, item.mimeType.ifBlank { "*/*" })
                  addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
              try {
                viewModel.setSuppressNextBackgroundLock(true)
                context.startActivity(intent)
              } catch (_: ActivityNotFoundException) {
                viewModel.setSuppressNextBackgroundLock(false)
              }
            },
          )
      }
    }
  }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      containerColor = VaultSurface,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = { Text(strings.permanentDeleteTitle) },
      text = { Text(strings.permanentDeleteWarning) },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteItems(listOf(item.id))
            showDeleteDialog = false
            onItemDeleted()
          },
          colors = ButtonDefaults.buttonColors(containerColor = VaultRose),
        ) {
          Text(strings.delete)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) {
          Text(strings.cancel, color = TextSecondary)
        }
      },
    )
  }
}

@Composable
private fun PhotoViewerContent(item: VaultItemEntity, viewModel: VaultViewModel) {
  var imageBitmap by remember(item.id) { mutableStateOf<ImageBitmap?>(null) }
  var scale by remember { mutableFloatStateOf(1f) }
  var offsetX by remember { mutableFloatStateOf(0f) }
  var offsetY by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(item.id) {
    val bytes = viewModel.repository.decryptToByteArray(item)
    imageBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
  }

  val bmp = imageBitmap
  if (bmp == null) {
    CircularProgressIndicator(color = VaultPurple)
  } else {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.fillMaxSize()
          .pointerInput(Unit) {
            detectTapGestures(
              onDoubleTap = {
                scale = if (scale > 1.2f) 1f else 2.2f
                offsetX = 0f
                offsetY = 0f
              }
            )
          }
          .pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
              val newScale = (scale * zoom).coerceIn(1f, 5f)
              scale = newScale
              if (newScale > 1f) {
                offsetX += pan.x
                offsetY += pan.y
              } else {
                offsetX = 0f
                offsetY = 0f
              }
            }
          },
    ) {
      Image(
        bitmap = bmp,
        contentDescription = item.displayName,
        contentScale = ContentScale.Fit,
        modifier =
          Modifier.fillMaxSize().graphicsLayer(
            scaleX = scale,
            scaleY = scale,
            translationX = offsetX,
            translationY = offsetY,
          ),
      )
    }
  }
}

@Composable
private fun VideoPlayerContent(item: VaultItemEntity, viewModel: VaultViewModel) {
  val context = LocalContext.current
  var tempFile by remember(item.id) { mutableStateOf<File?>(null) }

  LaunchedEffect(item.id) {
    tempFile = viewModel.repository.decryptToTempPreviewFile(item)
  }

  val file = tempFile
  if (file == null) {
    CircularProgressIndicator(color = VaultPurple)
  } else {
    val exoPlayer =
      remember(file.absolutePath) {
        ExoPlayer.Builder(context).build().apply {
          setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
          prepare()
          playWhenReady = true
        }
      }

    DisposableEffect(file.absolutePath) {
      onDispose {
        exoPlayer.release()
        file.delete()
      }
    }

    AndroidView(
      factory = { ctx ->
        PlayerView(ctx).apply {
          player = exoPlayer
          useController = true
        }
      },
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Composable
private fun AudioPlayerContent(item: VaultItemEntity, viewModel: VaultViewModel) {
  val strings = LocalStrings.current
  val context = LocalContext.current
  var tempFile by remember(item.id) { mutableStateOf<File?>(null) }

  LaunchedEffect(item.id) {
    tempFile = viewModel.repository.decryptToTempPreviewFile(item)
  }

  val file = tempFile
  if (file == null) {
    CircularProgressIndicator(color = VaultPurple)
  } else {
    val exoPlayer =
      remember(file.absolutePath) {
        ExoPlayer.Builder(context).build().apply {
          setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
          prepare()
          playWhenReady = true
        }
      }

    var isPlaying by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(1L) }

    DisposableEffect(exoPlayer) {
      val listener =
        object : Player.Listener {
          override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
          }
        }
      exoPlayer.addListener(listener)
      onDispose {
        exoPlayer.removeListener(listener)
        exoPlayer.release()
        file.delete()
      }
    }

    LaunchedEffect(exoPlayer) {
      while (true) {
        positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
        durationMs = exoPlayer.duration.takeIf { it > 0 } ?: 1L
        delay(250L)
      }
    }

    VaultCard(
      modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(24.dp),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(96.dp)
              .clip(CircleShape)
              .background(VaultEmerald.copy(alpha = 0.16f)),
        ) {
          Icon(
            imageVector = Icons.Rounded.AudioFile,
            contentDescription = null,
            tint = VaultEmerald,
            modifier = Modifier.size(46.dp),
          )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = item.displayName,
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = strings.playingAudio,
          style = MaterialTheme.typography.bodySmall,
          color = VaultEmerald,
        )
        Spacer(modifier = Modifier.height(20.dp))

        Slider(
          value = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
          onValueChange = { fraction ->
            exoPlayer.seekTo((fraction * durationMs).toLong())
          },
          colors =
            SliderDefaults.colors(
              thumbColor = VaultPurpleBright,
              activeTrackColor = VaultPurple,
              inactiveTrackColor = VaultSurfaceElevated,
            ),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(formatDuration(positionMs), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
          Text(formatDuration(durationMs), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }

        Spacer(modifier = Modifier.height(18.dp))
        Button(
          onClick = {
            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
          },
          shape = CircleShape,
          colors = ButtonDefaults.buttonColors(containerColor = VaultPurple),
          modifier = Modifier.size(64.dp),
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) strings.pause else strings.play,
            modifier = Modifier.size(30.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun PdfViewerContent(item: VaultItemEntity, viewModel: VaultViewModel) {
  val strings = LocalStrings.current
  var tempFile by remember(item.id) { mutableStateOf<File?>(null) }
  var pageCount by remember { mutableIntStateOf(0) }
  var currentPageIndex by remember { mutableIntStateOf(0) }
  var pageBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
  var renderFailed by remember { mutableStateOf(false) }

  LaunchedEffect(item.id) {
    runCatching {
      val file = viewModel.repository.decryptToTempPreviewFile(item)
      tempFile = file
      ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
        PdfRenderer(pfd).use { renderer ->
          pageCount = renderer.pageCount
        }
      }
    }.onFailure {
      renderFailed = true
    }
  }

  LaunchedEffect(tempFile, currentPageIndex, pageCount) {
    val file = tempFile ?: return@LaunchedEffect
    if (pageCount <= 0) return@LaunchedEffect
    runCatching {
      ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
        PdfRenderer(pfd).use { renderer ->
          renderer.openPage(currentPageIndex.coerceIn(0, renderer.pageCount - 1)).use { page ->
            val width = (page.width * 2).coerceAtMost(1600)
            val height = (page.height * 2).coerceAtMost(2400)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            Canvas(bitmap).drawColor(AndroidColor.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            pageBitmap = bitmap.asImageBitmap()
          }
        }
      }
    }.onFailure {
      renderFailed = true
    }
  }

  DisposableEffect(item.id) {
    onDispose {
      tempFile?.delete()
    }
  }

  if (renderFailed) {
    Text(
      text = strings.unsupportedPreviewBody,
      color = TextSecondary,
      modifier = Modifier.padding(24.dp),
      textAlign = TextAlign.Center,
    )
  } else if (pageBitmap == null) {
    CircularProgressIndicator(color = VaultPurple)
  } else {
    Column(modifier = Modifier.fillMaxSize()) {
      Box(
        modifier = Modifier.weight(1f).fillMaxWidth().padding(12.dp),
        contentAlignment = Alignment.Center,
      ) {
        pageBitmap?.let { bmp ->
          Image(
            bitmap = bmp,
            contentDescription = item.displayName,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
          )
        }
      }
      if (pageCount > 1) {
        Surface(
          color = VaultSurface,
          border = BorderStroke(1.dp, VaultBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = { if (currentPageIndex > 0) currentPageIndex-- },
              enabled = currentPageIndex > 0,
            ) {
              Text(strings.previousPage)
            }
            Text(
              text = String.format(strings.pdfPageIndicator, currentPageIndex + 1, pageCount),
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
            )
            OutlinedButton(
              onClick = { if (currentPageIndex < pageCount - 1) currentPageIndex++ },
              enabled = currentPageIndex < pageCount - 1,
            ) {
              Text(strings.nextPage)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TextDocumentViewerContent(item: VaultItemEntity, viewModel: VaultViewModel) {
  var textContent by remember(item.id) { mutableStateOf<String?>(null) }

  LaunchedEffect(item.id) {
    val bytes = viewModel.repository.decryptToByteArray(item)
    textContent = String(bytes, Charsets.UTF_8)
  }

  val text = textContent
  if (text == null) {
    CircularProgressIndicator(color = VaultPurple)
  } else {
    VaultCard(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
      ) {
        Text(
          text = text,
          style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
          color = TextPrimary,
        )
      }
    }
  }
}

@Composable
private fun GenericDocumentViewerContent(
  item: VaultItemEntity,
  viewModel: VaultViewModel,
  onOpenExternal: (File) -> Unit,
) {
  val strings = LocalStrings.current
  var tempFile by remember(item.id) { mutableStateOf<File?>(null) }

  LaunchedEffect(item.id) {
    tempFile = viewModel.repository.decryptToTempPreviewFile(item)
  }

  DisposableEffect(item.id) {
    onDispose {
      tempFile?.delete()
    }
  }

  VaultCard(modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(24.dp)) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(72.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(VaultPurple.copy(alpha = 0.16f)),
      ) {
        Text(
          text = item.originalExtension.uppercase().take(5).ifBlank { "FILE" },
          style = MaterialTheme.typography.titleMedium,
          color = VaultPurpleBright,
        )
      }
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = item.displayName,
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = VaultRepository.formatFileSize(item.sizeBytes),
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = strings.unsupportedPreviewBody,
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(20.dp))
      Button(
        onClick = { tempFile?.let(onOpenExternal) },
        enabled = tempFile != null,
        colors = ButtonDefaults.buttonColors(containerColor = VaultPurple),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp),
      ) {
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(strings.openWithExternalApp)
      }
    }
  }
}

private fun formatDuration(millis: Long): String {
  val totalSec = (millis / 1000L).coerceAtLeast(0L)
  val mins = totalSec / 60L
  val secs = totalSec % 60L
  return String.format(Locale.US, "%02d:%02d", mins, secs)
}
