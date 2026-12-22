package com.clipbridge.imemigrator.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.clipbridge.imemigrator.core.MigrationBridge
import com.clipbridge.imemigrator.data.ClipCategory
import com.clipbridge.imemigrator.data.MigrationStatus
import com.clipbridge.imemigrator.data.WorkerMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * 核心无障碍自动化引擎：
 * 1. 讯飞输入法采集：定位 TYPE_INPUT_METHOD 窗口 -> 框选安全区内逐项点击上屏 -> 自动翻页去重
 * 2. 小米常用语导入：在 com.miui.phrase 界面自动循环“添加 -> 填入文本 -> 保存”
 */
class ClipAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var activeJob: Job? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        MigrationBridge.setServiceConnected(true)
        MigrationBridge.onStartIflytekCapture = { startIflytekCapture() }
        MigrationBridge.onStartMiuiPhraseImport = { items -> startMiuiPhraseImport(items) }
        MigrationBridge.onStopAutomation = { stopActiveJob() }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 本服务采用主动拉取窗口树模式，无需在高频事件回调里做重计算
    }

    override fun onInterrupt() {
        stopActiveJob()
    }

    override fun onDestroy() {
        stopActiveJob()
        MigrationBridge.setServiceConnected(false)
        MigrationBridge.onStartIflytekCapture = null
        MigrationBridge.onStartMiuiPhraseImport = null
        MigrationBridge.onStopAutomation = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun stopActiveJob() {
        activeJob?.cancel()
        activeJob = null
    }

    // =========================================================================
    // 模式一：讯飞输入法剪贴板 / 收藏 自动点击上屏采集
    // =========================================================================
    private fun startIflytekCapture() {
        stopActiveJob()
        activeJob = serviceScope.launch {
            val repo = MigrationBridge.repository
            if (repo == null) {
                MigrationBridge.updateStatus(
                    MigrationStatus(WorkerMode.IDLE, "请先打开主界面再启动采集")
                )
                return@launch
            }

            val category = MigrationBridge.captureCategory.value
            val safeZone = MigrationBridge.safeZone.value
            var newlyCaptured = 0
            var emptyRounds = 0
            var round = 0

            try {
                MigrationBridge.updateStatus(
                    MigrationStatus(
                        mode = WorkerMode.CAPTURING_IFLYTEK,
                        message = "正在定位讯飞输入法剪贴板面板…"
                    )
                )
                delay(400)

                while (emptyRounds < 2 && round < 60) {
                    round++
                    val imeWindow = findImeWindow()
                    val imeRoot = imeWindow?.root
                    if (imeWindow == null || imeRoot == null) {
                        MigrationBridge.updateStatus(
                            MigrationStatus(
                                mode = WorkerMode.IDLE,
                                message = "未检测到已展开的输入法窗口，请先点靶场输入框并打开讯飞剪贴板面板"
                            )
                        )
                        return@launch
                    }

                    val imeRect = Rect()
                    imeWindow.getBoundsInScreen(imeRect)
                    val safeRect = computeSafeRect(imeRect, safeZone)

                    // 优先从节点树中提取安全区内的候选条目坐标
                    val tapTargets = collectItemCenters(imeRoot, safeRect)
                    var roundAdded = 0

                    if (tapTargets.isNotEmpty()) {
                        for (point in tapTargets) {
                            val deferred = MigrationBridge.prepareAwaitPaste()
                            dispatchTap(point.first.toFloat(), point.second.toFloat())
                            val pasted = withTimeoutOrNull(900L) { deferred.await() }
                            if (!pasted.isNullOrBlank()) {
                                val added = repo.addCaptured(pasted, category, "讯飞输入法")
                                if (added) {
                                    newlyCaptured++
                                    roundAdded++
                                }
                                MigrationBridge.updateStatus(
                                    MigrationStatus(
                                        mode = WorkerMode.CAPTURING_IFLYTEK,
                                        message = "第 $round 屏采集中：本次新增 $newlyCaptured 条",
                                        newlyCaptured = newlyCaptured
                                    )
                                )
                            }
                            delay(240)
                        }
                    } else {
                        // 兜底：若输入法剪贴板为纯 Canvas 自绘无子节点，则按安全区纵向网格探针点击
                        val fallbackPoints = buildFallbackGridPoints(safeRect)
                        for (point in fallbackPoints) {
                            val deferred = MigrationBridge.prepareAwaitPaste()
                            dispatchTap(point.first.toFloat(), point.second.toFloat())
                            val pasted = withTimeoutOrNull(850L) { deferred.await() }
                            if (!pasted.isNullOrBlank()) {
                                val added = repo.addCaptured(pasted, category, "讯飞输入法")
                                if (added) {
                                    newlyCaptured++
                                    roundAdded++
                                }
                                MigrationBridge.updateStatus(
                                    MigrationStatus(
                                        mode = WorkerMode.CAPTURING_IFLYTEK,
                                        message = "兼容网格模式第 $round 屏：本次新增 $newlyCaptured 条",
                                        newlyCaptured = newlyCaptured
                                    )
                                )
                            }
                            delay(240)
                        }
                    }

                    if (roundAdded == 0) {
                        emptyRounds++
                    } else {
                        emptyRounds = 0
                    }

                    if (emptyRounds < 2) {
                        // 在安全区内向上滑动半屏，翻到下一组记录
                        val cx = safeRect.centerX().toFloat()
                        val startY = safeRect.top + safeRect.height() * 0.78f
                        val endY = safeRect.top + safeRect.height() * 0.25f
                        dispatchSwipe(cx, startY, cx, endY, 420L)
                        delay(550)
                    }
                }

                MigrationBridge.updateStatus(
                    MigrationStatus(
                        mode = WorkerMode.IDLE,
                        message = "采集结束：共新增 $newlyCaptured 条（已自动去重）",
                        newlyCaptured = newlyCaptured
                    )
                )
            } catch (_: CancellationException) {
                MigrationBridge.updateStatus(
                    MigrationStatus(
                        mode = WorkerMode.IDLE,
                        message = "已手动停止采集（已保存 $newlyCaptured 条）",
                        newlyCaptured = newlyCaptured
                    )
                )
            }
        }
    }

    private fun findImeWindow(): AccessibilityWindowInfo? {
        return windows?.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }
    }

    private fun computeSafeRect(
        imeRect: Rect,
        zone: com.clipbridge.imemigrator.data.ImeSafeZone
    ): Rect {
        val w = imeRect.width()
        val h = imeRect.height()
        return Rect(
            imeRect.left + (w * zone.leftFraction).toInt(),
            imeRect.top + (h * zone.topFraction).toInt(),
            imeRect.left + (w * zone.rightFraction).toInt(),
            imeRect.top + (h * zone.bottomFraction).toInt()
        )
    }

    /**
     * 在安全区内提取可点击的剪贴板列表条目中心点，过滤掉过小的图标按钮与整屏容器
     */
    private fun collectItemCenters(
        root: AccessibilityNodeInfo,
        safeRect: Rect
    ): List<Pair<Int, Int>> {
        val candidates = mutableListOf<Rect>()
        fun traverse(node: AccessibilityNodeInfo?) {
            if (node == null) return
            val bounds = Rect()
            node.getBoundsInScreen(bounds)

            val isInsideSafe = bounds.top >= safeRect.top &&
                bounds.bottom <= safeRect.bottom &&
                bounds.left >= safeRect.left - 24 &&
                bounds.right <= safeRect.right + 24

            val minItemWidth = (safeRect.width() * 0.35f).toInt()
            val minItemHeight = 48
            val maxItemHeight = (safeRect.height() * 0.55f).toInt()

            val looksLikeClipRow = isInsideSafe &&
                bounds.width() >= minItemWidth &&
                bounds.height() in minItemHeight..maxItemHeight &&
                (node.isClickable || !node.text.isNullOrBlank())

            if (looksLikeClipRow && node.childCount <= 4) {
                candidates.add(bounds)
            } else {
                for (i in 0 until node.childCount) {
                    traverse(node.getChild(i))
                }
            }
        }

        traverse(root)

        // 按垂直位置排序并去重相近中心点（避免父子节点重复点击同一条目）
        val sorted = candidates.sortedWith(compareBy<Rect> { it.top }.thenBy { it.left })
        val deduped = mutableListOf<Pair<Int, Int>>()
        for (rect in sorted) {
            val cx = rect.centerX()
            val cy = rect.centerY()
            val tooClose = deduped.any { (px, py) ->
                kotlin.math.abs(px - cx) < 40 && kotlin.math.abs(py - cy) < 36
            }
            if (!tooClose) {
                deduped.add(cx to cy)
            }
        }
        return deduped
    }

    private fun buildFallbackGridPoints(safeRect: Rect): List<Pair<Int, Int>> {
        val rows = 4
        val step = safeRect.height() / rows
        val cx = safeRect.left + (safeRect.width() * 0.42f).toInt()
        return (0 until rows).map { i ->
            cx to (safeRect.top + step * i + step / 2)
        }
    }

    // =========================================================================
    // 模式二：小米澎湃OS 常用语 (com.miui.phrase) 自动批量录入
    // =========================================================================
    private fun startMiuiPhraseImport(phrases: List<String>) {
        stopActiveJob()
        if (phrases.isEmpty()) return

        activeJob = serviceScope.launch {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            var imported = 0
            try {
                MigrationBridge.updateStatus(
                    MigrationStatus(
                        mode = WorkerMode.IMPORTING_XIAOMI_PHRASE,
                        message = "等待进入小米「常用语」管理页…",
                        current = 0,
                        total = phrases.size
                    )
                )

                // 等待用户或 Intent 切到 com.miui.phrase 页面（最长 12 秒）
                var ready = false
                repeat(24) {
                    val pkg = rootInActiveWindow?.packageName?.toString().orEmpty()
                    if (pkg.contains("phrase") || pkg.contains("miui") || pkg.contains("settings")) {
                        if (findAddButton(rootInActiveWindow) != null) {
                            ready = true
                            return@repeat
                        }
                    }
                    delay(500)
                }

                if (!ready) {
                    MigrationBridge.updateStatus(
                        MigrationStatus(
                            mode = WorkerMode.IDLE,
                            message = "未检测到小米常用语「添加」按钮，请手动打开常用语管理页后重试"
                        )
                    )
                    return@launch
                }

                for ((index, phrase) in phrases.withIndex()) {
                    val root = rootInActiveWindow ?: break
                    val addBtn = findAddButton(root)
                    if (addBtn == null) {
                        MigrationBridge.updateStatus(
                            MigrationStatus(
                                mode = WorkerMode.IDLE,
                                message = "第 ${index + 1} 条时未找到「添加」按钮，已暂停（已录入 $imported 条）"
                            )
                        )
                        return@launch
                    }

                    clickNodeOrBounds(addBtn)
                    delay(600)

                    val editRoot = rootInActiveWindow ?: break
                    val editNode = findEditTextNode(editRoot)
                    if (editNode == null) {
                        MigrationBridge.updateStatus(
                            MigrationStatus(
                                mode = WorkerMode.IDLE,
                                message = "未找到常用语输入框，已暂停（已录入 $imported 条）"
                            )
                        )
                        return@launch
                    }

                    // 优先 ACTION_SET_TEXT，失败则通过剪贴板粘贴兜底
                    val args = Bundle().apply {
                        putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, phrase)
                    }
                    val setOk = editNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
                    if (!setOk) {
                        clipboard.setPrimaryClip(ClipData.newPlainText("PhraseImport", phrase))
                        editNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
                        editNode.performAction(AccessibilityNodeInfo.ACTION_PASTE)
                    }
                    delay(350)

                    val confirmRoot = rootInActiveWindow ?: break
                    val confirmBtn = findConfirmButton(confirmRoot)
                    if (confirmBtn != null) {
                        clickNodeOrBounds(confirmBtn)
                        imported++
                    }

                    MigrationBridge.updateStatus(
                        MigrationStatus(
                            mode = WorkerMode.IMPORTING_XIAOMI_PHRASE,
                            message = "正在录入小米常用语 $imported / ${phrases.size}…",
                            current = imported,
                            total = phrases.size
                        )
                    )
                    delay(650)
                }

                MigrationBridge.updateStatus(
                    MigrationStatus(
                        mode = WorkerMode.IDLE,
                        message = "常用语批量录入完成：成功 $imported / ${phrases.size} 条",
                        current = imported,
                        total = phrases.size
                    )
                )
            } catch (_: CancellationException) {
                MigrationBridge.updateStatus(
                    MigrationStatus(
                        mode = WorkerMode.IDLE,
                        message = "已取消常用语录入（已完成 $imported / ${phrases.size} 条）"
                    )
                )
            }
        }
    }

    private fun findAddButton(root: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (root == null) return null
        val keywords = listOf("添加常用语", "添加", "新建", "新增", "+")
        for (kw in keywords) {
            val matches = root.findAccessibilityNodeInfosByText(kw)
            val clickable = matches.firstOrNull { it.isClickable } ?: matches.firstOrNull()
            if (clickable != null) return clickable
        }
        // 兜底查找带“添加/新建”描述的悬浮按钮或 ImageView
        return findFirstNode(root) { node ->
            val desc = node.contentDescription?.toString().orEmpty()
            val cls = node.className?.toString().orEmpty()
            (desc.contains("添加") || desc.contains("新建") || desc.contains("Add", ignoreCase = true)) ||
                (cls.contains("FloatingActionButton") && node.isClickable)
        }
    }

    private fun findEditTextNode(root: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (root == null) return null
        return findFirstNode(root) { node ->
            node.isEditable || node.className?.toString()?.contains("EditText") == true
        }
    }

    private fun findConfirmButton(root: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (root == null) return null
        val keywords = listOf("确定", "保存", "完成", "添加")
        for (kw in keywords) {
            val matches = root.findAccessibilityNodeInfosByText(kw)
            val candidate = matches.firstOrNull { it.isClickable } ?: matches.firstOrNull()
            if (candidate != null) return candidate
        }
        return findFirstNode(root) { node ->
            val desc = node.contentDescription?.toString().orEmpty()
            desc.contains("确定") || desc.contains("保存") || desc.contains("完成")
        }
    }

    private fun findFirstNode(
        node: AccessibilityNodeInfo,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        if (predicate(node)) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findFirstNode(child, predicate)
            if (found != null) return found
        }
        return null
    }

    private suspend fun clickNodeOrBounds(node: AccessibilityNodeInfo) {
        if (node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            return
        }
        val parent = node.parent
        if (parent != null && parent.isClickable && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            return
        }
        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (!rect.isEmpty) {
            dispatchTap(rect.centerX().toFloat(), rect.centerY().toFloat())
        }
    }

    private suspend fun dispatchTap(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 45L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGestureSuspend(gesture)
    }

    private suspend fun dispatchSwipe(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMs: Long
    ): Boolean {
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGestureSuspend(gesture)
    }

    private suspend fun dispatchGestureSuspend(gesture: GestureDescription): Boolean =
        suspendCancellableCoroutine { cont ->
            val dispatched = dispatchGesture(
                gesture,
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        if (cont.isActive) cont.resume(true)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        if (cont.isActive) cont.resume(false)
                    }
                },
                null
            )
            if (!dispatched && cont.isActive) {
                cont.resume(false)
            }
        }
}
