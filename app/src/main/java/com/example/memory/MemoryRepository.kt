package com.example.memory

import com.example.security.StringCipher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MemoryRepository(
    private val dao: MemoryDao,
    private val cipher: StringCipher
) {
    val allMemories: Flow<List<MemoryItem>> = dao.observeAll()
        .map { entities -> entities.mapNotNull { decryptEntity(it) } }
        .flowOn(Dispatchers.IO)

    suspend fun getAllDecrypted(): List<MemoryItem> = withContext(Dispatchers.IO) {
        dao.getAll().mapNotNull { decryptEntity(it) }
    }

    suspend fun retrieveRelevant(query: String, maxItems: Int = 5): List<MemoryItem> =
        withContext(Dispatchers.IO) {
            val all = dao.getAll().mapNotNull { decryptEntity(it) }
            MemoryDetector.rankRelevant(query, all, maxItems)
        }

    suspend fun saveOrUpdate(
        content: String,
        category: MemoryCategory? = null,
        explicitSlotKey: String? = null
    ): MemoryMutationResult = withContext(Dispatchers.IO) {
        val cleaned = content.trim()
        if (cleaned.isEmpty()) return@withContext MemoryMutationResult.Empty

        SensitiveDataGuard.check(cleaned)?.let { reason ->
            return@withContext MemoryMutationResult.BlockedSensitive(reason)
        }

        val resolvedCategory = category ?: MemoryDetector.inferCategory(cleaned)
        val slotKey = explicitSlotKey?.takeIf { it.isNotBlank() }?.let {
            it.lowercase().replace(Regex("""[^a-z0-9_]"""), "_").take(48)
        } ?: MemoryDetector.buildSlotKey(cleaned)
        val keywords = MemoryDetector.extractKeywords(cleaned)
        val langHint = MemoryDetector.detectLanguageHint(cleaned)
        val now = System.currentTimeMillis()

        val existing = dao.findBySlotKey(slotKey)
        if (existing != null) {
            val updated = existing.copy(
                category = resolvedCategory.name,
                encryptedContent = cipher.encrypt(cleaned),
                encryptedKeywords = cipher.encrypt(keywords.joinToString(",")),
                languageHint = langHint,
                updatedAt = now
            )
            dao.update(updated)
            val item = MemoryItem(
                id = updated.id,
                category = resolvedCategory,
                slotKey = slotKey,
                content = cleaned,
                keywords = keywords,
                languageHint = langHint,
                createdAt = updated.createdAt,
                updatedAt = now
            )
            MemoryMutationResult.Updated(item)
        } else {
            val entity = MemoryEntity(
                category = resolvedCategory.name,
                slotKey = slotKey,
                encryptedContent = cipher.encrypt(cleaned),
                encryptedKeywords = cipher.encrypt(keywords.joinToString(",")),
                languageHint = langHint,
                createdAt = now,
                updatedAt = now
            )
            val id = dao.insert(entity)
            val item = MemoryItem(
                id = id,
                category = resolvedCategory,
                slotKey = slotKey,
                content = cleaned,
                keywords = keywords,
                languageHint = langHint,
                createdAt = now,
                updatedAt = now
            )
            MemoryMutationResult.Saved(item)
        }
    }

    suspend fun updateMemory(
        id: Long,
        newContent: String,
        newCategory: MemoryCategory
    ): MemoryMutationResult = withContext(Dispatchers.IO) {
        val cleaned = newContent.trim()
        if (cleaned.isEmpty()) return@withContext MemoryMutationResult.Empty

        SensitiveDataGuard.check(cleaned)?.let { reason ->
            return@withContext MemoryMutationResult.BlockedSensitive(reason)
        }

        val existing = dao.findById(id) ?: return@withContext MemoryMutationResult.NotFound(id.toString())
        val keywords = MemoryDetector.extractKeywords(cleaned)
        val langHint = MemoryDetector.detectLanguageHint(cleaned)
        val slotKey = MemoryDetector.buildSlotKey(cleaned)
        val now = System.currentTimeMillis()

        val updated = existing.copy(
            category = newCategory.name,
            slotKey = slotKey,
            encryptedContent = cipher.encrypt(cleaned),
            encryptedKeywords = cipher.encrypt(keywords.joinToString(",")),
            languageHint = langHint,
            updatedAt = now
        )
        dao.update(updated)
        MemoryMutationResult.Updated(
            MemoryItem(
                id = updated.id,
                category = newCategory,
                slotKey = slotKey,
                content = cleaned,
                keywords = keywords,
                languageHint = langHint,
                createdAt = updated.createdAt,
                updatedAt = now
            )
        )
    }

    suspend fun deleteById(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    suspend fun deleteByQuery(query: String): MemoryMutationResult = withContext(Dispatchers.IO) {
        val all = dao.getAll().mapNotNull { decryptEntity(it) }
        val matches = MemoryDetector.rankRelevant(query, all, maxItems = 5)
        when {
            matches.isEmpty() -> MemoryMutationResult.NotFound(query)
            matches.size == 1 -> {
                dao.deleteById(matches.first().id)
                MemoryMutationResult.Deleted(matches)
            }
            else -> {
                // Ask confirmation if multiple memories could match
                MemoryMutationResult.NeedsConfirmation(matches, query)
            }
        }
    }

    suspend fun deleteMultiple(ids: List<Long>) = withContext(Dispatchers.IO) {
        ids.forEach { dao.deleteById(it) }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        dao.clearAll()
    }

    private fun decryptEntity(entity: MemoryEntity): MemoryItem? {
        val content = cipher.decrypt(entity.encryptedContent)
        if (content.isBlank()) return null
        val keywordsRaw = cipher.decrypt(entity.encryptedKeywords)
        val keywords = keywordsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        return MemoryItem(
            id = entity.id,
            category = MemoryCategory.fromRaw(entity.category),
            slotKey = entity.slotKey,
            content = content,
            keywords = keywords,
            languageHint = entity.languageHint,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt
        )
    }
}
