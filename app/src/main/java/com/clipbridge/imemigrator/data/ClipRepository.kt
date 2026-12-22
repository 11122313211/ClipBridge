package com.clipbridge.imemigrator.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 自我归档高性能离线仓库 (v4.5.0)：
 * 1. 全异步 Dispatchers.IO 防抖原子写盘，零主线程卡顿
 * 2. 自我归档引擎：验证码 24h 自动归档 + 旧历史 30天/超额自动归档 + 回收站 30天自动清理
 * 3. 滚动本地快照（保留最近 7 份），支持一键无损回滚
 * 4. 用户适配偏好持久化（深浅色主题、Android 13+ 验证码防窥、前台自动收录）
 * 5. 100% 向下兼容 v1~v4 的 clip_entries_v1.json 备份
 */
class ClipRepository(context: Context) {

    private val appContext = context.applicationContext
    private val storeFile = File(appContext.filesDir, "clip_entries_v1.json")
    private val policyFile = File(appContext.filesDir, "archive_policy_v1.json")
    private val prefsFile = File(appContext.filesDir, "user_prefs_v1.json")
    private val snapshotDir = File(appContext.filesDir, "snapshots").apply { mkdirs() }
    private val imageDir = File(appContext.filesDir, "captured_images").apply { mkdirs() }
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var pendingSaveJob: Job? = null

    private val _entries = MutableStateFlow<List<ClipEntry>>(emptyList())
    val entries: StateFlow<List<ClipEntry>> = _entries.asStateFlow()

    private val _policy = MutableStateFlow(AutoArchivePolicy())
    val policy: StateFlow<AutoArchivePolicy> = _policy.asStateFlow()

    private val _userPrefs = MutableStateFlow(UserPreferences())
    val userPrefs: StateFlow<UserPreferences> = _userPrefs.asStateFlow()

    private val _snapshotCount = MutableStateFlow(0)
    val snapshotCount: StateFlow<Int> = _snapshotCount.asStateFlow()

    init {
        ioScope.launch {
            loadPrefsFromDisk()
            loadPolicyFromDisk()
            loadFromDisk()
            refreshSnapshotCount()
            runSelfArchiveNow()
        }
    }

    @Synchronized
    fun updateUserPrefs(newPrefs: UserPreferences) {
        _userPrefs.value = newPrefs
        ioScope.launch {
            runCatching {
                val obj = JSONObject().apply {
                    put("themeMode", newPrefs.themeMode.name)
                    put("maskSensitiveOtp", newPrefs.maskSensitiveOtp)
                    put("autoSyncForeground", newPrefs.autoSyncForeground)
                }
                prefsFile.writeText(obj.toString(), Charsets.UTF_8)
            }
        }
    }

    @Synchronized
    fun updatePolicy(newPolicy: AutoArchivePolicy) {
        _policy.value = newPolicy
        ioScope.launch {
            runCatching {
                val obj = JSONObject().apply {
                    put("autoArchiveOtp24h", newPolicy.autoArchiveOtp24h)
                    put("autoArchiveOldHistory30d", newPolicy.autoArchiveOldHistory30d)
                    put("maxActiveHistory", newPolicy.maxActiveHistory)
                    put("autoSnapshotEnabled", newPolicy.autoSnapshotEnabled)
                }
                policyFile.writeText(obj.toString(), Charsets.UTF_8)
            }
        }
    }

    @Synchronized
    fun addCaptured(
        rawText: String,
        category: ClipCategory = ClipCategory.HISTORY,
        sourceLabel: String = "剪贴板"
    ): Boolean {
        val cleaned = rawText.trimEnd('\r')
        if (cleaned.isBlank()) return false

        val hash = ClipEntry.sha256(cleaned)
        val currentList = _entries.value
        val existing = currentList.firstOrNull { it.hash == hash }
        if (existing != null) {
            val revived = existing.copy(
                createdAt = System.currentTimeMillis(),
                isArchived = false,
                deletedAt = null
            )
            _entries.value = sortEntries(currentList.filterNot { it.id == existing.id } + revived)
            scheduleSaveToDisk()
            return false
        }

        val entry = ClipEntry.createClassified(
            text = cleaned,
            category = category,
            sourceLabel = sourceLabel
        )
        _entries.value = sortEntries(listOf(entry) + currentList)
        scheduleSaveToDisk()
        return true
    }

