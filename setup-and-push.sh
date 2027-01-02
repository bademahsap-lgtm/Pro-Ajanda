#!/usr/bin/env bash
set -euo pipefail

REPO_URL="${1:-}"
if [ -z "$REPO_URL" ]; then
  echo "Kullanım: $0 <GITHUB_REPO_URL>" >&2
  exit 1
fi

npm install
if [ ! -d "android" ]; then
  npx cap add android
fi
npx cap sync android

if [ ! -d ".git" ]; then
  git init
  git branch -M main
fi

if git remote get-url origin >/dev/null 2>&1; then
  git remote set-url origin "$REPO_URL"
else
  git remote add origin "$REPO_URL"
fi

git add .
if ! git diff --cached --quiet; then
  git commit -m "Add Capacitor Android project, modules and APK workflow"
fi
git push -u origin main

echo "Tamamlandı: $REPO_URL (main)"
