# 自用分支说明（xiaoxiaobuda/iDuanJu）

本仓库是 [my-name-is-alan/iDuanJu](https://github.com/my-name-is-alan/iDuanJu) 的 Fork，在上游基础上加入了以下自用改动：

## 1. 底部导航栏增强
- **功能增删开关**：`我的 → 底部导航栏` 可为全部 7 个功能（首页 / 找剧 / 音乐 / 小说 / 阅读 / 工具 / 我的）单独开启或关闭，至少保留 1 个。
- **超过 4 个自动折叠**：可见功能超过 4 个时，底部栏折叠为 4 个槽位（前 3 个 + 第 4 个 / 当前选中项）。
- **左右滑动快速切换**：折叠态下左右滑动底部栏直接切换相邻功能（不展开）；点击右上角箭头角标才展开为可横向滚动的完整功能菜单，选中功能或闲置 6 秒后自动收起。
- **频道管理内快速增删**：`首页 → 频道管理 → 功能频道与导航开关 → 自定义导航栏（增删 / 改名）` 可直接开关任意功能是否显示在底部导航栏，并点选改名、一键恢复默认。
- **排序**：设置页内长按 `≡` 拖动排序，也可用 `↑` `↓` 微调；另有「快捷排序」预设（默认 / 极简三栏 / 影音优先 / 阅读优先）与「恢复默认」「全部开启」。
- 相关代码：
  - `android/app/src/main/java/app/iduanju/data/SettingsStore.kt`（`BottomTabPrefs`、`SettingsStore`）
  - `android/app/src/main/java/app/iduanju/ui/RootScreen.kt`（`AdaptiveGlassTabBar` / `CollapsedGlassTabBar` / `ExpandedGlassTabBar`）
  - `android/app/src/main/java/app/iduanju/ui/profile/BottomNavSettingsScreen.kt`（设置页）
  - `android/app/src/main/java/app/iduanju/ui/profile/ProfileScreen.kt`（入口）

## 2. App 内自动更新指向本仓库
- `android/core/src/main/kotlin/app/iduanju/core/update/AppRelease.kt` 中 `REPO` 已改为 `xiaoxiaobuda/iDuanJu`。
- 版本号规则：`<上游基线版本>-custom.<构建号>`（如 `1.0.39-custom.5`），Release 标签为 `v1.0.39-custom.5-android`。
  `parseVersion` 会把 `-custom.N` 解析为第 4 段版本号，保证自建构建持续可升级，且上游发布更高版本时仍可识别为更新。

## 3. 自动同步上游 + 自动打包 APK
工作流：`.github/workflows/custom-sync-build.yml`

- **触发**：每 6 小时定时、推送到 `main`（仅做同步检查）、手动 `workflow_dispatch`（强制构建）。
- **按需构建**：仅当上游有新提交被合并进来（`merged=true`）或手动触发时才构建 APK 并发布 Release；上游无更新时只同步检查，跳过构建。
- **同步上游**：`git fetch upstream main` 后执行 `git merge -X ours upstream/main`（冲突时保留本仓库改动，上游其它更新正常合入），并推送回 `main`。
- **构建**：`./gradlew :app:assembleRelease -Pidj.versionName=... -Pidj.versionCode=...`（版本号由工作流按上游基线 + 运行号自动生成）。
- **发布**：创建 GitHub Release（标签 `v<版本>-android`）并上传 `iDuanJu-<版本>-android.apk` 与 `SHA256SUMS.txt`，App 内「检查更新」会直接读取本仓库 Releases。
- **签名**：工作流读取仓库 Secrets `ANDROID_KEYSTORE_BASE64`、`ANDROID_KEYSTORE_PASSWORD` 进行签名；未配置时退回临时 debug 签名（每次签名不同，无法覆盖安装）。
- 若上游合并出现无法自动解决的冲突，工作流会在 `sync` 任务报错，需要手动合并 `upstream/main` 后推送。
