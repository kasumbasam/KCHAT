package com.example.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

enum class QueryVerificationType {
    ALIVE_OR_DECEASED,
    CURRENT_OFFICEHOLDER,
    BREAKING_NEWS,
    LEGAL_OR_ALLEGATION,
    HEALTH_OR_MEDICAL,
    TIME_SENSITIVE_GENERAL,
    NON_TIME_SENSITIVE
}

enum class SourceKind {
    NEWS,
    ENCYCLOPEDIA,
    SEARCH_GROUNDING
}

data class QueryClassification(
    val type: QueryVerificationType,
    val requiresLiveVerification: Boolean,
    val isHighStakesVerification: Boolean,
    val searchQuery: String,
    val entityHint: String? = null
)

data class VerifiedSource(
    val title: String,
    val url: String,
    val publisher: String,
    val publishedDateIso: String? = null,
    val ageDays: Long? = null,
    val snippet: String = "",
    val sourceKind: SourceKind = SourceKind.NEWS
) {
    val isRecent: Boolean get() = ageDays != null && ageDays <= 90L
    val isOutdated: Boolean get() = ageDays != null && ageDays > 180L
}

data class VerificationBundle(
    val classification: QueryClassification,
    val referenceDateIso: String,
    val sources: List<VerifiedSource>,
    val distinctPublisherCount: Int,
    val hasRecentEvidence: Boolean,
    val hasOlderReportsOnly: Boolean,
    val retrievalAttempted: Boolean,
    val retrievalSucceeded: Boolean,
    val summaryPromptBlock: String
)

data class HttpFetchResult(
    val statusCode: Int,
    val body: String,
    val error: String? = null
) {
    val isSuccess: Boolean get() = statusCode in 200..299 && body.isNotBlank()
}

interface HttpGetClient {
    suspend fun get(url: String, timeoutMs: Int = 5_000): HttpFetchResult
}

class DefaultHttpGetClient : HttpGetClient {
    override suspend fun get(url: String, timeoutMs: Int): HttpFetchResult = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val parsed = URL(url)
            if (parsed.protocol != "https" && parsed.protocol != "http") {
                return@withContext HttpFetchResult(0, "", "Unsupported protocol")
            }
            conn = (parsed.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "KCHAT-Android/1.0 (FactVerification)")
                setRequestProperty("Accept", "application/rss+xml, application/xml, application/json, text/xml;q=0.9")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                val maxBytes = 512 * 1024
                while (total < maxBytes) {
                    val read = input.read(buf, 0, minOf(buf.size, maxBytes - total))
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    total += read
                }
                out.toString(StandardCharsets.UTF_8.name())
            }.orEmpty()
            HttpFetchResult(code, body)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            HttpFetchResult(0, "", e.message ?: "Network error")
        } finally {
            conn?.disconnect()
        }
    }
}

object TimeSensitiveQueryClassifier {

    private val aliveDeceasedRegex = Regex(
        "\\b(alive|dead|died|die|death|passed away|pass away|still living|living|deceased|obituary|rip|rest in peace|killed|assassinated|what happened to)\\b",
        RegexOption.IGNORE_CASE
    )
    private val officeholderRegex = Regex(
        "\\b(current president|current prime minister|current vice president|current minister|current governor|current mayor|current ceo|current leader|current king|current pope|who is the president|who is the prime minister|who is the leader|incumbent|head of state)\\b",
        RegexOption.IGNORE_CASE
    )
    private val breakingNewsRegex = Regex(
        "\\b(today|yesterday|this morning|tonight|right now|latest news|latest developments|recent developments|breaking news|what happened today|happening now|current events|news update|this week|this month)\\b",
        RegexOption.IGNORE_CASE
    )
    private val legalRegex = Regex(
        "\\b(arrested|charged|indicted|convicted|acquitted|sentenced|lawsuit|sued|court case|verdict|trial|allegation|allegations|accused|police|prosecution|bail|remanded|legal)\\b",
        RegexOption.IGNORE_CASE
    )
    private val healthRegex = Regex(
        "\\b(hospitalized|hospitalised|icu|intensive care|critical condition|illness|outbreak|pandemic|epidemic|who advisory|health advisory|vaccine|mpox|ebola|marburg|covid|cholera)\\b",
        RegexOption.IGNORE_CASE
    )
    private val generalTimeSensitiveRegex = Regex(
        "\\b(latest|recent|recently|currently|current|now|update|updates|status|election|elections|war|ceasefire|exchange rate|stock price|weather|match score|won|winner|2024|2025|2026|2027|2028)\\b",
        RegexOption.IGNORE_CASE
    )
    private val followUpRegex = Regex(
        "\\b(are you sure|is that true|source|sources|verify|proof|what happened next|when did|is he|is she|are they|still|update on that)\\b",
        RegexOption.IGNORE_CASE
    )
    private val nonTimeSensitiveCreativeRegex = Regex(
        "^\\s*(write a |draft a |compose a |explain what |how does a |convert |translate |debug |refactor |help me write )",
        RegexOption.IGNORE_CASE
    )

