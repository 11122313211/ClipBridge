# ClipBridge 维护手册

## 1. 维护目标

1. **零联网承诺不回归**：任何版本都不得合并出网络、蓝牙或全量包可见权限。
2. **用户数据不静默丢失**：备份、归档、回收站与快照的行为必须可解释、可恢复。
3. **构建可复现**：使用仓库自带 Gradle Wrapper，CI 与本地构建命令一致。
4. **发布可追溯**：每个 Release 有版本号、变更日志、APK、SHA-256 和签名指纹。

本项目为个人开源项目，维护响应为尽力而为，不承诺商业 SLA。

## 2. 维护节奏

| 周期 | 事项 |
|---|---|
| 每周（或按需） | 查看 Issue / PR，标记类型与优先级；安全与数据丢失问题优先 |
| 每月 | 检查依赖更新、Android SDK/Gradle 兼容性、失效链接 |
| 每季度 | 评估一次目标 SDK 与 ROM 适配变化；整理 Roadmap |
| 每次发布前 | 完整执行下方发布清单 |

## 3. 分支与合并

- `main`：稳定分支，始终保持可构建。
- `feat/<topic>`、`fix/<topic>`、`docs/<topic>`：短期分支。
- 所有非紧急改动通过 Pull Request；合并前至少确认 CI 通过。
- 不使用 force push 重写公开历史。

## 4. 发布流程

### 4.1 版本号

- 遵循 Semantic Versioning：`MAJOR.MINOR.PATCH`。
- 每次发布必须递增 `versionCode`（整数）并更新 `versionName`。
- 版本号与 `CHANGELOG.md` 由 Owner 最终确认。

### 4.2 发布前检查清单

- [ ] `git status` 干净，当前分支为 `main`。
- [ ] `CHANGELOG.md` 已写入本次版本变更。
- [ ] `./gradlew lintDebug assembleDebug` 通过（有测试时同时运行 `testDebugUnitTest`）。
- [ ] `python3 scripts/check_offline_permissions.py <apk>` 通过。
- [ ] `python3 scripts/check_release_hygiene.py` 通过，确认无密钥、本机路径、个人邮箱。
- [ ] APK 使用**原始签名证书**签名，`apksigner verify --print-certs` 指纹匹配。
- [ ] 生成 `SHA256SUMS.txt`。
- [ ] 在至少一台 Android 8–15 真机完成冒烟：启动、复制收录、搜索、导出、恢复。
- [ ] 创建 `vX.Y.Z` tag 与 GitHub Release，附 APK 与 `SHA256SUMS.txt`。

### 4.3 Release 资产命名

```text
ClipBridge-vX.Y.Z-release.apk
SHA256SUMS.txt
```

APK 不提交进 Git 仓库，只作为 GitHub Release 附件。

## 5. 签名密钥

- 证书 DN：`CN=ClipBridge, OU=OfflineTools, O=ClipBridge, L=Beijing, ST=Beijing, C=CN`
- 证书 SHA-256：`c611f25c6522879c15d0d4a00644b126553cc8ba4a0923a6568b51c35ac4b7c0`
- 私钥必须离线保管，不得提交仓库、CI Secret 之外的任何位置，不得上传网盘。
- 若私钥丢失，已安装用户无法覆盖升级，只能卸载重装；这属于重大发布事故。
- CI 目前不自动签名发布；需要签名构建时由 Owner 在本机设置四个 `CB_KEYSTORE_*` / `CB_KEY_*` 环境变量。

## 6. 质量门禁

| 门禁 | 命令 | 说明 |
|---|---|---|
| 编译 | `./gradlew assembleDebug` | 必须通过 |
| Lint | `./gradlew lintDebug` | 必须无 error |
| 单元测试 | `./gradlew testDebugUnitTest` | 有测试后必须通过 |
| 权限审计 | `python3 scripts/check_offline_permissions.py <apk>` | 禁止任何联网/全量包可见权限 |
| 脱敏审计 | `python3 scripts/check_release_hygiene.py` | 禁止密钥、路径、个人邮箱 |

## 7. 数据与备份兼容

- 当前备份格式：JSON `version: 2`，字段见 `ClipRepository.serializeList`。
- 继续支持导入 v1–v4 旧备份；新增字段必须提供默认值。
- 任何破坏性数据迁移必须：
  1. 在导入前自动创建快照；
  2. 保留旧数据只读副本；
  3. 在 `CHANGELOG` 中写明恢复方式。

## 8. 安全响应

- 漏洞请按 [SECURITY.md](../SECURITY.md) 私下报告，不在公开 Issue 中贴利用细节。
- 确认的零联网/权限回归按 P0 处理：立即停止发布，修复后重新出包。
- 数据丢失、签名异常、恶意代码注入同属 P0。

## 9. 维护改进

待办与优先级见 [ROADMAP.md](ROADMAP.md)。代理执行维护任务前必须阅读 [AGENTS.md](../AGENTS.md) 与 [BOUNDARIES.md](BOUNDARIES.md)。