    @Synchronized
    fun removeLatest(): ClipEntry? {
        val active = _entries.value.filter { it.isActive }
        if (active.isEmpty()) return null
        val newest = active.maxByOrNull { it.createdAt } ?: return null
        _entries.value = _entries.value.filterNot { it.id == newest.id }
        scheduleSaveToDisk()
        return newest
    }

    @Synchronized
    fun toggleCategory(id: String) {
        val updated = _entries.value.map {
            if (it.id == id) {
                val next = if (it.isPinned) ClipCategory.HISTORY else ClipCategory.PINNED
                it.copy(category = next, isArchived = if (next == ClipCategory.PINNED) false else it.isArchived)
            } else it
        }
        _entries.value = sortEntries(updated)
        scheduleSaveToDisk()
    }

    @Synchronized
    fun toggleArchived(id: String) {
        val updated = _entries.value.map {
            if (it.id == id) it.copy(isArchived = !it.isArchived, deletedAt = null) else it
        }
        _entries.value = sortEntries(updated)
        scheduleSaveToDisk()
    }

    @Synchronized
    fun moveToTrash(id: String) {
        val now = System.currentTimeMillis()
        _entries.value = _entries.value.map {
            if (it.id == id) it.copy(deletedAt = now) else it
        }
        scheduleSaveToDisk()
    }

    @Synchronized
    fun restoreFromTrash(id: String) {
        val updated = _entries.value.map {
            if (it.id == id) it.copy(deletedAt = null, isArchived = false) else it
        }
        _entries.value = sortEntries(updated)
        scheduleSaveToDisk()
    }

    @Synchronized
    fun deletePermanently(id: String) {
        _entries.value = _entries.value.filterNot { it.id == id }
        scheduleSaveToDisk()
    }

    @Synchronized
    fun emptyTrash() {
        _entries.value = _entries.value.filterNot { it.isInTrash }
        scheduleSaveToDisk()
    }

    @Synchronized
    fun updateText(id: String, newText: String) {
        if (newText.isBlank()) return
        val info = SmartClassifier.classify(newText)
        val newHash = ClipEntry.sha256(newText)
        _entries.value = _entries.value.map {
            if (it.id == id) {
                it.copy(
                    text = newText,
                    hash = newHash,
                    autoTags = info.tags,
                    primaryUrl = info.primaryUrl,
                    domainHost = info.domainHost,
                    extractedOtp = info.extractedOtp
                )
            } else it
        }
        scheduleSaveToDisk()
    }

    @Synchronized
    fun clearUnpinned() {
        val now = System.currentTimeMillis()
        _entries.value = _entries.value.map {
            if (it.isActive && !it.isPinned) it.copy(deletedAt = now) else it
        }
        scheduleSaveToDisk()
    }

    @Synchronized
    fun clearAll() {
        createSnapshotNow()
        _entries.value = emptyList()
        scheduleSaveToDisk()
    }

    @Synchronized
    fun runSelfArchiveNow(): ArchiveRunSummary {
        val p = _policy.value
        val now = System.currentTimeMillis()
        val otpCutoff = now - 24L * 3600L * 1000L
        val oldCutoff = now - 30L * 24L * 3600L * 1000L
        val trashCutoff = now - 30L * 24L * 3600L * 1000L

        var archivedOtp = 0
        var archivedOld = 0
        var archivedOverflow = 0
        var purgedTrash = 0

        val step1 = _entries.value.filter { entry ->
            if (entry.deletedAt != null && entry.deletedAt < trashCutoff) {
                purgedTrash++
                false
            } else true
        }

        val step2 = step1.map { entry ->
            if (!entry.isActive || entry.isPinned) {
                entry
            } else if (p.autoArchiveOtp24h && entry.isOtp && entry.createdAt < otpCutoff) {
                archivedOtp++
                entry.copy(isArchived = true)
            } else if (p.autoArchiveOldHistory30d && entry.createdAt < oldCutoff) {
                archivedOld++
                entry.copy(isArchived = true)
            } else {
                entry
            }
        }

        val activeUnpinned = step2.filter { it.isActive && !it.isPinned }.sortedByDescending { it.createdAt }
        val overflowIds = if (activeUnpinned.size > p.maxActiveHistory) {
            activeUnpinned.drop(p.maxActiveHistory).map { it.id }.toSet()
        } else emptySet()

        val step3 = if (overflowIds.isNotEmpty()) {
            step2.map { entry ->
                if (entry.id in overflowIds) {
                    archivedOverflow++
                    entry.copy(isArchived = true)
                } else entry
            }
        } else step2

        val summary = ArchiveRunSummary(
            archivedOtpCount = archivedOtp,
            archivedOldCount = archivedOld,
            archivedOverflowCount = archivedOverflow,
            purgedTrashCount = purgedTrash
        )
        if (summary.totalAffected > 0) {
            _entries.value = sortEntries(step3)
            scheduleSaveToDisk()
        }
        return summary
    }

