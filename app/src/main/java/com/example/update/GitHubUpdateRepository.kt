package com.example.update

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.ceil

data class GitHubRateLimitInfo(
  val limit: Int? = null,
  val remaining: Int? = null,
  val resetEpochSeconds: Long? = null,
  val retryAfterSeconds: Long? = null,
) {
  fun formatWaitHint(nowEpochMs: Long): String {
    retryAfterSeconds?.takeIf { it > 0 }?.let { secs ->
      val mins = ceil(secs / 60.0).toLong().coerceAtLeast(1L)
      return if (secs < 60) "Try again in ${secs}s." else "Try again in ${mins}m."
    }
    resetEpochSeconds?.let { resetSec ->
      val resetMs = resetSec * 1000L
      if (resetMs > nowEpochMs) {
        val diffMins = ceil((resetMs - nowEpochMs) / 60_000.0).toLong().coerceAtLeast(1L)
        val timeLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(resetMs))
        return "Resets at $timeLabel (~${diffMins}m)."
      }
    }
    return "Try again later."
  }
}

sealed class GitHubApiResult<out T> {
  data class Success<T>(
    val data: T,
    val rateLimit: GitHubRateLimitInfo = GitHubRateLimitInfo(),
  ) : GitHubApiResult<T>()

  data class RateLimited(
    val rateLimit: GitHubRateLimitInfo,
    val message: String,
  ) : GitHubApiResult<Nothing>()

  data class HttpError(
    val statusCode: Int,
    val message: String,
  ) : GitHubApiResult<Nothing>()

  data class NetworkError(
    val message: String,
  ) : GitHubApiResult<Nothing>()
}

/**
 * OkHttp-backed GitHub REST API repository helper for QRStudio (v1.0.1+) update checks.
 * Handles releases, workflow runs, GitHub API rate-limit headers, and fallback demo mode.
 */
