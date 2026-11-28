package com.example.update

import com.example.BuildConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object UpdateConfig {
  val CURRENT_VERSION: String
    get() = BuildConfig.VERSION_NAME
  val CURRENT_VERSION_CODE: Int
    get() = BuildConfig.VERSION_CODE
  val APPLICATION_ID: String
    get() = BuildConfig.APPLICATION_ID
  val IS_DEBUG_BUILD: Boolean
    get() = BuildConfig.DEBUG
  const val DEFAULT_REPO = "MEYYYNASH/AYRISQRSUTDIO"
}

enum class UpdateHeroState {
  CHECKING,
  UPDATE_AVAILABLE,
  UP_TO_DATE,
  ERROR,
}

enum class RunConclusionKind {
  PASSED,
  FAILED,
  RUNNING,
  OTHER,
}

enum class UpdateTab {
  RELEASES,
  ACTIONS,
}

data class ReleaseAsset(
  val name: String,
  val downloadUrl: String,
  val sizeBytes: Long?,
  val apiAssetUrl: String? = null,
)

data class UpdateReleaseItem(
  val id: String,
  val tagName: String,
  val displayVersion: String,
  val name: String,
  val bodyMarkdown: String,
  val publishedAtLabel: String,
  val isLatest: Boolean,
  val isInstalled: Boolean,
  val isPreRelease: Boolean,
  val downloadUrl: String,
  val apiAssetUrl: String? = null,
  val sha256DownloadUrl: String? = null,
  val downloadSizeLabel: String?,
)

data class WorkflowRunItem(
  val id: String,
  val title: String,
  val workflowName: String,
  val runNumber: Int,
  val branch: String,
  val conclusionKind: RunConclusionKind,
  val statusLabel: String,
  val relativeTimeLabel: String,
  val htmlUrl: String,
)

data class BuildHealthSummary(
  val passedCount: Int,
  val failedCount: Int,
  val runningCount: Int,
  val skippedCount: Int,
  val totalCount: Int,
  val segmentsOldestToNewest: List<RunConclusionKind>,
)

data class UpdateSheetData(
  val heroState: UpdateHeroState,
  val installedVersion: String,
  val repoSlug: String = UpdateConfig.DEFAULT_REPO,
  val latestVersion: String? = null,
  val latestReleaseTag: String? = null,
  val latestDownloadUrl: String? = null,
  val latestApiAssetUrl: String? = null,
  val latestSha256Url: String? = null,
  val statusMessage: String = "",
  val lastCheckedLabel: String = "",
  val buildPillLabel: String = "",
  val buildPillKind: RunConclusionKind = RunConclusionKind.OTHER,
  val releases: List<UpdateReleaseItem> = emptyList(),
  val workflowRuns: List<WorkflowRunItem> = emptyList(),
  val buildHealth: BuildHealthSummary = BuildHealthSummary(0, 0, 0, 0, 0, emptyList()),
  val actionsUnavailable: Boolean = false,
  val isPrivateOrNotFoundError: Boolean = false,
  val isAuthenticated: Boolean = false,
  val isDemo: Boolean = false,
)

data class UpdateSheetUiState(
  val isVisible: Boolean = false,
  val isChecking: Boolean = false,
  val hasCheckedOnce: Boolean = false,
  val selectedTab: UpdateTab = UpdateTab.RELEASES,
  val expandedReleaseId: String? = null,
  val lastCheckEpochMs: Long = 0L,
  val updateAvailable: Boolean = false,
  val data: UpdateSheetData = UpdateSheetData(
    heroState = UpdateHeroState.CHECKING,
    installedVersion = "v${UpdateConfig.CURRENT_VERSION}",
    statusMessage = "Contacting GitHub\u2026",
  ),
)

object GitHubUpdateService {
  private val defaultRepository: GitHubUpdateRepository by lazy { GitHubUpdateRepository() }

