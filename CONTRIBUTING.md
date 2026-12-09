# 贡献指南

欢迎提交 Issue 和 Pull Request。

## 环境

- JDK 17 或更高
- Android SDK Platform 37、Build Tools 37.0.0
- Gradle 9.3.1（通过仓库自带 wrapper 获取）

## 提交前检查

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

请保持代码风格与现有 Kotlin 文件一致；新增功能请补充单元测试；涉及权限或后台行为的改动请同步更新 `docs/安装指南.md` 和 `README.md`。

提交信息建议使用 `feat:`, `fix:`, `docs:`, `test:`, `chore:` 前缀。

## 发布

维护者在打 tag 后构建 release APK 并上传到 GitHub Releases。签名密钥不入库。
