package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.security.BiometricHelper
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

@Composable
fun SetupVaultScreen(
  currentLanguage: AppLanguage,
  generatedRecoveryKey: String?,
  onLanguageChange: (AppLanguage) -> Unit,
  onCompleteSetup: (password: String, pin: String, fingerprintEnabled: Boolean) -> Unit,
  onAcknowledgeRecoveryKey: () -> Unit,
) {
  val strings = LocalStrings.current
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val biometricAvailable = remember { BiometricHelper.isBiometricAvailable(context) }

  var password by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var pin by remember { mutableStateOf("") }
  var confirmPin by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }
  var enableFingerprint by remember { mutableStateOf(biometricAvailable) }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var copiedKey by remember { mutableStateOf(false) }

  Scaffold(containerColor = VaultBlack) { padding ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(padding)
          .safeDrawingPadding()
          .imePadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.widthIn(max = 520.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          LanguageTogglePill(
            currentLanguage = currentLanguage,
            onSelectLanguage = onLanguageChange,
          )
        }

        Spacer(modifier = Modifier.height(12.dp))
        PrivateLogoBadge(size = 84.dp)
        Spacer(modifier = Modifier.height(16.dp))

        if (generatedRecoveryKey != null) {
          VaultCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = VaultPurple.copy(alpha = 0.6f),
          ) {
            Column(
              modifier = Modifier.padding(22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint = VaultPurpleBright,
                modifier = Modifier.size(36.dp),
              )
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = strings.recoveryKeyGeneratedTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = strings.recoveryKeyGeneratedBody,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(18.dp))
              Surface(
                color = VaultBlack,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VaultPurple),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = generatedRecoveryKey,
                  style =
                    MaterialTheme.typography.titleLarge.copy(
                      fontFamily = FontFamily.Monospace,
                      letterSpacing = 1.5.sp,
                    ),
                  color = VaultPurpleBright,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(vertical = 16.dp, horizontal = 12.dp).testTag("recovery_key_text"),
                )
              }
              Spacer(modifier = Modifier.height(14.dp))
              OutlinedButton(
                onClick = {
                  clipboard.setText(AnnotatedString(generatedRecoveryKey))
                  copiedKey = true
                },
                border = BorderStroke(1.dp, VaultBorder),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("copy_recovery_key_button"),
              ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (copiedKey) strings.recoveryKeyCopied else strings.copyRecoveryKey)
              }
              Spacer(modifier = Modifier.height(12.dp))
              Button(
                onClick = onAcknowledgeRecoveryKey,
                colors = ButtonDefaults.buttonColors(containerColor = VaultPurple),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("acknowledge_recovery_button"),
              ) {
                Text(strings.savedRecoveryContinue, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        } else {
          Text(
            text = strings.setupTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = strings.setupSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(12.dp))
          OfflineEncryptionBadge(strings.offlineEncryptedBadge)
          Spacer(modifier = Modifier.height(22.dp))

          VaultCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              VaultSecretField(
                value = password,
                onValueChange = {
                  password = it
                  errorMsg = null
                },
                label = strings.masterPasswordLabel,
                showSecret = showPassword,
                onToggleVisibility = { showPassword = !showPassword },
                keyboardType = KeyboardType.Password,
                testTag = "setup_password_input",
              )
              VaultSecretField(
                value = confirmPassword,
                onValueChange = {
                  confirmPassword = it
                  errorMsg = null
                },
                label = strings.confirmPasswordLabel,
                showSecret = showPassword,
                onToggleVisibility = { showPassword = !showPassword },
                keyboardType = KeyboardType.Password,
                testTag = "setup_confirm_password_input",
              )
              VaultSecretField(
                value = pin,
                onValueChange = { input ->
                  if (input.length <= 6 && input.all { it.isDigit() }) {
                    pin = input
                    errorMsg = null
                  }
                },
                label = strings.quickPinLabel,
                showSecret = false,
                onToggleVisibility = null,
                keyboardType = KeyboardType.NumberPassword,
                testTag = "setup_pin_input",
              )
              VaultSecretField(
                value = confirmPin,
                onValueChange = { input ->
                  if (input.length <= 6 && input.all { it.isDigit() }) {
                    confirmPin = input
                    errorMsg = null
                  }
                },
                label = strings.confirmPinLabel,
                showSecret = false,
                onToggleVisibility = null,
                keyboardType = KeyboardType.NumberPassword,
                testTag = "setup_confirm_pin_input",
              )

              if (biometricAvailable) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                      imageVector = Icons.Rounded.Fingerprint,
                      contentDescription = null,
                      tint = VaultPurpleBright,
                      modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                      text = strings.enableFingerprintSetup,
                      style = MaterialTheme.typography.bodyMedium,
                      color = TextPrimary,
                    )
                  }
                  Switch(
                    checked = enableFingerprint,
                    onCheckedChange = { enableFingerprint = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = VaultPurple),
                  )
                }
              }

              if (errorMsg != null) {
                Text(
                  text = errorMsg.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = VaultRose,
                )
              }

              Spacer(modifier = Modifier.height(4.dp))
              Button(
                onClick = {
                  when {
                    password.length < 6 -> errorMsg = strings.passwordMinLengthError
                    password != confirmPassword -> errorMsg = strings.passwordMismatchError
                    pin.length !in 4..6 || !pin.all { it.isDigit() } -> errorMsg = strings.pinFormatError
                    pin != confirmPin -> errorMsg = strings.pinMismatchError
                    else -> onCompleteSetup(password, pin, enableFingerprint)
                  }
                },
                colors = ButtonDefaults.buttonColors(containerColor = VaultPurple),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("create_vault_button"),
              ) {
                Text(strings.createVaultButton, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun LockVaultScreen(
  currentLanguage: AppLanguage,
  fingerprintEnabled: Boolean,
  authError: String?,
  onClearError: () -> Unit,
  onLanguageChange: (AppLanguage) -> Unit,
  onUnlockPassword: (String) -> Unit,
  onUnlockPin: (String) -> Unit,
  onTriggerFingerprint: () -> Unit,
  onRecoverWithKey: (
    recoveryKey: String,
    newPassword: String,
    newPin: String,
    onResult: (Boolean, String) -> Unit,
  ) -> Unit,
) {
  val strings = LocalStrings.current
  val context = LocalContext.current
  val biometricAvailable = remember { BiometricHelper.isBiometricAvailable(context) }

  var usePinMode by remember { mutableStateOf(true) }
  var password by remember { mutableStateOf("") }
  var pin by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }
  var showRecoveryDialog by remember { mutableStateOf(false) }

  LaunchedEffect(fingerprintEnabled, biometricAvailable) {
    if (fingerprintEnabled && biometricAvailable) {
      onTriggerFingerprint()
    }
  }

  Scaffold(containerColor = VaultBlack) { padding ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(padding)
          .safeDrawingPadding()
          .imePadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.widthIn(max = 480.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          LanguageTogglePill(
            currentLanguage = currentLanguage,
            onSelectLanguage = onLanguageChange,
          )
        }

        Spacer(modifier = Modifier.height(18.dp))
        PrivateLogoBadge(size = 86.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = strings.appName,
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
          letterSpacing = 2.sp,
        )
        Text(
          text = strings.unlockSubtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(top = 4.dp),
        )

        Spacer(modifier = Modifier.height(20.dp))

        // PIN / Password Mode Switcher
        Surface(
          color = VaultSurface,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, VaultBorder),
        ) {
          Row(modifier = Modifier.padding(4.dp)) {
            ModeTab(
              label = strings.usePinTab,
              selected = usePinMode,
              onClick = {
                usePinMode = true
                onClearError()
              },
              testTag = "mode_tab_pin",
            )
            ModeTab(
              label = strings.usePasswordTab,
              selected = !usePinMode,
              onClick = {
                usePinMode = false
                onClearError()
              },
              testTag = "mode_tab_password",
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (usePinMode) {
          // Visual PIN Dots
          Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 8.dp),
          ) {
            repeat(6) { idx ->
              val filled = idx < pin.length
              Box(
                modifier =
                  Modifier.size(14.dp)
                    .clip(CircleShape)
                    .background(if (filled) VaultPurple else VaultSurfaceElevated),
              )
            }
          }

          if (authError != null) {
            Text(
              text = authError,
              style = MaterialTheme.typography.bodySmall,
              color = VaultRose,
              modifier = Modifier.padding(top = 6.dp),
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Numeric Keypad
          val rows =
            listOf(
              listOf("1", "2", "3"),
              listOf("4", "5", "6"),
              listOf("7", "8", "9"),
            )
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { row ->
              Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { digit ->
                  PinKeyButton(
                    label = digit,
                    onClick = {
                      onClearError()
                      if (pin.length < 6) {
                        pin += digit
                      }
                    },
                  )
                }
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
              // Fingerprint or Empty
              if (fingerprintEnabled && biometricAvailable) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier =
                    Modifier.size(68.dp)
                      .clip(CircleShape)
                      .background(VaultPurple.copy(alpha = 0.16f))
                      .clickable(onClick = onTriggerFingerprint)
                      .testTag("pin_fingerprint_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = strings.unlockWithFingerprint,
                    tint = VaultPurpleBright,
                    modifier = Modifier.size(28.dp),
                  )
                }
              } else {
                Spacer(modifier = Modifier.size(68.dp))
              }

              PinKeyButton(
                label = "0",
                onClick = {
                  onClearError()
                  if (pin.length < 6) pin += "0"
                },
              )

              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.size(68.dp)
                    .clip(CircleShape)
                    .background(VaultSurface)
                    .clickable {
                      onClearError()
                      if (pin.isNotEmpty()) pin = pin.dropLast(1)
                    }
                    .testTag("pin_backspace_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Backspace,
                  contentDescription = "Backspace",
                  tint = TextSecondary,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))
          Button(
            onClick = {
              onUnlockPin(pin)
              pin = ""
            },
            enabled = pin.length in 4..6,
            colors = ButtonDefaults.buttonColors(containerColor = VaultPurple),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("unlock_pin_button"),
          ) {
            Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.unlockButton, fontWeight = FontWeight.SemiBold)
          }
        } else {
          VaultCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              VaultSecretField(
                value = password,
                onValueChange = {
                  password = it
                  onClearError()
                },
                label = strings.enterPasswordHint,
                showSecret = showPassword,
                onToggleVisibility = { showPassword = !showPassword },
                keyboardType = KeyboardType.Password,
                onImeAction = {
                  if (password.isNotEmpty()) onUnlockPassword(password)
                },
                testTag = "unlock_password_input",
              )
              if (authError != null) {
                Text(
                  text = authError,
                  style = MaterialTheme.typography.bodySmall,
                  color = VaultRose,
                )
              }
              Button(
                onClick = { onUnlockPassword(password) },
                enabled = password.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = VaultPurple),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("unlock_password_button"),
              ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.unlockButton, fontWeight = FontWeight.SemiBold)
              }
              if (fingerprintEnabled && biometricAvailable) {
                OutlinedButton(
                  onClick = onTriggerFingerprint,
                  border = BorderStroke(1.dp, VaultBorder),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("unlock_fingerprint_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = null,
                    tint = VaultPurpleBright,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(strings.unlockWithFingerprint, color = TextPrimary)
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        TextButton(
          onClick = { showRecoveryDialog = true },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("forgot_password_button"),
        ) {
          Text(strings.forgotPasswordButton, color = VaultPurpleBright)
        }
      }
    }
  }

  if (showRecoveryDialog) {
    RecoveryDialog(
      onDismiss = { showRecoveryDialog = false },
      onRecoverWithKey = { key, newPass, newPin, onResult ->
        onRecoverWithKey(key, newPass, newPin) { ok, msg ->
          onResult(ok, msg)
          if (ok) showRecoveryDialog = false
        }
      },
    )
  }
}

