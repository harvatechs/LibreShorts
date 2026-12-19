package com.github.libretube.shorts

import android.net.Uri
import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

/**
 * Pure Shorts eligibility policy and central [ValidatedShort] factory.
 *
 * Raw provider items must never enter visible lists, thumbnail loaders, prefetchers,
 * or players without passing through [validateOrNull].
 */
object ShortsPolicy {
    const val POLICY_VERSION = 1
    const val DEFAULT_EVIDENCE_TTL_MS = 24L * 60L * 60L * 1000L

    private val YOUTUBE_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    private val ALLOWED_HOSTS = setOf(
        "youtube.com",
        "m.youtube.com",
        "www.youtube.com",
        "www.youtube-nocookie.com",
        "youtu.be"
    )
    private val ALLOWED_SOURCES = setOf("youtube", "newpipe", "piped", "local_cache")

    enum class EvidenceType {
        EXPLICIT_SHORT_FLAG,
        NATIVE_SHORTS_TAB,
        EXPLICIT_NEGATIVE,
        NONE
    }

    enum class ItemKind {
        VIDEO,
        LIVE,
        UPCOMING,
        PREMIERE,
        LIVE_REPLAY,
        NON_VIDEO
    }

    enum class Availability {
        AVAILABLE,
        RESTRICTED,
        REMOVED,
        UNAVAILABLE,
        UNPLAYABLE
    }

    enum class DecisionKind {
        ADMIT,
        REJECT,
        EXCLUDE,
        QUARANTINE_RECHECK,
        UNKNOWN
    }

    data class ShortsEvidence(
        val videoId: String,
        val source: String,
        val evidenceType: EvidenceType,
        val isExplicitOrdinary: Boolean = false,
        val kind: ItemKind = ItemKind.VIDEO,
        val availability: Availability = Availability.AVAILABLE,
        val classifiedAtMillis: Long,
        val providerContext: String = "",
        val policyVersion: Int = POLICY_VERSION
    )

    data class CandidateShort(
        val id: String,
        val source: String,
        val title: String,
        val creatorId: String,
        val creatorName: String,
        val creatorAvatarUrl: String? = null,
        val creatorVerified: Boolean = false,
        val thumbnailUrl: String? = null,
        val description: String? = null,
        val durationSeconds: Long? = null,
        val views: Long? = null,
        val likes: Long? = null,
        val uploadedMillis: Long = 0L,
        val uploadedDate: String? = null,
        val soundAttribution: String? = null,
        val explicitIsShort: Boolean? = null,
        val kind: ItemKind = ItemKind.VIDEO,
        val availability: Availability = Availability.AVAILABLE,
        val topicTags: List<String> = emptyList()
    )

    data class PolicyDecision(
        val kind: DecisionKind,
        val reason: String
    )

    sealed class InboundLinkResult {
        data class CandidateShortId(val videoId: String) : InboundLinkResult()
        data class ChannelRoute(val uri: Uri) : InboundLinkResult()
        data class SearchRoute(val query: String) : InboundLinkResult()
        data class NotConfirmedShort(val reason: String) : InboundLinkResult()
    }

    fun isValidVideoId(id: String): Boolean = YOUTUBE_ID_REGEX.matches(id.trim())

    fun decide(
        item: CandidateShort,
        evidence: ShortsEvidence?,
        nowMillis: Long,
        evidenceTtlMs: Long = DEFAULT_EVIDENCE_TTL_MS
    ): PolicyDecision {
        // 1. Invalid identity or disallowed source -> reject
        if (!isValidVideoId(item.id) || item.source.isBlank() || item.source !in ALLOWED_SOURCES) {
            return PolicyDecision(DecisionKind.REJECT, "invalid_identity_or_source")
        }

        // 2. Live, scheduled, premiere, replay of live, non-video -> reject
        if (item.kind != ItemKind.VIDEO || (evidence != null && evidence.kind != ItemKind.VIDEO)) {
            return PolicyDecision(DecisionKind.REJECT, "non_vod_kind")
        }

        // 3. Restricted, removed, unavailable or unplayable -> exclude
        if (item.availability != Availability.AVAILABLE ||
            (evidence != null && evidence.availability != Availability.AVAILABLE)
        ) {
            return PolicyDecision(DecisionKind.EXCLUDE, "unavailable_or_restricted")
        }

        // 4. Authoritative ordinary-video classification -> reject
        if (item.explicitIsShort == false &&
            (evidence == null || evidence.evidenceType != EvidenceType.NATIVE_SHORTS_TAB)
        ) {
            return PolicyDecision(DecisionKind.REJECT, "explicit_ordinary_video")
        }
        if (evidence != null &&
            (evidence.isExplicitOrdinary || evidence.evidenceType == EvidenceType.EXPLICIT_NEGATIVE)
        ) {
            return PolicyDecision(DecisionKind.REJECT, "authoritative_ordinary_evidence")
        }

        // 5. Contradictory or stale evidence -> quarantine and recheck
        if (evidence != null) {
            if (evidence.videoId != item.id) {
                return PolicyDecision(DecisionKind.QUARANTINE_RECHECK, "evidence_id_mismatch")
            }
            if (evidence.policyVersion != POLICY_VERSION) {
                return PolicyDecision(DecisionKind.QUARANTINE_RECHECK, "policy_version_mismatch")
            }
            if (nowMillis - evidence.classifiedAtMillis > evidenceTtlMs || evidence.classifiedAtMillis > nowMillis + 60_000L) {
                return PolicyDecision(DecisionKind.QUARANTINE_RECHECK, "stale_evidence")
            }
            if (item.explicitIsShort == false && evidence.evidenceType == EvidenceType.EXPLICIT_SHORT_FLAG) {
                return PolicyDecision(DecisionKind.QUARANTINE_RECHECK, "contradictory_flag")
            }
        }

        // 6. Trusted positive for this exact ID -> admit
        if (evidence != null &&
            evidence.videoId == item.id &&
            (evidence.evidenceType == EvidenceType.EXPLICIT_SHORT_FLAG ||
                evidence.evidenceType == EvidenceType.NATIVE_SHORTS_TAB)
        ) {
            return PolicyDecision(DecisionKind.ADMIT, "trusted_positive")
        }

        // 7. Otherwise -> unknown, never render
        return PolicyDecision(DecisionKind.UNKNOWN, "missing_trusted_evidence")
    }

