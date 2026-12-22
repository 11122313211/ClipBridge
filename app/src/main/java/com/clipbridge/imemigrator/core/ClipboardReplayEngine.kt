package com.clipbridge.imemigrator.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.clipbridge.imemigrator.data.ClipEntry
import com.clipbridge.imemigrator.data.MigrationStatus
import com.clipbridge.imemigrator.data.WorkerMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 通道 A：逆序系统剪贴板回放引擎
 * 将选中历史条目按“从旧到新”顺序写入系统剪贴板，由小米 com.miui.phrase 自动接管入库
 */
class ClipboardReplayEngine(private val context: Context) {

    private val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    private var replayJob: Job? = null

    fun startReplay(
        scope: CoroutineScope,
        entries: List<ClipEntry>,
        intervalMs: Long,
        autoSplitOverLimit: Boolean,
        onComplete: (writtenCount: Int, skippedOverLimit: Int) -> Unit
    ) {
        stop()
        if (entries.isEmpty()) {
            onComplete(0, 0)
            return
        }

        // 构造待写入队列：先按采集顺序反转（逆序写入，保证小米剪贴板里最新在最上面）
        val queue = mutableListOf<String>()
        var skippedOverLimit = 0

        entries.reversed().forEach { entry ->
            if (entry.exceedsXiaomiLimit) {
                if (autoSplitOverLimit) {
                    val chunks = entry.text.chunked(ClipEntry.SAFE_SPLIT_CHUNK_SIZE)
                    // 分段同样逆序写入，让第 1 段排在最前面
                    chunks.reversed().forEachIndexed { idx, chunk ->
                        val partIndex = chunks.size - idx
                        queue.add("[分段 $partIndex/${chunks.size}]\n$chunk")
                    }
                } else {
                    skippedOverLimit++
                }
            } else {
                queue.add(entry.text)
            }
        }

        if (queue.isEmpty()) {
            onComplete(0, skippedOverLimit)
            return
        }

        replayJob = scope.launch(Dispatchers.Main) {
            var written = 0
            try {
                MigrationBridge.updateStatus(
                    MigrationStatus(
                        mode = WorkerMode.REPLAYING_XIAOMI_HISTORY,
                        message = "正在逆序写入小米剪贴板…请保持本页在前台",
                        current = 0,
                        total = queue.size
                    )
                )

                queue.forEachIndexed { index, text ->
                    val clip = ClipData.newPlainText("ClipBridge_${index + 1}", text)
                    clipboard.setPrimaryClip(clip)
                    written++

                    MigrationBridge.updateStatus(
                        MigrationStatus(
                            mode = WorkerMode.REPLAYING_XIAOMI_HISTORY,
                            message = "正在写入第 $written / ${queue.size} 条…",
                            current = written,
                            total = queue.size
                        )
                    )
                    delay(intervalMs.coerceIn(300L, 1500L))
                }

                MigrationBridge.updateStatus(
                    MigrationStatus(
                        mode = WorkerMode.IDLE,
                        message = "剪贴板回放完成：写入 $written 条" +
                            if (skippedOverLimit > 0) "，跳过超5000字 $skippedOverLimit 条" else "",
                        current = written,
                        total = queue.size
                    )
                )
                onComplete(written, skippedOverLimit)
            } catch (_: CancellationException) {
                MigrationBridge.updateStatus(
                    MigrationStatus(
                        mode = WorkerMode.IDLE,
                        message = "已取消回放（已完成 $written / ${queue.size} 条）"
                    )
                )
            }
        }
    }

    fun stop() {
        replayJob?.cancel()
        replayJob = null
    }
}
