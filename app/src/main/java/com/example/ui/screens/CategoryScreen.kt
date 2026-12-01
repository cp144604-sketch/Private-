package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SortOrder
import com.example.data.VaultCategory
import com.example.data.VaultFolderEntity
import com.example.data.VaultItemEntity
import com.example.data.VaultRepository
import com.example.i18n.LocalStrings
import com.example.ui.VaultViewModel
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VaultBlack
import com.example.ui.theme.VaultBorder
import com.example.ui.theme.VaultPurple
import com.example.ui.theme.VaultPurpleBright
import com.example.ui.theme.VaultRose
import com.example.ui.theme.VaultSurface
import com.example.ui.theme.VaultSurfaceElevated
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(
  category: VaultCategory,
  viewModel: VaultViewModel,
  allItems: List<VaultItemEntity>,
  allFolders: List<VaultFolderEntity>,
  onBack: () -> Unit,
  onImportIntoCategory: (VaultCategory, folderId: String?) -> Unit,
  onOpenItem: (VaultItemEntity) -> Unit,
  onExportSingle: (VaultItemEntity) -> Unit,
  onExportMultiple: (List<VaultItemEntity>) -> Unit,
) {
  val strings = LocalStrings.current
  val categoryTitle =
    when (category) {
      VaultCategory.PHOTOS -> strings.photosLabel
      VaultCategory.VIDEOS -> strings.videosLabel
      VaultCategory.DOCUMENTS -> strings.documentsLabel
      VaultCategory.AUDIO -> strings.audioLabel
      VaultCategory.OTHER -> strings.otherFilesLabel
    }

  var activeFolderId by rememberSaveable { mutableStateOf<String?>(null) }
  var searchVisible by rememberSaveable { mutableStateOf(false) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var sortOrder by rememberSaveable { mutableStateOf(SortOrder.DATE_DESC) }
  var showSortMenu by remember { mutableStateOf(false) }

  var selectionMode by remember { mutableStateOf(false) }
  var selectedIds by remember { mutableStateOf(setOf<String>()) }

  var showCreateFolderDialog by remember { mutableStateOf(false) }
  var folderToRename by remember { mutableStateOf<VaultFolderEntity?>(null) }
  var folderToDelete by remember { mutableStateOf<VaultFolderEntity?>(null) }

  var itemToRename by remember { mutableStateOf<VaultItemEntity?>(null) }
  var itemToMove by remember { mutableStateOf<VaultItemEntity?>(null) }
  var itemsPendingDelete by remember { mutableStateOf<List<VaultItemEntity>>(emptyList()) }

  val categoryFolders =
    remember(allFolders, category) { allFolders.filter { it.category == category.name } }

  val filteredItems =
    remember(allItems, category, activeFolderId, searchQuery, sortOrder) {
      val base =
        allItems.filter { item ->
          item.category == category.name &&
            (activeFolderId == null || item.folderId == activeFolderId) &&
            (searchQuery.isBlank() ||
              item.displayName.lowercase().contains(searchQuery.trim().lowercase()) ||
              item.originalExtension.lowercase().contains(searchQuery.trim().lowercase()))
        }
      viewModel.sortItems(base, sortOrder)
    }

  Scaffold(
    containerColor = VaultBlack,
    topBar = {
      TopAppBar(
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = VaultBlack,
            titleContentColor = TextPrimary,
          ),
        navigationIcon = {
          IconButton(onClick = {
            if (selectionMode) {
              selectionMode = false
              selectedIds = emptySet()
            } else {
              onBack()
            }
          }) {
            Icon(
              imageVector = if (selectionMode) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = strings.close,
              tint = TextPrimary,
            )
          }
        },
        title = {
          Text(
            text =
              if (selectionMode) String.format(strings.selectedCount, selectedIds.size)
              else categoryTitle,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        actions = {
          IconButton(onClick = { searchVisible = !searchVisible }) {
            Icon(Icons.Rounded.Search, contentDescription = strings.searchHint, tint = TextPrimary)
          }
          Box {
            IconButton(onClick = { showSortMenu = true }) {
              Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = strings.sortByLabel, tint = TextPrimary)
            }
            DropdownMenu(
              expanded = showSortMenu,
              onDismissRequest = { showSortMenu = false },
              containerColor = VaultSurfaceElevated,
            ) {
              SortMenuEntry(strings.sortDateNewest, sortOrder == SortOrder.DATE_DESC) {
                sortOrder = SortOrder.DATE_DESC
                showSortMenu = false
              }
              SortMenuEntry(strings.sortDateOldest, sortOrder == SortOrder.DATE_ASC) {
                sortOrder = SortOrder.DATE_ASC
                showSortMenu = false
              }
              SortMenuEntry(strings.sortNameAsc, sortOrder == SortOrder.NAME_ASC) {
                sortOrder = SortOrder.NAME_ASC
                showSortMenu = false
              }
              SortMenuEntry(strings.sortNameDesc, sortOrder == SortOrder.NAME_DESC) {
                sortOrder = SortOrder.NAME_DESC
                showSortMenu = false
              }
              SortMenuEntry(strings.sortType, sortOrder == SortOrder.TYPE_ASC) {
                sortOrder = SortOrder.TYPE_ASC
                showSortMenu = false
              }
              SortMenuEntry(strings.sortSize, sortOrder == SortOrder.SIZE_DESC) {
                sortOrder = SortOrder.SIZE_DESC
                showSortMenu = false
              }
            }
          }
          if (!selectionMode && filteredItems.isNotEmpty()) {
            TextButton(onClick = { selectionMode = true }) {
              Text(strings.selectItems, color = VaultPurpleBright)
            }
          }
        },
      )
    },
    floatingActionButton = {
      if (!selectionMode) {
        FloatingActionButton(
          onClick = { onImportIntoCategory(category, activeFolderId) },
          containerColor = VaultPurple,
          contentColor = TextPrimary,
          modifier = Modifier.testTag("category_import_fab"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = strings.addNewFile)
        }
      }
    },
    bottomBar = {
      if (selectionMode && selectedIds.isNotEmpty()) {
        Surface(
          color = VaultSurface,
          border = BorderStroke(1.dp, VaultBorder),
          modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Button(
              onClick = {
                val chosen = filteredItems.filter { it.id in selectedIds }
                onExportMultiple(chosen)
                selectionMode = false
                selectedIds = emptySet()
              },
              colors = ButtonDefaults.buttonColors(containerColor = VaultPurple),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.exportSelected, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
              onClick = {
                itemsPendingDelete = filteredItems.filter { it.id in selectedIds }
              },
              colors = ButtonDefaults.buttonColors(containerColor = VaultRose),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.deleteSelected, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
        if (searchVisible) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchHint, color = TextSecondary) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Rounded.Close, contentDescription = strings.clearSelection, tint = TextSecondary)
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = VaultSurface,
                unfocusedContainerColor = VaultSurface,
                focusedBorderColor = VaultPurple,
                unfocusedBorderColor = VaultBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
              ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
          )
        }

        // Folder Bar
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          item {
            FilterChip(
              selected = activeFolderId == null,
              onClick = { activeFolderId = null },
              label = { Text(strings.allItemsFolder) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = VaultPurple,
                  selectedLabelColor = TextPrimary,
                  containerColor = VaultSurface,
                  labelColor = TextSecondary,
                ),
            )
          }
          items(categoryFolders, key = { it.id }) { folder ->
            var folderMenuOpen by remember { mutableStateOf(false) }
            Box {
              FilterChip(
                selected = activeFolderId == folder.id,
                onClick = { activeFolderId = folder.id },
                leadingIcon = {
                  Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                trailingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = folder.name,
                    modifier =
                      Modifier.size(16.dp).clickable { folderMenuOpen = true },
                  )
                },
                label = { Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = VaultPurple,
                    selectedLabelColor = TextPrimary,
                    containerColor = VaultSurface,
                    labelColor = TextSecondary,
                  ),
              )
              DropdownMenu(
                expanded = folderMenuOpen,
                onDismissRequest = { folderMenuOpen = false },
                containerColor = VaultSurfaceElevated,
              ) {
                DropdownMenuItem(
                  text = { Text(strings.renameFolder, color = TextPrimary) },
                  onClick = {
                    folderMenuOpen = false
                    folderToRename = folder
                  },
                )
                DropdownMenuItem(
                  text = { Text(strings.deleteFolder, color = VaultRose) },
                  onClick = {
                    folderMenuOpen = false
                    folderToDelete = folder
                  },
                )
              }
            }
          }
          item {
            FilterChip(
              selected = false,
              onClick = { showCreateFolderDialog = true },
              leadingIcon = {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text(strings.createFolder) },
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = VaultSurfaceElevated,
                  labelColor = VaultPurpleBright,
                  iconColor = VaultPurpleBright,
                ),
              modifier = Modifier.testTag("create_folder_chip"),
            )
          }
        }

        if (filteredItems.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.size(72.dp)
                    .clip(CircleShape)
                    .background(categoryAccent(category).copy(alpha = 0.14f)),
              ) {
                Icon(
                  imageVector = categoryIcon(category),
                  contentDescription = null,
                  tint = categoryAccent(category),
                  modifier = Modifier.size(34.dp),
                )
              }
              Spacer(modifier = Modifier.height(16.dp))
              Text(
                text = strings.emptyCategoryTitle,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = strings.emptyCategoryBody,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
              )
            }
          }
        } else if (category == VaultCategory.PHOTOS || category == VaultCategory.VIDEOS) {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 112.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(filteredItems, key = { it.id }) { item ->
              val isSelected = item.id in selectedIds
              MediaGridCell(
                item = item,
                isVideo = category == VaultCategory.VIDEOS,
                viewModel = viewModel,
                selectionMode = selectionMode,
                selected = isSelected,
                onClick = {
                  if (selectionMode) {
                    selectedIds =
                      if (isSelected) selectedIds - item.id else selectedIds + item.id
                  } else {
                    onOpenItem(item)
                  }
                },
                onLongClick = {
                  selectionMode = true
                  selectedIds = selectedIds + item.id
                },
                onRename = { itemToRename = item },
                onMove = { itemToMove = item },
                onExport = { onExportSingle(item) },
                onDelete = { itemsPendingDelete = listOf(item) },
              )
            }
          }
        } else {
          LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(filteredItems, key = { it.id }) { item ->
              val isSelected = item.id in selectedIds
              FileListRow(
                item = item,
                category = category,
                selectionMode = selectionMode,
                selected = isSelected,
                onClick = {
                  if (selectionMode) {
                    selectedIds =
                      if (isSelected) selectedIds - item.id else selectedIds + item.id
                  } else {
                    onOpenItem(item)
                  }
                },
                onLongClick = {
                  selectionMode = true
                  selectedIds = selectedIds + item.id
                },
                onRename = { itemToRename = item },
                onMove = { itemToMove = item },
                onExport = { onExportSingle(item) },
                onDelete = { itemsPendingDelete = listOf(item) },
              )
            }
          }
        }
      }
    }
  }

  // Create Folder Dialog
  if (showCreateFolderDialog) {
    TextInputDialog(
      title = strings.createFolder,
      label = strings.folderNameLabel,
      initialValue = "",
      onDismiss = { showCreateFolderDialog = false },
      onConfirm = { name ->
        viewModel.createFolder(name, category)
        showCreateFolderDialog = false
      },
    )
  }

  // Rename Folder Dialog
  folderToRename?.let { folder ->
    TextInputDialog(
      title = strings.renameFolder,
      label = strings.folderNameLabel,
      initialValue = folder.name,
      onDismiss = { folderToRename = null },
      onConfirm = { newName ->
        viewModel.renameFolder(folder.id, newName)
        folderToRename = null
      },
    )
  }

  // Delete Folder Dialog
  folderToDelete?.let { folder ->
    AlertDialog(
      onDismissRequest = { folderToDelete = null },
      containerColor = VaultSurface,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = { Text("${strings.deleteFolder}: ${folder.name}") },
      text = { Text(strings.deleteFolderWarning) },
      confirmButton = {
        Button(
          onClick = {
            if (activeFolderId == folder.id) activeFolderId = null
            viewModel.deleteFolder(folder.id)
            folderToDelete = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = VaultRose),
        ) {
          Text(strings.delete)
        }
      },
      dismissButton = {
        TextButton(onClick = { folderToDelete = null }) {
          Text(strings.cancel, color = TextSecondary)
        }
      },
    )
  }

  // Rename Item Dialog
  itemToRename?.let { item ->
    TextInputDialog(
      title = strings.renameFile,
      label = strings.newFileNameLabel,
      initialValue = item.displayName,
      onDismiss = { itemToRename = null },
      onConfirm = { newName ->
        viewModel.renameItem(item.id, newName)
        itemToRename = null
      },
    )
  }

  // Move Item Dialog
  itemToMove?.let { item ->
    AlertDialog(
      onDismissRequest = { itemToMove = null },
      containerColor = VaultSurface,
      titleContentColor = TextPrimary,
      title = { Text(strings.moveToFolder) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          MoveTargetRow(label = strings.allItemsFolder, selected = item.folderId == null) {
            viewModel.moveItemToFolder(item.id, null)
            itemToMove = null
          }
          categoryFolders.forEach { folder ->
            MoveTargetRow(label = folder.name, selected = item.folderId == folder.id) {
              viewModel.moveItemToFolder(item.id, folder.id)
              itemToMove = null
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { itemToMove = null }) {
          Text(strings.cancel, color = TextSecondary)
        }
      },
    )
  }

  // Permanent Delete Confirmation Dialog
  if (itemsPendingDelete.isNotEmpty()) {
    AlertDialog(
      onDismissRequest = { itemsPendingDelete = emptyList() },
      containerColor = VaultSurface,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = { Text(strings.permanentDeleteTitle) },
      text = {
        Text("${strings.permanentDeleteWarning} (${itemsPendingDelete.size})")
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteItems(itemsPendingDelete.map { it.id })
            itemsPendingDelete = emptyList()
            selectionMode = false
            selectedIds = emptySet()
          },
          colors = ButtonDefaults.buttonColors(containerColor = VaultRose),
        ) {
          Text(strings.delete)
        }
      },
      dismissButton = {
        TextButton(onClick = { itemsPendingDelete = emptyList() }) {
          Text(strings.cancel, color = TextSecondary)
        }
      },
    )
  }
}

