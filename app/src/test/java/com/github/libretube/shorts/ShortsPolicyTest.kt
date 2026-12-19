package com.github.libretube.shorts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortsPolicyTest {
    private val now = 1_700_000_000_000L

    private fun baseCandidate(
        id: String = "dQw4w9WgXcQ",
        durationSeconds: Long? = 15L,
        explicitIsShort: Boolean? = true,
        kind: ShortsPolicy.ItemKind = ShortsPolicy.ItemKind.VIDEO,
        availability: ShortsPolicy.Availability = ShortsPolicy.Availability.AVAILABLE,
        title: String = "Sample Short"
    ) = ShortsPolicy.CandidateShort(
        id = id,
        source = "newpipe",
        title = title,
        creatorId = "UC_creator_1",
        creatorName = "Creator One",
        durationSeconds = durationSeconds,
        explicitIsShort = explicitIsShort,
        kind = kind,
        availability = availability
    )

    private fun baseEvidence(
        id: String = "dQw4w9WgXcQ",
        type: ShortsPolicy.EvidenceType = ShortsPolicy.EvidenceType.EXPLICIT_SHORT_FLAG,
        isExplicitOrdinary: Boolean = false,
        kind: ShortsPolicy.ItemKind = ShortsPolicy.ItemKind.VIDEO,
        availability: ShortsPolicy.Availability = ShortsPolicy.Availability.AVAILABLE,
        classifiedAt: Long = now - 1_000L,
        policyVersion: Int = ShortsPolicy.POLICY_VERSION
    ) = ShortsPolicy.ShortsEvidence(
        videoId = id,
        source = "newpipe",
        evidenceType = type,
        isExplicitOrdinary = isExplicitOrdinary,
        kind = kind,
        availability = availability,
        classifiedAtMillis = classifiedAt,
        providerContext = "test",
        policyVersion = policyVersion
    )

    @Test
    fun `explicit confirmed 15-second Short is admitted`() {
        val result = ShortsPolicy.validateOrNull(baseCandidate(durationSeconds = 15L), baseEvidence(), now)
        assertNotNull(result)
        assertEquals("dQw4w9WgXcQ", result?.id)
    }

    @Test
    fun `explicit confirmed square 140-second Short is admitted without 60s cutoff`() {
        val result = ShortsPolicy.validateOrNull(baseCandidate(durationSeconds = 140L), baseEvidence(), now)
        assertNotNull(result)
        assertEquals(140L, result?.durationSeconds)
    }

    @Test
    fun `ordinary 12-second vertical upload tagged #shorts is rejected`() {
        val candidate = baseCandidate(durationSeconds = 12L, explicitIsShort = false, title = "Cool clip #shorts")
        val evidence = baseEvidence(type = ShortsPolicy.EvidenceType.EXPLICIT_NEGATIVE, isExplicitOrdinary = true)
        val decision = ShortsPolicy.decide(candidate, evidence, now)
        assertEquals(ShortsPolicy.DecisionKind.REJECT, decision.kind)
        assertNull(ShortsPolicy.validateOrNull(candidate, evidence, now))
    }

    @Test
    fun `unknown 30-second clip with missing evidence is withheld`() {
        val candidate = baseCandidate(durationSeconds = 30L, explicitIsShort = null)
        val decision = ShortsPolicy.decide(candidate, null, now)
        assertEquals(ShortsPolicy.DecisionKind.UNKNOWN, decision.kind)
        assertNull(ShortsPolicy.validateOrNull(candidate, null, now))
    }

    @Test
    fun `live upcoming premiere replay and restricted items are excluded even with positive hint`() {
        for (kind in listOf(
            ShortsPolicy.ItemKind.LIVE,
            ShortsPolicy.ItemKind.UPCOMING,
            ShortsPolicy.ItemKind.PREMIERE,
            ShortsPolicy.ItemKind.LIVE_REPLAY,
            ShortsPolicy.ItemKind.NON_VIDEO
        )) {
            val candidate = baseCandidate(kind = kind)
            val decision = ShortsPolicy.decide(candidate, baseEvidence(), now)
            assertEquals(ShortsPolicy.DecisionKind.REJECT, decision.kind)
            assertNull(ShortsPolicy.validateOrNull(candidate, baseEvidence(), now))
        }

        val restricted = baseCandidate(availability = ShortsPolicy.Availability.RESTRICTED)
        assertEquals(ShortsPolicy.DecisionKind.EXCLUDE, ShortsPolicy.decide(restricted, baseEvidence(), now).kind)
        assertNull(ShortsPolicy.validateOrNull(restricted, baseEvidence(), now))
    }

    @Test
    fun `missing flag with verified native Shorts tab membership is admitted`() {
        val candidate = baseCandidate(explicitIsShort = null)
        val evidence = baseEvidence(type = ShortsPolicy.EvidenceType.NATIVE_SHORTS_TAB)
        val result = ShortsPolicy.validateOrNull(candidate, evidence, now)
        assertNotNull(result)
    }

    @Test
    fun `expired cache or mismatched policy version is quarantined and withheld`() {
        val staleEvidence = baseEvidence(classifiedAt = now - ShortsPolicy.DEFAULT_EVIDENCE_TTL_MS - 1L)
        assertEquals(
            ShortsPolicy.DecisionKind.QUARANTINE_RECHECK,
            ShortsPolicy.decide(baseCandidate(), staleEvidence, now).kind
        )
        assertNull(ShortsPolicy.validateOrNull(baseCandidate(), staleEvidence, now))

        val oldVersion = baseEvidence(policyVersion = 0)
        assertEquals(
            ShortsPolicy.DecisionKind.QUARANTINE_RECHECK,
            ShortsPolicy.decide(baseCandidate(), oldVersion, now).kind
        )
        assertNull(ShortsPolicy.validateOrNull(baseCandidate(), oldVersion, now))
    }

    @Test
    fun `ranker excludes hidden items and avoids consecutive creators`() {
        val a1 = ShortsPolicy.validateOrNull(baseCandidate(id = "aaaaaaaaaaa").copy(creatorId = "c1"), baseEvidence(id = "aaaaaaaaaaa"), now)!!
        val a2 = ShortsPolicy.validateOrNull(baseCandidate(id = "bbbbbbbbbbb").copy(creatorId = "c1"), baseEvidence(id = "bbbbbbbbbbb"), now)!!
        val b1 = ShortsPolicy.validateOrNull(baseCandidate(id = "ccccccccccc").copy(creatorId = "c2"), baseEvidence(id = "ccccccccccc"), now)!!
        val hidden = ShortsPolicy.validateOrNull(baseCandidate(id = "ddddddddddd").copy(creatorId = "c3"), baseEvidence(id = "ddddddddddd"), now)!!

        val ranked = ShortsRanker.rank(
            candidates = listOf(a1, a2, b1, hidden),
            context = ShortsRanker.RankingContext(
                followedCreatorIds = setOf("c1"),
                hiddenVideoIds = setOf("ddddddddddd"),
                nowMillis = now,
                seed = 42L
            )
        )
        assertEquals(3, ranked.size)
        assertTrue(ranked.none { it.id == "ddddddddddd" })
        // c1 should not appear twice consecutively when c2 is available
        assertTrue(!(ranked[0].creatorId == "c1" && ranked[1].creatorId == "c1"))
    }
}
