package com.github.libretube.shorts

import kotlin.math.exp
import kotlin.random.Random

/**
 * Deterministic local ranking baseline for LibreShorts.
 *
 * Weights when all inputs are present:
 * - 35% topic affinity
 * - 25% followed creator affinity
 * - 20% freshness
 * - 10% completion affinity
 * - 10% exploration
 *
 * Missing inputs are renormalized across available signals.
 */
object ShortsRanker {
    private const val W_TOPIC = 0.35
    private const val W_CREATOR = 0.25
    private const val W_FRESHNESS = 0.20
    private const val W_COMPLETION = 0.10
    private const val W_EXPLORATION = 0.10

    data class RankingContext(
        val followedCreatorIds: Set<String> = emptySet(),
        val hiddenCreatorIds: Set<String> = emptySet(),
        val hiddenVideoIds: Set<String> = emptySet(),
        val topicAffinities: Map<String, Double> = emptyMap(),
        val creatorCompletionRates: Map<String, Double> = emptyMap(),
        val nowMillis: Long,
        val seed: Long = 0L
    )

    fun rank(
        candidates: List<ValidatedShort>,
        context: RankingContext
    ): List<ValidatedShort> {
        val eligible = candidates
            .distinctBy { it.id }
            .filter { it.id !in context.hiddenVideoIds && it.creatorId !in context.hiddenCreatorIds }

        if (eligible.size <= 1) return eligible

        val rng = Random(context.seed)
        val scored = eligible.map { item ->
            item to score(item, context, rng.nextDouble())
        }.sortedByDescending { it.second }

        // Avoid consecutive creators when alternatives exist and reserve ~1 in 10 slots for discovery
        val ordered = mutableListOf<ValidatedShort>()
        val pool = scored.map { it.first }.toMutableList()
        while (pool.isNotEmpty()) {
            val lastCreator = ordered.lastOrNull()?.creatorId
            val isDiscoverySlot = ordered.size % 10 == 9
            val chosenIndex = if (isDiscoverySlot) {
                val discoveryIdx = pool.indexOfFirst {
                    it.creatorId !in context.followedCreatorIds && it.creatorId != lastCreator
                }
                if (discoveryIdx >= 0) discoveryIdx else pickNonConsecutive(pool, lastCreator)
            } else {
                pickNonConsecutive(pool, lastCreator)
            }
            ordered.add(pool.removeAt(chosenIndex))
        }
        return ordered
    }

    private fun pickNonConsecutive(pool: List<ValidatedShort>, lastCreator: String?): Int {
        if (lastCreator == null) return 0
        val idx = pool.indexOfFirst { it.creatorId != lastCreator }
        return if (idx >= 0) idx else 0
    }

    fun score(
        item: ValidatedShort,
        context: RankingContext,
        explorationDraw: Double
    ): Double {
        var weightSum = 0.0
        var total = 0.0

        // Topic affinity
        if (context.topicAffinities.isNotEmpty() && item.topicTags.isNotEmpty()) {
            val topicScore = item.topicTags
                .mapNotNull { context.topicAffinities[it.lowercase()] }
                .maxOrNull()
                ?.coerceIn(0.0, 1.0)
            if (topicScore != null) {
                total += W_TOPIC * topicScore
                weightSum += W_TOPIC
            }
        }

        // Followed creator affinity
        if (context.followedCreatorIds.isNotEmpty()) {
            val creatorScore = if (item.creatorId in context.followedCreatorIds) 1.0 else 0.0
            total += W_CREATOR * creatorScore
            weightSum += W_CREATOR
        }

        // Freshness (exponential decay over 7 days)
        if (item.uploadedMillis > 0L) {
            val ageDays = ((context.nowMillis - item.uploadedMillis).coerceAtLeast(0L)) / 86_400_000.0
            val freshness = exp(-ageDays / 7.0).coerceIn(0.0, 1.0)
            total += W_FRESHNESS * freshness
            weightSum += W_FRESHNESS
        }

        // Completion affinity
        val completion = context.creatorCompletionRates[item.creatorId]?.coerceIn(0.0, 1.0)
        if (completion != null) {
            total += W_COMPLETION * completion
            weightSum += W_COMPLETION
        }

        // Exploration
        total += W_EXPLORATION * explorationDraw.coerceIn(0.0, 1.0)
        weightSum += W_EXPLORATION

        return if (weightSum > 0.0) (total / weightSum).coerceIn(0.0, 1.0) else 0.0
    }
}
