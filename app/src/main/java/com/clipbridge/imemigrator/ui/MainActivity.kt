package com.clipbridge.imemigrator.ui

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import com.clipbridge.imemigrator.core.ClipboardReplayEngine
import com.clipbridge.imemigrator.core.DeviceAdaptationProfile
import com.clipbridge.imemigrator.core.DeviceProfileDetector
import com.clipbridge.imemigrator.core.MigrationBridge
import com.clipbridge.imemigrator.core.ViewportAdaptation
import com.clipbridge.imemigrator.data.AppThemeMode
import com.clipbridge.imemigrator.data.AutoArchivePolicy
import com.clipbridge.imemigrator.data.ClipCategory
import com.clipbridge.imemigrator.data.ClipEntry
import com.clipbridge.imemigrator.data.ClipRepository
import com.clipbridge.imemigrator.data.UserPreferences
import com.clipbridge.imemigrator.data.WorkerMode
import com.clipbridge.imemigrator.ui.theme.CbColors
import com.clipbridge.imemigrator.ui.theme.ClipBridgeTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private lateinit var repository: ClipRepository
    private lateinit var replayEngine: ClipboardReplayEngine
    private lateinit var clipboardManager: ClipboardManager
    private lateinit var deviceProfile: DeviceAdaptationProfile

    private var lastSelfWrittenHash: String? = null

    private val exportJsonLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri ?: return@registerForActivityResult
        runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(repository.exportToJsonString().toByteArray(Charsets.UTF_8))
            }
            toast("JSON 备份已导出")
        }.onFailure { toast("导出失败：${it.message}") }
    }

    private val exportMdLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        uri ?: return@registerForActivityResult
        runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(repository.exportToMarkdownString().toByteArray(Charsets.UTF_8))
            }
            toast("Markdown 备份已导出")
        }.onFailure { toast("导出失败：${it.message}") }
    }

    private val exportTxtLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        uri ?: return@registerForActivityResult
        runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(repository.exportToPlainTextString().toByteArray(Charsets.UTF_8))
            }
            toast("TXT 文本已导出")
        }.onFailure { toast("导出失败：${it.message}") }
    }

    private val importJsonLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@registerForActivityResult
        runCatching {
            val content = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            }.orEmpty()
            val count = repository.importFromJsonString(content)
            toast("成功恢复 $count 条新记录（已去重）")
        }.onFailure { toast("导入失败：${it.message}") }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        repository = ClipRepository(this)
        MigrationBridge.repository = repository
        replayEngine = ClipboardReplayEngine(this)
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        deviceProfile = DeviceProfileDetector.detectDevice(this)

        setContent {
            val userPrefs by repository.userPrefs.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (userPrefs.themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            ClipBridgeTheme(darkTheme = isDark) {
                ClipBridgeApp(
                    repository = repository,
                    replayEngine = replayEngine,
                    deviceProfile = deviceProfile,
                    userPrefs = userPrefs,
                    isDark = isDark,
                    onReadSystemClipboard = { readSystemClipboard(showToast = true) },
                    onWriteClip = { text, isSensitive ->
                        writeSingleToSystemClipboard(
                            text = text,
                            isSensitive = isSensitive && userPrefs.maskSensitiveOtp
                        )
                    },
                    onOpenUrl = { openUrlInBrowser(it) },
                    onShareText = { shareText(it) },
                    onSwitchIme = { showImePicker() },
                    onOpenAppDetails = { openAppDetails() },
                    onOpenAccessibility = {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                    onOpenMiuiPhrase = { openMiuiPhraseApp() },
                    onExportJson = { exportJsonLauncher.launch("clipbridge_backup.json") },
                    onExportMd = { exportMdLauncher.launch("clipbridge_backup.md") },
                    onExportTxt = { exportTxtLauncher.launch("clipbridge_backup.txt") },
                    onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "text/plain")) },
                    onKeepScreenOn = { keep ->
                        if (keep) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    },
                    onToast = { toast(it) },
                    onSaveImageUri = { uri ->
                        runCatching {
                            contentResolver.openInputStream(uri)?.use { stream ->
                                repository.saveCapturedImageBytes(stream.readBytes()).name
                            }
                        }.getOrNull()
                    }
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && repository.userPrefs.value.autoSyncForeground) {
            readSystemClipboard(showToast = false)
        }
    }

    override fun onDestroy() {
        replayEngine.stop()
        super.onDestroy()
    }

    private fun readSystemClipboard(showToast: Boolean) {
        val clip = clipboardManager.primaryClip ?: run {
            if (showToast) toast("系统剪贴板当前为空")
            return
        }
        if (clip.itemCount == 0) {
            if (showToast) toast("系统剪贴板当前为空")
            return
        }
        val text = clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
        if (text.isBlank()) {
            if (showToast) toast("系统剪贴板中没有文本内容")
            return
        }
        val hash = ClipEntry.sha256(text.trimEnd('\r'))
        if (!showToast && hash == lastSelfWrittenHash) {
            return
        }
        val added = repository.addCaptured(text, ClipCategory.HISTORY, "系统剪贴板")
        if (showToast) {
            toast(if (added) "已收录当前系统剪贴板（${text.length}字）" else "该条目已在库中，已移至顶部")
        }
    }

    private fun writeSingleToSystemClipboard(text: String, isSensitive: Boolean = false) {
        lastSelfWrittenHash = ClipEntry.sha256(text.trimEnd('\r'))
        val clip = ClipData.newPlainText("ClipBridge", text)
        if (isSensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboardManager.setPrimaryClip(clip)
    }

    private fun openUrlInBrowser(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }.onFailure {
            toast("无法打开链接：${it.message}")
        }
    }

    private fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, "分享剪贴板内容"))
    }

    private fun showImePicker() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showInputMethodPicker()
    }

    private fun openAppDetails() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
        toast(deviceProfile.romFamily.restrictedSettingHint)
    }

    private fun openMiuiPhraseApp() {
        val launchIntent = packageManager.getLaunchIntentForPackage("com.miui.phrase")
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launchIntent)
            return
        }
        val fallback = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(fallback)
        toast("请在系统输入法设置中打开「常用语管理」")
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}

private enum class ClipFilter(val label: String) {
    ALL("全部"),
    PINNED("置顶"),
    LINK("链接"),
    OTP("验证码"),
    CODE("代码"),
    LONG("长文"),
    ARCHIVED("已归档"),
    TRASH("回收站")
}

