package com.example.data.remote

import com.example.data.model.MatchItem
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class BroadcastChannelItem(
  val name: String,
  val isArabic: Boolean,
)

enum class ChannelSourceId(val label: String) {
  LIVE_ON_SAT("LiveOnSat"),
  JDWEL("Jdwel"),
  NONE(""),
}

sealed interface BroadcastChannelsState {
  data object Loading : BroadcastChannelsState
  data class Success(
    val channels: List<BroadcastChannelItem>,
    val source: ChannelSourceId,
  ) : BroadcastChannelsState
  data object Empty : BroadcastChannelsState
  data class Error(val message: String) : BroadcastChannelsState
}

/**
 * On-demand broadcast channel fetcher for the long-press Match Details dialog.
 * Priority:
 *   1. LiveOnSat (primary)
 *   2. jdwel.com (fallback)
 * Returns ALL matched channels sorted with Arabic sports networks first.
 * Uses plain Kotlin classes (no Moshi/KSP DTO annotations) to avoid any KSP redeclarations.
 */
class BroadcastChannelsProvider(
  private val client: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(12, TimeUnit.SECONDS)
    .followRedirects(true)
    .build(),
) {

  private val cache = ConcurrentHashMap<String, BroadcastChannelsState.Success>()

  suspend fun fetchChannelsForMatch(
    match: MatchItem,
    forceRefresh: Boolean = false,
  ): BroadcastChannelsState = withContext(Dispatchers.IO) {
    if (!forceRefresh) {
      cache[match.id]?.let { return@withContext it }
    }

    var encounteredNetworkError: String? = null

    // 1. Primary source: LiveOnSat
    val liveOnSatResult = runCatching { fetchFromLiveOnSat(match) }
    liveOnSatResult.onFailure { encounteredNetworkError = it.message ?: "Network error" }
    val liveOnSatChannels = liveOnSatResult.getOrNull().orEmpty()
    if (liveOnSatChannels.isNotEmpty()) {
      val sorted = sortChannelsArabicFirst(liveOnSatChannels)
      return@withContext BroadcastChannelsState.Success(
        channels = sorted,
        source = ChannelSourceId.LIVE_ON_SAT,
      ).also { cache[match.id] = it }
    }

    // 2. Secondary fallback: jdwel.com
    val jdwelResult = runCatching { fetchFromJdwel(match) }
    jdwelResult.onFailure {
      if (encounteredNetworkError == null) {
        encounteredNetworkError = it.message ?: "Network error"
      }
    }
    val jdwelChannels = jdwelResult.getOrNull().orEmpty()
    if (jdwelChannels.isNotEmpty()) {
      val sorted = sortChannelsArabicFirst(jdwelChannels)
      return@withContext BroadcastChannelsState.Success(
        channels = sorted,
        source = ChannelSourceId.JDWEL,
      ).also { cache[match.id] = it }
    }

    if (liveOnSatResult.isFailure && jdwelResult.isFailure) {
      BroadcastChannelsState.Error(encounteredNetworkError ?: "Connection failed")
    } else {
      BroadcastChannelsState.Empty
    }
  }

  private fun fetchFromLiveOnSat(match: MatchItem): List<String> {
    val urls = listOf(
      "https://m.liveonsat.com/today.php",
      "https://liveonsat.com/quickindex.html",
    )
    var lastError: Throwable? = null
    for (url in urls) {
      val html = runCatching { downloadHtml(url) }
        .onFailure { lastError = it }
        .getOrNull()
        ?: continue
      val parsed = parseLiveOnSatHtml(html, match.homeTeamEn, match.awayTeamEn, match.homeTeamAr, match.awayTeamAr)
      if (parsed.isNotEmpty()) return parsed
    }
    if (lastError != null) throw lastError
    return emptyList()
  }

  private fun fetchFromJdwel(match: MatchItem): List<String> {
    val date = match.localDateCasablanca.trim().take(10)
    val urls = buildList {
      if (date.length == 10) add("https://jdwel.com/matches/?date=$date")
      add("https://jdwel.com/")
    }
    var lastError: Throwable? = null
    for (url in urls) {
      val html = runCatching { downloadHtml(url) }
        .onFailure { lastError = it }
        .getOrNull()
        ?: continue
      val parsed = parseJdwelHtml(html, match.homeTeamEn, match.awayTeamEn, match.homeTeamAr, match.awayTeamAr)
      if (parsed.isNotEmpty()) return parsed
    }
    if (lastError != null) throw lastError
    return emptyList()
  }

  private fun downloadHtml(url: String): String {
    val request = Request.Builder()
      .url(url)
      .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36")
      .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
      .header("Accept-Language", "ar,en-US;q=0.9,en;q=0.8")
      .build()
    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) {
        throw IllegalStateException("HTTP ${response.code}")
      }
      return response.body?.string().orEmpty()
    }
  }

  companion object {
    private val SCRIPT_STYLE_REGEX = Regex("""(?is)<(script|style)[^>]*>.*?</\1>""")
    private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")
    private val TEAM_NOISE_REGEX = Regex("""\b(fc|sc|ac|as|cf|afc|rc|cd|fk|sk|sv|vfb|vfl|rb|tsg|nk|club|team|the|de|la|el|al|utd|united|city|نادي|منتخب|فريق|ن|م)\b""")
    private val ARABIC_CHAR_REGEX = Regex("""[\u0600-\u06FF]""")
    private val NON_ALNUM_REGEX = Regex("""[^\p{L}\p{N}\s]""")
    private val LIVEONSAT_BLOCK_SPLIT = Regex("""(?is)<div[^>]*class="[^"]*(?:fix_text|fixture|match_row|block_fix)[^"]*"[^>]*>|<tr[^>]*>""")
    private val LIVEONSAT_CHANNEL_REGEX = Regex("""(?is)<a[^>]*class="[^"]*(?:chan|channel|sat)[^"]*"[^>]*>(.*?)</a>|<td[^>]*class="[^"]*(?:chan|channel|tv)[^"]*"[^>]*>(.*?)</td>|<span[^>]*class="[^"]*(?:chan|channel|tv)[^"]*"[^>]*>(.*?)</span>|<div[^>]*class="[^"]*(?:chan|channel)[^"]*"[^>]*>(.*?)</div>""")
    private val JDWEL_CARD_REGEX = Regex("""(?is)<(?:li|div|article)[^>]*class="[^"]*(?:match|fixture|single-match|matchCard)[^"]*"[^>]*>(.*?)</(?:li|div|article)>""")
    private val JDWEL_CHANNEL_REGEX = Regex("""(?is)<(?:span|div|li|p|a)[^>]*class="[^"]*(?:channel|ch|tv|broadcaster|network)[^"]*"[^>]*>(.*?)</(?:span|div|li|p|a)>""")
    private val CHANNEL_SEPARATORS = Regex("""[|,;/•\n]+""")

    private val ARABIC_CHANNEL_TOKENS = listOf(
      "bein", "be in", "بين سبورت", "بي ان", "بي إن",
      "ssc", "shahid", "شاهد",
      "on time", "ontime", "أون تايم", "اون تايم",
      "ad sports", "abu dhabi", "أبوظبي", "ابوظبي",
      "arryadia", "al aoula", "snrt", "tamazight", "الرياضية", "الأولى", "تمازيغت",
      "al kass", "alkass", "الكأس", "الكاس",
      "dubai sports", "دبي الرياضية",
      "sharjah", "الشارقة",
      "ksa sports", "riyadiyah", "السعودية الرياضية",
      "kuwait sport", "الكويت الرياضية",
      "oman sport", "عمان الرياضية",
      "bahrain sport", "البحرين الرياضية",
      "iraqia sport", "العراقية الرياضية",
      "al rabiaa", "alrabiaa", "الرابعة",
      "watania", "الوطنية",
      "jordan sport", "الأردن الرياضية",
      "libya sport", "ليبيا الرياضية",
      "starzplay", "mbc", "thmanyah", "ثمانية",
      "mena", "arabic", "عربي",
    )

    private val NOISE_CHANNEL_TOKENS = setOf(
      "", "-", "—", "n/a", "tba", "tbd", "live", "tv", "hd", "sd", "ch", "channel", "channels",
      "القنوات الناقلة", "القناة الناقلة", "غير معروف", "لم يحدد",
    )

    fun parseLiveOnSatHtml(
      rawHtml: String,
      homeEn: String,
      awayEn: String,
      homeAr: String = "",
      awayAr: String = "",
    ): List<String> {
      if (rawHtml.isBlank()) return emptyList()
      val stripped = SCRIPT_STYLE_REGEX.replace(rawHtml, " ")
      val blocks = LIVEONSAT_BLOCK_SPLIT.split(stripped)
      val collected = LinkedHashSet<String>()

      for (block in blocks) {
        if (block.length > 16_000) continue
        val plain = cleanHtmlText(block)
        if (!matchesTeams(plain, homeEn, awayEn, homeAr, awayAr)) continue

        val explicitMatches = LIVEONSAT_CHANNEL_REGEX.findAll(block)
        var foundExplicit = false
        for (m in explicitMatches) {
          val raw = (m.groupValues[1].ifBlank { m.groupValues[2] }.ifBlank { m.groupValues[3] }.ifBlank { m.groupValues[4] })
          splitAndCleanChannels(raw).forEach {
            collected.add(it)
            foundExplicit = true
          }
        }
        if (!foundExplicit) {
          // Fallback: parse trailing channel tokens after "v" / "vs" block separators
          extractChannelsFromPlainLine(plain).forEach { collected.add(it) }
        }
      }
      return collected.toList()
    }

    fun parseJdwelHtml(
      rawHtml: String,
      homeEn: String,
      awayEn: String,
      homeAr: String = "",
      awayAr: String = "",
    ): List<String> {
      if (rawHtml.isBlank()) return emptyList()
      val stripped = SCRIPT_STYLE_REGEX.replace(rawHtml, " ")
      val collected = LinkedHashSet<String>()

      for (match in JDWEL_CARD_REGEX.findAll(stripped)) {
        val cardHtml = match.groupValues[1]
        if (cardHtml.length > 12_000) continue
        val plain = cleanHtmlText(cardHtml)
        if (!matchesTeams(plain, homeEn, awayEn, homeAr, awayAr)) continue

        for (chMatch in JDWEL_CHANNEL_REGEX.findAll(cardHtml)) {
          splitAndCleanChannels(chMatch.groupValues[1]).forEach { collected.add(it) }
        }
      }
      return collected.toList()
    }

    /**
     * Sorts all broadcast channels with Arabic sports networks strictly first,
     * preserving relative order and removing case-insensitive duplicates.
     */
    fun sortChannelsArabicFirst(rawChannels: List<String>): List<BroadcastChannelItem> {
      val seen = HashSet<String>()
      val items = mutableListOf<BroadcastChannelItem>()
      for (raw in rawChannels) {
        val cleaned = raw.trim().replace(MULTI_SPACE_REGEX, " ")
        val key = cleaned.lowercase(Locale.US)
        if (cleaned.length < 2 || key in NOISE_CHANNEL_TOKENS) continue
        if (!seen.add(key)) continue
        items.add(BroadcastChannelItem(name = cleaned, isArabic = isArabicChannel(cleaned)))
      }
      val arabic = items.filter { it.isArabic }
      val others = items.filterNot { it.isArabic }
      return arabic + others
    }

    fun isArabicChannel(channelName: String): Boolean {
      if (ARABIC_CHAR_REGEX.containsMatchIn(channelName)) return true
      val lower = channelName.lowercase(Locale.US)
      return ARABIC_CHANNEL_TOKENS.any { token -> lower.contains(token) }
    }

    internal fun matchesTeams(
      blockText: String,
      homeEn: String,
      awayEn: String,
      homeAr: String,
      awayAr: String,
    ): Boolean {
      val normBlock = normalizeTeamText(blockText)
      if (normBlock.length < 5) return false
      val homeMatched = matchesAnyToken(normBlock, homeEn) || matchesAnyToken(normBlock, homeAr)
      val awayMatched = matchesAnyToken(normBlock, awayEn) || matchesAnyToken(normBlock, awayAr)
      return homeMatched && awayMatched
    }

    private fun matchesAnyToken(normBlock: String, teamName: String): Boolean {
      val cleanTeam = normalizeTeamText(teamName)
      if (cleanTeam.length < 3) return false
      if (normBlock.contains(cleanTeam)) return true
      val significantWords = cleanTeam.split(" ").filter { it.length >= 4 }
      if (significantWords.isEmpty()) return false
      return significantWords.any { normBlock.contains(it) }
    }

    private fun normalizeTeamText(raw: String): String =
      raw.lowercase(Locale.US)
        .replace("أ", "ا")
        .replace("إ", "ا")
        .replace("آ", "ا")
        .replace("ة", "ه")
        .replace("ى", "ي")
        .replace(NON_ALNUM_REGEX, " ")
        .replace(TEAM_NOISE_REGEX, " ")
        .replace(MULTI_SPACE_REGEX, " ")
        .trim()

    private fun splitAndCleanChannels(htmlFragment: String): List<String> {
      val plain = cleanHtmlText(htmlFragment)
      if (plain.isBlank()) return emptyList()
      return CHANNEL_SEPARATORS.split(plain)
        .map { it.trim() }
        .filter { ch ->
          val low = ch.lowercase(Locale.US)
          ch.length in 2..64 && low !in NOISE_CHANNEL_TOKENS && !ch.all { it.isDigit() }
        }
    }

    private fun extractChannelsFromPlainLine(plain: String): List<String> {
      val markers = listOf("beIN", "DAZN", "Sky Sports", "TNT Sports", "Canal+", "Movistar", "SSC", "ESPN", "CBS", "NBC", "Fox", "Sony", "Arryadia", "AD Sports", "Al Kass", "ON Time", "SuperSport", "Sport TV", "Ziggo", "Viaplay")
      val out = mutableListOf<String>()
      for (marker in markers) {
        val idx = plain.indexOf(marker, ignoreCase = true)
        if (idx >= 0) {
          val slice = plain.substring(idx).take(40).substringBefore("  ").trim()
          if (slice.length in 2..40) out.add(slice)
        }
      }
      return out
    }

    private fun cleanHtmlText(html: String): String =
      decodeBasicEntities(HTML_TAG_REGEX.replace(html, " "))
        .replace(MULTI_SPACE_REGEX, " ")
        .trim()

    private fun decodeBasicEntities(text: String): String =
      text
        .replace("&amp;", "&")
        .replace("&nbsp;", " ")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
  }
}