  suspend fun fetchUpdateData(
    installedVersion: String = UpdateConfig.CURRENT_VERSION,
    repo: String = UpdateConfig.DEFAULT_REPO,
    githubToken: String = "",
    nowEpochMs: Long = System.currentTimeMillis(),
    repository: GitHubUpdateRepository = defaultRepository,
  ): UpdateSheetData {
    return repository.checkForUpdates(
      installedVersion = installedVersion,
      repo = repo,
      githubToken = githubToken,
      nowEpochMs = nowEpochMs,
    )
  }

  fun compareVersions(a: String, b: String): Int {
    val partsA = extractVersionParts(a)
    val partsB = extractVersionParts(b)
    val len = maxOf(partsA.size, partsB.size)
    for (i in 0 until len) {
      val va = partsA.getOrElse(i) { 0 }
      val vb = partsB.getOrElse(i) { 0 }
      if (va != vb) return va.compareTo(vb)
    }
    val preA = extractPreRelease(a)
    val preB = extractPreRelease(b)
    if (preA == null && preB == null) return 0
    if (preA == null) return 1 // stable > prerelease
    if (preB == null) return -1
    val segA = preA.split('.')
    val segB = preB.split('.')
    val preLen = maxOf(segA.size, segB.size)
    for (i in 0 until preLen) {
      val sa = segA.getOrNull(i) ?: return -1
      val sb = segB.getOrNull(i) ?: return 1
      val na = sa.toIntOrNull()
      val nb = sb.toIntOrNull()
      val cmp = when {
        na != null && nb != null -> na.compareTo(nb)
        na != null -> -1
        nb != null -> 1
        else -> sa.compareTo(sb, ignoreCase = true)
      }
      if (cmp != 0) return cmp
    }
    return 0
  }

  private fun extractVersionParts(version: String): List<Int> {
    val cleaned = version.trim().removePrefix("v").removePrefix("V")
    val core = cleaned.substringBefore('-').substringBefore('+')
    return core.split('.').mapNotNull { seg ->
      val digits = seg.takeWhile { it.isDigit() }
      digits.toIntOrNull()
    }.ifEmpty { listOf(0) }
  }

  private fun extractPreRelease(version: String): String? {
    val cleaned = version.trim().removePrefix("v").removePrefix("V").substringBefore('+')
    val dash = cleaned.indexOf('-')
    if (dash < 0 || dash >= cleaned.lastIndex) return null
    return cleaned.substring(dash + 1).trim().ifBlank { null }
  }

  fun normalizeVersionDisplay(version: String): String {
    val clean = version.trim()
    return if (clean.startsWith("v", ignoreCase = true)) clean else "v$clean"
  }

  fun pickBestDownloadUrlAndSize(
    assets: List<ReleaseAsset>,
    fallbackHtmlUrl: String,
    preferDebug: Boolean = UpdateConfig.IS_DEBUG_BUILD,
    preferredTag: String = "",
  ): Pair<String, Long?> {
    val asset = pickBestAsset(assets, preferDebug = preferDebug, preferredTag = preferredTag)
    if (asset != null) return asset.downloadUrl to asset.sizeBytes
    return fallbackHtmlUrl to null
  }

  fun pickBestAsset(
    assets: List<ReleaseAsset>,
    preferDebug: Boolean = UpdateConfig.IS_DEBUG_BUILD,
    preferredTag: String = "",
  ): ReleaseAsset? {
    val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
    if (apks.isEmpty()) {
      return assets.firstOrNull { !it.name.endsWith(".sha256", ignoreCase = true) } ?: assets.firstOrNull()
    }
    val cleanTag = preferredTag.trim()
    if (cleanTag.isNotEmpty()) {
      val normTag = normalizeVersionDisplay(cleanTag)
      val exactTagged = apks.firstOrNull {
        it.name.equals("AYRISQRSUTDIO-$cleanTag.apk", ignoreCase = true) ||
          it.name.equals("AYRISQRSUTDIO-$normTag.apk", ignoreCase = true) ||
          it.name.equals("QRStudio-$cleanTag.apk", ignoreCase = true) ||
          it.name.equals("QRStudio-$normTag.apk", ignoreCase = true)
      }
      if (exactTagged != null) return exactTagged
    }
    val brandedApk = apks.firstOrNull {
      it.name.startsWith("AYRISQRSUTDIO-", ignoreCase = true) ||
        it.name.startsWith("QRStudio-", ignoreCase = true)
    }
    if (brandedApk != null) return brandedApk
    if (preferDebug) {
      val debugApk = apks.firstOrNull { it.name.contains("debug", ignoreCase = true) }
      if (debugApk != null) return debugApk
    } else {
      val releaseApk = apks.firstOrNull { !it.name.contains("debug", ignoreCase = true) }
      if (releaseApk != null) return releaseApk
    }
    return apks.first()
  }