    fun validateOrNull(
        item: CandidateShort,
        evidence: ShortsEvidence?,
        nowMillis: Long,
        evidenceTtlMs: Long = DEFAULT_EVIDENCE_TTL_MS
    ): ValidatedShort? {
        val decision = decide(item, evidence, nowMillis, evidenceTtlMs)
        if (decision.kind != DecisionKind.ADMIT || evidence == null) return null

        return ValidatedShort(
            id = item.id.trim(),
            source = item.source,
            title = item.title,
            creatorId = item.creatorId,
            creatorName = item.creatorName,
            creatorAvatarUrl = item.creatorAvatarUrl,
            creatorVerified = item.creatorVerified,
            thumbnailUrl = item.thumbnailUrl,
            description = item.description,
            durationSeconds = item.durationSeconds,
            views = item.views,
            likes = item.likes,
            uploadedMillis = item.uploadedMillis,
            uploadedDate = item.uploadedDate,
            soundAttribution = item.soundAttribution,
            evidenceType = evidence.evidenceType,
            classifiedAtMillis = evidence.classifiedAtMillis,
            providerContext = evidence.providerContext,
            policyVersion = POLICY_VERSION,
            topicTags = item.topicTags
        )
    }

    fun validateInboundUrl(uri: Uri): InboundLinkResult {
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") {
            return InboundLinkResult.NotConfirmedShort("unsupported_scheme")
        }
        val host = uri.host?.lowercase() ?: return InboundLinkResult.NotConfirmedShort("missing_host")
        if (host !in ALLOWED_HOSTS) {
            return InboundLinkResult.NotConfirmedShort("disallowed_host")
        }

        val segments = uri.pathSegments.orEmpty()
        val first = segments.firstOrNull()?.lowercase().orEmpty()

        if (host == "youtu.be") {
            val id = segments.firstOrNull().orEmpty()
            return if (isValidVideoId(id)) {
                InboundLinkResult.CandidateShortId(id)
            } else {
                InboundLinkResult.NotConfirmedShort("invalid_short_link_id")
            }
        }

        return when {
            first == "shorts" && segments.size >= 2 -> {
                val id = segments[1]
                if (isValidVideoId(id)) {
                    InboundLinkResult.CandidateShortId(id)
                } else {
                    InboundLinkResult.NotConfirmedShort("invalid_shorts_id")
                }
            }
            first == "channel" || first.startsWith("@") -> {
                InboundLinkResult.ChannelRoute(uri)
            }
            first == "results" -> {
                val query = uri.getQueryParameter("search_query").orEmpty()
                if (query.isNotBlank()) InboundLinkResult.SearchRoute(query)
                else InboundLinkResult.NotConfirmedShort("empty_search")
            }
            else -> InboundLinkResult.NotConfirmedShort("ordinary_or_unsupported_path")
        }
    }
}

@Serializable
@Parcelize
data class ValidatedShort(
    val id: String,
    val source: String,
    val title: String,
    val creatorId: String,
    val creatorName: String,
    val creatorAvatarUrl: String? = null,
    val creatorVerified: Boolean = false,
    val thumbnailUrl: String? = null,
    val description: String? = null,
    val durationSeconds: Long? = null,
    val views: Long? = null,
    val likes: Long? = null,
    val uploadedMillis: Long = 0L,
    val uploadedDate: String? = null,
    val soundAttribution: String? = null,
    val evidenceType: ShortsPolicy.EvidenceType,
    val classifiedAtMillis: Long,
    val providerContext: String,
    val policyVersion: Int = ShortsPolicy.POLICY_VERSION,
    val topicTags: List<String> = emptyList()
) : Parcelable
