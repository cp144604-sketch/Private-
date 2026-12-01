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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VaultCategory
import com.example.data.VaultItemEntity
import com.example.data.VaultRepository
import com.example.data.VaultStats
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
  viewModel: VaultViewModel,
  stats: VaultStats,
  allItems: List<VaultItemEntity>,
  onOpenCategory: (VaultCategory) -> Unit,
  onOpenItem: (VaultItemEntity) -> Unit,
  onOpenSettings: () -> Unit,
  onLockNow: () -> Unit,
  onAddNewFile: () -> Unit,
) {
  val strings = LocalStrings.current
  var searchQuery by rememberSaveable { mutableStateOf("") }

  val filteredItems =
    remember(searchQuery, allItems) {
      if (searchQuery.isBlank()) {
        emptyList()
      } else {
        val q = searchQuery.trim().lowercase()
        allItems.filter {
          it.displayName.lowercase().contains(q) || it.originalExtension.lowercase().contains(q)
        }
      }
    }

  Scaffold(
    containerColor = VaultBlack,
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = onAddNewFile,
        containerColor = VaultPurple,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(18.dp),
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = { Text(strings.addNewFile, fontWeight = FontWeight.SemiBold) },
        modifier = Modifier.testTag("dashboard_add_file_fab"),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Top Brand Header
        item {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            PrivateLogoBadge(size = 46.dp, showGlow = false)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.appName,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = strings.offlineEncryptedBadge,
                style = MaterialTheme.typography.labelSmall,
                color = VaultEmerald,
              )
            }
            IconButton(
              onClick = onLockNow,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("dashboard_lock_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = strings.lockNow,
                tint = TextSecondary,
              )
            }
            IconButton(
              onClick = onOpenSettings,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("dashboard_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = strings.settingsTitle,
                tint = TextPrimary,
              )
            }
          }
        }

        // Welcome Banner Card
        item {
          Surface(
            color = VaultSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, VaultBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Box(
              modifier =
                Modifier.background(
                    Brush.linearGradient(
                      colors = listOf(VaultPurple.copy(alpha = 0.22f), VaultSurface)
                    )
                  )
                  .padding(18.dp)
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = strings.welcomeMessage,
                  style = MaterialTheme.typography.headlineSmall,
                  color = TextPrimary,
                )
                Text(
                  text = strings.vaultTagline,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
              }
            }
          }
        }

        // Global Search Bar
        item {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchHint, color = TextSecondary) },
            leadingIcon = {
              Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary)
            },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Rounded.Close, contentDescription = strings.clearSelection, tint = TextSecondary)
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = VaultSurface,
                unfocusedContainerColor = VaultSurface,
                focusedBorderColor = VaultPurple,
                unfocusedBorderColor = VaultBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = VaultPurpleBright,
              ),
            modifier = Modifier.fillMaxWidth().testTag("dashboard_search_input"),
          )
        }

        if (searchQuery.isNotBlank()) {
          item {
            Text(
              text = strings.searchResultsHeader,
              style = MaterialTheme.typography.titleMedium,
              color = TextSecondary,
              modifier = Modifier.padding(top = 4.dp),
            )
          }
          if (filteredItems.isEmpty()) {
            item {
              VaultCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = strings.noSearchResults,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                  modifier = Modifier.padding(20.dp),
                )
              }
            }
          } else {
            items(filteredItems, key = { it.id }) { item ->
              SearchResultRow(
                item = item,
                viewModel = viewModel,
                onClick = { onOpenItem(item) },
              )
            }
          }
        } else {
          // Bento Summary Metrics (Photos, Videos, Documents, Storage Used)
          item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                StatTile(
                  label = strings.photosLabel,
                  value = stats.photoCount.toString(),
                  icon = Icons.Rounded.Image,
                  accent = VaultPurpleBright,
                  modifier = Modifier.weight(1f).testTag("stat_photos"),
                  onClick = { onOpenCategory(VaultCategory.PHOTOS) },
                )
                StatTile(
                  label = strings.videosLabel,
                  value = stats.videoCount.toString(),
                  icon = Icons.Rounded.VideoLibrary,
                  accent = VaultFlame,
                  modifier = Modifier.weight(1f).testTag("stat_videos"),
                  onClick = { onOpenCategory(VaultCategory.VIDEOS) },
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                StatTile(
                  label = strings.documentsLabel,
                  value = stats.documentCount.toString(),
                  icon = Icons.Rounded.Description,
                  accent = VaultCyan,
                  modifier = Modifier.weight(1f).testTag("stat_documents"),
                  onClick = { onOpenCategory(VaultCategory.DOCUMENTS) },
                )
                StatTile(
                  label = strings.storageUsedLabel,
                  value = VaultRepository.formatFileSize(stats.totalBytes),
                  icon = Icons.Rounded.Storage,
                  accent = VaultEmerald,
                  modifier = Modifier.weight(1f).testTag("stat_storage"),
                  onClick = onOpenSettings,
                )
              }
            }
          }

          // Categories List
          item {
            Text(
              text = strings.categoriesHeader,
              style = MaterialTheme.typography.titleMedium,
              color = TextSecondary,
              modifier = Modifier.padding(top = 6.dp),
            )
          }

          val categories =
            listOf(
              CategoryRowModel(VaultCategory.PHOTOS, strings.photosLabel, stats.photoCount, stats.photoBytes),
              CategoryRowModel(VaultCategory.VIDEOS, strings.videosLabel, stats.videoCount, stats.videoBytes),
              CategoryRowModel(VaultCategory.DOCUMENTS, strings.documentsLabel, stats.documentCount, stats.documentBytes),
              CategoryRowModel(VaultCategory.AUDIO, strings.audioLabel, stats.audioCount, stats.audioBytes),
              CategoryRowModel(VaultCategory.OTHER, strings.otherFilesLabel, stats.otherCount, stats.otherBytes),
            )

          items(categories, key = { it.category.name }) { cat ->
            CategoryCardRow(
              model = cat,
              onClick = { onOpenCategory(cat.category) },
            )
          }
        }
      }
    }
  }
}