  fun parseReleasesJson(rawJson: String, installedVersion: String): List<UpdateReleaseItem> {
    val arr = (MiniJson.parse(rawJson) as? MiniJson.Arr)?.items ?: return emptyList()
    val nonDrafts = arr.mapNotNull { it as? MiniJson.Obj }
      .filter { it.bool("draft") != true }

    val items = nonDrafts.mapIndexed { idx, obj ->
      val id = obj.str("id") ?: "rel_$idx"
      val tag = obj.str("tag_name").orEmpty().ifBlank { obj.str("name").orEmpty() }
      val display = normalizeVersionDisplay(tag.ifBlank { "0.0.0" })
      val name = obj.str("name").orEmpty().ifBlank { display }
      val body = obj.str("body").orEmpty().trim()
      val htmlUrl = obj.str("html_url").orEmpty()
      val publishedRaw = obj.str("published_at") ?: obj.str("created_at").orEmpty()
      val isPre = obj.bool("prerelease") == true

      val assets = (obj.get("assets") as? MiniJson.Arr)?.items
        ?.mapNotNull { it as? MiniJson.Obj }
        ?.mapNotNull { assetObj ->
          val assetName = assetObj.str("name") ?: return@mapNotNull null
          val dl = assetObj.str("browser_download_url") ?: return@mapNotNull null
          val apiUrl = assetObj.str("url")
          val sz = assetObj.long("size")
          ReleaseAsset(assetName, dl, sz, apiUrl)
        } ?: emptyList()

      val bestAsset = pickBestAsset(assets, preferredTag = tag)
      val bestUrl = bestAsset?.downloadUrl ?: htmlUrl
      val bestSize = bestAsset?.sizeBytes
      val sha256Asset = bestAsset?.let { apk ->
        assets.firstOrNull { it.name.equals("${apk.name}.sha256", ignoreCase = true) }
      } ?: assets.firstOrNull { it.name.endsWith(".sha256", ignoreCase = true) }
      UpdateReleaseItem(
        id = id,
        tagName = tag,
        displayVersion = display,
        name = name,
        bodyMarkdown = body,
        publishedAtLabel = formatIsoDate(publishedRaw),
        isLatest = false,
        isInstalled = compareVersions(tag, installedVersion) == 0,
        isPreRelease = isPre,
        downloadUrl = bestUrl,
        apiAssetUrl = bestAsset?.apiAssetUrl,
        sha256DownloadUrl = sha256Asset?.downloadUrl,
        downloadSizeLabel = bestSize?.let { formatSizeMb(it) },
      )
    }

    val latestIdx = items.indexOfFirst { !it.isPreRelease }.let { if (it >= 0) it else if (items.isNotEmpty()) 0 else -1 }
    return items.mapIndexed { index, item ->
      item.copy(isLatest = index == latestIdx)
    }
  }

