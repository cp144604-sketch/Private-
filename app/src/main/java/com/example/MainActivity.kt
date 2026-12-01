package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.VaultCategory
import com.example.data.VaultItemEntity
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.i18n.stringsForLanguage
import com.example.security.BiometricHelper
import com.example.ui.VaultAuthStatus
import com.example.ui.VaultViewModel
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.BusyOverlayDialog
import com.example.ui.screens.CategoryScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ImportCategorySheet
import com.example.ui.screens.LockVaultScreen
import com.example.ui.screens.MediaViewerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SetupVaultScreen
import com.example.ui.theme.PrivateVaultTheme
import com.example.ui.theme.VaultBlack
import com.example.ui.theme.VaultPurple
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private object VaultRoutes {
  const val DASHBOARD = "dashboard"
  const val CATEGORY = "category/{categoryName}"
  const val VIEWER = "viewer/{itemId}"
  const val SETTINGS = "settings"
  const val BACKUP = "backup"

  fun category(category: VaultCategory) = "category/${category.name}"

  fun viewer(itemId: String) = "viewer/$itemId"
}

class MainActivity : FragmentActivity() {

  private val viewModel: VaultViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (!isRunningOnEmulator()) {
      window.setFlags(
        WindowManager.LayoutParams.FLAG_SECURE,
        WindowManager.LayoutParams.FLAG_SECURE,
      )
    }
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
      navigationBarStyle = SystemBarStyle.dark(VaultBlack.toArgb()),
    )

    setContent {
      val settings by viewModel.settings.collectAsStateWithLifecycle()
      val strings = remember(settings.language) { stringsForLanguage(settings.language) }

      CompositionLocalProvider(LocalStrings provides strings) {
        PrivateVaultTheme(isGujarati = settings.language == AppLanguage.GUJARATI) {
          PrivateVaultRoot(
            activity = this,
            viewModel = viewModel,
          )
        }
      }
    }
  }

  override fun onStart() {
    super.onStart()
    viewModel.onAppForegrounded()
  }

  override fun onStop() {
    super.onStop()
    viewModel.onAppBackgrounded()
  }

  private fun isRunningOnEmulator(): Boolean {
    val fp = Build.FINGERPRINT.lowercase()
    val model = Build.MODEL.lowercase()
    val hardware = Build.HARDWARE.lowercase()
    val product = Build.PRODUCT.lowercase()
    val brand = Build.BRAND.lowercase()
    val device = Build.DEVICE.lowercase()
    val manufacturer = Build.MANUFACTURER.lowercase()
    return (brand.startsWith("generic") && device.startsWith("generic")) ||
      fp.startsWith("generic") ||
      fp.startsWith("unknown") ||
      hardware.contains("goldfish") ||
      hardware.contains("ranchu") ||
      hardware.contains("cutf") ||
      hardware.contains("vsoc") ||
      model.contains("google_sdk") ||
      model.contains("emulator") ||
      model.contains("android sdk built for") ||
      model.contains("cuttlefish") ||
      manufacturer.contains("genymotion") ||
      product.contains("sdk") ||
      product.contains("vbox86p") ||
      product.contains("emulator") ||
      product.contains("simulator") ||
      product.contains("cf_") ||
      product.contains("aosp_cf") ||
      fp.contains("robolectric")
  }
}

