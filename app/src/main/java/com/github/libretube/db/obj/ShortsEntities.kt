package com.github.libretube.db.obj

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.github.libretube.shorts.ShortsPolicy
import com.github.libretube.shorts.ValidatedShort

@Entity(tableName = "shortsEvidence")
data class ShortsEvidenceEntity(
    @PrimaryKey val videoId: String,
    @ColumnInfo val source: String,
    @ColumnInfo val evidenceType: String,
    @ColumnInfo val isExplicitOrdinary: Boolean = false,
    @ColumnInfo val classifiedAtMillis: Long,
    @ColumnInfo val providerContext: String = "",
    @ColumnInfo val policyVersion: Int = ShortsPolicy.POLICY_VERSION
) {
    fun toEvidence(): ShortsPolicy.ShortsEvidence = ShortsPolicy.ShortsEvidence(
        videoId = videoId,
        source = source,
        evidenceType = runCatching { ShortsPolicy.EvidenceType.valueOf(evidenceType) }
            .getOrDefault(ShortsPolicy.EvidenceType.NONE),
        isExplicitOrdinary = isExplicitOrdinary,
        classifiedAtMillis = classifiedAtMillis,
        providerContext = providerContext,
        policyVersion = policyVersion
    )
}

@Entity(tableName = "savedShort")
data class SavedShortEntity(
    @PrimaryKey val videoId: String,
    @ColumnInfo val source: String,
    @ColumnInfo val title: String,
    @ColumnInfo val creatorId: String,
    @ColumnInfo val creatorName: String,
    @ColumnInfo val creatorAvatarUrl: String? = null,
    @ColumnInfo val creatorVerified: Boolean = false,
    @ColumnInfo val thumbnailUrl: String? = null,
    @ColumnInfo val description: String? = null,
    @ColumnInfo val durationSeconds: Long? = null,
    @ColumnInfo val views: Long? = null,
    @ColumnInfo val likes: Long? = null,
    @ColumnInfo val uploadedMillis: Long = 0L,
    @ColumnInfo val uploadedDate: String? = null,
    @ColumnInfo val soundAttribution: String? = null,
    @ColumnInfo val evidenceType: String,
    @ColumnInfo val classifiedAtMillis: Long,
    @ColumnInfo val providerContext: String = "",
    @ColumnInfo val policyVersion: Int = ShortsPolicy.POLICY_VERSION,
    @ColumnInfo val savedAtMillis: Long
) {
    fun toValidatedShort(): ValidatedShort = ValidatedShort(
        id = videoId,
        source = source,
        title = title,
        creatorId = creatorId,
        creatorName = creatorName,
        creatorAvatarUrl = creatorAvatarUrl,
        creatorVerified = creatorVerified,
        thumbnailUrl = thumbnailUrl,
        description = description,
        durationSeconds = durationSeconds,
        views = views,
        likes = likes,
        uploadedMillis = uploadedMillis,
        uploadedDate = uploadedDate,
        soundAttribution = soundAttribution,
        evidenceType = runCatching { ShortsPolicy.EvidenceType.valueOf(evidenceType) }
            .getOrDefault(ShortsPolicy.EvidenceType.NONE),
        classifiedAtMillis = classifiedAtMillis,
        providerContext = providerContext,
        policyVersion = policyVersion
    )

    companion object {
        fun fromValidated(short: ValidatedShort, savedAtMillis: Long): SavedShortEntity = SavedShortEntity(
            videoId = short.id,
            source = short.source,
            title = short.title,
            creatorId = short.creatorId,
            creatorName = short.creatorName,
            creatorAvatarUrl = short.creatorAvatarUrl,
            creatorVerified = short.creatorVerified,
            thumbnailUrl = short.thumbnailUrl,
            description = short.description,
            durationSeconds = short.durationSeconds,
            views = short.views,
            likes = short.likes,
            uploadedMillis = short.uploadedMillis,
            uploadedDate = short.uploadedDate,
            soundAttribution = short.soundAttribution,
            evidenceType = short.evidenceType.name,
            classifiedAtMillis = short.classifiedAtMillis,
            providerContext = short.providerContext,
            policyVersion = short.policyVersion,
            savedAtMillis = savedAtMillis
        )
    }
}

@Entity(tableName = "likedShort")
data class LikedShortEntity(
    @PrimaryKey val videoId: String,
    @ColumnInfo val source: String,
    @ColumnInfo val title: String,
    @ColumnInfo val creatorId: String,
    @ColumnInfo val creatorName: String,
    @ColumnInfo val creatorAvatarUrl: String? = null,
    @ColumnInfo val creatorVerified: Boolean = false,
    @ColumnInfo val thumbnailUrl: String? = null,
    @ColumnInfo val description: String? = null,
    @ColumnInfo val durationSeconds: Long? = null,
    @ColumnInfo val views: Long? = null,
    @ColumnInfo val likes: Long? = null,
    @ColumnInfo val uploadedMillis: Long = 0L,
    @ColumnInfo val uploadedDate: String? = null,
    @ColumnInfo val soundAttribution: String? = null,
    @ColumnInfo val evidenceType: String,
    @ColumnInfo val classifiedAtMillis: Long,
    @ColumnInfo val providerContext: String = "",
    @ColumnInfo val policyVersion: Int = ShortsPolicy.POLICY_VERSION,
    @ColumnInfo val likedAtMillis: Long
) {
    fun toValidatedShort(): ValidatedShort = ValidatedShort(
        id = videoId,
        source = source,
        title = title,
        creatorId = creatorId,
        creatorName = creatorName,
        creatorAvatarUrl = creatorAvatarUrl,
        creatorVerified = creatorVerified,
        thumbnailUrl = thumbnailUrl,
        description = description,
        durationSeconds = durationSeconds,
        views = views,
        likes = likes,
        uploadedMillis = uploadedMillis,
        uploadedDate = uploadedDate,
        soundAttribution = soundAttribution,
        evidenceType = runCatching { ShortsPolicy.EvidenceType.valueOf(evidenceType) }
            .getOrDefault(ShortsPolicy.EvidenceType.NONE),
        classifiedAtMillis = classifiedAtMillis,
        providerContext = providerContext,
        policyVersion = policyVersion
    )

    companion object {
        fun fromValidated(short: ValidatedShort, likedAtMillis: Long): LikedShortEntity = LikedShortEntity(
            videoId = short.id,
            source = short.source,
            title = short.title,
            creatorId = short.creatorId,
            creatorName = short.creatorName,
            creatorAvatarUrl = short.creatorAvatarUrl,
            creatorVerified = short.creatorVerified,
            thumbnailUrl = short.thumbnailUrl,
            description = short.description,
            durationSeconds = short.durationSeconds,
            views = short.views,
            likes = short.likes,
            uploadedMillis = short.uploadedMillis,
            uploadedDate = short.uploadedDate,
            soundAttribution = short.soundAttribution,
            evidenceType = short.evidenceType.name,
            classifiedAtMillis = short.classifiedAtMillis,
            providerContext = short.providerContext,
            policyVersion = short.policyVersion,
            likedAtMillis = likedAtMillis
        )
    }
}

@Entity(tableName = "hiddenCreator")
data class HiddenCreatorEntity(
    @PrimaryKey val creatorId: String,
    @ColumnInfo val creatorName: String,
    @ColumnInfo val hiddenAtMillis: Long
)

@Entity(tableName = "hiddenShort")
data class HiddenShortEntity(
    @PrimaryKey val videoId: String,
    @ColumnInfo val hiddenAtMillis: Long
)