private data class CategoryRowModel(
  val category: VaultCategory,
  val title: String,
  val count: Int,
  val bytes: Long,
)

@Composable
private fun StatTile(
  label: String,
  value: String,
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  VaultCard(modifier = modifier, onClick = onClick) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(36.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(accent.copy(alpha = 0.16f)),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(20.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CategoryCardRow(
  model: CategoryRowModel,
  onClick: () -> Unit,
) {
  val accent = categoryAccent(model.category)
  val icon = categoryIcon(model.category)
  VaultCard(
    modifier = Modifier.fillMaxWidth().testTag("category_card_${model.category.name.lowercase()}"),
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.15f)),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = model.title,
          tint = accent,
          modifier = Modifier.size(24.dp),
        )
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = model.title,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
        Text(
          text = "${model.count} • ${VaultRepository.formatFileSize(model.bytes)}",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = TextSecondary,
      )
    }
  }
}

@Composable
private fun SearchResultRow(
  item: VaultItemEntity,
  viewModel: VaultViewModel,
  onClick: () -> Unit,
) {
  val cat = runCatching { VaultCategory.valueOf(item.category) }.getOrDefault(VaultCategory.OTHER)
  val dateStr = remember(item.createdAt) {
    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(item.createdAt))
  }
  VaultCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (cat == VaultCategory.PHOTOS || cat == VaultCategory.VIDEOS) {
        EncryptedThumbnailImage(
          item = item,
          viewModel = viewModel,
          modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)),
        )
      } else {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(46.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(categoryAccent(cat).copy(alpha = 0.15f)),
        ) {
          Icon(
            imageVector = categoryIcon(cat),
            contentDescription = null,
            tint = categoryAccent(cat),
          )
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = item.displayName,
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            "${item.originalExtension.uppercase().ifBlank { "FILE" }} • ${VaultRepository.formatFileSize(item.sizeBytes)} • $dateStr",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