    fun classify(prompt: String, historyPairs: List<Pair<String, String>> = emptyList()): QueryClassification {
        val clean = prompt.trim()
        val combinedHistoryContext = historyPairs.takeLast(4).joinToString(" ") { it.second }
        val isFollowUp = followUpRegex.containsMatchIn(clean) &&
            historyPairs.isNotEmpty() &&
            isAnyTimeSensitive(combinedHistoryContext)

        val effectiveText = if (isFollowUp) "$clean ${historyPairs.lastOrNull { it.first == "user" }?.second.orEmpty()}" else clean

        val type = when {
            aliveDeceasedRegex.containsMatchIn(effectiveText) -> QueryVerificationType.ALIVE_OR_DECEASED
            officeholderRegex.containsMatchIn(effectiveText) -> QueryVerificationType.CURRENT_OFFICEHOLDER
            breakingNewsRegex.containsMatchIn(effectiveText) -> QueryVerificationType.BREAKING_NEWS
            legalRegex.containsMatchIn(effectiveText) -> QueryVerificationType.LEGAL_OR_ALLEGATION
            healthRegex.containsMatchIn(effectiveText) -> QueryVerificationType.HEALTH_OR_MEDICAL
            generalTimeSensitiveRegex.containsMatchIn(effectiveText) -> QueryVerificationType.TIME_SENSITIVE_GENERAL
            else -> QueryVerificationType.NON_TIME_SENSITIVE
        }

        val requiresVerification = type != QueryVerificationType.NON_TIME_SENSITIVE ||
            (!nonTimeSensitiveCreativeRegex.containsMatchIn(clean) && looksLikeFactualEntityQuestion(clean))

        val highStakes = type in setOf(
            QueryVerificationType.ALIVE_OR_DECEASED,
            QueryVerificationType.CURRENT_OFFICEHOLDER,
            QueryVerificationType.BREAKING_NEWS,
            QueryVerificationType.LEGAL_OR_ALLEGATION,
            QueryVerificationType.HEALTH_OR_MEDICAL
        )

        val entityHint = extractEntityHint(effectiveText)
        val searchQuery = buildSearchQuery(clean, historyPairs, type, entityHint)

        return QueryClassification(
            type = type,
            requiresLiveVerification = requiresVerification,
            isHighStakesVerification = highStakes,
            searchQuery = searchQuery,
            entityHint = entityHint
        )
    }

    private fun isAnyTimeSensitive(text: String): Boolean =
        aliveDeceasedRegex.containsMatchIn(text) ||
            officeholderRegex.containsMatchIn(text) ||
            breakingNewsRegex.containsMatchIn(text) ||
            legalRegex.containsMatchIn(text) ||
            healthRegex.containsMatchIn(text) ||
            generalTimeSensitiveRegex.containsMatchIn(text)

    private fun looksLikeFactualEntityQuestion(text: String): Boolean {
        val lower = text.lowercase(Locale.ROOT)
        return lower.startsWith("who is ") ||
            lower.startsWith("who was ") ||
            lower.startsWith("what happened ") ||
            lower.startsWith("is ") && text.contains("?")
    }

    internal fun extractEntityHint(text: String): String? {
        val patterns = listOf(
            Regex("\\bis\\s+([A-Z][A-Za-z0-9'.-]+(?:\\s+[A-Z][A-Za-z0-9'.-]+){0,4})\\s+(?:alive|dead|still|in|currently)\\b"),
            Regex("\\bwhat happened to\\s+([A-Z][A-Za-z0-9'.-]+(?:\\s+[A-Z][A-Za-z0-9'.-]+){0,4})", RegexOption.IGNORE_CASE),
            Regex("\\bpresident of\\s+([A-Z][A-Za-z0-9'.-]+(?:\\s+[A-Z][A-Za-z0-9'.-]+){0,3})", RegexOption.IGNORE_CASE),
            Regex("\\bdevelopments in\\s+([A-Z][A-Za-z0-9'.-]+(?:\\s+[A-Z][A-Za-z0-9'.-]+){0,3})", RegexOption.IGNORE_CASE),
            Regex("\\bwho is\\s+(?:the\\s+)?(?:current\\s+)?([A-Za-z0-9'.-]+(?:\\s+[A-Za-z0-9'.-]+){0,4})", RegexOption.IGNORE_CASE)
        )
        for (regex in patterns) {
            val match = regex.find(text)
            val group = match?.groupValues?.getOrNull(1)?.trim()?.trimEnd('?', '.', '!')
            if (!group.isNullOrBlank() && group.length >= 2) {
                return group
            }
        }
        return null
    }

