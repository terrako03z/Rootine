package com.rootine.app.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object AppUpdateConfig {
    const val GITHUB_OWNER = "terrako03z"
    const val GITHUB_REPO = "Rootine"
    const val RELEASES_API =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=15"
    const val RELEASES_PAGE_URL =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases"
}

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("body") val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("prerelease") val prerelease: Boolean = false,
    @SerialName("draft") val draft: Boolean = false,
    @SerialName("assets") val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
private data class GitHubAssetDto(
    @SerialName("name") val name: String = "",
    @SerialName("browser_download_url") val downloadUrl: String = "",
    @SerialName("size") val size: Long = 0L
)

data class AppReleaseInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val apkUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long,
    val isPrerelease: Boolean = false
)

data class UpdateCheckResult(
    val latestRelease: AppReleaseInfo?,
    val hasUpdate: Boolean,
    val currentVersion: String
)

sealed interface ApkCompatibility {
    data object Compatible : ApkCompatibility
    data object SignatureMismatch : ApkCompatibility
    data class Downgrade(val apkCode: Long, val installedCode: Long) : ApkCompatibility
    data object InvalidPackage : ApkCompatibility
}

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val latestTag: String?) : UpdateState
    data class Available(val release: AppReleaseInfo) : UpdateState
    data class Downloading(val release: AppReleaseInfo, val progress: Float) : UpdateState
    data class ReadyToInstall(
        val release: AppReleaseInfo,
        val apkFile: File,
        val compatibility: ApkCompatibility = ApkCompatibility.Compatible
    ) : UpdateState
    data class Error(val message: String) : UpdateState
}

object AppUpdater {
    private val json = Json { ignoreUnknownKeys = true }
    private val versionRegex = Regex("""(\d+(?:\.\d+)*)""")
    private const val MAX_REDIRECTS = 6
    private const val MIN_VALID_APK_BYTES = 100_000L

    fun currentVersionName(): String = BuildConfig.VERSION_NAME
    fun currentVersionCode(): Int = BuildConfig.VERSION_CODE

