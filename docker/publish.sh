#!/bin/bash
set -e

echo "=== Publishing fb-sync to GitHub ==="

# Check if already initialized
if [ ! -d ".git" ]; then
    echo "Initializing git repository..."
    git init
    git config user.email "dev@fb-sync.local"
    git config user.name "FB-Sync Developer"
fi

# Add all files
git add .

# Commit if there are changes
if ! git diff --cached --quiet; then
    git commit -m "Initial commit: fb-sync v1.0.0"
    echo "✓ Committed changes"
else
    echo "No changes to commit"
fi

# Set main branch
git branch -M main 2>/dev/null || true

# Check gh auth
if ! gh auth status >/dev/null 2>&1; then
    echo "⚠ GitHub CLI not authenticated"
    echo "Run: echo 'YOUR_TOKEN' | gh auth login --with-token"
    exit 1
fi

# Create repo and push
echo "Creating GitHub repository..."
if gh repo view fb-sync >/dev/null 2>&1; then
    echo "Repository fb-sync already exists, pushing..."
    git push -u origin main || git push -u origin main --force
else
    gh repo create fb-sync --public --source=. --push
fi

echo "✅ Published!"
echo "URL: https://github.com/$(gh api user -q .login)/fb-sync"
