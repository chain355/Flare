# COUI 分支上游合并守则

这份说明只服务于 `chain355/Flare` 的 COUI 定制分支，用来避免合并上游后 COUI 改造和本地功能被覆盖。

## 现状

- 上次合并（`8a80cd16fc`，上游 1.8.2）时，本地快照和上游没有共同祖先，Git 把所有同名文件当成「两边各自新增」，冲突处理时很容易整文件覆盖本地代码。
- 该合并提交已经把上游 1.8.2 接入历史；从这以后，`master` 和 `upstream/master` 有正常共同祖先，后续合并**不要再使用** `--allow-unrelated-histories`。
- 新风险只剩三类：双方改同一文件时的冲突取舍、上游新增页面带回旧组件、只有编译验证没有功能回归。

## 每次合并上游的步骤

1. 拉取上游并建集成分支：

   ```bash
   git fetch upstream --tags
   git switch -c merge/upstream-<version>
   ```

2. 合并前先跑审计，拿到冲突重点、上游新增页面和疑似旧 UI 组件清单：

   ```bash
   ./scripts/audit_upstream_merge.sh
   ```

   报告在 `build/coui-merge-audit/report.md`。

3. 关闭自动提交做合并：

   ```bash
   git merge --no-commit --no-ff upstream/master
   ```

4. 冲突处理规则：

   - 不要用 `-X theirs`，不要 `git checkout --theirs`，不要把上游同名文件整份复制过来。
   - COUI 定制过的文件以本地版本为底，只补上游新增功能；冲突拿不准时保留两边逻辑，再单独整理。
   - 合并提交只处理冲突；API 适配、COUI 补迁移、功能恢复单独提交，不要混进 merge commit。
   - 上游新增的 app 页面也要按 COUI 指南迁移，不能因为能编译就保留旧组件外观。

5. 提交前按下面清单检查：

   - [ ] `git grep -nE '^[[:space:]]*FlareDropdownMenu\(' -- app/src/main/java` 结果为空；新页面菜单已改为 COUI 菜单。
   - [ ] 上游新增页面已检查 `FilterChip` / Material `TabRow` 等旧分类栏（API 34+ 应走 `ChipTabRow`，低版本回退除外）。
   - [ ] 列表仍是整卡 `Group`，没有每项/每个展开段单独套卡片，没有叠加 Group 间距或水平 padding。
   - [ ] 底栏只出现在一级根页面，二级详情/设置/编辑页已隐藏。
   - [ ] 本地功能都在：帖子「已编辑」标签、引用帖底色、长按菜单、本地过滤、画廊去重、视频实时模糊、存储管理与自动清理。
   - [ ] 弹窗异步操作有提交中状态和失败提示；长按拖动排序可跨多项连续移动。
   - [ ] `./gradlew :app:assembleDebug` 通过。
   - [ ] 真机/模拟器过一遍：首页、搜索、通知、帖子详情、发帖、画廊、漫画详情、设置、存储页。

## 合并后复查

```bash
# 看这次合并对本地核心文件做了什么
git diff <合并前提交>..HEAD -- app/src/main/java/dev/dimension/flare/ui

# 看是否残留旧菜单调用
git grep -nE '^[[:space:]]*FlareDropdownMenu\(' -- app/src/main/java
```

只有编译通过不算完成，必须确认上面的功能和 COUI 外观没有回退。
