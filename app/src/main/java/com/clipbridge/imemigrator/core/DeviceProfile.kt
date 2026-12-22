package com.clipbridge.imemigrator.core

import android.content.Context
import android.content.res.Configuration
import android.os.Build

enum class RomFamily(
    val displayName: String,
    val defaultReplayIntervalMs: Float,
    val defaultAutoSplit: Boolean,
    val clipboardTip: String,
    val restrictedSettingHint: String
) {
    HYPEROS_MIUI(
        displayName = "小米 HyperOS / MIUI",
        defaultReplayIntervalMs = 600f,
        defaultAutoSplit = true,
        clipboardTip = "系统剪贴板单条上限 5000 字，已自动开启超长分段；置顶条目可直连系统常用语（com.miui.phrase）。",
        restrictedSettingHint = "应用信息 → 右上角「更多」→ 允许受限制的设置（若仅用点选直传则无需开启无障碍）"
    ),
    HARMONY_MAGIC(
        displayName = "华为鸿蒙 / 荣耀 MagicOS",
        defaultReplayIntervalMs = 650f,
        defaultAutoSplit = false,
        clipboardTip = "系统对剪贴板读取有隐私弹窗提示，可在系统设置中对 ClipBridge 允许剪贴板访问以减少弹窗。",
        restrictedSettingHint = "系统设置 → 辅助功能 → 无障碍 → 已安装的服务（常规使用无需开启）"
    ),
    COLOROS(
        displayName = "OPPO ColorOS / 一加 / 真我",
        defaultReplayIntervalMs = 550f,
        defaultAutoSplit = false,
        clipboardTip = "支持浮窗/小窗模式并行迁移，回放时建议切到目标输入法并保持屏幕常亮。",
        restrictedSettingHint = "应用信息 → 右上角三点 → 允许受限制的设置"
    ),
    ORIGINOS(
        displayName = "vivo OriginOS / iQOO",
        defaultReplayIntervalMs = 600f,
        defaultAutoSplit = false,
        clipboardTip = "支持原子小窗与分屏联动；若输入法剪贴板收录稍慢，可将回放间隔微调至 650–800ms。",
        restrictedSettingHint = "应用信息 → 右上角更多 → 允许受限制的设置"
    ),
    ONE_UI(
        displayName = "三星 One UI",
        defaultReplayIntervalMs = 550f,
        defaultAutoSplit = false,
        clipboardTip = "兼容三星折叠屏展开态双列布局与分屏/DeX 窗口；三星键盘剪贴板默认保留约 40 条。",
        restrictedSettingHint = "应用信息 → 右上角三点 → 允许受限制的设置"
    ),
    AOSP_PIXEL(
        displayName = "原生 Android / Pixel / 其他机型",
        defaultReplayIntervalMs = 500f,
        defaultAutoSplit = false,
        clipboardTip = "Gboard 剪贴板默认 1 小时自动过期，建议用 ClipBridge 离线库作为永久剪贴板中枢。",
        restrictedSettingHint = "应用信息 → 右上角菜单 → 允许受限制的设置"
    )
}

enum class ScreenClass(val label: String) {
    COMPACT("紧凑小屏"),
    STANDARD("标准直屏"),
    EXPANDED("折叠屏 / 平板宽屏")
}

data class DeviceAdaptationProfile(
    val manufacturer: String,
    val model: String,
    val androidVersionLabel: String,
    val sdkInt: Int,
    val romFamily: RomFamily,
    val hasMiuiPhrase: Boolean,
    val supportsSensitiveClipMask: Boolean,
    val hasBackgroundClipRestriction: Boolean
) {
    val deviceTitle: String
        get() {
            val m = manufacturer.replaceFirstChar { it.uppercase() }
            return if (model.startsWith(m, ignoreCase = true)) model else "$m $model"
        }
}

data class ViewportAdaptation(
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val fontScale: Float,
    val isLandscape: Boolean,
    val screenClass: ScreenClass
) {
    /** 小屏或系统大字号（老年/无障碍字体）时启用紧凑防溢出布局 */
    val useTwoByTwoStats: Boolean
        get() = screenWidthDp < 380 || fontScale >= 1.15f

    /** 折叠屏展开态 / 平板 / 宽横屏启用双列卡片网格 */
    val useTwoColumnCards: Boolean
        get() = screenWidthDp >= 640

    /** 大屏居中最大阅读宽度，防止按钮拉得过宽难按 */
    val isWideCanvas: Boolean
        get() = screenWidthDp >= 600
}

object DeviceProfileDetector {

    fun detectDevice(context: Context): DeviceAdaptationProfile {
        val brand = Build.BRAND.orEmpty().lowercase()
        val manu = Build.MANUFACTURER.orEmpty().lowercase()
        val combined = "$brand $manu"

        val rom = when {
            combined.contains("xiaomi") || combined.contains("redmi") || combined.contains("poco") -> RomFamily.HYPEROS_MIUI
            combined.contains("huawei") || combined.contains("honor") -> RomFamily.HARMONY_MAGIC
            combined.contains("oppo") || combined.contains("oneplus") || combined.contains("realme") -> RomFamily.COLOROS
            combined.contains("vivo") || combined.contains("iqoo") -> RomFamily.ORIGINOS
            combined.contains("samsung") -> RomFamily.ONE_UI
            else -> RomFamily.AOSP_PIXEL
        }

        val hasMiuiPhrase = runCatching {
            context.packageManager.getLaunchIntentForPackage("com.miui.phrase") != null
        }.getOrDefault(false)

        return DeviceAdaptationProfile(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            androidVersionLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            sdkInt = Build.VERSION.SDK_INT,
            romFamily = rom,
            hasMiuiPhrase = hasMiuiPhrase || rom == RomFamily.HYPEROS_MIUI,
            supportsSensitiveClipMask = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
            hasBackgroundClipRestriction = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        )
    }

    fun fromConfiguration(config: Configuration): ViewportAdaptation {
        val w = config.screenWidthDp
        val h = config.screenHeightDp
        val cls = when {
            w >= 600 -> ScreenClass.EXPANDED
            w < 380 -> ScreenClass.COMPACT
            else -> ScreenClass.STANDARD
        }
        return ViewportAdaptation(
            screenWidthDp = w,
            screenHeightDp = h,
            fontScale = config.fontScale,
            isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE,
            screenClass = cls
        )
    }
}