@Composable
private fun SortMenuEntry(label: String, selected: Boolean, onClick: () -> Unit) {
  DropdownMenuItem(
    text = {
      Text(
        text = label,
        color = if (selected) VaultPurpleBright else TextPrimary,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
      )
    },
    onClick = onClick,
  )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaGridCell(
  item: VaultItemEntity,
  isVideo: Boolean,
  viewModel: VaultViewModel,
  selectionMode: Boolean,
  selected: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onRename: () -> Unit,
  onMove: () -> Unit,
  onExport: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalStrings.current
  var menuOpen by remember { mutableStateOf(false) }

  Box(
    modifier =
      Modifier.aspectRatio(1f)
        .clip(RoundedCornerShape(16.dp))
        .background(VaultSurface)
        .border(
          width = if (selected) 2.dp else 1.dp,
          color = if (selected) VaultPurple else VaultBorder,
          shape = RoundedCornerShape(16.dp),
        )
        .combinedClickable(onClick = onClick, onLongClick = onLongClick),
  ) {
    EncryptedThumbnailImage(
      item = item,
      viewModel = viewModel,
      modifier = Modifier.fillMaxSize(),
    )

    if (isVideo) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.align(Alignment.Center)
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.6f)),
      ) {
        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = TextPrimary)
      }
    }

    if (selectionMode) {
      Icon(
        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
        contentDescription = null,
        tint = if (selected) VaultPurpleBright else TextPrimary,
        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp),
      )
    } else {
      Box(modifier = Modifier.align(Alignment.TopEnd)) {
        IconButton(
          onClick = { menuOpen = true },
          modifier = Modifier.size(34.dp).padding(4.dp),
        ) {
          Icon(
            Icons.Rounded.MoreVert,
            contentDescription = item.displayName,
            tint = TextPrimary,
            modifier =
              Modifier.clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(3.dp),
          )
        }
        ItemActionDropdown(
          expanded = menuOpen,
          onDismiss = { menuOpen = false },
          strings = strings,
          onOpen = onClick,
          onRename = onRename,
          onMove = onMove,
          onExport = onExport,
          onDelete = onDelete,
        )
      }
    }

    Box(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .fillMaxWidth()
          .background(Color.Black.copy(alpha = 0.58f))
          .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
      Text(
        text = item.displayName,
        style = MaterialTheme.typography.labelSmall,
        color = TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileListRow(
  item: VaultItemEntity,
  category: VaultCategory,
  selectionMode: Boolean,
  selected: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onRename: () -> Unit,
  onMove: () -> Unit,
  onExport: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalStrings.current
  var menuOpen by remember { mutableStateOf(false) }
  val dateStr = remember(item.createdAt) {
    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(item.createdAt))
  }
  val accent = categoryAccent(category)

  Surface(
    color = VaultSurface,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) VaultPurple else VaultBorder),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .combinedClickable(onClick = onClick, onLongClick = onLongClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.16f)),
      ) {
        Text(
          text = item.originalExtension.uppercase().take(4).ifBlank { "FILE" },
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = accent,
        )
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
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "${VaultRepository.formatFileSize(item.sizeBytes)} • $dateStr",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (selectionMode) {
        Icon(
          imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
          contentDescription = null,
          tint = if (selected) VaultPurpleBright else TextSecondary,
          modifier = Modifier.padding(8.dp),
        )
      } else {
        Box {
          IconButton(onClick = { menuOpen = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = item.displayName, tint = TextSecondary)
          }
          ItemActionDropdown(
            expanded = menuOpen,
            onDismiss = { menuOpen = false },
            strings = strings,
            onOpen = onClick,
            onRename = onRename,
            onMove = onMove,
            onExport = onExport,
            onDelete = onDelete,
          )
        }
      }
    }
  }
}