class GitHubUpdateRepository(
  private val client: OkHttpClient = defaultOkHttpClient(),
  private val baseUrl: String = GITHUB_API_BASE,
) {

  suspend fun checkForUpdates(
    installedVersion: String = UpdateConfig.CURRENT_VERSION,
    repo: String = UpdateConfig.DEFAULT_REPO,
    githubToken: String = "",
    nowEpochMs: Long = System.currentTimeMillis(),
  ): UpdateSheetData {
    val cleanRepo = normalizeRepoSlug(repo.ifBlank { UpdateConfig.DEFAULT_REPO })
    val cleanToken = githubToken.trim()

    if (!REPO_SLUG_REGEX.matches(cleanRepo)) {
      return UpdateSheetData(
        heroState = UpdateHeroState.ERROR,
        installedVersion = GitHubUpdateService.normalizeVersionDisplay(installedVersion),
        repoSlug = cleanRepo.ifBlank { UpdateConfig.DEFAULT_REPO },
        statusMessage = "Invalid repository format. Use owner/name (e.g. ${UpdateConfig.DEFAULT_REPO}).",
        lastCheckedLabel = "Last checked ${formatCheckedTime(nowEpochMs)}",
        isPrivateOrNotFoundError = true,
        isAuthenticated = cleanToken.isNotEmpty(),
        isDemo = false,
      )
    }

    return coroutineScope {
      val releasesDeferred = async {
        fetchReleases(
          ownerRepo = cleanRepo,
          installedVersion = installedVersion,
          githubToken = cleanToken,
          nowEpochMs = nowEpochMs,
        )
      }
      val runsDeferred = async {
        fetchWorkflowRuns(
          ownerRepo = cleanRepo,
          githubToken = cleanToken,
          nowEpochMs = nowEpochMs,
        )
      }

      val releasesResult = releasesDeferred.await()
      val runsResult = runsDeferred.await()
      val actionsUnavailable = runsResult !is GitHubApiResult.Success
      val runs = if (runsResult is GitHubApiResult.Success) runsResult.data else emptyList()

      val latestRun = runs.firstOrNull()
      val pillKind = latestRun?.conclusionKind ?: RunConclusionKind.OTHER
      val pillLabel = when {
        latestRun == null -> ""
        latestRun.conclusionKind == RunConclusionKind.RUNNING -> "Build running \u00b7 ${latestRun.relativeTimeLabel}"
        latestRun.conclusionKind == RunConclusionKind.PASSED -> "Build passed \u00b7 ${latestRun.relativeTimeLabel}"
        latestRun.conclusionKind == RunConclusionKind.FAILED -> "Build failed \u00b7 ${latestRun.relativeTimeLabel}"
        else -> "Build ${latestRun.statusLabel.lowercase(Locale.US)} \u00b7 ${latestRun.relativeTimeLabel}"
      }

      if (releasesResult !is GitHubApiResult.Success) {
        val (errorMessage, isAuthOrMissing) = when (releasesResult) {
          is GitHubApiResult.RateLimited -> releasesResult.message to false
          is GitHubApiResult.HttpError -> when (releasesResult.statusCode) {
            404 -> {
              val hint = if (cleanToken.isEmpty()) {
                "Could not access $cleanRepo (HTTP 404). If the repository is private, tap Source to add a GitHub token or make it public."
              } else {
                "Could not find $cleanRepo (HTTP 404), or your GitHub token lacks Contents (read) permission."
              }
              hint to true
            }
            401, 403 -> {
              "Authentication failed for $cleanRepo (HTTP ${releasesResult.statusCode}). Check your GitHub token in Source." to true
            }
            else -> releasesResult.message to false
          }
          is GitHubApiResult.NetworkError -> releasesResult.message to false
        }
        return@coroutineScope UpdateSheetData(
          heroState = UpdateHeroState.ERROR,
          installedVersion = GitHubUpdateService.normalizeVersionDisplay(installedVersion),
          repoSlug = cleanRepo,
          statusMessage = errorMessage,
          lastCheckedLabel = "Last checked ${formatCheckedTime(nowEpochMs)}",
          buildPillLabel = pillLabel,
          buildPillKind = pillKind,
          workflowRuns = runs,
          buildHealth = GitHubUpdateService.computeBuildHealth(runs),
          actionsUnavailable = actionsUnavailable,
          isPrivateOrNotFoundError = isAuthOrMissing,
          isAuthenticated = cleanToken.isNotEmpty(),
          isDemo = false,
        )
      }

      val releases = releasesResult.data
      val latestRelease = releases.firstOrNull { !it.isPreRelease } ?: releases.firstOrNull()
      val hasUpdate = latestRelease != null &&
        GitHubUpdateService.compareVersions(latestRelease.tagName, installedVersion) > 0

      val heroState = if (hasUpdate) UpdateHeroState.UPDATE_AVAILABLE else UpdateHeroState.UP_TO_DATE
      val statusMsg = when {
        latestRelease == null -> "Connected to $cleanRepo \u2014 no releases published yet."
        hasUpdate -> "Version ${latestRelease.displayVersion.removePrefix("v")} is ready to install."
        else -> "You're up to date."
      }

      UpdateSheetData(
        heroState = heroState,
        installedVersion = GitHubUpdateService.normalizeVersionDisplay(installedVersion),
        repoSlug = cleanRepo,
        latestVersion = latestRelease?.displayVersion,
        latestDownloadUrl = latestRelease?.downloadUrl,
        latestApiAssetUrl = latestRelease?.apiAssetUrl,
        statusMessage = statusMsg,
        lastCheckedLabel = "Last checked ${formatCheckedTime(nowEpochMs)}",
        buildPillLabel = pillLabel,
        buildPillKind = pillKind,
        releases = releases,
        workflowRuns = runs,
        buildHealth = GitHubUpdateService.computeBuildHealth(runs),
        actionsUnavailable = actionsUnavailable,
        isPrivateOrNotFoundError = false,
        isAuthenticated = cleanToken.isNotEmpty(),
        isDemo = false,
      )
    }
  }

  suspend fun fetchReleases(
    ownerRepo: String,
    installedVersion: String = UpdateConfig.CURRENT_VERSION,
    perPage: Int = 10,
    githubToken: String = "",
    nowEpochMs: Long = System.currentTimeMillis(),
  ): GitHubApiResult<List<UpdateReleaseItem>> {
    val cleanRepo = normalizeRepoSlug(ownerRepo)
    if (!REPO_SLUG_REGEX.matches(cleanRepo)) {
      return GitHubApiResult.HttpError(400, "Invalid repository format. Use owner/name.")
    }
    val url = "${baseUrl.trimEnd('/')}/repos/$cleanRepo/releases?per_page=$perPage"
    return executeJsonGet(url, githubToken, nowEpochMs) { body ->
      GitHubUpdateService.parseReleasesJson(body, installedVersion)
    }
  }

  suspend fun fetchWorkflowRuns(
    ownerRepo: String,
    nowEpochMs: Long = System.currentTimeMillis(),
    perPage: Int = 10,
    githubToken: String = "",
  ): GitHubApiResult<List<WorkflowRunItem>> {
    val cleanRepo = normalizeRepoSlug(ownerRepo)
    if (!REPO_SLUG_REGEX.matches(cleanRepo)) {
      return GitHubApiResult.HttpError(400, "Invalid repository format. Use owner/name.")
    }
    val url = "${baseUrl.trimEnd('/')}/repos/$cleanRepo/actions/runs?per_page=$perPage"
    return executeJsonGet(url, githubToken, nowEpochMs) { body ->
      GitHubUpdateService.parseWorkflowRunsJson(body, nowEpochMs)
    }
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  private suspend fun <T> executeJsonGet(
    url: String,
    githubToken: String,
    nowEpochMs: Long,
    parser: (String) -> T,
  ): GitHubApiResult<T> = suspendCancellableCoroutine { cont ->
    val reqBuilder = Request.Builder()
      .url(url)
      .get()
      .header("Accept", "application/vnd.github+json")
      .header("X-GitHub-Api-Version", GITHUB_API_VERSION)
      .header("User-Agent", "QRStudio-Android/${UpdateConfig.CURRENT_VERSION}")

    val token = githubToken.trim()
    if (token.isNotEmpty()) {
      reqBuilder.header("Authorization", "Bearer $token")
    }

    val call = client.newCall(reqBuilder.build())
    cont.invokeOnCancellation { call.cancel() }

    call.enqueue(object : Callback {
      override fun onFailure(call: Call, e: IOException) {
        if (cont.isCancelled) return
        cont.resume(
          GitHubApiResult.NetworkError("Unable to reach GitHub. Check your connection."),
        )
      }

      override fun onResponse(call: Call, response: Response) {
        response.use { res ->
          if (cont.isCancelled) return
          val rateLimit = parseRateLimitHeaders(res)
          val body = res.body?.string().orEmpty()

          when {
            res.isSuccessful -> {
              val parsed = runCatching { parser(body) }.getOrElse { err ->
                cont.resume(
                  GitHubApiResult.HttpError(
                    statusCode = res.code,
                    message = err.message ?: "Could not parse GitHub response.",
                  ),
                )
                return
              }
              cont.resume(GitHubApiResult.Success(parsed, rateLimit))
            }

            isRateLimitedResponse(res.code, rateLimit, body) -> {
              val hint = rateLimit.formatWaitHint(nowEpochMs)
              cont.resume(
                GitHubApiResult.RateLimited(
                  rateLimit = rateLimit,
                  message = "GitHub API rate limit reached. $hint",
                ),
              )
            }

            res.code == 404 -> {
              cont.resume(
                GitHubApiResult.HttpError(404, "Could not find releases for this repository."),
              )
            }

            res.code == 401 || res.code == 403 -> {
              cont.resume(
                GitHubApiResult.HttpError(res.code, "Access denied for this repository."),
              )
            }

            else -> {
              cont.resume(
                GitHubApiResult.HttpError(res.code, "GitHub returned HTTP ${res.code}."),
              )
            }
          }
        }
      }
    })
  }

  private fun parseRateLimitHeaders(response: Response): GitHubRateLimitInfo {
    val limit = response.header("X-RateLimit-Limit")?.toIntOrNull()
    val remaining = response.header("X-RateLimit-Remaining")?.toIntOrNull()
    val reset = response.header("X-RateLimit-Reset")?.toLongOrNull()
    val retryAfter = response.header("Retry-After")?.toLongOrNull()
    return GitHubRateLimitInfo(
      limit = limit,
      remaining = remaining,
      resetEpochSeconds = reset,
      retryAfterSeconds = retryAfter,
    )
  }

  private fun isRateLimitedResponse(
    code: Int,
    rateLimit: GitHubRateLimitInfo,
    body: String,
  ): Boolean {
    if (code == 429) return true
    if (code == 403) {
      if (rateLimit.remaining == 0 || rateLimit.retryAfterSeconds != null) return true
      if (body.contains("rate limit", ignoreCase = true)) return true
    }
    return false
  }

  private fun formatCheckedTime(epochMs: Long): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMs))
  }

  companion object {
    const val GITHUB_API_BASE = "https://api.github.com"
    const val GITHUB_API_VERSION = "2022-11-28"
    private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

    fun normalizeRepoSlug(raw: String): String {
      val trimmed = raw.trim()
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
        .removePrefix("github.com/")
        .removePrefix("api.github.com/repos/")
        .substringBefore('?')
        .substringBefore('#')
        .trim('/')
      val segments = trimmed.split('/').filter { it.isNotBlank() }
      if (segments.size < 2) return trimmed.removeSuffix(".git")
      val owner = segments[0]
      val repo = segments[1].removeSuffix(".git")
      return "$owner/$repo"
    }

    fun defaultOkHttpClient(): OkHttpClient {
      return OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .build()
    }
  }
}