@Composable
private fun ModeTab(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.clip(RoundedCornerShape(10.dp))
        .background(if (selected) VaultPurple else VaultSurface)
        .clickable(onClick = onClick)
        .padding(horizontal = 24.dp, vertical = 10.dp)
        .testTag(testTag),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = if (selected) TextPrimary else TextSecondary,
    )
  }
}

@Composable
private fun PinKeyButton(label: String, onClick: () -> Unit) {
  Surface(
    color = VaultSurface,
    shape = CircleShape,
    border = BorderStroke(1.dp, VaultBorder),
    modifier =
      Modifier.size(68.dp)
        .clip(CircleShape)
        .clickable(onClick = onClick)
        .testTag("pin_key_$label"),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.headlineSmall,
        color = TextPrimary,
      )
    }
  }
}

@Composable
fun VaultSecretField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  showSecret: Boolean,
  onToggleVisibility: (() -> Unit)?,
  keyboardType: KeyboardType,
  onImeAction: (() -> Unit)? = null,
  testTag: String = "",
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    singleLine = true,
    visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
    keyboardOptions =
      KeyboardOptions(
        keyboardType = keyboardType,
        imeAction = if (onImeAction != null) ImeAction.Done else ImeAction.Next,
      ),
    keyboardActions = KeyboardActions(onDone = { onImeAction?.invoke() }),
    trailingIcon =
      if (onToggleVisibility != null) {
        {
          IconButton(onClick = onToggleVisibility) {
            Icon(
              imageVector = if (showSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
              contentDescription = "Toggle visibility",
              tint = TextSecondary,
            )
          }
        }
      } else {
        null
      },
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedBorderColor = VaultPurple,
        unfocusedBorderColor = VaultBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = VaultPurpleBright,
        unfocusedLabelColor = TextSecondary,
        cursorColor = VaultPurpleBright,
      ),
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth().then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
  )
}

