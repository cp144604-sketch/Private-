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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VaultRepository
import com.example.data.VaultStats
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.security.AutoLockOption
import com.example.security.BiometricHelper
import com.example.security.VaultSettingsState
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
import com.example.ui.theme.VaultRose
import com.example.ui.theme.VaultSurface
import com.example.ui.theme.VaultSurfaceElevated

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  viewModel: VaultViewModel,
  settings: VaultSettingsState,
  stats: VaultStats,
  onBack: () -> Unit,
  onOpenBackupRestore: () -> Unit,
) {
  val strings = LocalStrings.current
  val context = LocalContext.current
  val biometricAvailable = remember { BiometricHelper.isBiometricAvailable(context) }

  var showChangePasswordDialog by remember { mutableStateOf(false) }
  var showAutoLockDialog by remember { mutableStateOf(false) }
  var showLanguageDialog by remember { mutableStateOf(false) }
  var showStorageDialog by remember { mutableStateOf(false) }
  var showPrivacyDialog by remember { mutableStateOf(false) }
  var showAboutDialog by remember { mutableStateOf(false) }
  var infoFeedback by remember { mutableStateOf<String?>(null) }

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
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close, tint = TextPrimary)
          }
        },
        title = { Text(strings.settingsTitle, style = MaterialTheme.typography.titleLarge) },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          SectionLabel(strings.securitySection)
        }

        item {
          SettingsActionRow(
            icon = Icons.Rounded.Password,
            accent = VaultPurpleBright,
            title = strings.changePasswordTitle,
            subtitle = strings.changePasswordSubtitle,
            testTag = "settings_change_password",
            onClick = { showChangePasswordDialog = true },
          )
        }

        item {
          VaultCard(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              SettingsIconBadge(Icons.Rounded.Fingerprint, VaultEmerald)
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(strings.fingerprintTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                  text =
                    if (biometricAvailable) strings.fingerprintSubtitleAvailable
                    else strings.fingerprintSubtitleUnavailable,
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary,
                )
              }
              Switch(
                checked = settings.fingerprintEnabled && biometricAvailable,
                enabled = biometricAvailable,
                onCheckedChange = { viewModel.setFingerprintEnabled(it) },
                colors = SwitchDefaults.colors(checkedTrackColor = VaultPurple),
                modifier = Modifier.testTag("settings_fingerprint_switch"),
              )
            }
          }
        }

        item {
          val autoLockLabel =
            when (settings.autoLockOption) {
              AutoLockOption.IMMEDIATE -> strings.autoLockImmediate
              AutoLockOption.SECONDS_30 -> strings.autoLock30Sec
              AutoLockOption.MINUTE_1 -> strings.autoLock1Min
              AutoLockOption.MINUTES_5 -> strings.autoLock5Min
              AutoLockOption.MANUAL -> strings.autoLockManual
            }
          SettingsActionRow(
            icon = Icons.Rounded.LockClock,
            accent = VaultAmber,
            title = strings.autoLockTitle,
            subtitle = autoLockLabel,
            testTag = "settings_auto_lock",
            onClick = { showAutoLockDialog = true },
          )
        }

        item {
          Spacer(modifier = Modifier.height(6.dp))
          SectionLabel(strings.generalSection)
        }

        item {
          SettingsActionRow(
            icon = Icons.Rounded.Language,
            accent = VaultCyan,
            title = strings.languageTitle,
            subtitle = settings.language.displayName,
            testTag = "settings_language",
            onClick = { showLanguageDialog = true },
          )
        }

        item {
          SettingsActionRow(
            icon = Icons.Rounded.Storage,
            accent = VaultEmerald,
            title = strings.storageInfoTitle,
            subtitle = "${VaultRepository.formatFileSize(stats.totalBytes)} • ${stats.totalFiles} ${strings.totalFilesLabel}",
            testTag = "settings_storage_info",
            onClick = { showStorageDialog = true },
          )
        }

        item {
          SettingsActionRow(
            icon = Icons.Rounded.Backup,
            accent = VaultFlame,
            title = strings.backupRestoreTitle,
            subtitle = strings.backupRestoreSubtitle,
            testTag = "settings_backup_restore",
            onClick = onOpenBackupRestore,
          )
        }

        item {
          SettingsActionRow(
            icon = Icons.Rounded.PrivacyTip,
            accent = VaultPurpleBright,
            title = strings.privacyInfoTitle,
            subtitle = strings.privacyInfoSubtitle,
            testTag = "settings_privacy_info",
            onClick = { showPrivacyDialog = true },
          )
        }

        item {
          SettingsActionRow(
            icon = Icons.Rounded.Info,
            accent = TextSecondary,
            title = strings.aboutTitle,
            subtitle = strings.aboutSubtitle,
            testTag = "settings_about",
            onClick = { showAboutDialog = true },
          )
        }
      }
    }
  }

  if (showChangePasswordDialog) {
    ChangePasswordDialog(
      onDismiss = { showChangePasswordDialog = false },
      onChangeCredentials = { cur, newPass, newPin, cb ->
        viewModel.changePasswordAndPin(cur, newPass, newPin) { ok, msg ->
          cb(ok, msg)
          if (ok) {
            showChangePasswordDialog = false
            infoFeedback = msg
          }
        }
      },
    )
  }

  if (showAutoLockDialog) {
    AlertDialog(
      onDismissRequest = { showAutoLockDialog = false },
      containerColor = VaultSurface,
      titleContentColor = TextPrimary,
      title = { Text(strings.autoLockTitle) },
      text = {
        Column {
          val options =
            listOf(
              AutoLockOption.IMMEDIATE to strings.autoLockImmediate,
              AutoLockOption.SECONDS_30 to strings.autoLock30Sec,
              AutoLockOption.MINUTE_1 to strings.autoLock1Min,
              AutoLockOption.MINUTES_5 to strings.autoLock5Min,
              AutoLockOption.MANUAL to strings.autoLockManual,
            )
          options.forEach { (opt, label) ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable {
                    viewModel.setAutoLockOption(opt)
                    showAutoLockDialog = false
                  }
                  .padding(vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = settings.autoLockOption == opt,
                onClick = {
                  viewModel.setAutoLockOption(opt)
                  showAutoLockDialog = false
                },
                colors = RadioButtonDefaults.colors(selectedColor = VaultPurple),
              )
              Text(label, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { showAutoLockDialog = false }) {
          Text(strings.close, color = TextSecondary)
        }
      },
    )
  }

  if (showLanguageDialog) {
    AlertDialog(
      onDismissRequest = { showLanguageDialog = false },
      containerColor = VaultSurface,
      titleContentColor = TextPrimary,
      title = { Text(strings.languageTitle) },
      text = {
        Column {
          AppLanguage.entries.forEach { lang ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable {
                    viewModel.setLanguage(lang)
                    showLanguageDialog = false
                  }
                  .padding(vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = settings.language == lang,
                onClick = {
                  viewModel.setLanguage(lang)
                  showLanguageDialog = false
                },
                colors = RadioButtonDefaults.colors(selectedColor = VaultPurple),
              )
              Text(lang.displayName, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { showLanguageDialog = false }) {
          Text(strings.close, color = TextSecondary)
        }
      },
    )
  }

  if (showStorageDialog) {
    val freeBytes = remember { viewModel.repository.getAvailableDeviceBytes() }
    AlertDialog(
      onDismissRequest = { showStorageDialog = false },
      containerColor = VaultSurface,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = { Text(strings.storageInfoTitle) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          StorageBreakdownRow(strings.photosLabel, stats.photoCount, stats.photoBytes)
          StorageBreakdownRow(strings.videosLabel, stats.videoCount, stats.videoBytes)
          StorageBreakdownRow(strings.documentsLabel, stats.documentCount, stats.documentBytes)
          StorageBreakdownRow(strings.audioLabel, stats.audioCount, stats.audioBytes)
          StorageBreakdownRow(strings.otherFilesLabel, stats.otherCount, stats.otherBytes)
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "${strings.storageUsedLabel}: ${VaultRepository.formatFileSize(stats.totalBytes)}",
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "${strings.deviceFreeSpace}: ${VaultRepository.formatFileSize(freeBytes)}",
            color = VaultEmerald,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { showStorageDialog = false }) {
          Text(strings.close, color = VaultPurpleBright)
        }
      },
    )
  }

  if (showPrivacyDialog) {
    AlertDialog(
      onDismissRequest = { showPrivacyDialog = false },
      containerColor = VaultSurface,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = { Text(strings.privacyInfoTitle) },
      text = { Text(strings.privacyDetailsBody, style = MaterialTheme.typography.bodyMedium) },
      confirmButton = {
        TextButton(onClick = { showPrivacyDialog = false }) {
          Text(strings.close, color = VaultPurpleBright)
        }
      },
    )
  }

  if (showAboutDialog) {
    AlertDialog(
      onDismissRequest = { showAboutDialog = false },
      containerColor = VaultSurface,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          PrivateLogoBadge(size = 38.dp, showGlow = false)
          Spacer(modifier = Modifier.width(12.dp))
          Text(strings.aboutTitle)
        }
      },
      text = { Text(strings.aboutDetailsBody, style = MaterialTheme.typography.bodyMedium) },
      confirmButton = {
        TextButton(onClick = { showAboutDialog = false }) {
          Text(strings.close, color = VaultPurpleBright)
        }
      },
    )
  }

  infoFeedback?.let { msg ->
    AlertDialog(
      onDismissRequest = { infoFeedback = null },
      containerColor = VaultSurface,
      titleContentColor = TextPrimary,
      text = { Text(msg, color = TextPrimary) },
      confirmButton = {
        TextButton(onClick = { infoFeedback = null }) {
          Text(strings.confirm, color = VaultPurpleBright)
        }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen(
  viewModel: VaultViewModel,
  onBack: () -> Unit,
  onRequestCreateBackup: (passphrase: String) -> Unit,
  onRequestRestoreBackup: (passphrase: String) -> Unit,
) {
  val strings = LocalStrings.current
  val clipboard = LocalClipboardManager.current

  var showPassphraseForCreate by remember { mutableStateOf(false) }
  var showPassphraseForRestore by remember { mutableStateOf(false) }
  var newRecoveryKey by remember { mutableStateOf<String?>(null) }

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
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close, tint = TextPrimary)
          }
        },
        title = { Text(strings.backupRestoreTitle, style = MaterialTheme.typography.titleLarge) },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          VaultCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { showPassphraseForCreate = true },
          ) {
            Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
              SettingsIconBadge(Icons.Rounded.CloudUpload, VaultPurpleBright)
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(strings.createEncryptedBackup, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(strings.createBackupDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
              }
            }
          }
        }

        item {
          VaultCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { showPassphraseForRestore = true },
          ) {
            Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
              SettingsIconBadge(Icons.Rounded.Restore, VaultEmerald)
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(strings.restoreEncryptedBackup, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(strings.restoreBackupDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
              }
            }
          }
        }

        item {
          VaultCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Key, contentDescription = null, tint = VaultPurpleBright)
                Spacer(modifier = Modifier.width(10.dp))
                Text(strings.recoveryInstructionsTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              }
              Text(
                text = strings.recoveryInstructionsBody,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
              OutlinedButton(
                onClick = { viewModel.regenerateRecoveryKey { key -> newRecoveryKey = key } },
                border = BorderStroke(1.dp, VaultBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(strings.regenerateRecoveryKey, color = VaultPurpleBright)
              }
            }
          }
        }

        item {
          VaultCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = VaultRose.copy(alpha = 0.08f),
            borderColor = VaultRose.copy(alpha = 0.35f),
          ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = VaultRose)
                Spacer(modifier = Modifier.width(10.dp))
                Text(strings.dataLossWarningTitle, style = MaterialTheme.typography.titleMedium, color = VaultRose)
              }
              Text(
                text = strings.dataLossWarningBody,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
            }
          }
        }
      }
    }
  }

  if (showPassphraseForCreate) {
    PassphraseDialog(
      title = strings.createEncryptedBackup,
      onDismiss = { showPassphraseForCreate = false },
      onConfirm = { pass ->
        showPassphraseForCreate = false
        onRequestCreateBackup(pass)
      },
    )
  }

  if (showPassphraseForRestore) {
    PassphraseDialog(
      title = strings.restoreEncryptedBackup,
      onDismiss = { showPassphraseForRestore = false },
      onConfirm = { pass ->
        showPassphraseForRestore = false
        onRequestRestoreBackup(pass)
      },
    )
  }

  newRecoveryKey?.let { key ->
    AlertDialog(
      onDismissRequest = { newRecoveryKey = null },
      containerColor = VaultSurface,
      titleContentColor = TextPrimary,
      title = { Text(strings.recoveryKeyGeneratedTitle) },
      text = {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(strings.recoveryKeyGeneratedBody, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
          Surface(
            color = VaultBlack,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, VaultPurple),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = key,
              style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, letterSpacing = 1.sp),
              color = VaultPurpleBright,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(14.dp),
            )
          }
          OutlinedButton(
            onClick = { clipboard.setText(AnnotatedString(key)) },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.copyRecoveryKey)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = { newRecoveryKey = null },
          colors = ButtonDefaults.buttonColors(containerColor = VaultPurple),
        ) {
          Text(strings.close)
        }
      },
    )
  }
}