    private fun buildSearchQuery(
        prompt: String,
        historyPairs: List<Pair<String, String>>,
        type: QueryVerificationType,
        entityHint: String?
    ): String {
        val cleaned = prompt
            .replace(Regex("[?!]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        val lower = cleaned.lowercase(Locale.ROOT)

        if (lower == "what happened today" || lower == "what happened today" || lower == "news today") {
            return "latest world news today"
        }
        if (followUpRegex.containsMatchIn(lower) && entityHint != null) {
            return "$entityHint latest news"
        }
        if (followUpRegex.containsMatchIn(lower)) {
            val prevUser = historyPairs.lastOrNull { it.first == "user" }?.second.orEmpty().trim()
            if (prevUser.isNotBlank()) return "$prevUser $cleaned".take(140)
        }
        if (type == QueryVerificationType.ALIVE_OR_DECEASED && entityHint != null) {
            return "$entityHint news status"
        }
        return cleaned.take(140)
    }
}

class LiveWebVerifier(
    private val httpClient: HttpGetClient = DefaultHttpGetClient(),
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    suspend fun verify(
        prompt: String,
        historyPairs: List<Pair<String, String>> = emptyList(),
        classification: QueryClassification = TimeSensitiveQueryClassifier.classify(prompt, historyPairs)
    ): VerificationBundle {
        val nowMillis = clockMillis()
        val today = Instant.ofEpochMilli(nowMillis).atZone(ZoneOffset.UTC).toLocalDate()
        val todayIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)

        if (!classification.requiresLiveVerification) {
            return VerificationBundle(
                classification = classification,
                referenceDateIso = todayIso,
                sources = emptyList(),
                distinctPublisherCount = 0,
                hasRecentEvidence = false,
                hasOlderReportsOnly = false,
                retrievalAttempted = false,
                retrievalSucceeded = false,
                summaryPromptBlock = ""
            )
        }

        val query = classification.searchQuery
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val wikiQuery = classification.entityHint?.takeIf { it.isNotBlank() } ?: query
        val encodedWikiQuery = URLEncoder.encode(wikiQuery, "UTF-8")

        val useRegionalUgFeed = query.contains("uganda", ignoreCase = true) ||
            query.contains("chameleone", ignoreCase = true) ||
            query.contains("kampala", ignoreCase = true) ||
            query.contains("museveni", ignoreCase = true)

        val newsResults = mutableListOf<VerifiedSource>()
        val wikiResults = mutableListOf<VerifiedSource>()
        var anyFetchSucceeded = false

        coroutineScope {
            val globalNewsDeferred = async {
                httpClient.get("https://news.google.com/rss/search?q=$encodedQuery&hl=en-US&gl=US&ceid=US:en", 5_500)
            }
            val regionalNewsDeferred = if (useRegionalUgFeed) {
                async {
                    httpClient.get("https://news.google.com/rss/search?q=$encodedQuery&hl=en-UG&gl=UG&ceid=UG:en", 5_500)
                }
            } else null
            val wikiSearchDeferred = async {
                httpClient.get(
                    "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encodedWikiQuery&srlimit=2&format=json&utf8=1",
                    4_500
                )
            }

            val globalRes = globalNewsDeferred.await()
            if (globalRes.isSuccess) {
                anyFetchSucceeded = true
                newsResults += parseGoogleNewsRss(globalRes.body, nowMillis)
            }

            val regionalRes = regionalNewsDeferred?.await()
            if (regionalRes != null && regionalRes.isSuccess) {
                anyFetchSucceeded = true
                newsResults += parseGoogleNewsRss(regionalRes.body, nowMillis)
            }

            val wikiSearchRes = wikiSearchDeferred.await()
            if (wikiSearchRes.isSuccess) {
                anyFetchSucceeded = true
                val topTitle = extractTopWikiTitle(wikiSearchRes.body)
                if (!topTitle.isNullOrBlank()) {
                    val encodedTitle = URLEncoder.encode(topTitle.replace(' ', '_'), "UTF-8")
                        .replace("+", "%20")
                    val summaryRes = httpClient.get(
                        "https://en.wikipedia.org/api/rest_v1/page/summary/$encodedTitle",
                        4_000
                    )
                    if (summaryRes.isSuccess) {
                        parseWikiSummary(summaryRes.body, nowMillis)?.let { wikiResults += it }
                    }
                }
            }
        }

        val deduplicated = deduplicateAndRankSources(newsResults + wikiResults)
        val distinctPublishers = deduplicated
            .map { it.publisher.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .toSet()
            .size

        val hasRecent = deduplicated.any { it.isRecent }
        val hasOlderOnly = deduplicated.isNotEmpty() && !hasRecent && deduplicated.all { it.isOutdated || (it.ageDays ?: 0L) > 90L }

        val block = buildVerificationPromptBlock(
            classification = classification,
            todayIso = todayIso,
            sources = deduplicated,
            distinctPublishers = distinctPublishers,
            hasRecent = hasRecent,
            hasOlderOnly = hasOlderOnly,
            retrievalSucceeded = anyFetchSucceeded
        )

        return VerificationBundle(
            classification = classification,
            referenceDateIso = todayIso,
            sources = deduplicated,
            distinctPublisherCount = distinctPublishers,
            hasRecentEvidence = hasRecent,
            hasOlderReportsOnly = hasOlderOnly,
            retrievalAttempted = true,
            retrievalSucceeded = anyFetchSucceeded,
            summaryPromptBlock = block
        )
    }

    internal fun parseGoogleNewsRss(xml: String, nowMillis: Long): List<VerifiedSource> {
        if (xml.isBlank()) return emptyList()
        return runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                isXIncludeAware = false
                isExpandEntityReferences = false
            }
            val builder = factory.newDocumentBuilder()
            val doc = builder.parse(InputSource(StringReader(xml)))
            val items = doc.getElementsByTagName("item")
            val out = mutableListOf<VerifiedSource>()
            for (i in 0 until minOf(items.length, 10)) {
                val el = items.item(i) as? Element ?: continue
                val rawTitle = childText(el, "title").trim()
                val link = childText(el, "link").trim()
                val pubDateRaw = childText(el, "pubDate").trim()
                val sourceEl = el.getElementsByTagName("source").item(0) as? Element
                val publisher = sourceEl?.textContent?.trim().orEmpty()
                    .ifBlank { extractTrailingPublisher(rawTitle) ?: "News source" }
                val cleanTitle = stripTrailingPublisher(rawTitle, publisher)
                val desc = stripHtml(childText(el, "description")).take(260)

                if (cleanTitle.isBlank() || !isHttpUrl(link)) continue

                val parsedDate = parseRssDate(pubDateRaw)
                val dateIso = parsedDate?.format(DateTimeFormatter.ISO_LOCAL_DATE)
                val today = Instant.ofEpochMilli(nowMillis).atZone(ZoneOffset.UTC).toLocalDate()
                val ageDays = parsedDate?.let { ChronoUnit.DAYS.between(it, today).coerceAtLeast(0L) }

                out += VerifiedSource(
                    title = cleanTitle,
                    url = link,
                    publisher = publisher,
                    publishedDateIso = dateIso,
                    ageDays = ageDays,
                    snippet = desc,
                    sourceKind = SourceKind.NEWS
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    internal fun extractTopWikiTitle(jsonText: String): String? {
        return runCatching {
            val root = JSONObject(jsonText)
            val results = root.optJSONObject("query")?.optJSONArray("search") ?: return null
            if (results.length() == 0) return null
            results.getJSONObject(0).optString("title").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    internal fun parseWikiSummary(jsonText: String, nowMillis: Long): VerifiedSource? {
        return runCatching {
            val root = JSONObject(jsonText)
            val title = root.optString("title").trim()
            val extract = root.optString("extract").trim()
            val description = root.optString("description").trim()
            val pageUrl = root.optJSONObject("content_urls")
                ?.optJSONObject("desktop")
                ?.optString("page")
                ?.trim()
                .orEmpty()
            val timestampRaw = root.optString("timestamp").trim()
            if (title.isBlank() || !isHttpUrl(pageUrl)) return null

            val parsedDate = runCatching {
                Instant.parse(timestampRaw).atZone(ZoneOffset.UTC).toLocalDate()
            }.getOrNull()
            val today = Instant.ofEpochMilli(nowMillis).atZone(ZoneOffset.UTC).toLocalDate()
            val dateIso = parsedDate?.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val ageDays = parsedDate?.let { ChronoUnit.DAYS.between(it, today).coerceAtLeast(0L) }
            val snippet = buildString {
                if (description.isNotBlank()) append("[$description] ")
                append(extract.take(360))
            }.trim()

            VerifiedSource(
                title = title,
                url = pageUrl,
                publisher = "Wikipedia",
                publishedDateIso = dateIso,
                ageDays = ageDays,
                snippet = snippet,
                sourceKind = SourceKind.ENCYCLOPEDIA
            )
        }.getOrNull()
    }

    private fun deduplicateAndRankSources(sources: List<VerifiedSource>): List<VerifiedSource> {
        val seenUrls = mutableSetOf<String>()
        val seenTitles = mutableSetOf<String>()
        val unique = mutableListOf<VerifiedSource>()
        val sorted = sources.sortedWith(
            compareBy<VerifiedSource>(
                { it.ageDays ?: Long.MAX_VALUE },
                { if (it.sourceKind == SourceKind.NEWS) 0 else 1 }
            )
        )
        for (src in sorted) {
            val normUrl = src.url.trim().lowercase(Locale.ROOT)
            val normTitle = src.title.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "").take(48)
            if (seenUrls.add(normUrl) && (normTitle.isBlank() || seenTitles.add(normTitle))) {
                unique += src
            }
            if (unique.size >= 8) break
        }
        return unique
    }

    private fun buildVerificationPromptBlock(
        classification: QueryClassification,
        todayIso: String,
        sources: List<VerifiedSource>,
        distinctPublishers: Int,
        hasRecent: Boolean,
        hasOlderOnly: Boolean,
        retrievalSucceeded: Boolean
    ): String = buildString {
        appendLine("LIVE_VERIFICATION_CONTEXT (Reference date: $todayIso UTC)")
        appendLine("Query category: ${classification.type.name}")
        appendLine("Live retrieval status: ${if (retrievalSucceeded) "Connected" else "Unavailable/Offline"}, Retrieved sources: ${sources.size}, Distinct publishers: $distinctPublishers")
        if (sources.isEmpty()) {
            appendLine("WARNING: Live news/web pre-retrieval returned 0 verified sources. Use Google Search grounding if available. If neither returns verified current sources, explicitly state that current information cannot be verified right now and DO NOT guess or invent facts.")
            return@buildString
        }
        if (hasOlderOnly) {
            appendLine("RECENCY WARNING: Only older reports (>90 days old) were retrieved. Do NOT present old reports as happening currently; explicitly state the publication dates.")
        } else if (hasRecent) {
            appendLine("Recent reporting (<=90 days old) is included below. Check publication dates carefully and prioritize newer confirmed facts over older reports.")
        }
        appendLine("Retrieved sources:")
        sources.forEachIndexed { idx, s ->
            val recencyTag = when {
                s.ageDays == null -> "date unknown"
                s.ageDays == 0L -> "published today (${s.publishedDateIso})"
                s.ageDays <= 30L -> "RECENT: ${s.publishedDateIso} (${s.ageDays}d ago)"
                s.ageDays <= 180L -> "dated ${s.publishedDateIso} (${s.ageDays}d ago)"
                else -> "OLDER REPORT: ${s.publishedDateIso} (${s.ageDays}d ago)"
            }
            appendLine("[${idx + 1}] ${s.publisher} | ${s.title} | $recencyTag | URL: ${s.url}")
            if (s.snippet.isNotBlank()) {
                appendLine("    Excerpt: ${s.snippet}")
            }
        }
    }.trim()

    private fun childText(parent: Element, tagName: String): String {
        val list = parent.getElementsByTagName(tagName)
        return if (list.length > 0) list.item(0).textContent.orEmpty() else ""
    }

    private fun parseRssDate(raw: String): LocalDate? {
        if (raw.isBlank()) return null
        return runCatching {
            ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME)
                .withZoneSameInstant(ZoneOffset.UTC)
                .toLocalDate()
        }.getOrNull()
    }

    private fun extractTrailingPublisher(title: String): String? {
        val idx = title.lastIndexOf(" - ")
        return if (idx in 1 until title.length - 3) title.substring(idx + 3).trim() else null
    }

    private fun stripTrailingPublisher(title: String, publisher: String): String {
        val suffix = " - $publisher"
        return if (title.endsWith(suffix, ignoreCase = true)) {
            title.dropLast(suffix.length).trim()
        } else title
    }

    private fun stripHtml(raw: String): String =
        raw.replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun isHttpUrl(url: String): Boolean =
        url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)
}
