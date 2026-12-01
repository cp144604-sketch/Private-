package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.VaultCategory
import com.example.data.VaultDatabase
import com.example.data.VaultRepository
import com.example.security.AuthPreferences
import com.example.security.MasterKeyProvider
import com.example.security.VaultCryptoManager
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.GeneralSecurityException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VaultCryptoAndAuthTest {

  private class InMemoryMasterKeyProvider : MasterKeyProvider {
    private val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    override fun getOrCreateMasterKey(): SecretKey = key
  }

  @Test
  fun `aes gcm chunked encryption decrypts multi-chunk payload and rejects tampering`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val keyDir = File(context.filesDir, "test_keys_${System.nanoTime()}")
    val crypto = VaultCryptoManager(keyDir, InMemoryMasterKeyProvider())

    val payload = ByteArray(150_000) { (it % 251).toByte() }
    val encryptedFile = File(context.cacheDir, "sample_${System.nanoTime()}.pvblob")

    val written = crypto.encryptFile(ByteArrayInputStream(payload), encryptedFile)
    assertEquals(payload.size.toLong(), written)
    assertTrue(encryptedFile.exists())

    val decryptedOut = ByteArrayOutputStream()
    val read = crypto.decryptFile(encryptedFile, decryptedOut)
    assertEquals(payload.size.toLong(), read)
    assertArrayEquals(payload, decryptedOut.toByteArray())

    // Tamper with ciphertext byte and ensure authenticated decryption fails
    val tamperedBytes = encryptedFile.readBytes()
    tamperedBytes[tamperedBytes.size - 10] = (tamperedBytes[tamperedBytes.size - 10].toInt() xor 0x55).toByte()
    encryptedFile.writeBytes(tamperedBytes)

    var failed = false
    try {
      crypto.decryptFile(encryptedFile, ByteArrayOutputStream())
    } catch (_: GeneralSecurityException) {
      failed = true
    } catch (_: SecurityException) {
      failed = true
    }
    assertTrue("Tampered ciphertext must fail authentication", failed)

    encryptedFile.delete()
    keyDir.deleteRecursively()
  }

  @Test
  fun `passphrase backup encryption rejects wrong passphrase and restores valid one`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val keyDir = File(context.filesDir, "test_keys_bk_${System.nanoTime()}")
    val crypto = VaultCryptoManager(keyDir, InMemoryMasterKeyProvider())

    val secretData = "PRIVATE_VAULT_BACKUP_PAYLOAD".repeat(100).toByteArray()
    val encryptedStream = ByteArrayOutputStream()
    crypto.encryptFileWithPassphrase(ByteArrayInputStream(secretData), encryptedStream, "StrongPass#2026")
    val backupBytes = encryptedStream.toByteArray()

    // Valid passphrase
    val restored = ByteArrayOutputStream()
    crypto.decryptFileWithPassphrase(ByteArrayInputStream(backupBytes), restored, "StrongPass#2026")
    assertArrayEquals(secretData, restored.toByteArray())

    // Wrong passphrase
    var rejected = false
    try {
      crypto.decryptFileWithPassphrase(ByteArrayInputStream(backupBytes), ByteArrayOutputStream(), "WrongPass")
    } catch (_: GeneralSecurityException) {
      rejected = true
    } catch (_: SecurityException) {
      rejected = true
    }
    assertTrue(rejected)
    keyDir.deleteRecursively()
  }

  @Test
  fun `auth credentials hashing, verification, and recovery key reset`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = AuthPreferences(context)

    val recoveryKey = prefs.initializeVaultCredentials("SecretPass99", "2468", fingerprintEnabled = true)
    assertTrue(recoveryKey.length == 19) // XXXX-XXXX-XXXX-XXXX

    assertTrue(prefs.verifyPassword("SecretPass99"))
    assertFalse(prefs.verifyPassword("WrongPass"))
    assertTrue(prefs.verifyPin("2468"))
    assertFalse(prefs.verifyPin("0000"))
    assertTrue(prefs.verifyRecoveryKey(recoveryKey))
    assertTrue(prefs.verifyRecoveryKey(recoveryKey.replace("-", "").lowercase()))
    assertFalse(prefs.verifyRecoveryKey("AAAA-BBBB-CCCC-DDDD"))

    prefs.updateCredentials("NewPass123", "9876")
    assertFalse(prefs.verifyPassword("SecretPass99"))
    assertTrue(prefs.verifyPassword("NewPass123"))
    assertTrue(prefs.verifyPin("9876"))
  }

  @Test
  fun `repository imports encrypts exports and deletes file cleanly`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java).allowMainThreadQueries().build()
    val keyDir = File(context.filesDir, "repo_keys_${System.nanoTime()}")
    val crypto = VaultCryptoManager(keyDir, InMemoryMasterKeyProvider())
    val repo = VaultRepository(context, db.vaultDao(), crypto)

    val sourceFile = File(context.cacheDir, "secret_note.txt")
    val originalBytes = "Top secret Gujarati + English document: ખાનગી ફાઇલ".toByteArray(Charsets.UTF_8)
    sourceFile.writeBytes(originalBytes)

    val importedCount = repo.importUris(listOf(Uri.fromFile(sourceFile)), VaultCategory.DOCUMENTS)
    assertEquals(1, importedCount)

    val items = repo.allItemsFlow.first()
    assertEquals(1, items.size)
    val item = items.first()
    assertEquals("secret_note", item.displayName)
    assertEquals("txt", item.originalExtension)

    // Verify encrypted blob on disk does NOT contain plaintext
    val blobFile = File(File(context.filesDir, "vault_blobs"), item.encryptedFileName)
    assertTrue(blobFile.exists())
    assertTrue(File(File(context.filesDir, "vault_blobs"), ".nomedia").exists())
    assertFalse(String(blobFile.readBytes(), Charsets.UTF_8).contains("Top secret"))

    // Verify export decrypts cleanly
    val exportFile = File(context.cacheDir, "exported_note.txt")
    val exportedOk = repo.exportItemToUri(item, Uri.fromFile(exportFile))
    assertTrue(exportedOk)
    assertArrayEquals(originalBytes, exportFile.readBytes())

    // Verify permanent delete removes blob and DB entry
    repo.deleteItems(listOf(item.id))
    assertFalse(blobFile.exists())
    assertNotNull(repo.allItemsFlow.first())
    assertEquals(0, repo.allItemsFlow.first().size)

    db.close()
    sourceFile.delete()
    exportFile.delete()
    keyDir.deleteRecursively()
  }
}
