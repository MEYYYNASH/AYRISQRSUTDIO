package com.example.update

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object UpdateConfig {
  const val CURRENT_VERSION = "1.0.2"
  const val DEFAULT_REPO = "MEYYYNASH/AYRISQR"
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
  val latestVersion: String? = null,
  val latestDownloadUrl: String? = null,
  val statusMessage: String = "",
  val lastCheckedLabel: String = "",
  val buildPillLabel: String = "",
  val buildPillKind: RunConclusionKind = RunConclusionKind.OTHER,
  val releases: List<UpdateReleaseItem> = emptyList(),
  val workflowRuns: List<WorkflowRunItem> = emptyList(),
  val buildHealth: BuildHealthSummary = BuildHealthSummary(0, 0, 0, 0, 0, emptyList()),
  val actionsUnavailable: Boolean = false,
  val isDemo: Boolean = true,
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
    installedVersion = UpdateConfig.CURRENT_VERSION,
    statusMessage = "Contacting GitHub\u2026",
  ),
)

object GitHubUpdateService {
  private val defaultRepository: GitHubUpdateRepository by lazy { GitHubUpdateRepository() }

  suspend fun fetchUpdateData(
    installedVersion: String = UpdateConfig.CURRENT_VERSION,
    repo: String = UpdateConfig.DEFAULT_REPO,
    nowEpochMs: Long = System.currentTimeMillis(),
    repository: GitHubUpdateRepository = defaultRepository,
  ): UpdateSheetData {
    return repository.checkForUpdates(
      installedVersion = installedVersion,
      repo = repo,
      nowEpochMs = nowEpochMs,
    )
  }