private fun formatRelativeTime(timestampMs: Long): String {
    val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = diff / 60_000L
    val hours = diff / 3_600_000L
    return when {
        mins < 1L -> "刚刚"
        mins < 60L -> "${mins}分钟前"
        hours < 24L -> "${hours}小时前"
        else -> SimpleDateFormat("MM-dd", Locale.US).format(Date(timestampMs))
    }
}

@Composable
private fun ClipBridgeApp(
    repository: ClipRepository,
    replayEngine: ClipboardReplayEngine,
    deviceProfile: DeviceAdaptationProfile,
    userPrefs: UserPreferences,
    isDark: Boolean,
    onReadSystemClipboard: () -> Unit,
    onWriteClip: (String, Boolean) -> Unit,
    onOpenUrl: (String) -> Unit,
    onShareText: (String) -> Unit,
    onSwitchIme: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenMiuiPhrase: () -> Unit,
    onExportJson: () -> Unit,
    onExportMd: () -> Unit,
    onExportTxt: () -> Unit,
    onImportJson: () -> Unit,
    onKeepScreenOn: (Boolean) -> Unit,
    onToast: (String) -> Unit,
    onSaveImageUri: (Uri) -> String?
) {
    val configuration = LocalConfiguration.current
    val viewport = remember(configuration) { DeviceProfileDetector.fromConfiguration(configuration) }

    val entries by repository.entries.collectAsState()
    val policy by repository.policy.collectAsState()
    val snapshotCount by repository.snapshotCount.collectAsState()
    val serviceConnected by MigrationBridge.serviceConnected.collectAsState()
    val bridgeStatus by MigrationBridge.status.collectAsState()
    val captureCategory by MigrationBridge.captureCategory.collectAsState()
    val safeZone by MigrationBridge.safeZone.collectAsState()

    val activeCount = remember(entries) { entries.count { it.isActive } }

    var activeTab by remember { mutableIntStateOf(0) }
    var directPassEnabled by remember { mutableStateOf(true) }
    var repushDuplicate by remember { mutableStateOf(true) }
    var sessionCount by remember { mutableIntStateOf(0) }
    var liveFeedback by remember { mutableStateOf("点选直传已就绪 · 任意输入法点一条即同步") }
    var feedbackIsWarning by remember { mutableStateOf(false) }
    var lastPreview by remember { mutableStateOf("已适配 ${deviceProfile.romFamily.displayName} · 支持主流输入法") }

    var editingEntry by remember { mutableStateOf<ClipEntry?>(null) }
    var showNewClipDialog by remember { mutableStateOf(false) }
    var clearMode by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CbColors.Canvas)
    ) {
        // 顶部安全区头栏（支持状态栏 + 挖孔屏横屏避让 + 宽屏居中）
        Surface(
            color = CbColors.Card,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .then(if (viewport.isLandscape) Modifier.displayCutoutPadding() else Modifier),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 860.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Brush.linearGradient(listOf(CbColors.Primary, Color(0xFFFF8A33)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Bolt, null, tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "ClipBridge",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(CbColors.SuccessSoft)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "v4.5 离线",
                                color = CbColors.Success,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(CbColors.SubtleSurface)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "$activeCount 活跃",
                                color = CbColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    SegmentedTabBar(
                        tabs = listOf("剪贴板", "输入法迁移", "归档与适配"),
                        selectedIndex = activeTab,
                        onSelect = { activeTab = it }
                    )

                    if (bridgeStatus.mode != WorkerMode.IDLE) {
                        Spacer(Modifier.height(8.dp))
                        if (bridgeStatus.total > 0) {
                            LinearProgressIndicator(
                                progress = { bridgeStatus.current.toFloat() / bridgeStatus.total.coerceAtLeast(1) },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                                color = CbColors.Primary,
                                trackColor = CbColors.PrimarySoft
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                                color = CbColors.Primary,
                                trackColor = CbColors.PrimarySoft
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = CbColors.Border, thickness = 1.dp)

        // 主内容区（支持底部手势栏 + 软键盘 + 横屏挖孔安全区 + 折叠屏宽屏居中）
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .then(if (viewport.isLandscape) Modifier.displayCutoutPadding() else Modifier),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (viewport.useTwoColumnCards) 1024.dp else 760.dp)
            ) {
                when (activeTab) {
                    0 -> ClipboardManagerTab(
                        entries = entries,
                        viewport = viewport,
                        onReadSystemClipboard = onReadSystemClipboard,
                        onOpenNewClip = { showNewClipDialog = true },
                        onCopyText = { text, isSensitive, hint ->
                            onWriteClip(text, isSensitive)
                            if (hint != null) onToast(hint)
                        },
                        onOpenUrl = onOpenUrl,
                        onTogglePin = { repository.toggleCategory(it.id) },
                        onToggleArchive = { entry ->
                            val wasArchived = entry.isArchived
                            repository.toggleArchived(entry.id)
                            onToast(if (wasArchived) "已恢复至活跃列表" else "已移入归档库")
                        },
                        onShareOne = { onShareText(it.text) },
                        onEditOne = { editingEntry = it },
                        onMoveToTrash = { entry ->
                            repository.moveToTrash(entry.id)
                            onToast("已移入回收站（30天内可恢复）")
                        },
                        onRestoreFromTrash = { entry ->
                            repository.restoreFromTrash(entry.id)
                            onToast("已从回收站恢复")
                        },
                        onDeletePermanently = { entry ->
                            repository.deletePermanently(entry.id)
                            onToast("已彻底删除")
                        },
                        onEmptyTrash = { clearMode = "trash" }
                    )

                    1 -> MigrationTab(
                        entries = entries,
                        replayEngine = replayEngine,
                        deviceProfile = deviceProfile,
                        isDark = isDark,
                        directPassEnabled = directPassEnabled,
                        onToggleDirectPass = { directPassEnabled = it },
                        repushDuplicate = repushDuplicate,
                        onToggleRepushDuplicate = { repushDuplicate = it },
                        captureCategory = captureCategory,
                        onSelectCategory = { MigrationBridge.setCaptureCategory(it) },
                        liveFeedback = if (bridgeStatus.mode != WorkerMode.IDLE) bridgeStatus.message else liveFeedback,
                        feedbackIsWarning = feedbackIsWarning,
                        lastPreview = lastPreview,
                        serviceConnected = serviceConnected,
                        onArenaCommit = { fullText ->
                            val isNew = repository.addCaptured(fullText, captureCategory, "输入法直传")
                            val shouldWrite = isNew || repushDuplicate
                            if (shouldWrite) {
                                scope.launch {
                                    if (deviceProfile.romFamily.defaultAutoSplit && fullText.length > ClipEntry.XIAOMI_CLIPBOARD_CHAR_LIMIT) {
                                        val chunks = fullText.chunked(ClipEntry.SAFE_SPLIT_CHUNK_SIZE)
                                        chunks.reversed().forEachIndexed { idx, chunk ->
                                            val part = chunks.size - idx
                                            onWriteClip("[分段 $part/${chunks.size}]\n$chunk", false)
                                            if (idx < chunks.lastIndex) delay(420L)
                                        }
                                    } else {
                                        onWriteClip(fullText, false)
                                    }
                                }
                                if (isNew) {
                                    sessionCount++
                                    feedbackIsWarning = false
                                    liveFeedback = "✓ 已收录并写入系统剪贴板（本次 $sessionCount 条）"
                                } else {
                                    feedbackIsWarning = true
                                    liveFeedback = "✓ 重复条目已置顶并写入系统剪贴板"
                                }
                                lastPreview = "刚处理（${fullText.length}字）：${fullText.replace('\n', ' ').take(90)}"
                            } else {
                                feedbackIsWarning = true
                                liveFeedback = "重复内容已跳过（本次已传 $sessionCount 条）"
                            }
                        },
                        onImageSaved = { name ->
                            repository.addCaptured("[图片附件已离线保存: $name]", captureCategory, "图片剪贴板")
                            feedbackIsWarning = false
                            liveFeedback = "✓ 已离线保存图片附件"
                            lastPreview = "图片已保存：$name"
                        },
                        onSaveImageUri = onSaveImageUri,
                        onUndoLast = {
                            val removed = repository.removeLatest()
                            if (removed != null) {
                                if (sessionCount > 0) sessionCount--
                                feedbackIsWarning = true
                                liveFeedback = "已撤销上一条（${removed.charCount} 字）"
                                lastPreview = "已撤销：${removed.singleLinePreview}"
                            } else {
                                onToast("当前没有可撤销的记录")
                            }
                        },
                        onSwitchIme = onSwitchIme,
                        onWriteClip = { onWriteClip(it, false) },
                        onOpenMiuiPhrase = onOpenMiuiPhrase,
                        onOpenAccessibility = onOpenAccessibility,
                        onKeepScreenOn = onKeepScreenOn,
                        onToast = onToast
                    )

                    2 -> VaultSettingsTab(
                        entries = entries,
                        policy = policy,
                        userPrefs = userPrefs,
                        deviceProfile = deviceProfile,
                        viewport = viewport,
                        snapshotCount = snapshotCount,
                        onUpdateUserPrefs = { repository.updateUserPrefs(it) },
                        onUpdatePolicy = { repository.updatePolicy(it) },
                        onRunSelfArchive = {
                            val summary = repository.runSelfArchiveNow()
                            if (summary.totalAffected == 0) {
                                onToast("巡检完成：当前库已整洁，无需归档")
                            } else {
                                val parts = buildList {
                                    if (summary.archivedOtpCount > 0) add("验证码 ${summary.archivedOtpCount}")
                                    if (summary.archivedOldCount > 0) add("旧历史 ${summary.archivedOldCount}")
                                    if (summary.archivedOverflowCount > 0) add("超额 ${summary.archivedOverflowCount}")
                                    if (summary.purgedTrashCount > 0) add("清理回收站 ${summary.purgedTrashCount}")
                                }.joinToString(" · ")
                                onToast("自我归档完成：$parts")
                            }
                        },
                        onCreateSnapshot = {
                            val ok = repository.createSnapshotNow()
                            onToast(if (ok) "本地滚动快照已生成（最多保留 7 份）" else "当前库为空，未生成快照")
                        },
                        onRestoreSnapshot = {
                            val restored = repository.restoreFromLatestSnapshot()
                            onToast(if (restored > 0) "已从最新快照恢复 $restored 条记录" else "快照内容均已存在，无需恢复")
                        },
                        serviceConnected = serviceConnected,
                        topMarginPercent = safeZone.topFraction * 100f,
                        onChangeTopMargin = { pct ->
                            MigrationBridge.updateSafeZone(safeZone.copy(topFraction = pct / 100f))
                        },
                        onExportJson = onExportJson,
                        onExportMd = onExportMd,
                        onExportTxt = onExportTxt,
                        onImportJson = onImportJson,
                        onStartAutoCapture = {
                            if (!serviceConnected) {
                                onToast("常规管理与点选直传无需无障碍；如需自动滚屏采集请先开启")
                                onOpenAccessibility()
                            } else {
                                activeTab = 1
                                MigrationBridge.onStartIflytekCapture?.invoke()
                            }
                        },
                        onStopAutoCapture = { MigrationBridge.requestStopAll() },
                        onOpenAppDetails = onOpenAppDetails,
                        onOpenAccessibility = onOpenAccessibility,
                        onRequestClearUnpinned = { clearMode = "unpinned" },
                        onRequestClearAll = { clearMode = "all" }
                    )
                }
            }
        }
    }

    // 新建剪贴板片段弹窗
    if (showNewClipDialog) {
        var newText by remember { mutableStateOf("") }
        var pinIt by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showNewClipDialog = false },
            containerColor = CbColors.Card,
            shape = RoundedCornerShape(20.dp),
            title = { Text("新建剪贴板 / 常用语", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newText,
                        onValueChange = { newText = it },
                        placeholder = { Text("输入常用文本、地址、指令或模板…", fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("自动置顶收藏", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = pinIt,
                            onCheckedChange = { pinIt = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = CbColors.Primary)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newText.isNotBlank()) {
                            repository.addCaptured(
                                newText,
                                if (pinIt) ClipCategory.PINNED else ClipCategory.HISTORY,
                                "手动新建"
                            )
                            showNewClipDialog = false
                        }
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("保存", maxLines = 1, softWrap = false)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewClipDialog = false }) {
                    Text("取消", maxLines = 1, softWrap = false)
                }
            }
        )
    }

    // 查看/编辑弹窗
    editingEntry?.let { entry ->
        var editText by remember(entry.id) { mutableStateOf(entry.text) }
        AlertDialog(
            onDismissRequest = { editingEntry = null },
            containerColor = CbColors.Card,
            shape = RoundedCornerShape(20.dp),
            title = { Text("查看 / 编辑（${editText.length} 字）", style = MaterialTheme.typography.titleMedium) },
            text = {
                OutlinedTextField(
                    value = editText,
                    onValueChange = { editText = it },
                    modifier = Modifier.fillMaxWidth().height(190.dp),
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        repository.updateText(entry.id, editText)
                        editingEntry = null
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("保存", maxLines = 1, softWrap = false)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingEntry = null }) {
                    Text("关闭", maxLines = 1, softWrap = false)
                }
            }
        )
    }

    // 清理确认弹窗
    clearMode?.let { mode ->
        val titleText = when (mode) {
            "all" -> "清空全部记录"
            "trash" -> "清空回收站"
            else -> "清理未置顶记录"
        }
        val bodyText = when (mode) {
            "all" -> "将清空所有本地记录（清空前会自动生成一份本地快照供随时恢复）。"
            "trash" -> "将永久删除回收站中的全部条目，不可撤销。"
            else -> "将所有未置顶的活跃历史移入回收站（30 天内可随时恢复），已置顶收藏保持不动。"
        }
        AlertDialog(
            onDismissRequest = { clearMode = null },
            containerColor = CbColors.Card,
            shape = RoundedCornerShape(20.dp),
            title = { Text(titleText, style = MaterialTheme.typography.titleMedium) },
            text = { Text(bodyText, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = {
                        when (mode) {
                            "all" -> {
                                repository.clearAll()
                                onToast("已清空（已自动保留恢复快照）")
                            }
                            "trash" -> {
                                repository.emptyTrash()
                                onToast("回收站已清空")
                            }
                            else -> {
                                repository.clearUnpinned()
                                onToast("已将未置顶历史移入回收站")
                            }
                        }
                        clearMode = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CbColors.Danger),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("确认", maxLines = 1, softWrap = false)
                }
            },
            dismissButton = {
                TextButton(onClick = { clearMode = null }) {
                    Text("取消", maxLines = 1, softWrap = false)
                }
            }
        )
    }
}

