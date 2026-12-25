# Flare（COUI 定制版）

基于 [flaresocialapp/Flare](https://github.com/flaresocialapp/Flare) 的个人定制分支，Android 端接入 **COUI 17.0.2** 组件与界面规范。

- 当前版本：**1.12.0**（versionCode 1910）
- 应用名称：**Flare**
- 包名：`dev.dimension.flare.coui2`
- 许可证：AGPL-3.0（继承上游）

---

## 本定制版改了什么

### 1. 应用名称统一为 Flare
- 移除原来的 `Flare COUI` 后缀，31 个语言资源中的 `app_name` 统一改为 `Flare`。

### 2. 更新后首次启动不再显示更新日志
- 每次版本更新后首次启动自动静默记录当前版本号，不弹出更新日志卡片，减少打断。

### 3. B 站评论区打开即加载
- B 站帖子进入详情页时强制触发首次时间线刷新，不再因为命中本地缓存而跳过远端请求；
- 打开详情页即可加载评论区，无需二次手动刷新。

### 4. B 站 / YouTube 视频帖角标
- 识别 B 站与 YouTube 视频链接帖（`bilibili.com/video/`、`b23.tv/`、`youtube.com/watch`、`youtu.be/`）；
- 在视频帖封面左下角显示视频角标，便于在时间线中区分视频内容。

### 5. COUI 17.0.2 毛玻璃菜单
- 升级 COUI 到 **17.0.2**；
- 应用根节点通过 `ProvideCouiMenuBackdrop` 提供窗口级菜单采样源，启用 COUI 原生毛玻璃菜单材质；
- 旧的自定义 `FlareDropdownMenu` 调用统一迁移到原生 `CouiDropdownMenu`，覆盖账号切换、帖子菜单、漫画详情/阅读器、频道列表、设置页账号菜单、动作布局等 12 处菜单；
- 菜单选中态不再使用 `✓`，改为 COUI 原生主题色标记；Material 回退分支同步移除勾选图标。

### 6. COUI 导航栏适配
- NavigationBar 支持拖动切换标签触感反馈、纯图标模式；
- 移除选中态胶囊，保持底部导航简洁。

### 7. 画廊跨会话去重
- 画廊布局下结合「图片链接时间台账」「图片链接归属台账」「帖子 status 台账」三套记录隐藏重复内容；
- 图片链接会去掉尺寸类查询参数后再归一化，避免同一张图因为 `?name=orig` / `?name=small` 被误判为新图；
- 支持识别重复发帖、转推、引用、换号搬运以及发帖时间相同但内容重复的情况；
- 导出日志包含 `[gallery_dedupe]` 诊断节点，便于后续排查误判或漏判。

### 8. 账号添加弹层精简
- 设置 → 账号 → 右上角加号弹层中，移除“添加示例”输入框右侧的搜索按钮。

### 功能增减总览

**新增 / 增强**

- B 站帖子详情页首次打开自动刷新评论区
- B 站 / YouTube 视频帖封面左下角视频角标
- COUI 17.0.2 毛玻璃菜单材质与主题色选中态
- COUI NavigationBar 拖动触感反馈、纯图标模式
- 画廊跨会话去重与 `[gallery_dedupe]` 诊断日志
- GitHub Actions 标准打包与 R8 实验打包（版本号保持不变）

**移除 / 简化**

- 移除应用名中的 `COUI` 后缀，统一为 `Flare`
- 移除更新后首次启动的更新日志展示
- 移除下拉菜单选中态的 `✓` 图标
- 移除 NavigationBar 选中态胶囊
- 移除“添加账号”示例输入框右侧搜索按钮
- 旧自定义 `FlareDropdownMenu` 迁移为原生 `CouiDropdownMenu`

---

## 构建

### GitHub Actions（推荐）

在仓库 **Actions** 页面运行：

- **Build Flare APK**：标准 release 打包；
- **Build Flare APK (R8 experiment)**：R8 开启优化实验包（来自 `r8-experiment` 分支）。

步骤：

1. 打开 Actions → 选择对应 workflow → **Run workflow**；
2. 标准打包选择 `master` 分支；
3. 完成后在运行详情页的 **Artifacts** 下载 APK。

推送 `v*` tag 时，标准 workflow 会自动创建 GitHub Release 并附上 APK。

> 备注：配置仓库 Secrets `SIGNING_KEY`、`KEY_STORE_PASSWORD`、`ALIAS`、`KEY_PASSWORD` 后，workflow 会自动使用固定 keystore 签名（可与本地 debug 签名保持一致）；未配置时回退为 GitHub Runner 临时 debug 签名，不同 runner 之间可能无法覆盖安装。

### 本地构建

要求：JDK 25、Android SDK（compileSdk 37）。

```bash
./gradlew :app:assembleRelease --no-daemon \
  --init-script aar-skip.init.gradle.kts \
  -x extractAndroidMainAnnotations \
  -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease -x lint
```

---

## 分支说明

| 分支 | 用途 |
| --- | --- |
| `master` | 当前定制版主分支（Flare COUI 1.12.0） |
| `coui` | 首次 GitHub Actions 打包验证分支 |
| `r8-experiment` | R8 开启优化实验分支 |
| `upstream-master` | 官方上游代码备份，便于同步 |

---

## 上游与致谢

- 上游项目：[flaresocialapp/Flare](https://github.com/flaresocialapp/Flare)
- 组件库：[ItosEO/COUI-Kit](https://github.com/ItosEO/COUI-Kit)

本项目为非官方定制分支，问题反馈请优先确认是否与上游原版一致。