    fun createSnapshotNow(): Boolean {
        val snapshot = _entries.value
        if (snapshot.isEmpty()) return false
        return runCatching {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(snapshotDir, "snap_$stamp.json")
            file.writeText(serializeList(snapshot), Charsets.UTF_8)
            pruneSnapshots(maxKeep = 7)
            refreshSnapshotCount()
            true
        }.getOrDefault(false)
    }

    fun restoreFromLatestSnapshot(): Int {
        val latest = snapshotDir.listFiles { f -> f.name.endsWith(".json") }
            ?.maxByOrNull { it.lastModified() } ?: return 0
        return runCatching {
            importFromJsonString(latest.readText(Charsets.UTF_8))
        }.getOrDefault(0)
    }

    fun saveCapturedImageBytes(bytes: ByteArray, extension: String = "png"): File {
        val file = File(imageDir, "clip_img_${System.currentTimeMillis()}.$extension")
        file.writeBytes(bytes)
        return file
    }

    fun exportToJsonString(): String = serializeList(_entries.value.filterNot { it.isInTrash })

    fun exportToMarkdownString(): String {
        val valid = _entries.value.filterNot { it.isInTrash }
        val sb = StringBuilder()
        sb.appendLine("# ClipBridge 剪贴板备份")
        sb.appendLine()
        val pinned = valid.filter { it.isPinned }
        val active = valid.filter { it.isActive && !it.isPinned }
        val archived = valid.filter { it.isArchived }

        if (pinned.isNotEmpty()) {
            sb.appendLine("## 置顶收藏 (${pinned.size})")
            sb.appendLine()
            pinned.forEachIndexed { idx, item ->
                sb.appendLine("### ${idx + 1}. (${item.charCount} 字)")
                sb.appendLine(item.text)
                sb.appendLine()
            }
        }
        if (active.isNotEmpty()) {
            sb.appendLine("## 剪贴板历史 (${active.size})")
            sb.appendLine()
            active.forEachIndexed { idx, item ->
                sb.appendLine("### ${idx + 1}. (${item.charCount} 字)")
                sb.appendLine(item.text)
                sb.appendLine()
            }
        }
        if (archived.isNotEmpty()) {
            sb.appendLine("## 已归档 (${archived.size})")
            sb.appendLine()
            archived.forEachIndexed { idx, item ->
                sb.appendLine("### ${idx + 1}. (${item.charCount} 字)")
                sb.appendLine(item.text)
                sb.appendLine()
            }
        }
        return sb.toString()
    }

    fun exportToPlainTextString(): String {
        return _entries.value.filterNot { it.isInTrash }.joinToString("\n\n---\n\n") { it.text }
    }

