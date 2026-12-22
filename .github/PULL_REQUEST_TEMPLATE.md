## 改动说明

<!-- 这个 PR 解决什么问题？根因是什么？ -->

## 改动类型

- [ ] 修复 bug
- [ ] 新功能
- [ ] 文档 / 治理
- [ ] 重构 / 性能
- [ ] 构建 / CI

## 边界检查

- [ ] 未新增 `INTERNET` / `ACCESS_NETWORK_STATE` / `QUERY_ALL_PACKAGES` 等权限
- [ ] 未引入联网、遥测、广告或云同步能力
- [ ] 未提交密钥、签名文件、`local.properties` 或个人敏感信息
- [ ] 如涉及数据格式/无障碍行为/版本号，已取得 Owner 批准

## 验证

<!-- 写明运行过的命令与结果；未验证请明确说明原因。 -->

- [ ] `./gradlew lintDebug assembleDebug`
- [ ] `python3 scripts/check_release_hygiene.py`
- [ ] 涉及 APK 时执行 `python3 scripts/check_offline_permissions.py <apk>`

## 回滚方式

<!-- 如何回滚本 PR？是否有数据迁移？ -->