@Composable
private fun RecoveryDialog(
  onDismiss: () -> Unit,
  onRecoverWithKey: (
    recoveryKey: String,
    newPassword: String,
    newPin: String,
    onResult: (Boolean, String) -> Unit,
  ) -> Unit,
) {
  val strings = LocalStrings.current
  var recoveryKey by remember { mutableStateOf("") }
  var newPassword by remember { mutableStateOf("") }
  var newPin by remember { mutableStateOf("") }
  var showPwd by remember { mutableStateOf(false) }
  var statusMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = VaultSurface,
    titleContentColor = TextPrimary,
    textContentColor = TextSecondary,
    title = { Text(strings.recoveryDialogTitle) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(strings.recoveryDialogBody, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        OutlinedTextField(
          value = recoveryKey,
          onValueChange = {
            recoveryKey = it.uppercase()
            statusMsg = null
          },
          label = { Text(strings.recoveryKeyInputLabel) },
          singleLine = true,
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = VaultPurple,
              unfocusedBorderColor = VaultBorder,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("recovery_key_input"),
        )
        VaultSecretField(
          value = newPassword,
          onValueChange = {
            newPassword = it
            statusMsg = null
          },
          label = strings.newPasswordLabel,
          showSecret = showPwd,
          onToggleVisibility = { showPwd = !showPwd },
          keyboardType = KeyboardType.Password,
          testTag = "recovery_new_password_input",
        )
        VaultSecretField(
          value = newPin,
          onValueChange = { input ->
            if (input.length <= 6 && input.all { it.isDigit() }) {
              newPin = input
              statusMsg = null
            }
          },
          label = strings.newPinLabel,
          showSecret = false,
          onToggleVisibility = null,
          keyboardType = KeyboardType.NumberPassword,
          testTag = "recovery_new_pin_input",
        )
        if (statusMsg != null) {
          Text(
            text = statusMsg.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = VaultRose,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          when {
            newPassword.length < 6 -> statusMsg = strings.passwordMinLengthError
            newPin.length !in 4..6 -> statusMsg = strings.pinFormatError
            else ->
              onRecoverWithKey(recoveryKey, newPassword, newPin) { ok, msg ->
                if (!ok) statusMsg = msg
              }
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = VaultPurple),
        modifier = Modifier.testTag("verify_recovery_button"),
      ) {
        Text(strings.verifyAndResetButton)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancel, color = TextSecondary)
      }
    },
  )
}