  fun parseWorkflowRunsJson(
    rawJson: String,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): List<WorkflowRunItem> {
    val root = MiniJson.parse(rawJson) as? MiniJson.Obj ?: return emptyList()
    val runsArr = (root.get("workflow_runs") as? MiniJson.Arr)?.items ?: return emptyList()
    return runsArr.mapNotNull { it as? MiniJson.Obj }.take(10).mapIndexed { idx, obj ->
      val id = obj.str("id") ?: "run_$idx"
      val title = obj.str("display_title")
        ?: obj.str("name")
        ?: "Workflow Run"
      val workflowName = obj.str("name") ?: "Actions"
      val runNum = obj.long("run_number")?.toInt() ?: (idx + 1)
      val branch = obj.str("head_branch") ?: "main"
      val status = obj.str("status").orEmpty().lowercase(Locale.US)
      val conclusion = obj.str("conclusion").orEmpty().lowercase(Locale.US)
      val updatedAt = obj.str("updated_at") ?: obj.str("created_at").orEmpty()
      val htmlUrl = obj.str("html_url").orEmpty()

      val kind = when {
        status == "in_progress" || status == "queued" || status == "waiting" -> RunConclusionKind.RUNNING
        conclusion == "success" -> RunConclusionKind.PASSED
        conclusion == "failure" || conclusion == "timed_out" -> RunConclusionKind.FAILED
        else -> RunConclusionKind.OTHER
      }
      val statusLabel = when (kind) {
        RunConclusionKind.RUNNING -> if (status == "queued") "Queued" else "Running"
        RunConclusionKind.PASSED -> "Passed"
        RunConclusionKind.FAILED -> "Failed"
        RunConclusionKind.OTHER -> when (conclusion) {
          "cancelled" -> "Cancelled"
          "skipped" -> "Skipped"
          else -> conclusion.replaceFirstChar { it.uppercase() }.ifBlank { "Neutral" }
        }
      }

      WorkflowRunItem(
        id = id,
        title = title,
        workflowName = workflowName,
        runNumber = runNum,
        branch = branch,
        conclusionKind = kind,
        statusLabel = statusLabel,
        relativeTimeLabel = formatRelativeTime(updatedAt, nowEpochMs),
        htmlUrl = htmlUrl,
      )
    }
  }

  fun computeBuildHealth(runs: List<WorkflowRunItem>): BuildHealthSummary {
    val passed = runs.count { it.conclusionKind == RunConclusionKind.PASSED }
    val failed = runs.count { it.conclusionKind == RunConclusionKind.FAILED }
    val running = runs.count { it.conclusionKind == RunConclusionKind.RUNNING }
    val skipped = runs.count { it.conclusionKind == RunConclusionKind.OTHER }
    return BuildHealthSummary(
      passedCount = passed,
      failedCount = failed,
      runningCount = running,
      skippedCount = skipped,
      totalCount = runs.size,
      segmentsOldestToNewest = runs.reversed().map { it.conclusionKind },
    )
  }

  private fun formatSizeMb(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
  }

  private fun formatCheckedTime(epochMs: Long): String {
    val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    return fmt.format(Date(epochMs))
  }

  private fun formatIsoDate(iso: String): String {
    val epoch = parseIsoEpochMs(iso) ?: return iso.take(10)
    val fmt = SimpleDateFormat("d MMM yyyy", Locale.US)
    return fmt.format(Date(epoch))
  }

  private fun formatRelativeTime(iso: String, nowEpochMs: Long): String {
    val epoch = parseIsoEpochMs(iso) ?: return ""
    val diffSec = ((nowEpochMs - epoch) / 1000L).coerceAtLeast(0L)
    return when {
      diffSec < 60 -> "just now"
      diffSec < 3600 -> "${diffSec / 60}m ago"
      diffSec < 86400 -> "${diffSec / 3600}h ago"
      diffSec < 604800 -> "${diffSec / 86400}d ago"
      else -> "${diffSec / 604800}w ago"
    }
  }

