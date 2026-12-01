package com.example.security

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class VaultCryptoManager(
  private val keyDir: File,
  private val masterKeyProvider: MasterKeyProvider = AndroidKeyStoreMasterKeyProvider(),
) {
  private val secureRandom = SecureRandom()
  @Volatile private var cachedDek: SecretKey? = null

  init {
    if (!keyDir.exists()) {
      keyDir.mkdirs()
    }
  }

  @Synchronized
  fun getOrCreateVaultDek(): SecretKey {
    cachedDek?.let { return it }
    val dekFile = File(keyDir, WRAPPED_DEK_FILENAME)
    val masterKey = masterKeyProvider.getOrCreateMasterKey()

    if (dekFile.exists() && dekFile.length() > IV_LENGTH_BYTES) {
      val wrapped = dekFile.readBytes()
      val iv = wrapped.copyOfRange(0, IV_LENGTH_BYTES)
      val cipherBytes = wrapped.copyOfRange(IV_LENGTH_BYTES, wrapped.size)
      val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, masterKey, GCMParameterSpec(GCM_TAG_BITS, iv))
      val rawDek = cipher.doFinal(cipherBytes)
      val dek = SecretKeySpec(rawDek, "AES")
      cachedDek = dek
      return dek
    }

    val keyGen = KeyGenerator.getInstance("AES").apply { init(256, secureRandom) }
    val newDek = keyGen.generateKey()
    val iv = ByteArray(IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, masterKey, GCMParameterSpec(GCM_TAG_BITS, iv))
    val wrappedBytes = cipher.doFinal(newDek.encoded)

    atomicWriteBytes(dekFile, iv + wrappedBytes)
    cachedDek = newDek
    return newDek
  }

  fun encryptFile(input: InputStream, targetFile: File): Long {
    val dek = getOrCreateVaultDek()
    return encryptStreamToFile(input, targetFile, dek)
  }

  fun decryptFile(sourceFile: File, output: OutputStream): Long {
    val dek = getOrCreateVaultDek()
    return decryptFileToStream(sourceFile, output, dek)
  }

  fun encryptStreamToFile(input: InputStream, targetFile: File, key: SecretKey): Long {
    targetFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
    val tmpFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
    var totalPlainBytes = 0L
    try {
      FileOutputStream(tmpFile).use { fos ->
        totalPlainBytes = encryptStream(input, fos, key)
        fos.fd.sync()
      }
      if (targetFile.exists()) {
        targetFile.delete()
      }
      if (!tmpFile.renameTo(targetFile)) {
        tmpFile.copyTo(targetFile, overwrite = true)
        tmpFile.delete()
      }
      return totalPlainBytes
    } catch (e: Exception) {
      tmpFile.delete()
      throw e
    }
  }

  fun encryptStream(input: InputStream, output: OutputStream, key: SecretKey): Long {
    val dos = DataOutputStream(output)
    dos.write(STREAM_MAGIC)
    dos.writeInt(CHUNK_SIZE_BYTES)

    val buffer = ByteArray(CHUNK_SIZE_BYTES)
    var totalBytes = 0L
    var chunkIndex = 0

    var currentRead = readFully(input, buffer)
    if (currentRead == 0) {
      // Write single empty final chunk so empty files are still authenticated
      writeEncryptedChunk(dos, key, ByteArray(0), 0, chunkIndex, isFinal = true)
      dos.flush()
      return 0L
    }

    while (currentRead > 0) {
      totalBytes += currentRead
      val nextBuffer = ByteArray(CHUNK_SIZE_BYTES)
      val nextRead = readFully(input, nextBuffer)
      val isFinal = nextRead == 0
      writeEncryptedChunk(dos, key, buffer, currentRead, chunkIndex, isFinal)
      chunkIndex++
      if (isFinal) break
      System.arraycopy(nextBuffer, 0, buffer, 0, nextRead)
      currentRead = nextRead
    }
    dos.flush()
    return totalBytes
  }

  fun decryptFileToStream(sourceFile: File, output: OutputStream, key: SecretKey): Long {
    FileInputStream(sourceFile).use { fis ->
      return decryptStream(fis, output, key)
    }
  }

  fun decryptStream(input: InputStream, output: OutputStream, key: SecretKey): Long {
    val dis = DataInputStream(input)
    val magic = ByteArray(STREAM_MAGIC.size)
    dis.readFully(magic)
    if (!magic.contentEquals(STREAM_MAGIC)) {
      throw SecurityException("Invalid encrypted vault header")
    }
    val chunkSize = dis.readInt()
    if (chunkSize <= 0 || chunkSize > MAX_CHUNK_SIZE_BYTES) {
      throw SecurityException("Corrupted chunk size in encrypted stream")
    }

    var totalPlainBytes = 0L
    var expectedIndex = 0
    var sawFinal = false

    while (!sawFinal) {
      val iv = ByteArray(IV_LENGTH_BYTES)
      dis.readFully(iv)
      val flags = dis.readByte().toInt()
      val isFinal = flags == 1
      val cipherLen = dis.readInt()
      if (cipherLen < GCM_TAG_BYTES || cipherLen > chunkSize + GCM_TAG_BYTES + 64) {
        throw SecurityException("Invalid encrypted chunk length")
      }
      val cipherBytes = ByteArray(cipherLen)
      dis.readFully(cipherBytes)

      val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
      cipher.updateAAD(buildChunkAad(expectedIndex, isFinal))
      val plain = cipher.doFinal(cipherBytes)
      if (plain.isNotEmpty()) {
        output.write(plain)
        totalPlainBytes += plain.size
      }
      expectedIndex++
      sawFinal = isFinal
    }
    output.flush()
    return totalPlainBytes
  }

  fun encryptBytes(plain: ByteArray): ByteArray {
    val dek = getOrCreateVaultDek()
    val iv = ByteArray(IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, dek, GCMParameterSpec(GCM_TAG_BITS, iv))
    val encrypted = cipher.doFinal(plain)
    return iv + encrypted
  }

  fun decryptBytes(payload: ByteArray): ByteArray {
    if (payload.size <= IV_LENGTH_BYTES) {
      throw SecurityException("Invalid encrypted byte payload")
    }
    val dek = getOrCreateVaultDek()
    val iv = payload.copyOfRange(0, IV_LENGTH_BYTES)
    val cipherBytes = payload.copyOfRange(IV_LENGTH_BYTES, payload.size)
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, dek, GCMParameterSpec(GCM_TAG_BITS, iv))
    return cipher.doFinal(cipherBytes)
  }

  fun encryptFileWithPassphrase(input: InputStream, output: OutputStream, passphrase: String): Long {
    val salt = ByteArray(BACKUP_SALT_BYTES).also { secureRandom.nextBytes(it) }
    val key = derivePassphraseKey(passphrase, salt)
    output.write(BACKUP_MAGIC)
    output.write(salt)
    return encryptStream(input, output, key)
  }

  fun decryptFileWithPassphrase(input: InputStream, output: OutputStream, passphrase: String): Long {
    val dis = DataInputStream(input)
    val magic = ByteArray(BACKUP_MAGIC.size)
    dis.readFully(magic)
    if (!magic.contentEquals(BACKUP_MAGIC)) {
      throw SecurityException("Not a valid PRIVATE backup archive")
    }
    val salt = ByteArray(BACKUP_SALT_BYTES)
    dis.readFully(salt)
    val key = derivePassphraseKey(passphrase, salt)
    return decryptStream(dis, output, key)
  }

  fun decryptToByteArray(sourceFile: File): ByteArray {
    val baos = ByteArrayOutputStream()
    decryptFile(sourceFile, baos)
    return baos.toByteArray()
  }

  private fun derivePassphraseKey(passphrase: String, salt: ByteArray): SecretKey {
    val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    val spec = PBEKeySpec(passphrase.toCharArray(), salt, BACKUP_PBKDF2_ITERATIONS, 256)
    val keyBytes = factory.generateSecret(spec).encoded
    return SecretKeySpec(keyBytes, "AES")
  }

  private fun writeEncryptedChunk(
    dos: DataOutputStream,
    key: SecretKey,
    buffer: ByteArray,
    length: Int,
    chunkIndex: Int,
    isFinal: Boolean,
  ) {
    val iv = ByteArray(IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
    cipher.updateAAD(buildChunkAad(chunkIndex, isFinal))
    val encrypted = cipher.doFinal(buffer, 0, length)
    dos.write(iv)
    dos.writeByte(if (isFinal) 1 else 0)
    dos.writeInt(encrypted.size)
    dos.write(encrypted)
  }

  private fun buildChunkAad(index: Int, isFinal: Boolean): ByteArray =
    ByteBuffer.allocate(5).putInt(index).put(if (isFinal) 1.toByte() else 0.toByte()).array()

  private fun readFully(input: InputStream, buffer: ByteArray): Int {
    var total = 0
    while (total < buffer.size) {
      val read = input.read(buffer, total, buffer.size - total)
      if (read == -1) break
      total += read
    }
    return total
  }

  private fun atomicWriteBytes(target: File, bytes: ByteArray) {
    val tmp = File(target.parentFile, "${target.name}.tmp")
    FileOutputStream(tmp).use {
      it.write(bytes)
      it.fd.sync()
    }
    if (target.exists()) target.delete()
    if (!tmp.renameTo(target)) {
      tmp.copyTo(target, overwrite = true)
      tmp.delete()
    }
  }

  companion object {
    private const val WRAPPED_DEK_FILENAME = "vault_dek.wrapped"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_LENGTH_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val GCM_TAG_BYTES = 16
    private const val CHUNK_SIZE_BYTES = 64 * 1024
    private const val MAX_CHUNK_SIZE_BYTES = 4 * 1024 * 1024
    private const val BACKUP_SALT_BYTES = 16
    private const val BACKUP_PBKDF2_ITERATIONS = 120_000
    private val STREAM_MAGIC = byteArrayOf('P'.code.toByte(), 'V'.code.toByte(), 'E'.code.toByte(), '1'.code.toByte())
    private val BACKUP_MAGIC = byteArrayOf('P'.code.toByte(), 'V'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte(), '0'.code.toByte(), '1'.code.toByte())
  }
}
