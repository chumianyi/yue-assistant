#!/usr/bin/env bash
# YUE 助理 —— GitHub 云端编译一键脚本
# 前置条件：已安装并登录 gh（gh auth login），或环境中存在 GH_TOKEN / GITHUB_TOKEN。
# 用法：./build_on_github.sh [仓库名]   （默认仓库名 yue-assistant）
set -euo pipefail

REPO_NAME="${1:-yue-assistant}"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

echo "==> 检查 gh 登录状态"
if ! gh auth status >/dev/null 2>&1; then
  echo "ERROR: 尚未登录 GitHub。请先执行 'gh auth login' 或设置 GH_TOKEN 环境变量。"
  exit 1
fi

GH_USER="$(gh api user --jq .login)"
echo "==> 当前 GitHub 用户：$GH_USER"

echo "==> 初始化本地 git（如未初始化）"
if [ ! -d .git ]; then
  git init -b main
  git config user.name "$GH_USER"
  git config user.email "${GH_USER}@users.noreply.github.com"
fi

echo "==> 创建远端仓库（如不存在）"
if ! gh repo view "$GH_USER/$REPO_NAME" >/dev/null 2>&1; then
  gh repo create "$REPO_NAME" --private --source=. --remote=origin
else
  git remote remove origin 2>/dev/null || true
  git remote add origin "https://github.com/$GH_USER/$REPO_NAME.git"
fi

echo "==> 提交并推送代码"
git add -A
git commit -m "Build: bundle offline sherpa-onnx TTS/ASR + GitHub Actions" || echo "无新变更"
git push -u origin main

echo "==> 触发 Actions 工作流"
gh workflow run build.yml --ref main
sleep 5

echo "==> 等待编译完成"
RUN_ID="$(gh run list --workflow build.yml --limit 1 --json databaseId --jq '.[0].databaseId')"
echo "    Run ID: $RUN_ID"
gh run watch "$RUN_ID" --exit-status

echo "==> 下载编译产物 APK"
mkdir -p "$SCRIPT_DIR/output"
gh run download "$RUN_ID" --dir "$SCRIPT_DIR/output"

echo "==> 完成！APK 位于 $SCRIPT_DIR/output/"
find "$SCRIPT_DIR/output" -name "*.apk" -exec ls -lh {} \;
