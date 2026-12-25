package com.example.memory

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    @Query("SELECT * FROM long_term_memories ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM long_term_memories ORDER BY updatedAt DESC")
    suspend fun getAll(): List<MemoryEntity>

    @Query("SELECT * FROM long_term_memories WHERE slotKey = :slotKey LIMIT 1")
    suspend fun findBySlotKey(slotKey: String): MemoryEntity?

    @Query("SELECT * FROM long_term_memories WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): MemoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MemoryEntity): Long

    @Update
    suspend fun update(entity: MemoryEntity)

    @Query("DELETE FROM long_term_memories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM long_term_memories")
    suspend fun clearAll()
}
