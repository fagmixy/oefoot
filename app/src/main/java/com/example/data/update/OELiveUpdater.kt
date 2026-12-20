package com.example.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import com.example.data.model.UpdateState
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

@JsonClass(generateAdapter = true)
data class GitHubReleaseAssetDto(
  val name: String = "",
  val size: Long = 0L,
  @Json(name = "browser_download_url") val browserDownloadUrl: String = "",
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseDto(
  @Json(name = "tag_name") val tagName: String = "",
  val name: String? = null,
  val body: String? = null,
  @Json(name = "html_url") val htmlUrl: String = "",
  val assets: List<GitHubReleaseAssetDto> = emptyList(),
)

/**
 * Creator Program-compliant release checker against GitHub Releases API.
 * Checks latest release version & APK asset metadata and opens the official
 * release page via zero-permission Intent.ACTION_VIEW (no REQUEST_INSTALL_PACKAGES).
 */
class OELiveUpdater(
  private val client: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
    .build(),
) {

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val adapter = moshi.adapter(GitHubReleaseDto::class.java)

  suspend fun checkForUpdates(): UpdateState = withContext(Dispatchers.IO) {
    runCatching {
      val request = Request.Builder()
        .url(LATEST_RELEASE_API)
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", "OELive-AndroidTV/${BuildConfig.VERSION_NAME}")
        .build()

      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          throw IOException("HTTP ${response.code}")
        }
        val body = response.body?.string() ?: throw IOException("Empty release response")
        val release = adapter.fromJson(body) ?: throw IOException("Invalid release JSON")
        val latestClean = release.tagName.trim().removePrefix("v").removePrefix("V")
        val currentClean = BuildConfig.VERSION_NAME.trim().removePrefix("v").removePrefix("V")
        if (latestClean.isBlank()) {
          return@use UpdateState.UpToDate(currentClean)
        }
        if (compareSemanticVersions(latestClean, currentClean) > 0) {
          val apkAsset = release.assets.firstOrNull {
            it.name.endsWith(".apk", ignoreCase = true)
          }
          val targetUrl = release.htmlUrl.takeIf { it.startsWith("https://") }
            ?: RELEASES_PAGE_FALLBACK
          UpdateState.UpdateAvailable(
            latestVersion = latestClean,
            releaseTitle = release.name?.takeIf { it.isNotBlank() } ?: "OELive $latestClean",
            releaseNotes = release.body?.trim().orEmpty(),
            releaseUrl = targetUrl,
            apkSizeBytes = apkAsset?.size?.takeIf { it > 0L },
          )
        } else {
          UpdateState.UpToDate(currentClean)
        }
      }
    }.getOrElse { err ->
      UpdateState.Error(err.message ?: "Network error")
    }
  }

  fun openReleasePage(context: Context, releaseUrl: String): Boolean {
    if (!releaseUrl.startsWith("https://", ignoreCase = true)) return false
    return runCatching {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(releaseUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  internal fun compareSemanticVersions(a: String, b: String): Int {
    val partsA = a.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    val partsB = b.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    val max = maxOf(partsA.size, partsB.size)
    for (i in 0 until max) {
      val va = partsA.getOrElse(i) { 0 }
      val vb = partsB.getOrElse(i) { 0 }
      if (va != vb) return va.compareTo(vb)
    }
    return 0
  }

  companion object {
    const val LATEST_RELEASE_API = "https://api.github.com/repos/fagmixy/OELive/releases/latest"
    const val RELEASES_PAGE_FALLBACK = "https://github.com/fagmixy/OELive/releases/latest"
  }
}
