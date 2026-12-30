#!/usr/bin/env bash
set -euo pipefail

cd "$(git rev-parse --show-toplevel)"
UPSTREAM_REF="${1:-upstream/master}"

if ! git rev-parse --verify --quiet "${UPSTREAM_REF}^{commit}" >/dev/null; then
    echo "找不到上游引用：${UPSTREAM_REF}" >&2
    echo "请先执行：git remote add upstream https://github.com/flaresocialapp/Flare.git" >&2
    echo "然后执行：git fetch upstream --tags" >&2
    exit 1
fi

if ! BASE="$(git merge-base HEAD "${UPSTREAM_REF}")" || [[ -z "${BASE}" ]]; then
    echo "错误：当前分支与 ${UPSTREAM_REF} 没有共同祖先，不能直接做普通三方合并。" >&2
    exit 1
fi

OUT_DIR="build/coui-merge-audit"
rm -rf "${OUT_DIR}"
mkdir -p "${OUT_DIR}"

if [[ -n "$(git status --porcelain)" ]]; then
    echo "注意：工作区有未提交改动，本审计仅基于当前 HEAD 提交。"
fi

git diff --name-only "${BASE}" HEAD | LC_ALL=C sort -u > "${OUT_DIR}/local-changed.txt"
git diff --name-only "${BASE}" "${UPSTREAM_REF}" | LC_ALL=C sort -u > "${OUT_DIR}/upstream-changed.txt"
LC_ALL=C comm -12 "${OUT_DIR}/local-changed.txt" "${OUT_DIR}/upstream-changed.txt" > "${OUT_DIR}/overlap-files.txt"

git diff --name-status "${BASE}" "${UPSTREAM_REF}" -- app/src/main \
    | awk '$1 == "A" { print $2 }' \
    | LC_ALL=C sort -u > "${OUT_DIR}/upstream-added-app-files.txt"

: > "${OUT_DIR}/legacy-ui-candidates.txt"
while IFS= read -r file; do
    [[ -z "${file}" ]] && continue
    [[ "${file}" == app/src/main/*.kt ]] || continue
    git show "${UPSTREAM_REF}:${file}" 2>/dev/null \
        | grep -nE '^[[:space:]]*FlareDropdownMenu\(|^[[:space:]]*FilterChip\(|^[[:space:]]*import .*FlareDropdownMenu$|^[[:space:]]*import androidx\.compose\.material3\.(FilterChip|TabRow|DropdownMenu)$' \
        | sed "s|^|${file}:|" >> "${OUT_DIR}/legacy-ui-candidates.txt" || true
done < "${OUT_DIR}/upstream-changed.txt"

{
    echo "# COUI 上游合并审计"
    echo
    echo "- 当前提交：\`$(git rev-parse --short HEAD)\`"
    echo "- 上游引用：\`${UPSTREAM_REF}\`（\`$(git rev-parse --short "${UPSTREAM_REF}")\`）"
    echo "- 共同祖先：\`$(git rev-parse --short "${BASE}")\`"
    echo "- 本地自祖先以来改动文件：\`$(wc -l < "${OUT_DIR}/local-changed.txt" | tr -d ' ')\`"
    echo "- 上游自祖先以来改动文件：\`$(wc -l < "${OUT_DIR}/upstream-changed.txt" | tr -d ' ')\`"
    echo "- 双方都改过的文件：\`$(wc -l < "${OUT_DIR}/overlap-files.txt" | tr -d ' ')\`"
    echo "- 上游新增的 app 源码文件：\`$(wc -l < "${OUT_DIR}/upstream-added-app-files.txt" | tr -d ' ')\`"
    echo "- 上游改动中疑似旧 UI 组件：\`$(wc -l < "${OUT_DIR}/legacy-ui-candidates.txt" | tr -d ' ')\`"
    echo
    echo "## 1. 双方都改过的文件（冲突重点）"
    echo
    echo '```text'
    cat "${OUT_DIR}/overlap-files.txt"
    echo '```'
    echo
    echo "## 2. 上游新增的 app 源码文件（逐页确认 COUI 迁移）"
    echo
    echo '```text'
    cat "${OUT_DIR}/upstream-added-app-files.txt"
    echo '```'
    echo
    echo "## 3. 上游改动中的旧 UI 组件候选（可能合法回退，需人工确认）"
    echo
    echo '```text'
    cat "${OUT_DIR}/legacy-ui-candidates.txt"
    echo '```'
} > "${OUT_DIR}/report.md"

echo "合并基线：$(git rev-parse --short "${BASE}")"
echo "双方都改过的文件：$(wc -l < "${OUT_DIR}/overlap-files.txt" | tr -d ' ') 个"
echo "上游新增 app 文件：$(wc -l < "${OUT_DIR}/upstream-added-app-files.txt" | tr -d ' ') 个"
echo "旧 UI 组件候选：$(wc -l < "${OUT_DIR}/legacy-ui-candidates.txt" | tr -d ' ') 处"
echo "完整报告：${OUT_DIR}/report.md"
