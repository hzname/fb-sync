#!/bin/bash
# Auto-publish script for fb-sync
# Run: cd /home/sg/.openclaw/workspace/fb-sync && bash publish-auto.sh

set -e

echo "=== FB-Sync Auto-Publish ==="

REPO_NAME="fb-sync"
TOKEN="$GH_TOKEN"

if [ -z "$TOKEN" ]; then
    echo "❌ GH_TOKEN not set. Export your GitHub token first:"
    echo "   export GH_TOKEN=ghp_xxxxxxxxxxxx"
    exit 1
fi

# Check git
if ! command -v git &> /dev/null; then
    echo "❌ git not found"
    exit 1
fi

# Check gh
if ! command -v gh &> /dev/null; then
    echo "❌ gh not found"
    exit 1
fi

echo "✓ git found: $(git --version)"
echo "✓ gh found: $(gh --version | head -1)"

# Init git
if [ ! -d ".git" ]; then
    echo "→ Initializing git..."
    git init
    git config user.email "bot@fb-sync.local"
    git config user.name "FB-Sync Bot"
fi

# Commit
echo "→ Committing..."
git add .
git commit -m "Initial commit: fb-sync v1.0.0" || echo "Nothing to commit"
git branch -M main

# Auth
echo "→ Authenticating with GitHub..."
echo "$TOKEN" | gh auth login --with-token

# Create/push repo
echo "→ Publishing to GitHub..."
if gh repo view "$REPO_NAME" &>/dev/null; then
    echo "Repository exists, pushing..."
    git push -u origin main --force
else
    gh repo create "$REPO_NAME" --public --source=. --push
fi

# Get URL
USER=$(gh api user -q .login 2>/dev/null || echo "user")
URL="https://github.com/$USER/$REPO_NAME"

echo ""
echo "✅ SUCCESS!"
echo "📁 Repository: $URL"
echo ""
echo "⚠️  DELETE TOKEN NOW: https://github.com/settings/tokens"
