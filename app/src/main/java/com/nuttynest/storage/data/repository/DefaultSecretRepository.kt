package com.nuttynest.storage.data.repository

import android.content.Context
import android.net.Uri
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nuttynest.storage.data.local.dao.SecretDao
import com.nuttynest.storage.data.local.entity.SecretItemEntity
import com.nuttynest.storage.di.IoDispatcher
import com.nuttynest.storage.domain.model.SecretImportResult
import com.nuttynest.storage.domain.model.SecretItem
import com.nuttynest.storage.domain.model.SecretMoveOutResult
import com.nuttynest.storage.domain.model.SecretTransferProgress
import com.nuttynest.storage.domain.model.SecretUnlockResult
import com.nuttynest.storage.domain.model.SecretVaultState
import com.nuttynest.storage.domain.repository.SecretRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

private val Context.secretSecurityDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nutty_secret_security",
)

@Singleton
class DefaultSecretRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val secretDao: SecretDao,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SecretRepository {
    private object Keys {
        val pinSalt = stringPreferencesKey("pin_salt")
        val pinVerifier = stringPreferencesKey("pin_verifier")
        val failedAttempts = intPreferencesKey("failed_attempts")
        val lockoutUntil = longPreferencesKey("lockout_until")
    }

    private val unlocked = MutableStateFlow(false)
    private val security = context.secretSecurityDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }

    override val state: Flow<SecretVaultState> = combine(
        security,
        unlocked,
        secretDao.observeAll(),
    ) { preferences, sessionUnlocked, entities ->
        val record = preferences.toSecurityRecord()
        val canRead = record.configured && sessionUnlocked
        SecretVaultState(
            configured = record.configured,
            unlocked = canRead,
            items = if (canRead) {
                entities.mapNotNull { entity -> runCatching { entity.toDomain() }.getOrNull() }
            } else {
                emptyList()
            },
            failedAttempts = record.failedAttempts,
            lockoutUntilMillis = record.lockoutUntil,
        )
    }.flowOn(ioDispatcher)

    override suspend fun configurePin(pin: CharArray): Boolean = withContext(ioDispatcher) {
        if (!SecretPinHasher.validPin(pin)) return@withContext false
        val salt = SecretPinHasher.newSalt()
        val verifier = try {
            SecretPinHasher.derive(pin, salt)
        } catch (_: Throwable) {
            return@withContext false
        }
        try {
            getOrCreateKey()
            context.secretSecurityDataStore.edit { preferences ->
                with(SecretPinHasher) {
                    preferences[Keys.pinSalt] = salt.toHex()
                    preferences[Keys.pinVerifier] = verifier.toHex()
                }
                preferences[Keys.failedAttempts] = 0
                preferences[Keys.lockoutUntil] = 0L
            }
            unlocked.value = true
            true
        } catch (_: Throwable) {
            false
        } finally {
            salt.fill(0)
            verifier.fill(0)
        }
    }

    override suspend fun unlock(pin: CharArray): SecretUnlockResult = withContext(ioDispatcher) {
        if (!SecretPinHasher.validPin(pin)) return@withContext SecretUnlockResult.WrongPin(MAX_PIN_FAILURES)
        val record = security.first().toSecurityRecord()
        if (!record.configured) return@withContext SecretUnlockResult.Failed
        val now = System.currentTimeMillis()
        if (record.lockoutUntil > now) return@withContext SecretUnlockResult.LockedOut(record.lockoutUntil)
        val salt = record.salt ?: return@withContext SecretUnlockResult.Failed
        val stored = record.verifier ?: return@withContext SecretUnlockResult.Failed
        val candidate = try {
            SecretPinHasher.derive(pin, salt)
        } catch (_: Throwable) {
            return@withContext SecretUnlockResult.Failed
        }
        try {
            if (SecretPinHasher.matches(candidate, stored)) {
                if (secretDao.getAll().isNotEmpty() && loadKey() == null) {
                    return@withContext SecretUnlockResult.Failed
                }
                getOrCreateKey()
                context.secretSecurityDataStore.edit { preferences ->
                    preferences[Keys.failedAttempts] = 0
                    preferences[Keys.lockoutUntil] = 0L
                }
                unlocked.value = true
                SecretUnlockResult.Unlocked
            } else {
                val failed = record.failedAttempts + 1
                if (failed >= MAX_PIN_FAILURES) {
                    val until = now + LOCKOUT_MILLIS
                    context.secretSecurityDataStore.edit { preferences ->
                        preferences[Keys.failedAttempts] = 0
                        preferences[Keys.lockoutUntil] = until
                    }
                    SecretUnlockResult.LockedOut(until)
                } else {
                    context.secretSecurityDataStore.edit { preferences ->
                        preferences[Keys.failedAttempts] = failed
                        preferences[Keys.lockoutUntil] = 0L
                    }
                    SecretUnlockResult.WrongPin(MAX_PIN_FAILURES - failed)
                }
            }
        } finally {
            candidate.fill(0)
            salt.fill(0)
            stored.fill(0)
        }
    }

    override suspend fun unlockAfterBiometric(): Boolean = withContext(ioDispatcher) {
        val record = security.first().toSecurityRecord()
        val now = System.currentTimeMillis()
        if (!record.configured || record.lockoutUntil > now || loadKey() == null) return@withContext false
        context.secretSecurityDataStore.edit { preferences ->
            preferences[Keys.failedAttempts] = 0
            preferences[Keys.lockoutUntil] = 0L
        }
        unlocked.value = true
        true
    }

    override suspend fun lock() = withContext(ioDispatcher) {
        unlocked.value = false
        runCatching { File(context.cacheDir, SECRET_CACHE_DIRECTORY).deleteRecursively() }
        Unit
    }

    override suspend fun import(
        sourceUris: List<String>,
        onProgress: (SecretTransferProgress) -> Unit,
    ): SecretImportResult = withContext(ioDispatcher) {
        if (!unlocked.value) return@withContext SecretImportResult(0, 0, sourceUris.size)
        val sources = sourceUris.distinct().mapNotNull { raw -> querySource(raw.toUri()) }
        val totalBytes = sources.sumOf { it.size.coerceAtLeast(0L) }
        val available = StatFs(context.filesDir.absolutePath).availableBytes
        if (totalBytes > available * 9L / 10L || totalBytes > MAX_SECRET_TRANSFER_BYTES) {
            return@withContext SecretImportResult(0, 0, sources.size)
        }
        val directory = File(context.filesDir, SECRET_DIRECTORY).apply {
            if (!mkdirs() && !isDirectory) throw IOException("Cannot create secret directory")
        }
        var imported = 0
        var retained = 0
        var failed = sourceUris.size - sources.size
        var processedBytes = 0L
        sources.forEach { source ->
            currentCoroutineContext().ensureActive()
            val id = UUID.randomUUID().toString()
            val temporary = File(directory, "$id.tmp")
            val target = File(directory, "$id.nns")
            try {
                context.contentResolver.openInputStream(source.uri)?.buffered()?.use { input ->
                    processedBytes = encryptFile(input, temporary, processedBytes, MAX_SECRET_TRANSFER_BYTES) { bytes ->
                        onProgress(SecretTransferProgress(source.name, imported, sources.size, bytes, totalBytes))
                    }
                } ?: throw IOException("Cannot read source")
                if (!temporary.renameTo(target)) throw IOException("Cannot commit encrypted file")
                val metadata = "${source.mimeType.orEmpty()}\n${source.uri}"
                val entity = SecretItemEntity(
                    id = id,
                    encryptedName = encryptSmall(source.name.toByteArray(Charsets.UTF_8)),
                    encryptedMetadata = encryptSmall(metadata.toByteArray(Charsets.UTF_8)),
                    encryptedPath = target.absolutePath,
                    sizeBytes = source.size.coerceAtLeast(0L),
                    mimeType = source.mimeType,
                    addedAtMillis = System.currentTimeMillis(),
                )
                try {
                    secretDao.upsert(listOf(entity))
                } catch (error: Throwable) {
                    target.delete()
                    throw error
                }
                imported++
                if (!deleteOriginal(source.uri)) retained++
                onProgress(SecretTransferProgress(source.name, imported, sources.size, processedBytes, totalBytes))
            } catch (cancelled: CancellationException) {
                temporary.delete()
                throw cancelled
            } catch (_: Throwable) {
                temporary.delete()
                failed++
            }
        }
        SecretImportResult(imported, retained, failed)
    }

    override suspend fun moveOut(
        itemIds: Collection<String>,
        destinationTreeUri: String,
        onProgress: (SecretTransferProgress) -> Unit,
    ): SecretMoveOutResult = withContext(ioDispatcher) {
        if (!unlocked.value) return@withContext SecretMoveOutResult(0, itemIds.size)
        val items = secretDao.get(itemIds).mapNotNull { entity ->
            runCatching { entity to entity.displayName() }.getOrNull()
        }
        val totalBytes = items.sumOf { it.first.sizeBytes }
        val rootTree = destinationTreeUri.toUri()
        val root = DocumentsContract.buildDocumentUriUsingTree(
            rootTree,
            DocumentsContract.getTreeDocumentId(rootTree),
        )
        var moved = 0
        var failed = itemIds.size - items.size
        var processedBytes = 0L
        items.forEach { (entity, name) ->
            currentCoroutineContext().ensureActive()
            var destination: Uri? = null
            try {
                destination = DocumentsContract.createDocument(
                    context.contentResolver,
                    root,
                    entity.mimeType ?: "application/octet-stream",
                    name,
                ) ?: throw IOException("Cannot create destination")
                context.contentResolver.openOutputStream(destination, "w")?.buffered()?.use { output ->
                    processedBytes = decryptFile(File(entity.encryptedPath), output, processedBytes) { bytes ->
                        onProgress(SecretTransferProgress(name, moved, items.size, bytes, totalBytes))
                    }
                } ?: throw IOException("Cannot write destination")
                if (!File(entity.encryptedPath).delete()) throw IOException("Cannot remove encrypted source")
                secretDao.delete(listOf(entity.id))
                moved++
                onProgress(SecretTransferProgress(name, moved, items.size, processedBytes, totalBytes))
            } catch (cancelled: CancellationException) {
                destination?.let { runCatching { DocumentsContract.deleteDocument(context.contentResolver, it) } }
                throw cancelled
            } catch (_: Throwable) {
                destination?.let { runCatching { DocumentsContract.deleteDocument(context.contentResolver, it) } }
                failed++
            }
        }
        SecretMoveOutResult(moved, failed)
    }

    private fun querySource(uri: Uri): SourceItem? {
        var name: String? = null
        var size = -1L
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) name = cursor.getString(nameIndex)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
            }
        }
        val safeName = name
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.takeIf { it.isNotBlank() && it != "." && it != ".." }
            ?: return null
        return SourceItem(uri, safeName, size, context.contentResolver.getType(uri))
    }

    private fun deleteOriginal(uri: Uri): Boolean = runCatching {
        if (DocumentsContract.isDocumentUri(context, uri)) {
            DocumentsContract.deleteDocument(context.contentResolver, uri)
        } else {
            context.contentResolver.delete(uri, null, null) > 0
        }
    }.getOrDefault(false)

    private fun SecretItemEntity.toDomain() = SecretItem(
        id = id,
        displayName = displayName(),
        sizeBytes = sizeBytes,
        mimeType = mimeType,
        addedAtMillis = addedAtMillis,
    )

    private fun SecretItemEntity.displayName(): String =
        decryptSmall(encryptedName).toString(Charsets.UTF_8)

    private fun encryptSmall(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, getOrCreateKey()) }
        val encrypted = cipher.doFinal(plain)
        return byteArrayOf(cipher.iv.size.toByte()) + cipher.iv + encrypted
    }

    private fun decryptSmall(envelope: ByteArray): ByteArray {
        if (envelope.isEmpty()) throw IOException("Missing encrypted metadata")
        val ivSize = envelope[0].toInt() and 0xff
        if (ivSize !in 12..32 || envelope.size <= 1 + ivSize) throw IOException("Invalid encrypted metadata")
        val iv = envelope.copyOfRange(1, 1 + ivSize)
        val encrypted = envelope.copyOfRange(1 + ivSize, envelope.size)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, loadKey() ?: throw IOException("Missing secret key"), GCMParameterSpec(128, iv))
        }
        return cipher.doFinal(encrypted)
    }

    private suspend fun encryptFile(
        input: java.io.InputStream,
        target: File,
        initialBytes: Long,
        limit: Long,
        onBytes: (Long) -> Unit,
    ): Long {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, getOrCreateKey()) }
        FileOutputStream(target).buffered().use { raw ->
            raw.write(FILE_MAGIC)
            raw.write(cipher.iv.size)
            raw.write(cipher.iv)
            raw.flush()
            CipherOutputStream(raw, cipher).use { encrypted ->
                return copySecretStream(input, encrypted, initialBytes, limit, onBytes)
            }
        }
    }

    private suspend fun decryptFile(
        source: File,
        output: java.io.OutputStream,
        initialBytes: Long,
        onBytes: (Long) -> Unit,
    ): Long {
        FileInputStream(source).buffered().use { raw ->
            val magic = ByteArray(FILE_MAGIC.size)
            raw.readFully(magic)
            if (!magic.contentEquals(FILE_MAGIC)) throw IOException("Invalid secret file")
            val ivSize = raw.read()
            if (ivSize !in 12..32) throw IOException("Invalid secret IV")
            val iv = ByteArray(ivSize)
            raw.readFully(iv)
            val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, loadKey() ?: throw IOException("Missing secret key"), GCMParameterSpec(128, iv))
            }
            CipherInputStream(raw, cipher).use { decrypted ->
                return copySecretStream(decrypted, output, initialBytes, MAX_SECRET_TRANSFER_BYTES, onBytes)
            }
        }
    }

    private fun java.io.InputStream.readFully(target: ByteArray) {
        var offset = 0
        while (offset < target.size) {
            val read = read(target, offset, target.size - offset)
            if (read < 0) throw IOException("Incomplete secret file")
            offset += read
        }
    }

    private suspend fun copySecretStream(
        input: java.io.InputStream,
        output: java.io.OutputStream,
        initialBytes: Long,
        limit: Long,
        onBytes: (Long) -> Unit,
    ): Long {
        val buffer = ByteArray(COPY_BUFFER_BYTES)
        var total = initialBytes
        var lastProgressAt = 0L
        while (true) {
            currentCoroutineContext().ensureActive()
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > limit) throw IOException("Secret transfer limit exceeded")
            output.write(buffer, 0, count)
            val now = System.currentTimeMillis()
            if (now - lastProgressAt >= PROGRESS_INTERVAL_MILLIS) {
                lastProgressAt = now
                onBytes(total)
            }
        }
        return total
    }

    private fun getOrCreateKey(): SecretKey = loadKey() ?: KeyGenerator
        .getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        .apply {
            init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setKeySize(256)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
        }
        .generateKey()

    private fun loadKey(): SecretKey? = KeyStore.getInstance(ANDROID_KEYSTORE).run {
        load(null)
        getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun Preferences.toSecurityRecord(): SecurityRecord {
        val salt = with(SecretPinHasher) { this@toSecurityRecord[Keys.pinSalt]?.hexToBytes() }
        val verifier = with(SecretPinHasher) { this@toSecurityRecord[Keys.pinVerifier]?.hexToBytes() }
        return SecurityRecord(
            salt = salt,
            verifier = verifier,
            failedAttempts = this[Keys.failedAttempts] ?: 0,
            lockoutUntil = this[Keys.lockoutUntil] ?: 0L,
        )
    }

    private data class SecurityRecord(
        val salt: ByteArray?,
        val verifier: ByteArray?,
        val failedAttempts: Int,
        val lockoutUntil: Long,
    ) {
        val configured: Boolean get() = salt != null && verifier != null
    }

    private data class SourceItem(
        val uri: Uri,
        val name: String,
        val size: Long,
        val mimeType: String?,
    )

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "nutty_nest_secret_aes_gcm_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val SECRET_DIRECTORY = "hollow_secret"
        const val SECRET_CACHE_DIRECTORY = "secret_preview"
        const val MAX_PIN_FAILURES = 5
        const val LOCKOUT_MILLIS = 30_000L
        const val MAX_SECRET_TRANSFER_BYTES = 20L * 1024L * 1024L * 1024L
        const val COPY_BUFFER_BYTES = 64 * 1024
        const val PROGRESS_INTERVAL_MILLIS = 100L
        val FILE_MAGIC = byteArrayOf('N'.code.toByte(), 'N'.code.toByte(), 'S'.code.toByte(), 1)
    }
}