// =============================================================================
// TAB 1: 通用剪贴板管理器（自适应单列/折叠屏双列 + 智能标签 + 验证码防窥）
// =============================================================================
@Composable
private fun ClipboardManagerTab(
    entries: List<ClipEntry>,
    viewport: ViewportAdaptation,
    onReadSystemClipboard: () -> Unit,
    onOpenNewClip: () -> Unit,
    onCopyText: (String, Boolean, String?) -> Unit,
    onOpenUrl: (String) -> Unit,
    onTogglePin: (ClipEntry) -> Unit,
    onToggleArchive: (ClipEntry) -> Unit,
    onShareOne: (ClipEntry) -> Unit,
    onEditOne: (ClipEntry) -> Unit,
    onMoveToTrash: (ClipEntry) -> Unit,
    onRestoreFromTrash: (ClipEntry) -> Unit,
    onDeletePermanently: (ClipEntry) -> Unit,
    onEmptyTrash: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ClipFilter.ALL) }

    val archivedCount = remember(entries) { entries.count { it.isArchived && !it.isInTrash } }
    val trashCount = remember(entries) { entries.count { it.isInTrash } }

    val filtered = remember(entries, search, filter) {
        val byFilter = when (filter) {
            ClipFilter.ALL -> entries.filter { it.isActive }
            ClipFilter.PINNED -> entries.filter { it.isActive && it.isPinned }
            ClipFilter.LINK -> entries.filter { it.isActive && it.isLink }
            ClipFilter.OTP -> entries.filter { it.isActive && it.isOtp }
            ClipFilter.CODE -> entries.filter { it.isActive && it.isCode }
            ClipFilter.LONG -> entries.filter { it.isActive && it.charCount >= 150 }
            ClipFilter.ARCHIVED -> entries.filter { it.isArchived && !it.isInTrash }
            ClipFilter.TRASH -> entries.filter { it.isInTrash }
        }
        val q = search.trim()
        if (q.isEmpty()) byFilter
        else byFilter.filter {
            it.text.contains(q, ignoreCase = true) ||
                (it.domainHost?.contains(q, ignoreCase = true) == true) ||
                it.autoTags.any { tag -> tag.contains(q, ignoreCase = true) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onReadSystemClipboard,
                modifier = Modifier.weight(1.3f).height(40.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
            ) {
                Icon(Icons.Rounded.ContentPaste, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("粘贴当前剪贴板", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = onOpenNewClip,
                modifier = Modifier.weight(0.9f).height(40.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CbColors.PrimarySoft,
                    contentColor = CbColors.PrimaryDark
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
            ) {
                Icon(Icons.Rounded.Add, null, Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text("新建片段", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CbColors.Card)
                .border(1.dp, CbColors.Border, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, null, Modifier.size(18.dp), tint = CbColors.TextMuted)
            Spacer(Modifier.width(6.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (search.isEmpty()) {
                    Text("搜索正文、域名或智能标签…", color = CbColors.TextMuted, fontSize = 13.sp, maxLines = 1)
                }
                BasicTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    textStyle = TextStyle(color = CbColors.TextPrimary, fontSize = 13.sp),
                    cursorBrush = SolidColor(CbColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (search.isNotEmpty()) {
                IconButton(onClick = { search = "" }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Close, null, Modifier.size(15.dp), tint = CbColors.TextMuted)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ClipFilter.entries.forEach { item ->
                val chipLabel = when (item) {
                    ClipFilter.ARCHIVED -> if (archivedCount > 0) "${item.label} ($archivedCount)" else item.label
                    ClipFilter.TRASH -> if (trashCount > 0) "${item.label} ($trashCount)" else item.label
                    else -> item.label
                }
                CbFilterChip(
                    selected = filter == item,
                    label = chipLabel,
                    onClick = { filter = item }
                )
            }
        }

        if (filter == ClipFilter.TRASH && trashCount > 0) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CbColors.DangerSoft)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "回收站条目将在 30 天后自动清理",
                    color = CbColors.Danger,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                TextButton(
                    onClick = onEmptyTrash,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text("清空回收站", color = CbColors.Danger, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.ContentCopy, null, tint = CbColors.TextMuted, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(10.dp))
                    val emptyMsg = when (filter) {
                        ClipFilter.ARCHIVED -> "归档库暂无条目\n旧历史与过期验证码会自动归档于此"
                        ClipFilter.TRASH -> "回收站为空"
                        else -> if (entries.isEmpty()) "剪贴板为空\n点上方「粘贴当前剪贴板」或去「输入法迁移」导入旧记录" else "没有匹配的条目"
                    }
                    Text(
                        text = emptyMsg,
                        color = CbColors.TextMuted,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                }
            }
        } else if (viewport.useTwoColumnCards) {
            // 折叠屏展开态 / 平板 / 宽横屏：双列瀑布卡片网格
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                gridItems(
                    items = filtered,
                    key = { it.id },
                    contentType = { "clip_card" }
                ) { entry ->
                    ManagerClipCard(
                        entry = entry,
                        onCopy = { onCopyText(entry.text, entry.isOtp, null) },
                        onCopyOtp = { otp -> onCopyText(otp, true, "已复制验证码 $otp") },
                        onOpenUrl = { url -> onOpenUrl(url) },
                        onTogglePin = { onTogglePin(entry) },
                        onToggleArchive = { onToggleArchive(entry) },
                        onShare = { onShareOne(entry) },
                        onEdit = { onEditOne(entry) },
                        onMoveToTrash = { onMoveToTrash(entry) },
                        onRestoreFromTrash = { onRestoreFromTrash(entry) },
                        onDeletePermanently = { onDeletePermanently(entry) }
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(
                    items = filtered,
                    key = { it.id },
                    contentType = { "clip_card" }
                ) { entry ->
                    ManagerClipCard(
                        entry = entry,
                        onCopy = { onCopyText(entry.text, entry.isOtp, null) },
                        onCopyOtp = { otp -> onCopyText(otp, true, "已复制验证码 $otp") },
                        onOpenUrl = { url -> onOpenUrl(url) },
                        onTogglePin = { onTogglePin(entry) },
                        onToggleArchive = { onToggleArchive(entry) },
                        onShare = { onShareOne(entry) },
                        onEdit = { onEditOne(entry) },
                        onMoveToTrash = { onMoveToTrash(entry) },
                        onRestoreFromTrash = { onRestoreFromTrash(entry) },
                        onDeletePermanently = { onDeletePermanently(entry) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ManagerClipCard(
    entry: ClipEntry,
    onCopy: () -> Unit,
    onCopyOtp: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onMoveToTrash: () -> Unit,
    onRestoreFromTrash: () -> Unit,
    onDeletePermanently: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var copied by remember(entry.id) { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CbColors.Card,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                entry.isInTrash -> CbColors.DangerSoft
                entry.isPinned -> CbColors.PrimaryBorder
                else -> CbColors.Border
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !entry.isInTrash) { onEdit() }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (entry.isArchived || entry.isInTrash) CbColors.TextSecondary else CbColors.TextPrimary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (entry.isInTrash) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRestoreFromTrash()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CbColors.SuccessSoft,
                            contentColor = CbColors.Success
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(Icons.Rounded.RestoreFromTrash, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("恢复", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                } else {
                    val copyBg by animateColorAsState(if (copied) CbColors.Success else CbColors.Primary, label = "cp")
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCopy()
                            copied = true
                            scope.launch {
                                delay(1000L)
                                copied = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = copyBg),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = if (copied) "✓ 已复制" else "复制",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${formatRelativeTime(entry.createdAt)} · ${entry.charCount}字",
                        color = CbColors.TextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false
                    )

                    if (entry.isPinned && !entry.isInTrash) {
                        Spacer(Modifier.width(6.dp))
                        MiniTag("置顶", CbColors.PrimarySoft, CbColors.PrimaryDark)
                    }
                    if (entry.isArchived && !entry.isInTrash) {
                        Spacer(Modifier.width(6.dp))
                        MiniTag("已归档", CbColors.SubtleSurface, CbColors.TextSecondary)
                    }
                    if (entry.extractedOtp != null && !entry.isInTrash) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(CbColors.WarningSoft)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCopyOtp(entry.extractedOtp)
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "码 ${entry.extractedOtp}",
                                color = CbColors.Warning,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else if (entry.domainHost != null && !entry.isInTrash) {
                        Spacer(Modifier.width(6.dp))
                        MiniTag(entry.domainHost.take(16), CbColors.SubtleSurface, CbColors.TextSecondary)
                    } else if (entry.isCode && !entry.isInTrash) {
                        Spacer(Modifier.width(6.dp))
                        MiniTag("代码", CbColors.SubtleSurface, CbColors.TextSecondary)
                    }
                    if (entry.exceedsXiaomiLimit) {
                        Spacer(Modifier.width(6.dp))
                        MiniTag("超5000字", CbColors.WarningSoft, CbColors.Warning)
                    }
                }

                Spacer(Modifier.width(4.dp))

                if (entry.isInTrash) {
                    IconButton(onClick = onDeletePermanently, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.DeleteForever, "彻底删除", tint = CbColors.Danger, modifier = Modifier.size(18.dp))
                    }
                } else {
                    if (entry.primaryUrl != null) {
                        IconButton(onClick = { onOpenUrl(entry.primaryUrl) }, modifier = Modifier.size(28.dp)) {
                            Icon(
                                Icons.AutoMirrored.Rounded.OpenInNew,
                                "打开链接",
                                tint = CbColors.PrimaryDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    IconButton(onClick = onTogglePin, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = if (entry.isPinned) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "置顶",
                            tint = if (entry.isPinned) CbColors.Primary else CbColors.TextMuted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(onClick = onToggleArchive, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = if (entry.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                            contentDescription = if (entry.isArchived) "恢复活跃" else "归档",
                            tint = if (entry.isArchived) CbColors.Success else CbColors.TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Share, "分享", tint = CbColors.TextMuted, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onMoveToTrash, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, "移入回收站", tint = CbColors.Danger, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniTag(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 1.dp)
    ) {
        Text(text, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
    }
}

// =============================================================================
// TAB 2: 通用输入法迁移工作台（按机型自动匹配默认间隔/分段策略）
// =============================================================================
@Composable
private fun MigrationTab(
    entries: List<ClipEntry>,
    replayEngine: ClipboardReplayEngine,
    deviceProfile: DeviceAdaptationProfile,
    isDark: Boolean,
    directPassEnabled: Boolean,
    onToggleDirectPass: (Boolean) -> Unit,
    repushDuplicate: Boolean,
    onToggleRepushDuplicate: (Boolean) -> Unit,
    captureCategory: ClipCategory,
    onSelectCategory: (ClipCategory) -> Unit,
    liveFeedback: String,
    feedbackIsWarning: Boolean,
    lastPreview: String,
    serviceConnected: Boolean,
    onArenaCommit: (String) -> Unit,
    onImageSaved: (String) -> Unit,
    onSaveImageUri: (Uri) -> String?,
    onUndoLast: () -> Unit,
    onSwitchIme: () -> Unit,
    onWriteClip: (String) -> Unit,
    onOpenMiuiPhrase: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onKeepScreenOn: (Boolean) -> Unit,
    onToast: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val activeEntries = remember(entries) { entries.filter { it.isActive } }

    var autoSplit by remember { mutableStateOf(deviceProfile.romFamily.defaultAutoSplit) }
    var intervalMs by remember { mutableFloatStateOf(deviceProfile.romFamily.defaultReplayIntervalMs) }
    var stepIndex by remember { mutableIntStateOf(0) }

    val manualQueue = remember(activeEntries, autoSplit) {
        buildList {
            activeEntries.reversed().forEach { entry ->
                if (entry.exceedsXiaomiLimit && autoSplit) {
                    val chunks = entry.text.chunked(ClipEntry.SAFE_SPLIT_CHUNK_SIZE)
                    chunks.reversed().forEachIndexed { idx, chunk ->
                        add("[分段 ${chunks.size - idx}/${chunks.size}]\n$chunk")
                    }
                } else {
                    add(entry.text)
                }
            }
        }
    }
    if (stepIndex > manualQueue.size) stepIndex = 0

    Column(modifier = Modifier.fillMaxSize()) {
        // 顶部吸顶：通用点选直传靶场（适配深浅色与软键盘避让）
        Surface(color = CbColors.Card, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (feedbackIsWarning) CbColors.WarningSoft else CbColors.SuccessSoft)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = liveFeedback,
                        color = if (feedbackIsWarning) CbColors.Warning else CbColors.Success,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(CbColors.PrimarySoft)
                        .border(1.5.dp, CbColors.Primary, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    var pendingJob by remember { mutableStateOf<Job?>(null) }
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            EditText(ctx).apply {
                                background = null
                                hint = "点此唤出旧输入法剪贴板 → 点哪条，立刻直传同步"
                                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                                maxLines = 2
                                setPadding(0, 0, 0, 0)

                                var suppress = false
                                addTextChangedListener(object : TextWatcher {
                                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                                    override fun afterTextChanged(s: Editable?) {
                                        if (suppress) return
                                        val txt = s?.toString().orEmpty()
                                        if (txt.isBlank()) return

                                        if (MigrationBridge.status.value.mode == WorkerMode.CAPTURING_IFLYTEK) {
                                            MigrationBridge.onArenaTextReceived(txt)
                                            suppress = true
                                            s?.clear()
                                            suppress = false
                                            return
                                        }

                                        if (directPassEnabled) {
                                            pendingJob?.cancel()
                                            pendingJob = scope.launch {
                                                delay(90L)
                                                val full = text?.toString().orEmpty()
                                                if (full.isBlank()) return@launch
                                                suppress = true
                                                text?.clear()
                                                suppress = false
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onArenaCommit(full)
                                            }
                                        }
                                    }
                                })

                                ViewCompat.setOnReceiveContentListener(this, arrayOf("image/*")) { _, payload ->
                                    val clip = payload.clip
                                    for (i in 0 until clip.itemCount) {
                                        val uri = clip.getItemAt(i).uri ?: continue
                                        val savedName = onSaveImageUri(uri)
                                        if (savedName != null) onImageSaved(savedName)
                                    }
                                    null
                                }
                            }
                        },
                        update = { edit ->
                            edit.setHintTextColor(AndroidColor.parseColor(if (isDark) "#FFB26B" else "#C25100"))
                            edit.setTextColor(AndroidColor.parseColor(if (isDark) "#EDF1F7" else "#141821"))
                        }
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = directPassEnabled,
                            onCheckedChange = onToggleDirectPass,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = CbColors.Primary)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("点选直传", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUndoLast()
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CbColors.Border),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, null, Modifier.size(15.dp), tint = CbColors.TextPrimary)
                        Spacer(Modifier.width(4.dp))
                        Text("撤销", fontSize = 12.sp, color = CbColors.TextPrimary, maxLines = 1, softWrap = false)
                    }

                    Button(
                        onClick = onSwitchIme,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CbColors.PrimarySoft,
                            contentColor = CbColors.PrimaryDark
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Rounded.Keyboard, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("切输入法", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(lastPreview, color = CbColors.TextMuted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        HorizontalDivider(color = CbColors.Border, thickness = 1.dp)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard(title = "点选归类与去重") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CbFilterChip(captureCategory == ClipCategory.HISTORY, "归类：普通历史") { onSelectCategory(ClipCategory.HISTORY) }
                    CbFilterChip(captureCategory == ClipCategory.PINNED, "归类：置顶收藏") { onSelectCategory(ClipCategory.PINNED) }
                }
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("重复内容仍重新写入系统剪贴板", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(
                        checked = repushDuplicate,
                        onCheckedChange = onToggleRepushDuplicate,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = CbColors.Primary)
                    )
                }
            }

            SectionCard(title = "批量写入目标输入法（逆序回放）") {
                Text(
                    text = "已按当前系统（${deviceProfile.romFamily.displayName}）自动推荐间隔 ${deviceProfile.romFamily.defaultReplayIntervalMs.toInt()}ms；仅回放活跃条目。",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "写入间隔：${intervalMs.toInt()} ms（建议 500–750ms）",
                    style = MaterialTheme.typography.bodySmall
                )
                Slider(
                    value = intervalMs,
                    onValueChange = { intervalMs = it },
                    valueRange = 350f..1200f,
                    steps = 16,
                    colors = SliderDefaults.colors(thumbColor = CbColors.Primary, activeTrackColor = CbColors.Primary)
                )
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("超 5000 字自动分段（防系统单条截断）", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(
                        checked = autoSplit,
                        onCheckedChange = { autoSplit = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = CbColors.Primary)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (activeEntries.isEmpty()) {
                                onToast("活跃剪贴板为空，请先采集或粘贴内容")
                                return@Button
                            }
                            onKeepScreenOn(true)
                            replayEngine.startReplay(
                                scope = scope,
                                entries = activeEntries,
                                intervalMs = intervalMs.toLong(),
                                autoSplitOverLimit = autoSplit
                            ) { written, skipped ->
                                onKeepScreenOn(false)
                                onToast("回放完成：写入 $written 条" + if (skipped > 0) "（跳过超长 $skipped 条）" else "")
                            }
                        },
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("一键逆序回放 (${activeEntries.size})", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            replayEngine.stop()
                            onKeepScreenOn(false)
                            MigrationBridge.requestStopAll()
                        },
                        modifier = Modifier.height(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CbColors.Border),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Rounded.Stop, null, Modifier.size(16.dp), tint = CbColors.TextPrimary)
                        Spacer(Modifier.width(4.dp))
                        Text("停止", color = CbColors.TextPrimary, maxLines = 1, softWrap = false)
                    }
                }
            }

            SectionCard(title = "手动逐条步进写入") {
                Text(
                    text = if (manualQueue.isEmpty()) "队列为空" else "已完成 $stepIndex / ${manualQueue.size} 条",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        if (manualQueue.isEmpty()) onToast("队列为空")
                        else if (stepIndex >= manualQueue.size) onToast("已全部写完")
                        else {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onWriteClip(manualQueue[stepIndex])
                            stepIndex++
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CbColors.PrimarySoft, contentColor = CbColors.PrimaryDark)
                ) {
                    Text(
                        text = if (stepIndex >= manualQueue.size && manualQueue.isNotEmpty()) "✓ 全部写入完成"
                        else "写入第 ${stepIndex + 1} 条到系统剪贴板",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactToolButton("上一条", Icons.Rounded.SkipPrevious, { if (stepIndex > 0) stepIndex-- }, Modifier.weight(1f))
                    CompactToolButton("跳过", Icons.Rounded.SkipNext, { if (stepIndex < manualQueue.size) stepIndex++ }, Modifier.weight(1f))
                    CompactToolButton("重置", Icons.Rounded.Refresh, { stepIndex = 0 }, Modifier.weight(1f))
                }
            }

            // 按机型动态展示：小米系显示 com.miui.phrase 专属通道，其他机型显示本机 ROM 迁移建议
            if (deviceProfile.hasMiuiPhrase) {
                SectionCard(title = "系统常用语快捷导入（小米澎湃 OS 专属）") {
                    Text(
                        text = "将已「置顶」的活跃收藏条目录入系统常用语组件（com.miui.phrase），防止被剪贴板超时清理。",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenMiuiPhrase,
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CbColors.Border),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("打开常用语页", color = CbColors.TextPrimary, fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = {
                                if (!serviceConnected) {
                                    onToast("自动批量录入常用语需要开启无障碍服务")
                                    onOpenAccessibility()
                                    return@Button
                                }
                                val pinnedTexts = activeEntries.filter { it.isPinned }.map { it.text }
                                if (pinnedTexts.isEmpty()) {
                                    onToast("请先在「剪贴板」里把要长期保存的条目点亮置顶")
                                    return@Button
                                }
                                onOpenMiuiPhrase()
                                MigrationBridge.onStartMiuiPhraseImport?.invoke(pinnedTexts)
                            },
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CbColors.PrimarySoft, contentColor = CbColors.PrimaryDark),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("自动批量录入", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            } else {
                SectionCard(title = "本机迁移建议（${deviceProfile.romFamily.displayName}）") {
                    Text(
                        text = deviceProfile.romFamily.clipboardTip,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

// =============================================================================
// TAB 3: 自我归档引擎、本机/外观适配与离线备份
// =============================================================================
@Composable
private fun VaultSettingsTab(
    entries: List<ClipEntry>,
    policy: AutoArchivePolicy,
    userPrefs: UserPreferences,
    deviceProfile: DeviceAdaptationProfile,
    viewport: ViewportAdaptation,
    snapshotCount: Int,
    onUpdateUserPrefs: (UserPreferences) -> Unit,
    onUpdatePolicy: (AutoArchivePolicy) -> Unit,
    onRunSelfArchive: () -> Unit,
    onCreateSnapshot: () -> Unit,
    onRestoreSnapshot: () -> Unit,
    serviceConnected: Boolean,
    topMarginPercent: Float,
    onChangeTopMargin: (Float) -> Unit,
    onExportJson: () -> Unit,
    onExportMd: () -> Unit,
    onExportTxt: () -> Unit,
    onImportJson: () -> Unit,
    onStartAutoCapture: () -> Unit,
    onStopAutoCapture: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onRequestClearUnpinned: () -> Unit,
    onRequestClearAll: () -> Unit
) {
    var advancedExpanded by remember { mutableStateOf(false) }
    val activeCount = remember(entries) { entries.count { it.isActive } }
    val archivedCount = remember(entries) { entries.count { it.isArchived && !it.isInTrash } }
    val trashCount = remember(entries) { entries.count { it.isInTrash } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 离线本地库全景概览（小屏/大字自动切 2x2 网格防截断）
        SectionCard(title = "离线本地库概览") {
            if (viewport.useTwoByTwoStats) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("活跃", "$activeCount", Modifier.weight(1f))
                    StatTile("已归档", "$archivedCount", Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("回收站", "$trashCount", Modifier.weight(1f))
                    StatTile("快照", "$snapshotCount", Modifier.weight(1f))
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile("活跃", "$activeCount", Modifier.weight(1f))
                    StatTile("已归档", "$archivedCount", Modifier.weight(1f))
                    StatTile("回收站", "$trashCount", Modifier.weight(1f))
                    StatTile("快照", "$snapshotCount", Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(10.dp))
            PolicyToggleRow(
                title = "回到 App 自动收录系统剪贴板",
                subtitle = if (deviceProfile.hasBackgroundClipRestriction) {
                    "适配 Android 10+ 隐私限制：切回前台自动收录，零后台耗电"
                } else {
                    "切回本应用时自动保存刚复制的内容"
                },
                checked = userPrefs.autoSyncForeground,
                onCheckedChange = { onUpdateUserPrefs(userPrefs.copy(autoSyncForeground = it)) }
            )
        }

        // 本机与用户适配卡片（多机型诊断 + OLED 深色模式 + Android 13+ 验证码防窥）
        SectionCard(title = "本机与外观适配") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CbColors.SubtleSurface)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Devices, null, tint = CbColors.PrimaryDark, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${deviceProfile.deviceTitle} · ${deviceProfile.romFamily.displayName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${deviceProfile.androidVersionLabel} · ${viewport.screenClass.label} (${viewport.screenWidthDp}dp · 字号${(viewport.fontScale * 100).toInt()}%)",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = deviceProfile.romFamily.clipboardTip,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(10.dp))
            Text("主题外观（支持 OLED 暗黑护眼）", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppThemeMode.entries.forEach { mode ->
                    val selected = userPrefs.themeMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) CbColors.PrimarySoft else CbColors.SubtleSurface)
                            .border(
                                1.dp,
                                if (selected) CbColors.Primary else CbColors.Border,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onUpdateUserPrefs(userPrefs.copy(themeMode = mode)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            color = if (selected) CbColors.PrimaryDark else CbColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            PolicyToggleRow(
                title = "验证码防窥遮罩（Android 13+）",
                subtitle = if (deviceProfile.supportsSensitiveClipMask) {
                    "复制验证码时自动隐藏系统底部剪贴板明文预览"
                } else {
                    "当前系统低于 Android 13，暂无需系统剪贴板预览遮罩"
                },
                checked = userPrefs.maskSensitiveOtp,
                onCheckedChange = { onUpdateUserPrefs(userPrefs.copy(maskSensitiveOtp = it)) }
            )
        }

        // 自我归档生命周期引擎
        SectionCard(title = "自我归档引擎与滚动快照") {
            PolicyToggleRow(
                title = "验证码 24 小时自动归档",
                subtitle = "过期的短信/动态验证码自动移出主列表，保持清爽",
                checked = policy.autoArchiveOtp24h,
                onCheckedChange = { onUpdatePolicy(policy.copy(autoArchiveOtp24h = it)) }
            )
            Spacer(Modifier.height(6.dp))
            PolicyToggleRow(
                title = "30 天旧历史 / 超 ${policy.maxActiveHistory} 条自动归档",
                subtitle = "仅归档未置顶的普通历史，置顶收藏永不自动归档",
                checked = policy.autoArchiveOldHistory30d,
                onCheckedChange = { onUpdatePolicy(policy.copy(autoArchiveOldHistory30d = it)) }
            )
            Spacer(Modifier.height(6.dp))
            PolicyToggleRow(
                title = "每日自动本地快照（保留 7 份）",
                subtitle = "纯本地滚动备份至应用沙盒，误清空可一键回滚",
                checked = policy.autoSnapshotEnabled,
                onCheckedChange = { onUpdatePolicy(policy.copy(autoSnapshotEnabled = it)) }
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onRunSelfArchive,
                modifier = Modifier.fillMaxWidth().height(40.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CbColors.PrimarySoft,
                    contentColor = CbColors.PrimaryDark
                )
            ) {
                Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("立即执行自我归档巡检", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactToolButton("立即快照", Icons.Rounded.Save, onCreateSnapshot, Modifier.weight(1f))
                CompactToolButton("恢复快照 ($snapshotCount)", Icons.Rounded.History, onRestoreSnapshot, Modifier.weight(1f))
            }
        }

        // 备份与恢复
        SectionCard(title = "离线备份与恢复（换机 / 跨设备通用）") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactToolButton("导出 JSON", Icons.Rounded.Download, onExportJson, Modifier.weight(1f))
                CompactToolButton("导出 MD", Icons.Rounded.Download, onExportMd, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactToolButton("导出 TXT", Icons.Rounded.Download, onExportTxt, Modifier.weight(1f))
                CompactToolButton("从 JSON 恢复", Icons.Rounded.Upload, onImportJson, Modifier.weight(1f))
            }
        }

        // 高级：无障碍自动采集（折叠，含按机型定制的受限设置路径）
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CbColors.Card,
            border = BorderStroke(1.dp, CbColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { advancedExpanded = !advancedExpanded },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("高级：无障碍自动滚屏采集", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Icon(if (advancedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = CbColors.TextMuted)
                }
                AnimatedVisibility(visible = advancedExpanded, enter = fadeIn(), exit = fadeOut()) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        Text(
                            text = if (serviceConnected) "无障碍服务：已连接" else "无障碍服务：未开启（常规使用无需开启）",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "本机解锁路径：${deviceProfile.romFamily.restrictedSettingHint}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onStartAutoCapture,
                                modifier = Modifier.weight(1f).height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CbColors.PrimarySoft, contentColor = CbColors.PrimaryDark),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("开始自动采集", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = onStopAutoCapture,
                                modifier = Modifier.height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CbColors.Border),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                            ) {
                                Text("停止", fontSize = 12.sp, color = CbColors.TextPrimary, maxLines = 1, softWrap = false)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("自动采集顶部避让：${topMarginPercent.toInt()}%", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = topMarginPercent,
                            onValueChange = onChangeTopMargin,
                            valueRange = 10f..40f,
                            colors = SliderDefaults.colors(thumbColor = CbColors.Primary, activeTrackColor = CbColors.Primary)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenAppDetails,
                                modifier = Modifier.weight(1f).height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CbColors.Border),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("解锁受限设置", fontSize = 12.sp, color = CbColors.TextPrimary, maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = onOpenAccessibility,
                                modifier = Modifier.weight(1f).height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CbColors.Border),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("开启无障碍", fontSize = 12.sp, color = CbColors.TextPrimary, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        // 数据清理
        SectionCard(title = "数据清理") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRequestClearUnpinned,
                    modifier = Modifier.weight(1f).height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CbColors.Border),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text("清理未置顶", color = CbColors.TextPrimary, fontSize = 12.5.sp, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = onRequestClearAll,
                    modifier = Modifier.weight(1f).height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CbColors.DangerSoft),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = CbColors.DangerSoft),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text("清空全部", color = CbColors.Danger, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun PolicyToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = CbColors.Primary)
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CbColors.SubtleSurface)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CbColors.TextPrimary, maxLines = 1, softWrap = false)
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 11.sp, color = CbColors.TextSecondary, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun SegmentedTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(CbColors.SubtleSurface)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        tabs.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) CbColors.Card else Color.Transparent)
                    .then(if (selected) Modifier.border(1.dp, CbColors.Border, RoundedCornerShape(9.dp)) else Modifier)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(idx) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) CbColors.PrimaryDark else CbColors.TextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CbColors.Card,
        border = BorderStroke(1.dp, CbColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun CbFilterChip(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                softWrap = false
            )
        },
        leadingIcon = if (selected) {
            { Icon(Icons.Rounded.Check, null, Modifier.size(15.dp)) }
        } else null,
        shape = RoundedCornerShape(10.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = CbColors.Card,
            labelColor = CbColors.TextPrimary,
            selectedContainerColor = CbColors.PrimarySoft,
            selectedLabelColor = CbColors.PrimaryDark,
            selectedLeadingIconColor = CbColors.PrimaryDark
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = CbColors.Border,
            selectedBorderColor = CbColors.Primary,
            borderWidth = 1.dp,
            selectedBorderWidth = 1.dp
        )
    )
}

@Composable
private fun CompactToolButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CbColors.Border),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = CbColors.Card),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
    ) {
        Icon(icon, null, Modifier.size(15.dp), tint = CbColors.TextSecondary)
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            color = CbColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
