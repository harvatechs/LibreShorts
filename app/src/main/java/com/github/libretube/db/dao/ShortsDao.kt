package com.github.libretube.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.github.libretube.db.obj.HiddenCreatorEntity
import com.github.libretube.db.obj.HiddenShortEntity
import com.github.libretube.db.obj.LikedShortEntity
import com.github.libretube.db.obj.SavedShortEntity
import com.github.libretube.db.obj.ShortsEvidenceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShortsDao {
    @Query("SELECT * FROM shortsEvidence WHERE videoId = :videoId")
    suspend fun getEvidence(videoId: String): ShortsEvidenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvidence(evidence: ShortsEvidenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvidences(evidences: List<ShortsEvidenceEntity>)

    @Query("DELETE FROM shortsEvidence WHERE policyVersion != :policyVersion OR classifiedAtMillis < :minValidTimestamp")
    suspend fun purgeStaleEvidence(policyVersion: Int, minValidTimestamp: Long)

    @Query("SELECT * FROM savedShort ORDER BY savedAtMillis DESC")
    fun observeSavedShorts(): Flow<List<SavedShortEntity>>

    @Query("SELECT * FROM savedShort ORDER BY savedAtMillis DESC")
    suspend fun getSavedShorts(): List<SavedShortEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM savedShort WHERE videoId = :videoId)")
    suspend fun isSaved(videoId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveShort(entity: SavedShortEntity)

    @Query("DELETE FROM savedShort WHERE videoId = :videoId")
    suspend fun unsaveShort(videoId: String)

    @Query("SELECT * FROM likedShort ORDER BY likedAtMillis DESC")
    fun observeLikedShorts(): Flow<List<LikedShortEntity>>

    @Query("SELECT * FROM likedShort ORDER BY likedAtMillis DESC")
    suspend fun getLikedShorts(): List<LikedShortEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM likedShort WHERE videoId = :videoId)")
    suspend fun isLiked(videoId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun likeShort(entity: LikedShortEntity)

    @Query("DELETE FROM likedShort WHERE videoId = :videoId")
    suspend fun unlikeShort(videoId: String)

    @Query("SELECT * FROM hiddenCreator ORDER BY hiddenAtMillis DESC")
    fun observeHiddenCreators(): Flow<List<HiddenCreatorEntity>>

    @Query("SELECT * FROM hiddenCreator ORDER BY hiddenAtMillis DESC")
    suspend fun getHiddenCreators(): List<HiddenCreatorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun hideCreator(entity: HiddenCreatorEntity)

    @Query("DELETE FROM hiddenCreator WHERE creatorId = :creatorId")
    suspend fun unhideCreator(creatorId: String)

    @Query("SELECT videoId FROM hiddenShort")
    suspend fun getHiddenShortIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun hideShort(entity: HiddenShortEntity)

    @Query("DELETE FROM hiddenShort WHERE videoId = :videoId")
    suspend fun unhideShort(videoId: String)

    @Query("DELETE FROM hiddenShort")
    suspend fun clearHiddenShorts()
}
