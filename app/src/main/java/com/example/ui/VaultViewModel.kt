package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.LruCache
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SortOrder
import com.example.data.VaultCategory
import com.example.data.VaultDatabase
import com.example.data.VaultFolderEntity
import com.example.data.VaultItemEntity
import com.example.data.VaultRepository
import com.example.data.VaultStats
import com.example.i18n.AppLanguage
import com.example.i18n.stringsForLanguage
import com.example.security.AuthPreferences
import com.example.security.AutoLockOption
import com.example.security.VaultCryptoManager
import com.example.security.VaultSettingsState
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class VaultAuthStatus {
  LOADING,
  SETUP_REQUIRED,
  LOCKED,
  UNLOCKED,
}

class VaultViewModel(application: Application) : AndroidViewModel(application) {

  private val authPrefs = AuthPreferences(application)
  private val cryptoManager = VaultCryptoManager(File(application.filesDir, "vault_keys"))
  private val database = VaultDatabase.getInstance(application)
  val repository = VaultRepository(application, database.vaultDao(), cryptoManager)

  private val thumbnailCache = LruCache<String, ByteArray>(64)

  val settings: StateFlow<VaultSettingsState> =
    authPrefs.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = VaultSettingsState(),
    )

  val stats: StateFlow<VaultStats> =
    repository.statsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = VaultStats(),
    )

  val allItems: StateFlow<List<VaultItemEntity>> =
    repository.allItemsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val allFolders: StateFlow<List<VaultFolderEntity>> =
    repository.allFoldersFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  private val _authStatus = MutableStateFlow(VaultAuthStatus.LOADING)
  val authStatus: StateFlow<VaultAuthStatus> = _authStatus.asStateFlow()

  private val _setupRecoveryKey = MutableStateFlow<String?>(null)
  val setupRecoveryKey: StateFlow<String?> = _setupRecoveryKey.asStateFlow()

  private val _authError = MutableStateFlow<String?>(null)
  val authError: StateFlow<String?> = _authError.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _busyLabel = MutableStateFlow<String?>(null)
  val busyLabel: StateFlow<String?> = _busyLabel.asStateFlow()

  private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

  private var suppressNextBackgroundLock = false
  private var backgroundedAtMillis: Long? = null
  private var inactivityJob: Job? = null

  init {
    repository.clearPreviewCache()
    viewModelScope.launch {
      val initial = authPrefs.settingsFlow.first()
      _authStatus.value =
        if (initial.isInitialized) VaultAuthStatus.LOCKED else VaultAuthStatus.SETUP_REQUIRED
    }
  }

  private fun currentStrings() = stringsForLanguage(settings.value.language)

  fun clearAuthError() {
    _authError.value = null
  }

  fun setSuppressNextBackgroundLock(suppress: Boolean) {
    suppressNextBackgroundLock = suppress
  }

  fun recordUserActivity() {
    if (_authStatus.value != VaultAuthStatus.UNLOCKED) return
    scheduleInactivityLock()
  }

  private fun scheduleInactivityLock() {
    inactivityJob?.cancel()
    val option = settings.value.autoLockOption
    if (option == AutoLockOption.MANUAL || option == AutoLockOption.IMMEDIATE) return
    inactivityJob =
      viewModelScope.launch {
        delay(option.timeoutMillis)
        if (_authStatus.value == VaultAuthStatus.UNLOCKED && !suppressNextBackgroundLock) {
          lockVault()
        }
      }
  }

  fun onAppBackgrounded() {
    if (_authStatus.value != VaultAuthStatus.UNLOCKED) return
    if (suppressNextBackgroundLock) {
      return
    }
    backgroundedAtMillis = System.currentTimeMillis()
    if (settings.value.autoLockOption == AutoLockOption.IMMEDIATE) {
      lockVault()
    }
  }

  fun onAppForegrounded() {
    if (suppressNextBackgroundLock) {
      suppressNextBackgroundLock = false
      backgroundedAtMillis = null
      return
    }
    val bgAt = backgroundedAtMillis
    backgroundedAtMillis = null
    if (_authStatus.value != VaultAuthStatus.UNLOCKED) return

    val option = settings.value.autoLockOption
    if (option == AutoLockOption.IMMEDIATE) {
      lockVault()
    } else if (option != AutoLockOption.MANUAL && bgAt != null) {
      if (System.currentTimeMillis() - bgAt >= option.timeoutMillis) {
        lockVault()
      } else {
        scheduleInactivityLock()
      }
    }
  }

  fun lockVault() {
    inactivityJob?.cancel()
    thumbnailCache.evictAll()
    repository.clearPreviewCache()
    _authError.value = null
    if (settings.value.isInitialized) {
      _authStatus.value = VaultAuthStatus.LOCKED
    }
  }

  fun completeSetup(password: String, pin: String, fingerprintEnabled: Boolean) {
    viewModelScope.launch {
      val recoveryKey = authPrefs.initializeVaultCredentials(password, pin, fingerprintEnabled)
      _setupRecoveryKey.value = recoveryKey
    }
  }

  fun acknowledgeSetupRecoveryKey() {
    _setupRecoveryKey.value = null
    _authStatus.value = VaultAuthStatus.UNLOCKED
    scheduleInactivityLock()
  }

  fun unlockWithPassword(password: String) {
    viewModelScope.launch {
      val ok = authPrefs.verifyPassword(password)
      if (ok) {
        _authError.value = null
        _authStatus.value = VaultAuthStatus.UNLOCKED
        scheduleInactivityLock()
      } else {
        _authError.value = currentStrings().wrongCredentialsError
      }
    }
  }

  fun unlockWithPin(pin: String) {
    viewModelScope.launch {
      val ok = authPrefs.verifyPin(pin)
      if (ok) {
        _authError.value = null
        _authStatus.value = VaultAuthStatus.UNLOCKED
        scheduleInactivityLock()
      } else {
        _authError.value = currentStrings().wrongCredentialsError
      }
    }
  }

  fun unlockWithBiometric() {
    _authError.value = null
    _authStatus.value = VaultAuthStatus.UNLOCKED
    scheduleInactivityLock()
  }

  fun recoverWithKey(
    recoveryKey: String,
    newPassword: String,
    newPin: String,
    onResult: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      val strings = currentStrings()
      if (authPrefs.verifyRecoveryKey(recoveryKey)) {
        authPrefs.updateCredentials(newPassword, newPin)
        _authError.value = null
        _authStatus.value = VaultAuthStatus.UNLOCKED
        scheduleInactivityLock()
        onResult(true, strings.passwordResetSuccess)
      } else {
        onResult(false, strings.invalidRecoveryKeyError)
      }
    }
  }

  fun changePasswordAndPin(
    currentPassword: String,
    newPassword: String,
    newPin: String,
    onResult: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      val strings = currentStrings()
      if (authPrefs.verifyPassword(currentPassword)) {
        authPrefs.updateCredentials(newPassword, newPin)
        onResult(true, strings.passwordUpdatedSuccess)
      } else {
        onResult(false, strings.wrongCurrentPassword)
      }
    }
  }

  fun regenerateRecoveryKey(onGenerated: (String) -> Unit) {
    viewModelScope.launch {
      val newKey = authPrefs.regenerateRecoveryKey()
      onGenerated(newKey)
    }
  }

  fun setFingerprintEnabled(enabled: Boolean) {
    viewModelScope.launch { authPrefs.setFingerprintEnabled(enabled) }
  }

  fun setAutoLockOption(option: AutoLockOption) {
    viewModelScope.launch {
      authPrefs.setAutoLockOption(option)
      scheduleInactivityLock()
    }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { authPrefs.setLanguage(language) }
  }

  fun importUris(uris: List<Uri>, category: VaultCategory, folderId: String? = null) {
    if (uris.isEmpty()) return
    viewModelScope.launch {
      val strings = currentStrings()
      _isBusy.value = true
      _busyLabel.value = strings.importingProgress
      try {
        val count = repository.importUris(uris, category, folderId)
        if (count > 0) {
          _toastEvents.tryEmit(String.format(strings.importSuccessCount, count))
        } else {
          _toastEvents.tryEmit(strings.importFailed)
        }
      } finally {
        _isBusy.value = false
        _busyLabel.value = null
        recordUserActivity()
      }
    }
  }

  fun createFolder(name: String, category: VaultCategory) {
    viewModelScope.launch {
      repository.createFolder(name, category)
      recordUserActivity()
    }
  }

  fun renameFolder(folderId: String, newName: String) {
    viewModelScope.launch {
      repository.renameFolder(folderId, newName)
      recordUserActivity()
    }
  }

  fun deleteFolder(folderId: String) {
    viewModelScope.launch {
      repository.deleteFolder(folderId)
      recordUserActivity()
    }
  }

  fun renameItem(itemId: String, newName: String) {
    viewModelScope.launch {
      repository.renameItem(itemId, newName)
      recordUserActivity()
    }
  }

  fun moveItemToFolder(itemId: String, folderId: String?) {
    viewModelScope.launch {
      repository.moveItemToFolder(itemId, folderId)
      recordUserActivity()
    }
  }

  fun deleteItems(itemIds: List<String>) {
    viewModelScope.launch {
      itemIds.forEach { thumbnailCache.remove(it) }
      repository.deleteItems(itemIds)
      recordUserActivity()
    }
  }

  fun exportSingleItem(item: VaultItemEntity, targetUri: Uri) {
    viewModelScope.launch {
      val strings = currentStrings()
      _isBusy.value = true
      try {
        val ok = repository.exportItemToUri(item, targetUri)
        _toastEvents.tryEmit(
          if (ok) String.format(strings.exportSuccess, 1) else strings.exportFailed
        )
      } finally {
        _isBusy.value = false
        recordUserActivity()
      }
    }
  }

  fun exportMultipleItems(items: List<VaultItemEntity>, treeUri: Uri) {
    viewModelScope.launch {
      val strings = currentStrings()
      _isBusy.value = true
      try {
        val count = repository.exportItemsToDirectoryUri(items, treeUri)
        _toastEvents.tryEmit(
          if (count > 0) String.format(strings.exportSuccess, count) else strings.exportFailed
        )
      } finally {
        _isBusy.value = false
        recordUserActivity()
      }
    }
  }

  fun createEncryptedBackup(targetUri: Uri, passphrase: String) {
    viewModelScope.launch {
      val strings = currentStrings()
      _isBusy.value = true
      try {
        repository.createEncryptedBackup(targetUri, passphrase)
        _toastEvents.tryEmit(strings.backupSuccess)
      } catch (e: Exception) {
        _toastEvents.tryEmit(String.format(strings.backupError, e.localizedMessage ?: "Error"))
      } finally {
        _isBusy.value = false
        recordUserActivity()
      }
    }
  }

  fun restoreEncryptedBackup(sourceUri: Uri, passphrase: String) {
    viewModelScope.launch {
      val strings = currentStrings()
      _isBusy.value = true
      try {
        val count = repository.restoreFromEncryptedBackup(sourceUri, passphrase)
        _toastEvents.tryEmit(String.format(strings.restoreSuccess, count))
      } catch (_: Exception) {
        _toastEvents.tryEmit(strings.restoreError)
      } finally {
        _isBusy.value = false
        recordUserActivity()
      }
    }
  }

  suspend fun loadThumbnailBytes(item: VaultItemEntity): ByteArray? {
    thumbnailCache.get(item.id)?.let { return it }
    val bytes = repository.decryptThumbnailBytes(item) ?: return null
    thumbnailCache.put(item.id, bytes)
    return bytes
  }

  fun sortItems(items: List<VaultItemEntity>, order: SortOrder): List<VaultItemEntity> =
    when (order) {
      SortOrder.DATE_DESC -> items.sortedByDescending { it.createdAt }
      SortOrder.DATE_ASC -> items.sortedBy { it.createdAt }
      SortOrder.NAME_ASC -> items.sortedBy { it.displayName.lowercase() }
      SortOrder.NAME_DESC -> items.sortedByDescending { it.displayName.lowercase() }
      SortOrder.TYPE_ASC -> items.sortedBy { it.originalExtension.lowercase() }
      SortOrder.SIZE_DESC -> items.sortedByDescending { it.sizeBytes }
    }

  override fun onCleared() {
    super.onCleared()
    repository.clearPreviewCache()
  }
}
