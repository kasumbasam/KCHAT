package com.example.ai

import java.net.URI
import java.util.Locale

data class AiModelResult(
    val text: String,
    val groundingSources: List<VerifiedSource> = emptyList(),
    val usedFallbackModel: Boolean = false
)

object ResponseVerificationGuard {

    private val markdownLinkRegex = Regex("\\[([^\\]]+)]\\((https?://[^)\\s]+)\\)")
    private val bareUrlRegex = Regex("(?<!\\()https?://[^\\s)\\]>\"']+")
    private val uncertaintyPhraseRegex = Regex(
        "\\b(cannot verify|cannot currently verify|could not verify|unable to verify|cannot confirm|cannot reliably verify|not verified|unverified|no live|no recent credible|cannot determine|do not have access to live)\\b",
        RegexOption.IGNORE_CASE
    )

    fun finalize(
        rawModelText: String,
        bundle: VerificationBundle,
        groundingSources: List<VerifiedSource>
    ): String {
        val allSources = mergeSources(bundle.sources, groundingSources)
        val trimmed = rawModelText.trim()

        if (bundle.classification.requiresLiveVerification && allSources.isEmpty()) {
            if (bundle.classification.isHighStakesVerification) {
                return if (uncertaintyPhraseRegex.containsMatchIn(trimmed) && trimmed.length >= 40) {
                    stripFabricatedUrls(trimmed, emptyList())
                } else {
                    buildUnverifiableResponse(bundle.classification, bundle.referenceDateIso)
                }
            }
            val cleaned = stripFabricatedUrls(trimmed, emptyList())
            return if (uncertaintyPhraseRegex.containsMatchIn(cleaned)) {
                cleaned
            } else {
                "> **Verification notice:** Live web verification did not return current sources for this answer (reference date: ${bundle.referenceDateIso}). Treat time-sensitive details as unverified.\n\n$cleaned"
            }
        }

        var output = stripFabricatedUrls(trimmed, allSources)
        if (output.isBlank()) {
            output = "I didn't receive a complete response. Please try again."
        }

        val distinctPublishers = allSources
            .map { it.publisher.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .toSet()
            .size

        if (bundle.hasOlderReportsOnly && groundingSources.isEmpty() && !output.contains("older", ignoreCase = true)) {
            output += "\n\n> **Recency note:** Live search only returned older reports; these may not reflect developments after the publication dates shown below."
        }

        if (bundle.classification.isHighStakesVerification && allSources.size == 1 && distinctPublishers <= 1 &&
            !output.contains("single source", ignoreCase = true) && !output.contains("one independent source", ignoreCase = true)
        ) {
            output += "\n\n> **Verification note:** Only one independent source was retrieved. Unconfirmed claims should be treated cautiously until corroborated."
        }

        if (allSources.isNotEmpty()) {
            val topSources = selectTopDiverseSources(allSources, maxCount = 5)
            val alreadyHasSourcesHeader = Regex("(?im)^#{1,3}\\s*sources\\b").containsMatchIn(output)
            val missingUrls = topSources.filter { src -> !output.contains(src.url, ignoreCase = true) }
            if (!alreadyHasSourcesHeader || missingUrls.size == topSources.size) {
                output = output.trimEnd() + "\n\n### Sources\n" + topSources.joinToString("\n") { src ->
                    formatSourceBullet(src)
                }
            }
        }

        return output
    }

    internal fun buildUnverifiableResponse(classification: QueryClassification, referenceDateIso: String): String {
        val subject = classification.entityHint?.let { " regarding **$it**" }.orEmpty()
        return when (classification.type) {
            QueryVerificationType.ALIVE_OR_DECEASED ->
                "**Unable to verify current status$subject.**\n\n" +
                    "Live web and news verification did not return recent credible reporting or authoritative announcements (checked on $referenceDateIso). " +
                    "To avoid spreading inaccurate information or relying on outdated training data, KCHAT AI will not guess whether someone is alive or deceased without current verification."
            QueryVerificationType.CURRENT_OFFICEHOLDER ->
                "**Unable to verify current officeholder$subject.**\n\n" +
                    "Live web and news sources could not be reached or returned no current verification on $referenceDateIso. " +
                    "Because leadership and political offices can change, please check an official government announcement or retry when live search is available."
            QueryVerificationType.BREAKING_NEWS ->
                "**Unable to verify current events or today's developments.**\n\n" +
                    "Live news retrieval returned no verifiable current reporting on $referenceDateIso. " +
                    "KCHAT AI does not invent news updates or rely on training memory for breaking developments."
            QueryVerificationType.LEGAL_OR_ALLEGATION ->
                "**Unable to verify legal status or allegations$subject.**\n\n" +
                    "No credible recent court or news sources were retrieved on $referenceDateIso. " +
                    "KCHAT AI does not present unverified rumours or invented legal details as facts."
            else ->
                "**Current information could not be verified right now.**\n\n" +
                    "Live web and news retrieval returned no verifiable sources on $referenceDateIso, so KCHAT AI cannot confirm up-to-date details."
        }
    }

    internal fun stripFabricatedUrls(text: String, allowedSources: List<VerifiedSource>): String {
        val allowedUrls = allowedSources.map { it.url.trim().lowercase(Locale.ROOT) }.toSet()
        val allowedHosts = allowedSources.mapNotNull { hostOf(it.url) }.toSet()

        fun isAllowed(url: String): Boolean {
            val norm = url.trim().trimEnd('.', ',', ';', ':').lowercase(Locale.ROOT)
            if (norm in allowedUrls) return true
            val host = hostOf(norm) ?: return false
            return host in allowedHosts
        }

        var result = markdownLinkRegex.replace(text) { match ->
            val label = match.groupValues[1]
            val url = match.groupValues[2]
            if (isAllowed(url)) match.value else label
        }

        result = bareUrlRegex.replace(result) { match ->
            val url = match.value
            if (isAllowed(url)) url else "[unverified source removed]"
        }
        return result
    }

    private fun mergeSources(
        preFetched: List<VerifiedSource>,
        grounding: List<VerifiedSource>
    ): List<VerifiedSource> {
        val seen = mutableSetOf<String>()
        val merged = mutableListOf<VerifiedSource>()
        for (src in preFetched + grounding) {
            val cleanUrl = src.url.trim()
            if (cleanUrl.isBlank()) continue
            val key = cleanUrl.lowercase(Locale.ROOT)
            if (seen.add(key)) {
                merged += src
            }
        }
        return merged
    }

    private fun selectTopDiverseSources(sources: List<VerifiedSource>, maxCount: Int): List<VerifiedSource> {
        val picked = mutableListOf<VerifiedSource>()
        val seenPublishers = mutableSetOf<String>()
        for (src in sources) {
            val pub = src.publisher.trim().lowercase(Locale.ROOT)
            if (pub.isBlank() || seenPublishers.add(pub)) {
                picked += src
            }
            if (picked.size >= maxCount) return picked
        }
        for (src in sources) {
            if (src !in picked) {
                picked += src
                if (picked.size >= maxCount) break
            }
        }
        return picked
    }

    private fun formatSourceBullet(src: VerifiedSource): String {
        val meta = listOfNotNull(
            src.publisher.takeIf { it.isNotBlank() },
            src.publishedDateIso?.let { "Published $it" }
        ).joinToString(" · ")
        val cleanTitle = src.title.replace("[", "(").replace("]", ")").ifBlank { src.publisher.ifBlank { "Source" } }
        val label = if (meta.isNotBlank() && !cleanTitle.contains(src.publisher, ignoreCase = true)) {
            "$cleanTitle ($meta)"
        } else if (src.publishedDateIso != null) {
            "$cleanTitle (${src.publishedDateIso})"
        } else {
            cleanTitle
        }
        return "- [$label](${src.url})"
    }

    private fun hostOf(url: String): String? = runCatching {
        URI(url).host?.lowercase(Locale.ROOT)?.removePrefix("www.")
    }.getOrNull()
}