@Composable
private fun ItemActionDropdown(
  expanded: Boolean,
  onDismiss: () -> Unit,
  strings: com.example.i18n.VaultStrings,
  onOpen: () -> Unit,
  onRename: () -> Unit,
  onMove: () -> Unit,
  onExport: () -> Unit,
  onDelete: () -> Unit,
) {
  DropdownMenu(
    expanded = expanded,
    onDismissRequest = onDismiss,
    containerColor = VaultSurfaceElevated,
  ) {
    DropdownMenuItem(
      text = { Text(strings.openItem, color = TextPrimary) },
      onClick = {
        onDismiss()
        onOpen()
      },
    )
    DropdownMenuItem(
      leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = TextSecondary) },
      text = { Text(strings.renameFile, color = TextPrimary) },
      onClick = {
        onDismiss()
        onRename()
      },
    )
    DropdownMenuItem(
      leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null, tint = TextSecondary) },
      text = { Text(strings.moveToFolder, color = TextPrimary) },
      onClick = {
        onDismiss()
        onMove()
      },
    )
    DropdownMenuItem(
      leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null, tint = TextSecondary) },
      text = { Text(strings.exportFile, color = TextPrimary) },
      onClick = {
        onDismiss()
        onExport()
      },
    )
    DropdownMenuItem(
      leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = VaultRose) },
      text = { Text(strings.deleteFile, color = VaultRose) },
      onClick = {
        onDismiss()
        onDelete()
      },
    )
  }
}

@Composable
private fun MoveTargetRow(label: String, selected: Boolean, onClick: () -> Unit) {
  Surface(
    color = if (selected) VaultPurple.copy(alpha = 0.2f) else VaultSurfaceElevated,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, if (selected) VaultPurple else VaultBorder),
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(Icons.Rounded.Folder, contentDescription = null, tint = VaultPurpleBright, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(10.dp))
      Text(label, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
    }
  }
}

@Composable
fun TextInputDialog(
  title: String,
  label: String,
  initialValue: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  val strings = LocalStrings.current
  var value by remember { mutableStateOf(initialValue) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = VaultSurface,
    titleContentColor = TextPrimary,
    title = { Text(title) },
    text = {
      OutlinedTextField(
        value = value,
        onValueChange = { value = it },
        label = { Text(label) },
        singleLine = true,
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = VaultPurple,
            unfocusedBorderColor = VaultBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      Button(
        onClick = { if (value.isNotBlank()) onConfirm(value.trim()) },
        enabled = value.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = VaultPurple),
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancel, color = TextSecondary)
      }
    },
  )
}
