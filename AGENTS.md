# AGENTS.md — ClipBridge 代理维护规则

本文件适用于在本仓库工作的所有 AI 代理、自动化脚本与外包维护者。它是 [GOVERNANCE.md](GOVERNANCE.md) 和 [docs/BOUNDARIES.md](docs/BOUNDARIES.md) 的执行版摘要；三者冲突时，以用户当前明确指令为准，其次以 `docs/BOUNDARIES.md` 为准。

## 项目速览

- 产品：Android 本地剪贴板管理器 + 跨输入法迁移工具
- 包名：`com.clipbridge.imemigrator`
- 技术栈：Kotlin 2.0 / Jetpack Compose / Material 3 / Gradle 8.9 / AGP 8.7.2
- 最低系统：Android 8.0（API 26）；目标：Android 15（API 35）
- 核心约束：**零联网权限、无账号、无云同步、无遥测、无广告**

## 常用命令

```bash
# Windows
.\gradlew.bat assembleDebug
.\gradlew.bat lintDebug

# macOS / Linux
./gradlew assembleDebug
./gradlew lintDebug
```

发布构建需要 `CB_KEYSTORE_PATH`、`CB_KEYSTORE_PASS`、`CB_KEY_ALIAS`、`CB_KEY_PASS` 四个环境变量；**不得把真实值写进任何仓库文件**。

## 硬边界（A3：任何代理都不得自行执行）

1. 不新增 `INTERNET`、`ACCESS_NETWORK_STATE`、`QUERY_ALL_PACKAGES`、`ACCESS_WIFI_STATE`、`CHANGE_WIFI_STATE` 或任何蓝牙/位置/通讯录权限。
2. 不引入任何联网 SDK、遥测、统计、广告、账号、云同步或远程配置能力。
3. 不修改 `applicationId`、`namespace` 或签名证书身份；`versionName` / `versionCode` 只能按 A2 流程经 Owner 明确批准后修改。
4. 不提交 `local.properties`、`*.jks`、`*.keystore`、`release/*.apk`、`.env`、任何密码或访问令牌。
5. 不修改 `LICENSE`，不把本项目改为闭源分发。
6. 不 force push `main`、不重写已发布历史、不删除 GitHub Release。
7. 不扩大无障碍服务采集范围到未在 [docs/BOUNDARIES.md](docs/BOUNDARIES.md) 声明的界面或应用。

## 放权等级

| 等级 | 代理权限 | 典型改动 |
|---|---|---|
| **A0 自主执行** | 可直接完成，无需事先批准 | 文档修正、注释、测试补充、不改变行为的内部重构、明确的 bug 修复 |
| **A1 执行后报备** | 可完成，但必须在 PR/提交说明中写清影响与验证 | UI 文案、布局细节、性能优化、不新增权限的依赖补丁升级 |
| **A2 事前批准** | 必须先取得维护者明确同意 | 数据格式/备份 schema、无障碍行为、包可见性白名单、`minSdk`/`targetSdk`、版本号、发布 |
| **A3 禁止** | 任何情况下都不得由代理执行 | 上述硬边界全部项目 |

## 交付规则

- 一次只做一个方向：功能、样式、文案、构建不要混在同一轮大规模改动里。
- 先说明根因，再做最小修复；不要顺手重构无关文件。
- 改行为必须更新 `CHANGELOG.md`；改边界必须同步更新 `docs/BOUNDARIES.md` 和本文件。
- 新增依赖前必须确认不会合并出网络权限；构建后运行权限检查脚本。
- 无法运行验证时，必须在交付说明中明确写“未验证”及原因，不能声称已通过。

## 敏感信息与脱敏

- 提交作者使用 GitHub noreply 身份，不暴露个人邮箱。
- 不把本机绝对路径、个人目录、真实姓名、手机号、QQ/微信、API Key、Token、签名口令写入源码、文档、提交信息或截图。
- 提交前运行 `python3 scripts/check_release_hygiene.py`；发布 APK 前同时运行 `python3 scripts/check_offline_permissions.py <apk>`。
- 截图或日志中出现剪贴板内容、账号、通知等个人信息时，必须先打码或替换为合成数据。

## 何时必须停下来问维护者

- 需求需要突破 [docs/BOUNDARIES.md](docs/BOUNDARIES.md) 的任何一条边界。
- 需要新增权限、依赖、数据字段或修改备份格式。
- 需要发布、签名、改版本号或改动 GitHub 仓库设置。
- 发现现有代码与文档不一致，且修复会影响用户数据或兼容性。
