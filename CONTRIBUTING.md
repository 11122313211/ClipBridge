# 参与贡献

感谢关注 ClipBridge。提交前请先阅读 [docs/BOUNDARIES.md](docs/BOUNDARIES.md) 与 [AGENTS.md](AGENTS.md)。

## 开发环境

- JDK 17
- Android SDK Platform 35 / Build-Tools 35.0.0
- 仓库自带 Gradle Wrapper（Gradle 8.9）

```bash
# Windows
.\gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

## 提交规范

- 语义化前缀：`feat:`、`fix:`、`docs:`、`refactor:`、`perf:`、`test:`、`chore:`。
- 一次 PR 只做一件事；不要顺手重构无关文件。
- 改行为必须更新 `CHANGELOG.md`；改边界必须同步更新 `docs/BOUNDARIES.md`。
- 禁止提交 `local.properties`、`*.jks`、`*.keystore`、`release/*.apk`、密钥或个人敏感信息。

## PR 检查

- [ ] 说明改动目的、根因、影响范围与回滚方式。
- [ ] 不新增网络、蓝牙、位置、通讯录或全量包可见权限。
- [ ] `./gradlew lintDebug assembleDebug` 通过（有测试时同时运行 `testDebugUnitTest`）。
- [ ] `python3 scripts/check_release_hygiene.py` 通过。
- [ ] 涉及 APK 时，`check_offline_permissions.py` 通过。

## 安全问题

请勿在公开 Issue 中披露漏洞细节，按 [SECURITY.md](SECURITY.md) 私下报告。
