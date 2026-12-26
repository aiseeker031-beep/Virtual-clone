package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ClonedContainerDao {
    @Query("SELECT * FROM cloned_containers ORDER BY lastLaunchedAt DESC, createdAt DESC")
    fun observeAllContainers(): Flow<List<ClonedContainerEntity>>

    @Query("SELECT * FROM cloned_containers WHERE id = :id LIMIT 1")
    suspend fun getContainerById(id: String): ClonedContainerEntity?

    @Query("SELECT COUNT(*) FROM cloned_containers WHERE packageName = :packageName")
    suspend fun countClonesForPackage(packageName: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContainer(container: ClonedContainerEntity)

    @Update
    suspend fun updateContainer(container: ClonedContainerEntity)

    @Query("UPDATE cloned_containers SET lastLaunchedAt = :timestamp WHERE id = :id")
    suspend fun markLaunched(id: String, timestamp: Long)

    @Query("DELETE FROM cloned_containers WHERE id = :id")
    suspend fun deleteContainerById(id: String)
}

@Dao
interface VpnServerDao {
    @Query("SELECT * FROM vpn_servers ORDER BY isSelected DESC, CASE WHEN lastPingMs < 0 THEN 999999 ELSE lastPingMs END ASC")
    fun observeAllServers(): Flow<List<VpnServerEntity>>

    @Query("SELECT * FROM vpn_servers")
    suspend fun getAllServersOnce(): List<VpnServerEntity>

    @Query("SELECT * FROM vpn_servers WHERE isSelected = 1 LIMIT 1")
    suspend fun getSelectedServerOnce(): VpnServerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertServer(server: VpnServerEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(servers: List<VpnServerEntity>)

    @Query("UPDATE vpn_servers SET lastPingMs = :pingMs WHERE id = :id")
    suspend fun updatePing(id: String, pingMs: Int)

    @Query("UPDATE vpn_servers SET isSelected = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun selectServer(id: String)

    @Query("DELETE FROM vpn_servers WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustomServer(id: String)
}