@Composable
private fun PrivateVaultRoot(
  activity: FragmentActivity,
  viewModel: VaultViewModel,
) {
  val strings = LocalStrings.current
  val authStatus by viewModel.authStatus.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val stats by viewModel.stats.collectAsStateWithLifecycle()
  val allItems by viewModel.allItems.collectAsStateWithLifecycle()
  val allFolders by viewModel.allFolders.collectAsStateWithLifecycle()
  val setupRecoveryKey by viewModel.setupRecoveryKey.collectAsStateWithLifecycle()
  val authError by viewModel.authError.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val busyLabel by viewModel.busyLabel.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    viewModel.toastEvents.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  when (authStatus) {
    VaultAuthStatus.LOADING -> {
      Scaffold(containerColor = VaultBlack) { padding ->
        Box(
          modifier = Modifier.fillMaxSize().padding(padding),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(color = VaultPurple)
        }
      }
    }

    VaultAuthStatus.SETUP_REQUIRED -> {
      SetupVaultScreen(
        currentLanguage = settings.language,
        generatedRecoveryKey = setupRecoveryKey,
        onLanguageChange = viewModel::setLanguage,
        onCompleteSetup = viewModel::completeSetup,
        onAcknowledgeRecoveryKey = viewModel::acknowledgeSetupRecoveryKey,
      )
    }

    VaultAuthStatus.LOCKED -> {
      LockVaultScreen(
        currentLanguage = settings.language,
        fingerprintEnabled = settings.fingerprintEnabled,
        authError = authError,
        onClearError = viewModel::clearAuthError,
        onLanguageChange = viewModel::setLanguage,
        onUnlockPassword = viewModel::unlockWithPassword,
        onUnlockPin = viewModel::unlockWithPin,
        onTriggerFingerprint = {
          BiometricHelper.showBiometricPrompt(
            activity = activity,
            title = strings.appName,
            subtitle = strings.unlockWithFingerprint,
            negativeButtonText = strings.cancel,
            onSuccess = { viewModel.unlockWithBiometric() },
            onError = { /* User can fall back to PIN/Password */ },
          )
        },
        onRecoverWithKey = viewModel::recoverWithKey,
      )
    }

    VaultAuthStatus.UNLOCKED -> {
      val navController = rememberNavController()

      var showImportSheet by remember { mutableStateOf(false) }
      var pendingImportCategory by remember { mutableStateOf(VaultCategory.OTHER) }
      var pendingImportFolderId by remember { mutableStateOf<String?>(null) }

      var pendingSingleExportItem by remember { mutableStateOf<VaultItemEntity?>(null) }
      var pendingMultiExportItems by remember { mutableStateOf<List<VaultItemEntity>>(emptyList()) }
      var pendingBackupPassphrase by remember { mutableStateOf<String?>(null) }
      var pendingRestorePassphrase by remember { mutableStateOf<String?>(null) }

      val photoVideoPickerLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.PickMultipleVisualMedia(),
        ) { uris ->
          viewModel.setSuppressNextBackgroundLock(false)
          if (uris.isNotEmpty()) {
            viewModel.importUris(uris, pendingImportCategory, pendingImportFolderId)
          }
        }

      val documentPickerLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.OpenMultipleDocuments(),
        ) { uris ->
          viewModel.setSuppressNextBackgroundLock(false)
          if (uris.isNotEmpty()) {
            viewModel.importUris(uris, pendingImportCategory, pendingImportFolderId)
          }
        }

      val exportSingleLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.CreateDocument("*/*"),
        ) { uri ->
          viewModel.setSuppressNextBackgroundLock(false)
          val item = pendingSingleExportItem
          pendingSingleExportItem = null
          if (uri != null && item != null) {
            viewModel.exportSingleItem(item, uri)
          }
        }

      val exportTreeLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.OpenDocumentTree(),
        ) { treeUri ->
          viewModel.setSuppressNextBackgroundLock(false)
          val items = pendingMultiExportItems
          pendingMultiExportItems = emptyList()
          if (treeUri != null && items.isNotEmpty()) {
            viewModel.exportMultipleItems(items, treeUri)
          }
        }

      val createBackupLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
        ) { uri ->
          viewModel.setSuppressNextBackgroundLock(false)
          val pass = pendingBackupPassphrase
          pendingBackupPassphrase = null
          if (uri != null && pass != null) {
            viewModel.createEncryptedBackup(uri, pass)
          }
        }

      val restoreBackupLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
          viewModel.setSuppressNextBackgroundLock(false)
          val pass = pendingRestorePassphrase
          pendingRestorePassphrase = null
          if (uri != null && pass != null) {
            viewModel.restoreEncryptedBackup(uri, pass)
          }
        }

      fun launchImport(category: VaultCategory, folderId: String?) {
        pendingImportCategory = category
        pendingImportFolderId = folderId
        viewModel.setSuppressNextBackgroundLock(true)
        when (category) {
          VaultCategory.PHOTOS ->
            photoVideoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          VaultCategory.VIDEOS ->
            photoVideoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
            )
          VaultCategory.DOCUMENTS ->
            documentPickerLauncher.launch(
              arrayOf(
                "application/pdf",
                "application/msword",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/vnd.ms-excel",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.ms-powerpoint",
                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                "text/*",
                "application/rtf",
              )
            )
          VaultCategory.AUDIO -> documentPickerLauncher.launch(arrayOf("audio/*"))
          VaultCategory.OTHER -> documentPickerLauncher.launch(arrayOf("*/*"))
        }
      }

      fun launchSingleExport(item: VaultItemEntity) {
        pendingSingleExportItem = item
        viewModel.setSuppressNextBackgroundLock(true)
        exportSingleLauncher.launch(viewModel.repository.buildExportFileName(item))
      }

      fun launchMultiExport(items: List<VaultItemEntity>) {
        if (items.isEmpty()) return
        pendingMultiExportItems = items
        viewModel.setSuppressNextBackgroundLock(true)
        exportTreeLauncher.launch(null)
      }

      Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
          navController = navController,
          startDestination = VaultRoutes.DASHBOARD,
        ) {
          composable(VaultRoutes.DASHBOARD) {
            DashboardScreen(
              viewModel = viewModel,
              stats = stats,
              allItems = allItems,
              onOpenCategory = { cat ->
                viewModel.recordUserActivity()
                navController.navigate(VaultRoutes.category(cat))
              },
              onOpenItem = { item ->
                viewModel.recordUserActivity()
                navController.navigate(VaultRoutes.viewer(item.id))
              },
              onOpenSettings = {
                viewModel.recordUserActivity()
                navController.navigate(VaultRoutes.SETTINGS)
              },
              onLockNow = { viewModel.lockVault() },
              onAddNewFile = {
                viewModel.recordUserActivity()
                showImportSheet = true
              },
            )
          }

          composable(
            route = VaultRoutes.CATEGORY,
            arguments = listOf(navArgument("categoryName") { type = NavType.StringType }),
          ) { entry ->
            val name = entry.arguments?.getString("categoryName") ?: VaultCategory.PHOTOS.name
            val category =
              runCatching { VaultCategory.valueOf(name) }.getOrDefault(VaultCategory.PHOTOS)
            CategoryScreen(
              category = category,
              viewModel = viewModel,
              allItems = allItems,
              allFolders = allFolders,
              onBack = { navController.popBackStack() },
              onImportIntoCategory = { cat, folderId -> launchImport(cat, folderId) },
              onOpenItem = { item -> navController.navigate(VaultRoutes.viewer(item.id)) },
              onExportSingle = { item -> launchSingleExport(item) },
              onExportMultiple = { items -> launchMultiExport(items) },
            )
          }

          composable(
            route = VaultRoutes.VIEWER,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType }),
          ) { entry ->
            val itemId = entry.arguments?.getString("itemId")
            val item = allItems.firstOrNull { it.id == itemId }
            if (item != null) {
              MediaViewerScreen(
                item = item,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onExportItem = { launchSingleExport(it) },
                onItemDeleted = { navController.popBackStack() },
              )
            } else {
              LaunchedEffect(Unit) { navController.popBackStack() }
            }
          }

          composable(VaultRoutes.SETTINGS) {
            SettingsScreen(
              viewModel = viewModel,
              settings = settings,
              stats = stats,
              onBack = { navController.popBackStack() },
              onOpenBackupRestore = { navController.navigate(VaultRoutes.BACKUP) },
            )
          }

          composable(VaultRoutes.BACKUP) {
            BackupRestoreScreen(
              viewModel = viewModel,
              onBack = { navController.popBackStack() },
              onRequestCreateBackup = { pass ->
                pendingBackupPassphrase = pass
                viewModel.setSuppressNextBackgroundLock(true)
                val dateTag = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                createBackupLauncher.launch("PRIVATE_backup_$dateTag.pvbackup")
              },
              onRequestRestoreBackup = { pass ->
                pendingRestorePassphrase = pass
                viewModel.setSuppressNextBackgroundLock(true)
                restoreBackupLauncher.launch(arrayOf("*/*"))
              },
            )
          }
        }

        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp),
        )

        if (showImportSheet) {
          ImportCategorySheet(
            onDismiss = { showImportSheet = false },
            onPickPhotos = { launchImport(VaultCategory.PHOTOS, null) },
            onPickVideos = { launchImport(VaultCategory.VIDEOS, null) },
            onPickDocuments = { launchImport(VaultCategory.DOCUMENTS, null) },
            onPickAudio = { launchImport(VaultCategory.AUDIO, null) },
            onPickOther = { launchImport(VaultCategory.OTHER, null) },
          )
        }

        if (isBusy) {
          BusyOverlayDialog(label = busyLabel ?: strings.importingProgress)
        }
      }
    }
  }
}