  private fun parseIsoEpochMs(iso: String): Long? {
    if (iso.isBlank()) return null
    val normalized = iso.replace("Z", "+0000")
    val patterns = listOf("yyyy-MM-dd'T'HH:mm:ssZ", "yyyy-MM-dd'T'HH:mm:ss.SSSZ")
    for (p in patterns) {
      try {
        val fmt = SimpleDateFormat(p, Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.parse(normalized)?.time
      } catch (_: Exception) {
      }
    }
    return null
  }
}

/**
 * Pure-Kotlin JSON parser so update parsing works identically on Android runtime and pure JVM unit tests.
 */
sealed class MiniJson {
  data class Obj(val map: Map<String, MiniJson>) : MiniJson() {
    fun get(key: String): MiniJson? = map[key]
    fun str(key: String): String? = when (val v = map[key]) {
      is Str -> v.value
      is Num -> v.raw
      else -> null
    }
    fun long(key: String): Long? = (map[key] as? Num)?.raw?.toDoubleOrNull()?.toLong()
    fun bool(key: String): Boolean? = (map[key] as? Bool)?.value
  }
  data class Arr(val items: List<MiniJson>) : MiniJson()
  data class Str(val value: String) : MiniJson()
  data class Num(val raw: String) : MiniJson()
  data class Bool(val value: Boolean) : MiniJson()
  data object Null : MiniJson()

  companion object {
    fun parse(input: String): MiniJson {
      var idx = 0
      val n = input.length

      fun skipWs() {
        while (idx < n && input[idx].isWhitespace()) idx++
      }

      fun parseStr(): String {
        idx++ // skip opening quote
        val sb = StringBuilder()
        while (idx < n) {
          val ch = input[idx++]
          when (ch) {
            '"' -> return sb.toString()
            '\\' -> if (idx < n) {
              when (val esc = input[idx++]) {
                '"', '\\', '/' -> sb.append(esc)
                'b' -> sb.append('\b')
                'f' -> sb.append('\u000C')
                'n' -> sb.append('\n')
                'r' -> sb.append('\r')
                't' -> sb.append('\t')
                'u' -> if (idx + 4 <= n) {
                  val code = input.substring(idx, idx + 4).toIntOrNull(16)
                  if (code != null) sb.append(code.toChar())
                  idx += 4
                }
                else -> sb.append(esc)
              }
            }
            else -> sb.append(ch)
          }
        }
        return sb.toString()
      }

      fun parseVal(): MiniJson {
        skipWs()
        if (idx >= n) return Null
        return when (val ch = input[idx]) {
          '{' -> {
            idx++
            val map = LinkedHashMap<String, MiniJson>()
            skipWs()
            if (idx < n && input[idx] == '}') {
              idx++
              return Obj(map)
            }
            while (idx < n) {
              skipWs()
              if (idx >= n || input[idx] != '"') break
              val k = parseStr()
              skipWs()
              if (idx < n && input[idx] == ':') idx++
              val v = parseVal()
              map[k] = v
              skipWs()
              if (idx < n && input[idx] == ',') {
                idx++
              } else if (idx < n && input[idx] == '}') {
                idx++
                break
              } else break
            }
            Obj(map)
          }
          '[' -> {
            idx++
            val list = ArrayList<MiniJson>()
            skipWs()
            if (idx < n && input[idx] == ']') {
              idx++
              return Arr(list)
            }
            while (idx < n) {
              list.add(parseVal())
              skipWs()
              if (idx < n && input[idx] == ',') {
                idx++
              } else if (idx < n && input[idx] == ']') {
                idx++
                break
              } else break
            }
            Arr(list)
          }
          '"' -> Str(parseStr())
          't' -> {
            if (input.startsWith("true", idx)) idx += 4
            Bool(true)
          }
          'f' -> {
            if (input.startsWith("false", idx)) idx += 5
            Bool(false)
          }
          'n' -> {
            if (input.startsWith("null", idx)) idx += 4
            Null
          }
          '-', in '0'..'9' -> {
            val start = idx
            while (idx < n && (input[idx].isDigit() || input[idx] in listOf('-', '+', '.', 'e', 'E'))) idx++
            Num(input.substring(start, idx))
          }
          else -> {
            idx++
            Null
          }
        }
      }

      return parseVal()
    }
  }
}