    suspend fun checkLatestRelease(): Result<UpdateCheckResult> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = openWithRedirects(
                urlString = AppUpdateConfig.RELEASES_API,
                acceptHeader = "application/vnd.github+json",
                connectTimeoutMs = 12_000,
                readTimeoutMs = 12_000,
                useGithubApiHeaders = true
            )
            try {
                val code = conn.responseCode
                when (code) {
                    HttpURLConnection.HTTP_NOT_FOUND -> {
                        error("Dépôt introuvable ou privé (HTTP 404). Vérifiez que ${AppUpdateConfig.GITHUB_OWNER}/${AppUpdateConfig.GITHUB_REPO} est public.")
                    }
                    HttpURLConnection.HTTP_FORBIDDEN, 429 -> {
                        error("Accès refusé ou limite GitHub atteinte (HTTP $code). Réessayez dans quelques minutes.")
                    }
                    !in 200..299 -> {
                        error("HTTP $code")
                    }
                }

                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val releases = json.decodeFromString<List<GitHubReleaseDto>>(raw)
                    .filter { !it.draft && it.tagName.isNotBlank() }

                if (releases.isEmpty()) {
                    return@runCatching UpdateCheckResult(
                        latestRelease = null,
                        hasUpdate = false,
                        currentVersion = BuildConfig.VERSION_NAME
                    )
                }

                // Prefer stable releases; fall back to prereleases if none are stable.
                val candidates = releases.filter { !it.prerelease }.ifEmpty { releases }
                val bestDto = candidates.maxWithOrNull { a, b ->
                    compareVersions(a.tagName, b.tagName)
                } ?: candidates.first()

                val apkAsset = bestDto.assets.firstOrNull {
                    it.name.endsWith(".apk", ignoreCase = true)
                }
                val info = AppReleaseInfo(
                    tagName = bestDto.tagName,
                    title = bestDto.name.ifBlank { bestDto.tagName },
                    notes = bestDto.body.trim(),
                    htmlUrl = bestDto.htmlUrl.ifBlank { AppUpdateConfig.RELEASES_PAGE_URL },
                    apkUrl = apkAsset?.downloadUrl,
                    apkFileName = apkAsset?.name,
                    apkSizeBytes = apkAsset?.size ?: 0L,
                    isPrerelease = bestDto.prerelease
                )

                val newer = isNewerVersion(info.tagName, BuildConfig.VERSION_NAME)
                UpdateCheckResult(
                    latestRelease = info,
                    hasUpdate = newer,
                    currentVersion = BuildConfig.VERSION_NAME
                )
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val url = release.apkUrl ?: error("Aucun APK joint à cette release")
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val targetFile = File(updatesDir, "rootine-update.apk")
            if (targetFile.exists()) targetFile.delete()

            val conn = openWithRedirects(
                urlString = url,
                acceptHeader = "application/octet-stream",
                connectTimeoutMs = 15_000,
                readTimeoutMs = 60_000,
                useGithubApiHeaders = false
            )
            try {
                if (conn.responseCode !in 200..299) {
                    error("Téléchargement impossible (HTTP ${conn.responseCode})")
                }
                val totalBytes = if (conn.contentLengthLong > 0L) conn.contentLengthLong else release.apkSizeBytes
                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)
                conn.inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                val downloadedSize = targetFile.length()
                if (!targetFile.exists() || downloadedSize < MIN_VALID_APK_BYTES) {
                    targetFile.delete()
                    error("Fichier APK incomplet ou invalide ($downloadedSize octets)")
                }
                onProgress(1f)
                targetFile
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun openWithRedirects(
        urlString: String,
        acceptHeader: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        useGithubApiHeaders: Boolean
    ): HttpURLConnection {
        var currentUrl = urlString
        repeat(MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                useCaches = false
                setRequestProperty("Accept", acceptHeader)
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "Rootine-Android/${BuildConfig.VERSION_NAME}")
                if (useGithubApiHeaders) {
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                }
            }
            val code = conn.responseCode
            val isRedirect = code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 || code == 308
            if (!isRedirect) {
                return conn
            }
            val location = conn.getHeaderField("Location")
            conn.disconnect()
            if (location.isNullOrBlank()) {
                error("Redirection invalide (HTTP $code)")
            }
            currentUrl = URL(URL(currentUrl), location).toString()
        }
        error("Trop de redirections")
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else true
    }

    fun openInstallUnknownAppsSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun inspectApkCompatibility(context: Context, apkFile: File): ApkCompatibility {
        return runCatching {
            val pm = context.packageManager
            val flags = PackageManager.PackageInfoFlags.of(
                PackageManager.GET_SIGNING_CERTIFICATES.toLong()
            )
            val installedInfo = pm.getPackageInfo(context.packageName, flags)
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
                ?: return ApkCompatibility.InvalidPackage

            if (archiveInfo.packageName != context.packageName) {
                return ApkCompatibility.InvalidPackage
            }

            val installedCode = installedInfo.longVersionCode
            val apkCode = archiveInfo.longVersionCode
            if (apkCode < installedCode) {
                return ApkCompatibility.Downgrade(apkCode, installedCode)
            }

            val installedDigests = extractSignerSha256(installedInfo)
            val archiveDigests = extractSignerSha256(archiveInfo)
            if (installedDigests.isNotEmpty() && archiveDigests.isNotEmpty() &&
                installedDigests.intersect(archiveDigests).isEmpty()
            ) {
                return ApkCompatibility.SignatureMismatch
            }

            ApkCompatibility.Compatible
        }.getOrDefault(ApkCompatibility.Compatible)
    }

    private fun extractSignerSha256(info: android.content.pm.PackageInfo): Set<String> {
        val signingInfo = info.signingInfo ?: return emptySet()
        val signers = if (signingInfo.hasMultipleSigners()) {
            signingInfo.apkContentsSigners
        } else {
            signingInfo.signingCertificateHistory ?: signingInfo.apkContentsSigners
        }
        val md = MessageDigest.getInstance("SHA-256")
        return signers.map { sig ->
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    fun launchApkInstaller(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openReleasePage(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /**
     * Compares version tags like "v1.2.3", "1.2", or "rootine-v1.10" numerically.
     * Returns true strictly when [remoteTag] represents a newer version than [localVersion].
     */
    internal fun isNewerVersion(remoteTag: String, localVersion: String): Boolean {
        return compareVersions(remoteTag, localVersion) > 0
    }

    internal fun compareVersions(a: String, b: String): Int {
        val aParts = parseVersionParts(a)
        val bParts = parseVersionParts(b)
        if (aParts.isEmpty() && bParts.isEmpty()) return 0
        if (aParts.isEmpty()) return -1
        if (bParts.isEmpty()) return 1
        val maxLen = maxOf(aParts.size, bParts.size)
        for (i in 0 until maxLen) {
            val av = aParts.getOrElse(i) { 0 }
            val bv = bParts.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val match = versionRegex.find(raw.trim())?.groupValues?.getOrNull(1) ?: return emptyList()
        return match.split('.').mapNotNull { it.toIntOrNull() }
    }
}