    @Synchronized
    fun importFromJsonString(json: String): Int {
        val root = JSONObject(json)
        val arr = root.optJSONArray("entries") ?: return 0
        var imported = 0
        val existingHashes = _entries.value.map { it.hash }.toMutableSet()
        val mutable = _entries.value.toMutableList()

        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val text = obj.optString("text", "")
            if (text.isBlank()) continue
            val hash = ClipEntry.sha256(text)
            if (existingHashes.contains(hash)) continue

            val categoryName = obj.optString("category", ClipCategory.HISTORY.name)
            val category = runCatching { ClipCategory.valueOf(categoryName) }
                .getOrDefault(ClipCategory.HISTORY)

            val deletedAt = if (obj.has("deletedAt") && !obj.isNull("deletedAt")) obj.optLong("deletedAt") else null

            mutable.add(
                ClipEntry.createClassified(
                    text = text,
                    category = category,
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    selected = obj.optBoolean("selected", true),
                    sourceLabel = obj.optString("sourceLabel", "JSON导入"),
                    isArchived = obj.optBoolean("isArchived", false),
                    deletedAt = deletedAt
                )
            )
            existingHashes.add(hash)
            imported++
        }
        if (imported > 0) {
            _entries.value = sortEntries(mutable)
            scheduleSaveToDisk()
        }
        return imported
    }

    private fun sortEntries(list: List<ClipEntry>): List<ClipEntry> =
        list.sortedWith(compareByDescending<ClipEntry> { it.isPinned }.thenByDescending { it.createdAt })

    private fun scheduleSaveToDisk() {
        val snapshot = _entries.value
        pendingSaveJob?.cancel()
        pendingSaveJob = ioScope.launch {
            delay(300L)
            runCatching {
                val payload = serializeList(snapshot)
                val tmp = File(storeFile.parentFile, "clip_entries_v1.json.tmp")
                tmp.writeText(payload, Charsets.UTF_8)
                tmp.renameTo(storeFile)

                if (_policy.value.autoSnapshotEnabled && snapshot.isNotEmpty()) {
                    val dayKey = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                    val dailySnap = File(snapshotDir, "daily_$dayKey.json")
                    if (!dailySnap.exists()) {
                        dailySnap.writeText(payload, Charsets.UTF_8)
                        pruneSnapshots(maxKeep = 7)
                        refreshSnapshotCount()
                    }
                }
            }
        }
    }

    private fun pruneSnapshots(maxKeep: Int) {
        val files = snapshotDir.listFiles { f -> f.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() } ?: return
        files.drop(maxKeep).forEach { runCatching { it.delete() } }
    }

    private fun refreshSnapshotCount() {
        val count = snapshotDir.listFiles { f -> f.name.endsWith(".json") }?.size ?: 0
        _snapshotCount.value = count
    }

    private fun serializeList(list: List<ClipEntry>): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("app", "ClipBridge")
        val arr = JSONArray()
        list.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("text", entry.text)
                    put("hash", entry.hash)
                    put("category", entry.category.name)
                    put("createdAt", entry.createdAt)
                    put("selected", entry.selected)
                    put("sourceLabel", entry.sourceLabel)
                    put("isArchived", entry.isArchived)
                    if (entry.deletedAt != null) put("deletedAt", entry.deletedAt)
                }
            )
        }
        root.put("entries", arr)
        return root.toString(2)
    }

    private fun loadFromDisk() {
        if (!storeFile.exists()) return
        runCatching {
            val content = storeFile.readText(Charsets.UTF_8)
            val root = JSONObject(content)
            val arr = root.optJSONArray("entries") ?: return
            val loaded = mutableListOf<ClipEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val text = obj.optString("text", "")
                if (text.isBlank()) continue
                val category = runCatching {
                    ClipCategory.valueOf(obj.optString("category", ClipCategory.HISTORY.name))
                }.getOrDefault(ClipCategory.HISTORY)
                val deletedAt = if (obj.has("deletedAt") && !obj.isNull("deletedAt")) obj.optLong("deletedAt") else null
                loaded.add(
                    ClipEntry.createClassified(
                        id = obj.optString("id", ClipEntry.sha256(text).take(16)),
                        text = text,
                        category = category,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        selected = obj.optBoolean("selected", true),
                        sourceLabel = obj.optString("sourceLabel", "剪贴板"),
                        isArchived = obj.optBoolean("isArchived", false),
                        deletedAt = deletedAt
                    )
                )
            }
            _entries.value = sortEntries(loaded)
        }
    }

    private fun loadPolicyFromDisk() {
        if (!policyFile.exists()) return
        runCatching {
            val obj = JSONObject(policyFile.readText(Charsets.UTF_8))
            _policy.value = AutoArchivePolicy(
                autoArchiveOtp24h = obj.optBoolean("autoArchiveOtp24h", true),
                autoArchiveOldHistory30d = obj.optBoolean("autoArchiveOldHistory30d", true),
                maxActiveHistory = obj.optInt("maxActiveHistory", 120),
                autoSnapshotEnabled = obj.optBoolean("autoSnapshotEnabled", true)
            )
        }
    }

    private fun loadPrefsFromDisk() {
        if (!prefsFile.exists()) return
        runCatching {
            val obj = JSONObject(prefsFile.readText(Charsets.UTF_8))
            val mode = runCatching {
                AppThemeMode.valueOf(obj.optString("themeMode", AppThemeMode.SYSTEM.name))
            }.getOrDefault(AppThemeMode.SYSTEM)
            _userPrefs.value = UserPreferences(
                themeMode = mode,
                maskSensitiveOtp = obj.optBoolean("maskSensitiveOtp", true),
                autoSyncForeground = obj.optBoolean("autoSyncForeground", true)
            )
        }
    }
}
