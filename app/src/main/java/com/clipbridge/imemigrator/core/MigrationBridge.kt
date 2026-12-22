package com.clipbridge.imemigrator.core

import com.clipbridge.imemigrator.data.ClipCategory
import com.clipbridge.imemigrator.data.ClipRepository
import com.clipbridge.imemigrator.data.ImeSafeZone
import com.clipbridge.imemigrator.data.MigrationStatus
import com.clipbridge.imemigrator.data.WorkerMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicReference

/**
 * MainActivity（靶场输入框）与 ClipAccessibilityService（无障碍引擎）之间的内存总线
 */
object MigrationBridge {

    @Volatile
    var repository: ClipRepository? = null

    private val _serviceConnected = MutableStateFlow(false)
    val serviceConnected: StateFlow<Boolean> = _serviceConnected.asStateFlow()

    private val _status = MutableStateFlow(MigrationStatus())
    val status: StateFlow<MigrationStatus> = _status.asStateFlow()

    private val _safeZone = MutableStateFlow(ImeSafeZone())
    val safeZone: StateFlow<ImeSafeZone> = _safeZone.asStateFlow()

    private val _captureCategory = MutableStateFlow(ClipCategory.HISTORY)
    val captureCategory: StateFlow<ClipCategory> = _captureCategory.asStateFlow()

    private val _lastCapturedPreview = MutableStateFlow("")
    val lastCapturedPreview: StateFlow<String> = _lastCapturedPreview.asStateFlow()

    /** 等待靶场 EditText 收到讯飞点击上屏的完整文本 */
    private val pendingPaste = AtomicReference<CompletableDeferred<String>?>(null)

    /** 回调给 Service 执行具体指令 */
    @Volatile
    var onStartIflytekCapture: (() -> Unit)? = null

    @Volatile
    var onStartMiuiPhraseImport: ((List<String>) -> Unit)? = null

    @Volatile
    var onStopAutomation: (() -> Unit)? = null

    fun setServiceConnected(connected: Boolean) {
        _serviceConnected.value = connected
    }

    fun updateStatus(status: MigrationStatus) {
        _status.value = status
    }

    fun setCaptureCategory(category: ClipCategory) {
        _captureCategory.value = category
    }

    fun updateSafeZone(zone: ImeSafeZone) {
        _safeZone.value = zone
    }

    fun prepareAwaitPaste(): CompletableDeferred<String> {
        val deferred = CompletableDeferred<String>()
        pendingPaste.getAndSet(deferred)?.cancel()
        return deferred
    }

    /**
     * 由 MainActivity 的靶场 EditText 在收到输入法上屏文本时调用
     */
    fun onArenaTextReceived(text: String) {
        if (text.isBlank()) return
        _lastCapturedPreview.value = text.take(120)
        pendingPaste.getAndSet(null)?.complete(text)
    }

    fun requestStopAll() {
        pendingPaste.getAndSet(null)?.cancel()
        onStopAutomation?.invoke()
        updateStatus(MigrationStatus(mode = WorkerMode.IDLE, message = "已停止当前任务"))
    }
}