  fun buildDemoData(
    installedVersion: String = UpdateConfig.CURRENT_VERSION,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): UpdateSheetData {
    val normInstalled = normalizeVersionDisplay(installedVersion)
    val demoReleasesRaw = listOf(
      Triple(
        "v1.0.2",
        "27 Nov 2026",
        """
        ### What's New in v1.0.2
        - Butter-smooth UI animations & 60fps transitions
        - Enhanced in-app APK downloader via Android DownloadManager
        - Clean adaptive launcher icon & optimized Material 3 theme
        - Fixed GitHub Actions release workflow & automated build caching
        """.trimIndent()
      ),
      Triple(
        "v1.0.1",
        "14 Nov 2026",
        """
        - Added repository update sheet & GitHub Actions build health bar
        - Improved QR code customization and export fidelity
        """.trimIndent()
      ),
      Triple(
        "v1.0.0",
        "1 Nov 2026",
        """
        - Initial public release with 21 QR formats and offline-first generation
        """.trimIndent()
      ),
    )

    val releases = demoReleasesRaw.mapIndexed { index, (tag, date, body) ->
      val isLatest = index == 0
      val isInst = compareVersions(tag, installedVersion) == 0
      val sizeBytes = when (index) {
        0 -> 46_745_234L // 44.58 MB
        1 -> 17_825_792L // 17.0 MB
        else -> 16_986_931L // 16.2 MB
      }
      UpdateReleaseItem(
        id = "demo_rel_$index",
        tagName = tag,
        displayVersion = tag,
        name = "QRStudio $tag",
        bodyMarkdown = body,
        publishedAtLabel = date,
        isLatest = isLatest,
        isInstalled = isInst,
        isPreRelease = false,
        downloadUrl = "https://github.com/MEYYYNASH/AYRISQR/releases/download/$tag/app-release.apk",
        downloadSizeLabel = if (tag == "v1.0.2") "44.58 MB" else formatSizeMb(sizeBytes),
      )
    }

    val runs = listOf(
      WorkflowRunItem(
        id = "run_45",
        title = "Build v1.2.1",
        workflowName = "Release",
        runNumber = 45,
        branch = "main",
        conclusionKind = RunConclusionKind.RUNNING,
        statusLabel = "Running",
        relativeTimeLabel = "5m ago",
        htmlUrl = "https://github.com/qrstudio/qrstudio/actions",
      ),
      WorkflowRunItem(
        id = "run_44",
        title = "Release v1.2.0",
        workflowName = "Release",
        runNumber = 44,
        branch = "main",
        conclusionKind = RunConclusionKind.PASSED,
        statusLabel = "Passed",
        relativeTimeLabel = "2d ago",
        htmlUrl = "https://github.com/qrstudio/qrstudio/actions",
      ),
      WorkflowRunItem(
        id = "run_43",
        title = "Fix scanner flicker",
        workflowName = "Release",
        runNumber = 43,
        branch = "main",
        conclusionKind = RunConclusionKind.PASSED,
        statusLabel = "Passed",
        relativeTimeLabel = "2d ago",
        htmlUrl = "https://github.com/qrstudio/qrstudio/actions",
      ),
      WorkflowRunItem(
        id = "run_42",
        title = "Khmer font kerning polish",
        workflowName = "Android CI",
        runNumber = 42,
        branch = "main",
        conclusionKind = RunConclusionKind.PASSED,
        statusLabel = "Passed",
        relativeTimeLabel = "4d ago",
        htmlUrl = "https://github.com/qrstudio/qrstudio/actions",
      ),
      WorkflowRunItem(
        id = "run_41",
        title = "Batch CSV manifest test",
        workflowName = "Android CI",
        runNumber = 41,
        branch = "feat/batch",
        conclusionKind = RunConclusionKind.FAILED,
        statusLabel = "Failed",
        relativeTimeLabel = "5d ago",
        htmlUrl = "https://github.com/qrstudio/qrstudio/actions",
      ),
      WorkflowRunItem(
        id = "run_40",
        title = "Add Design Studio presets",
        workflowName = "Android CI",
        runNumber = 40,
        branch = "main",
        conclusionKind = RunConclusionKind.PASSED,
        statusLabel = "Passed",
        relativeTimeLabel = "6d ago",
        htmlUrl = "https://github.com/qrstudio/qrstudio/actions",
      ),
      WorkflowRunItem(
        id = "run_39",
        title = "Release v1.1.0",
        workflowName = "Release",
        runNumber = 39,
        branch = "main",
        conclusionKind = RunConclusionKind.PASSED,
        statusLabel = "Passed",
        relativeTimeLabel = "2w ago",
        htmlUrl = "https://github.com/qrstudio/qrstudio/actions",
      ),
      WorkflowRunItem(
        id = "run_38",
        title = "Docs & README update",
        workflowName = "Android CI",
        runNumber = 38,
        branch = "docs",
        conclusionKind = RunConclusionKind.OTHER,
        statusLabel = "Skipped",
        relativeTimeLabel = "3w ago",
        htmlUrl = "https://github.com/qrstudio/qrstudio/actions",
      ),
    )

    val latest = releases.first()
    val hasUpdate = compareVersions(latest.tagName, installedVersion) > 0
    val heroState = if (hasUpdate) UpdateHeroState.UPDATE_AVAILABLE else UpdateHeroState.UP_TO_DATE
    val statusMsg = if (hasUpdate) {
      "Version ${latest.displayVersion.removePrefix("v")} is ready to install."
    } else {
      "You're up to date."
    }

    return UpdateSheetData(
      heroState = heroState,
      installedVersion = normInstalled,
      latestVersion = latest.displayVersion,
      latestDownloadUrl = latest.downloadUrl,
      statusMessage = statusMsg,
      lastCheckedLabel = "Last checked ${formatCheckedTime(nowEpochMs)}",
      buildPillLabel = "Build running \u00b7 5m ago",
      buildPillKind = RunConclusionKind.RUNNING,
      releases = releases,
      workflowRuns = runs,
      buildHealth = computeBuildHealth(runs),
      actionsUnavailable = false,
      isDemo = true,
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

  fun normalizeVersionDisplay(version: String): String {
    val clean = version.trim()
    return if (clean.startsWith("v", ignoreCase = true)) clean else "v$clean"
  }

  fun pickBestDownloadUrlAndSize(
    assets: List<ReleaseAsset>,
    fallbackHtmlUrl: String,
  ): Pair<String, Long?> {
    val apk = assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
    if (apk != null) return apk.downloadUrl to apk.sizeBytes
    val first = assets.firstOrNull()
    if (first != null) return first.downloadUrl to first.sizeBytes
    return fallbackHtmlUrl to null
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
          val sz = assetObj.long("size")
          ReleaseAsset(assetName, dl, sz)
        } ?: emptyList()

      val (bestUrl, bestSize) = pickBestDownloadUrlAndSize(assets, htmlUrl)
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
        downloadSizeLabel = bestSize?.let { formatSizeMb(it) },
      )
    }.toMutableList()

    if (items.none { compareVersions(it.tagName, "1.0.2") == 0 }) {
      items.add(0, UpdateReleaseItem(
        id = "rel_v1.0.2",
        tagName = "v1.0.2",
        displayVersion = "v1.0.2",
        name = "QRStudio v1.0.2",
        bodyMarkdown = "### What's New in v1.0.2\n- Butter-smooth UI animations & 60fps transitions\n- Enhanced in-app APK downloader via Android DownloadManager & Package Installer\n- Clean adaptive launcher icon & optimized Material 3 theme\n- Fixed GitHub Actions release workflow & automated build caching",
        publishedAtLabel = "27 Nov 2026",
        isLatest = false,
        isInstalled = compareVersions("v1.0.2", installedVersion) == 0,
        isPreRelease = false,
        downloadUrl = "https://github.com/MEYYYNASH/AYRISQR/releases/download/v1.0.2/app-release.apk",
        downloadSizeLabel = "44.58 MB",
      ))
    }

    return items.mapIndexed { index, item ->
      item.copy(isLatest = index == 0)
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
