package com.clipbridge.imemigrator.data

import java.security.MessageDigest
import java.util.UUID

enum class ClipCategory {
    /** 普通剪贴板历史 */
    HISTORY,
    /** 置顶收藏 / 常用语 */
    PINNED
}

enum class WorkerMode {
    IDLE,
    CAPTURING_IFLYTEK,
    REPLAYING_XIAOMI_HISTORY,
    IMPORTING_XIAOMI_PHRASE
}

enum class AppThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色")
}

/**
 * 用户与机型适配偏好（纯本地持久化）
 */
data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    /** Android 13+ 复制验证码时标记 EXTRA_IS_SENSITIVE 防止系统浮窗明文泄露 */
    val maskSensitiveOtp: Boolean = true,
    /** 回到前台自动收录系统剪贴板 */
    val autoSyncForeground: Boolean = true
)

/**
 * 自我归档策略配置（纯本地持久化）
 */
data class AutoArchivePolicy(
    /** 验证码超过 24 小时自动归档 */
    val autoArchiveOtp24h: Boolean = true,
    /** 未置顶普通历史超过 30 天自动归档 */
    val autoArchiveOldHistory30d: Boolean = true,
    /** 活跃列表超过 120 条时，自动把最旧的未置顶历史移入归档库 */
    val maxActiveHistory: Int = 120,
    /** 每次数据变动自动保留滚动本地快照 */
    val autoSnapshotEnabled: Boolean = true
)

data class ArchiveRunSummary(
    val archivedOtpCount: Int = 0,
    val archivedOldCount: Int = 0,
    val archivedOverflowCount: Int = 0,
    val purgedTrashCount: Int = 0
) {
    val totalAffected: Int get() = archivedOtpCount + archivedOldCount + archivedOverflowCount + purgedTrashCount
}

data class ClipEntry(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val hash: String = sha256(text),
    val category: ClipCategory = ClipCategory.HISTORY,
    val createdAt: Long = System.currentTimeMillis(),
    val selected: Boolean = true,
    val sourceLabel: String = "剪贴板",
    val isArchived: Boolean = false,
    val deletedAt: Long? = null,
    val autoTags: List<String> = emptyList(),
    val primaryUrl: String? = null,
    val domainHost: String? = null,
    val extractedOtp: String? = null
) {
    val charCount: Int get() = text.length
    val isPinned: Boolean get() = category == ClipCategory.PINNED
    val isInTrash: Boolean get() = deletedAt != null
    val isActive: Boolean get() = !isArchived && deletedAt == null
    val exceedsXiaomiLimit: Boolean get() = text.length > XIAOMI_CLIPBOARD_CHAR_LIMIT
    val isLink: Boolean get() = primaryUrl != null || autoTags.contains("链接")
    val isOtp: Boolean get() = extractedOtp != null || autoTags.contains("验证码")
    val isCode: Boolean get() = autoTags.contains("代码")

    val singleLinePreview: String by lazy {
        text.replace('\n', ' ').replace('\r', ' ').trim().take(120)
    }

    companion object {
        const val XIAOMI_CLIPBOARD_CHAR_LIMIT = 5000
        const val SAFE_SPLIT_CHUNK_SIZE = 4800

        fun sha256(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun createClassified(
            text: String,
            category: ClipCategory = ClipCategory.HISTORY,
            sourceLabel: String = "剪贴板",
            createdAt: Long = System.currentTimeMillis(),
            selected: Boolean = true,
            isArchived: Boolean = false,
            deletedAt: Long? = null,
            id: String = UUID.randomUUID().toString()
        ): ClipEntry {
            val info = SmartClassifier.classify(text)
            return ClipEntry(
                id = id,
                text = text,
                hash = sha256(text),
                category = category,
                createdAt = createdAt,
                selected = selected,
                sourceLabel = sourceLabel,
                isArchived = isArchived,
                deletedAt = deletedAt,
                autoTags = info.tags,
                primaryUrl = info.primaryUrl,
                domainHost = info.domainHost,
                extractedOtp = info.extractedOtp
            )
        }
    }
}

data class ImeSafeZone(
    val topFraction: Float = 0.20f,
    val bottomFraction: Float = 0.94f,
    val leftFraction: Float = 0.04f,
    val rightFraction: Float = 0.96f
)

data class MigrationStatus(
    val mode: WorkerMode = WorkerMode.IDLE,
    val message: String = "就绪（纯离线运行，无联网权限）",
    val current: Int = 0,
    val total: Int = 0,
    val newlyCaptured: Int = 0
)
