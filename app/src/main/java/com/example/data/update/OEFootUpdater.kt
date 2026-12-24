package com.example.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.fagmixy.oefoot.BuildConfig
import com.example.data.model.SignatureStatus
import com.example.data.model.UpdateState
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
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

data class VerifiedApkInfo(
  val file: File,
  val packageName: String,
  val versionName: String,
  val versionCode: Long,
  val fileSizeBytes: Long,
)

/**
 * Direct in-app OTA APK updater for OEFoot.
 * Fetches latest GitHub Release, downloads APK with progress, validates extension,
 * file size, signing certificate compatibility, and archive info via PackageManager,
 * checks REQUEST_INSTALL_PACKAGES unknown-sources authorization, and installs via FileProvider.
 */
class OEFootUpdater(
  private val client: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .build(),
) {

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val adapter = moshi.adapter(GitHubReleaseDto::class.java)

  suspend fun checkForUpdates(
    installedFingerprint: String? = null,
  ): UpdateState = withContext(Dispatchers.IO) {
    runCatching {
      val request = Request.Builder()
        .url(LATEST_RELEASE_API)
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", "OEFoot-AndroidTV/${BuildConfig.VERSION_NAME}")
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
            it.name.equals(PREFERRED_APK_NAME, ignoreCase = true)
          } ?: release.assets.firstOrNull {
            it.name.endsWith(".apk", ignoreCase = true)
          }
          val certAsset = release.assets.firstOrNull {
            it.name.equals(PREFERRED_CERT_SHA256_NAME, ignoreCase = true)
          } ?: release.assets.firstOrNull {
            it.name.endsWith(".cert.sha256", ignoreCase = true)
          }
          val expectedFingerprint = certAsset?.browserDownloadUrl
            ?.takeIf { it.startsWith("https://", ignoreCase = true) }
            ?.let { fetchExpectedCertSha256(it) }
          val normalizedInstalled = normalizeSha256(installedFingerprint)
          val sigStatus = compareFingerprints(normalizedInstalled, expectedFingerprint)
          val targetUrl = release.htmlUrl.takeIf { it.startsWith("https://") }
            ?: RELEASES_PAGE_FALLBACK
          val apkUrl = apkAsset?.browserDownloadUrl?.takeIf {
            it.startsWith("https://", ignoreCase = true) && it.contains(".apk", ignoreCase = true)
          }
          val cleanedTitle = release.name
            ?.let { sanitizeReleaseNotes(it) }
            ?.takeIf { it.isNotBlank() }
            ?: "OEFoot $latestClean"
          UpdateState.UpdateAvailable(
            latestVersion = latestClean,
            releaseTitle = cleanedTitle,
            releaseNotes = sanitizeReleaseNotes(release.body),
            releaseUrl = targetUrl,
            apkDownloadUrl = apkUrl,
            apkFileName = apkAsset?.name,
            apkSizeBytes = apkAsset?.size?.takeIf { it > 0L },
            installedFingerprint = normalizedInstalled,
            expectedFingerprint = expectedFingerprint,
            signatureStatus = sigStatus,
          )
        } else {
          UpdateState.UpToDate(currentClean)
        }
      }
    }.getOrElse { err ->
      UpdateState.Error(err.message ?: "Network error")
    }
  }

  private fun fetchExpectedCertSha256(url: String): String? = runCatching {
    val request = Request.Builder()
      .url(url)
      .header("User-Agent", "OEFoot-AndroidTV/${BuildConfig.VERSION_NAME}")
      .build()
    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) return@use null
      val text = response.body?.string()?.trim() ?: return@use null
      normalizeSha256(text)
    }
  }.getOrNull()

  suspend fun downloadAndVerifyApk(
    context: Context,
    downloadUrl: String,
    expectedSizeBytes: Long?,
    onProgress: (percent: Int, downloaded: Long, total: Long) -> Unit,
  ): Result<VerifiedApkInfo> = withContext(Dispatchers.IO) {
    runCatching {
      val cleanUrl = downloadUrl.trim()
      if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
        throw IllegalArgumentException("HTTPS download URL required")
      }
      val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
      val targetFile = File(updatesDir, PREFERRED_APK_NAME)
      val tempFile = File(updatesDir, "$PREFERRED_APK_NAME.part")
      if (tempFile.exists()) tempFile.delete()

      val request = Request.Builder()
        .url(cleanUrl)
        .header("User-Agent", "OEFoot-AndroidTV/${BuildConfig.VERSION_NAME}")
        .build()

      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          throw IOException("Download failed (HTTP ${response.code})")
        }
        val body = response.body ?: throw IOException("Empty APK stream")
        val contentLength = body.contentLength().takeIf { it > 0L } ?: (expectedSizeBytes ?: 0L)
        var totalRead = 0L
        var lastReportedPct = -1

        body.byteStream().use { input ->
          FileOutputStream(tempFile).use { output ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
              val read = input.read(buffer)
              if (read == -1) break
              output.write(buffer, 0, read)
              totalRead += read
              if (contentLength > 0L) {
                val pct = ((totalRead * 100L) / contentLength).toInt().coerceIn(0, 100)
                if (pct != lastReportedPct) {
                  lastReportedPct = pct
                  onProgress(pct, totalRead, contentLength)
                }
              }
            }
            output.flush()
          }
        }

        if (totalRead < MIN_APK_BYTES) {
          tempFile.delete()
          throw IOException("Downloaded file is too small to be a valid APK")
        }
        if (expectedSizeBytes != null && expectedSizeBytes > 0L && totalRead != expectedSizeBytes) {
          tempFile.delete()
          throw IOException("Size mismatch ($totalRead / $expectedSizeBytes bytes)")
        }
      }

      if (targetFile.exists()) targetFile.delete()
      if (!tempFile.renameTo(targetFile)) {
        tempFile.copyTo(targetFile, overwrite = true)
        tempFile.delete()
      }

      verifyApkArchive(context, targetFile)
    }
  }

  private fun verifyApkArchive(context: Context, apkFile: File): VerifiedApkInfo {
    if (!apkFile.name.endsWith(".apk", ignoreCase = true) || !apkFile.exists()) {
      throw IOException("Invalid APK file path")
    }
    val pm = context.packageManager
    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      PackageManager.GET_SIGNING_CERTIFICATES
    } else {
      @Suppress("DEPRECATION")
      PackageManager.GET_SIGNATURES
    }
    val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
    } else {
      @Suppress("DEPRECATION")
      pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
    } ?: throw IOException("PackageManager failed to parse APK archive")

    val archivePackageName = archiveInfo.packageName.trim()
    if (archivePackageName != context.packageName) {
      apkFile.delete()
      throw PackageMismatchException(
        message = "Package mismatch: ${archivePackageName.ifBlank { "unknown" }}",
        installedPackageName = context.packageName,
        archivePackageName = archivePackageName.ifBlank { "unknown" },
      )
    }

    val archiveVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      archiveInfo.longVersionCode
    } else {
      @Suppress("DEPRECATION")
      archiveInfo.versionCode.toLong()
    }

    val installedFingerprint = getInstalledSignatureFingerprint(context)
    val archiveFingerprint = extractApkSignatureFingerprint(archiveInfo)
    if (!signaturesCompatible(context, archiveInfo, installedFingerprint, archiveFingerprint)) {
      apkFile.delete()
      throw SignatureMismatchException(
        message = "INSTALL_FAILED_UPDATE_INCOMPATIBLE",
        installedFingerprint = installedFingerprint,
        archiveFingerprint = archiveFingerprint,
      )
    }

    return VerifiedApkInfo(
      file = apkFile,
      packageName = archivePackageName,
      versionName = archiveInfo.versionName ?: BuildConfig.VERSION_NAME,
      versionCode = archiveVersionCode,
      fileSizeBytes = apkFile.length(),
    )
  }

  private fun signaturesCompatible(
    context: Context,
    archiveInfo: PackageInfo,
    installedFingerprint: String?,
    archiveFingerprint: String?,
  ): Boolean {
    return runCatching {
      val pm = context.packageManager
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val installedInfo = pm.getPackageInfo(
          context.packageName,
          PackageManager.GET_SIGNING_CERTIFICATES,
        )
        val installedSet = extractAllSha256Fingerprints(installedInfo)
        val archiveSet = extractAllSha256Fingerprints(archiveInfo)
        if (installedSet.isNotEmpty() && archiveSet.isNotEmpty()) {
          return@runCatching installedSet == archiveSet
        }
      } else {
        @Suppress("DEPRECATION")
        val installedInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
        val installedSet = extractAllSha256Fingerprints(installedInfo)
        val archiveSet = extractAllSha256Fingerprints(archiveInfo)
        if (installedSet.isNotEmpty() && archiveSet.isNotEmpty()) {
          return@runCatching installedSet == archiveSet
        }
      }
      compareFingerprints(installedFingerprint, archiveFingerprint) != SignatureStatus.MISMATCH
    }.getOrDefault(true)
  }

  fun canInstallUnknownApps(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }

  fun openUnknownAppsSettings(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    return runCatching {
      val intent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"),
      ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  fun launchApkInstaller(context: Context, apkPath: String): Boolean {
    val file = File(apkPath)
    if (!file.exists()) return false
    return runCatching {
      val contentUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
      )
      val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(contentUri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      true
    }.getOrDefault(false)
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

  class PackageMismatchException(
    message: String,
    val installedPackageName: String,
    val archivePackageName: String,
  ) : IOException(message)

  class SignatureMismatchException(
    message: String,
    val installedFingerprint: String? = null,
    val archiveFingerprint: String? = null,
  ) : IOException(message)

  companion object {
    const val LATEST_RELEASE_API = "https://api.github.com/repos/fagmixy/oefoot/releases/latest"
    const val RELEASES_PAGE_FALLBACK = "https://github.com/fagmixy/oefoot/releases/latest"
    const val PREFERRED_APK_NAME = "OEFoot-TV-release.apk"
    const val PREFERRED_CERT_SHA256_NAME = "OEFoot-TV-release.cert.sha256"
    private const val MIN_APK_BYTES = 100_000L
    private val HEX_CLEAN_REGEX = Regex("""[^0-9A-Fa-f]""")

    private val MARKDOWN_LINK_REGEX = Regex("""\[([^\]]+)]\((https?://[^)]+)\)""")
    private val URL_REGEX = Regex("""(?i)\bhttps?://\S+|\bwww\.\S+|\bgithub\.com/\S+""")
    private val FULL_CHANGELOG_LINE_REGEX = Regex("""(?i)^\s*\*{0,2}\s*full\s+changelog\s*\*{0,2}\s*:.*$""")
    private val LEGACY_BRAND_REGEX = Regex("""(?i)\boelive\b""")
    private val LEADING_BULLET_REGEX = Regex("""^\s*[-*•]+\s*""")
    private val MULTI_SPACE_REGEX = Regex("""[ \t]{2,}""")

    /**
     * Strips all URLs, GitHub references, markdown links, and "Full Changelog:" lines
     * so the in-app update dialog displays only clean human-readable notes.
     */
    fun sanitizeReleaseNotes(raw: String?): String {
      if (raw.isNullOrBlank()) return ""
      val cleanedLines = raw
        .replace("\r\n", "\n")
        .lineSequence()
        .mapNotNull { line ->
          val trimmed = line.trim()
          if (trimmed.isEmpty()) return@mapNotNull null
          if (FULL_CHANGELOG_LINE_REGEX.matches(trimmed)) return@mapNotNull null
          val withoutLinks = trimmed
            .replace(MARKDOWN_LINK_REGEX, "$1")
            .replace(URL_REGEX, "")
            .replace(LEGACY_BRAND_REGEX, "OEFoot")
            .replace("**", "")
            .replace("__", "")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
          val normalized = withoutLinks.replace(LEADING_BULLET_REGEX, "• ").trim()
          normalized.takeIf { it.isNotBlank() && it != "•" && it != "-" && !it.endsWith(":") }
        }
        .toList()
      return cleanedLines.joinToString("\n").trim()
    }

    /**
     * Normalizes any raw SHA-256 hex certificate string (with or without colons/spaces/dashes)
     * into uppercase colon-separated pairs: `AA:BB:CC:...` (64 hex chars). Returns null if invalid.
     */
    fun normalizeSha256(raw: String?): String? {
      if (raw.isNullOrBlank()) return null
      val candidateLine = raw.lineSequence()
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() }
        ?: return null
      val cleaned = candidateLine
        .replaceFirst(Regex("""(?i)^sha-?256\s*:\s*"""), "")
        .replace(HEX_CLEAN_REGEX, "")
        .uppercase(Locale.US)
      if (cleaned.length != 64) return null
      return cleaned.chunked(2).joinToString(":")
    }

    /**
     * Compares two SHA-256 certificate fingerprints safely and returns MATCH, MISMATCH, or UNKNOWN.
     */
    fun compareFingerprints(installed: String?, candidate: String?): SignatureStatus {
      val normInstalled = normalizeSha256(installed)
      val normCandidate = normalizeSha256(candidate)
      if (normInstalled == null || normCandidate == null) return SignatureStatus.UNKNOWN
      return if (normInstalled == normCandidate) SignatureStatus.MATCH else SignatureStatus.MISMATCH
    }

    /**
     * Formats a canonical SHA-256 fingerprint into a compact, readable label for TV/Phone displays
     * (e.g. `AA:BB:CC:DD … 11:22:33:44`).
     */
    fun formatShortFingerprint(raw: String?): String {
      val normalized = normalizeSha256(raw) ?: return ""
      val parts = normalized.split(":")
      return if (parts.size == 32) {
        "${parts.take(4).joinToString(":")} … ${parts.takeLast(4).joinToString(":")}"
      } else {
        normalized
      }
    }

    fun getInstalledSignatureFingerprint(context: Context): String? = runCatching {
      val pm = context.packageManager
      val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
      }
      extractApkSignatureFingerprint(pkgInfo)
    }.getOrNull()

    fun extractApkSignatureFingerprint(packageInfo: PackageInfo): String? =
      extractAllSha256Fingerprints(packageInfo).firstOrNull()

    private fun extractAllSha256Fingerprints(packageInfo: PackageInfo): Set<String> {
      val rawSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val info = packageInfo.signingInfo ?: return emptySet()
        if (info.hasMultipleSigners()) {
          info.apkContentsSigners
        } else {
          info.apkContentsSigners ?: info.signingCertificateHistory
        }
      } else {
        @Suppress("DEPRECATION")
        packageInfo.signatures
      } ?: return emptySet()

      val md = MessageDigest.getInstance("SHA-256")
      return rawSignatures.mapNotNull { sig ->
        runCatching {
          val digest = md.digest(sig.toByteArray())
          digest.joinToString(":") { b -> String.format(Locale.US, "%02X", b) }
        }.getOrNull()
      }.toSet()
    }
  }
}