@Composable
private fun SectionLabel(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.labelLarge,
    color = VaultPurpleBright,
    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
  )
}

@Composable
private fun SettingsIconBadge(icon: ImageVector, accent: Color) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.size(42.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(accent.copy(alpha = 0.16f)),
  ) {
    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
  }
}

@Composable
private fun SettingsActionRow(
  icon: ImageVector,
  accent: Color,
  title: String,
  subtitle: String,
  testTag: String,
  onClick: () -> Unit,
) {
  VaultCard(modifier = Modifier.fillMaxWidth().testTag(testTag), onClick = onClick) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      SettingsIconBadge(icon, accent)
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      }
      Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
    }
  }
}

@Composable
private fun StorageBreakdownRow(label: String, count: Int, bytes: Long) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text("$label ($count)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    Text(VaultRepository.formatFileSize(bytes), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
  }
}

@Composable
private fun ChangePasswordDialog(
  onDismiss: () -> Unit,
  onChangeCredentials: (
    currentPassword: String,
    newPassword: String,
    newPin: String,
    callback: (Boolean, String) -> Unit,
  ) -> Unit,
) {
  val strings = LocalStrings.current
  var currentPassword by remember { mutableStateOf("") }
  var newPassword by remember { mutableStateOf("") }
  var newPin by remember { mutableStateOf("") }
  var showPwd by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = VaultSurface,
    titleContentColor = TextPrimary,
    title = { Text(strings.changePasswordTitle) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        VaultSecretField(
          value = currentPassword,
          onValueChange = {
            currentPassword = it
            errorMsg = null
          },
          label = strings.currentPasswordLabel,
          showSecret = showPwd,
          onToggleVisibility = { showPwd = !showPwd },
          keyboardType = KeyboardType.Password,
        )
        VaultSecretField(
          value = newPassword,
          onValueChange = {
            newPassword = it
            errorMsg = null
          },
          label = strings.newPasswordLabel,
          showSecret = showPwd,
          onToggleVisibility = { showPwd = !showPwd },
          keyboardType = KeyboardType.Password,
        )
        VaultSecretField(
          value = newPin,
          onValueChange = { input ->
            if (input.length <= 6 && input.all { it.isDigit() }) {
              newPin = input
              errorMsg = null
            }
          },
          label = strings.newPinLabel,
          showSecret = false,
          onToggleVisibility = null,
          keyboardType = KeyboardType.NumberPassword,
        )
        if (errorMsg != null) {
          Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = VaultRose)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when {
            newPassword.length < 6 -> errorMsg = strings.passwordMinLengthError
            newPin.length !in 4..6 -> errorMsg = strings.pinFormatError
            else ->
              onChangeCredentials(currentPassword, newPassword, newPin) { ok, msg ->
                if (!ok) errorMsg = msg
              }
          }
        },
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

@Composable
private fun PassphraseDialog(
  title: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  val strings = LocalStrings.current
  var passphrase by remember { mutableStateOf("") }
  var showPwd by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = VaultSurface,
    titleContentColor = TextPrimary,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(strings.backupPassphraseHint, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        VaultSecretField(
          value = passphrase,
          onValueChange = {
            passphrase = it
            errorMsg = null
          },
          label = strings.backupPassphraseLabel,
          showSecret = showPwd,
          onToggleVisibility = { showPwd = !showPwd },
          keyboardType = KeyboardType.Password,
        )
        if (errorMsg != null) {
          Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = VaultRose)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (passphrase.length < 6) {
            errorMsg = strings.passwordMinLengthError
          } else {
            onConfirm(passphrase)
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = VaultPurple),
      ) {
        Text(strings.confirm)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancel, color = TextSecondary)
      }
    },
  )
}
