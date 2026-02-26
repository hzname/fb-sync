#!/bin/bash
# setup-github.sh - Настройка GitHub CLI для публикации fb-sync

echo "=== Настройка GitHub CLI для fb-sync ==="

# Проверка наличия gh
if ! command -v gh &> /dev/null; then
    echo "❌ GitHub CLI (gh) не установлен"
    echo "Установка: https://cli.github.com/"
    exit 1
fi

echo "✓ GitHub CLI найден"

# Проверка авторизации
if gh auth status &> /dev/null; then
    echo "✓ Уже авторизован в GitHub"
    gh auth status
else
    echo "🔐 Необходима авторизация в GitHub"
    echo "Запускаю gh auth login..."
    gh auth login
fi

echo ""
echo "=== Настройка git ==="
cd /home/sg/.openclaw/workspace/fb-sync

git init
git config user.name "$(gh api user -q .login)"
git config user.email "$(gh api user -q .email || echo 'user@example.com')"

echo "✓ Git настроен"
echo ""
echo "=== Публикация репозитория ==="

# Создание репозитория
REPO_NAME="fb-sync"
echo "Создание репозитория: $REPO_NAME"

if gh repo view "$REPO_NAME" &> /dev/null; then
    echo "⚠ Репозиторий $REPO_NAME уже существует"
    read -p "Удалить и создать заново? (y/N) " -n 1 -r
    echo
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        gh repo delete "$REPO_NAME" --yes
        gh repo create "$REPO_NAME" --public --source=. --push
    else
        echo "Обновление существующего репозитория..."
        git remote add origin "https://github.com/$(gh api user -q .login)/$REPO_NAME.git" 2>/dev/null || true
        git push -u origin main --force
    fi
else
    gh repo create "$REPO_NAME" --public --source=. --push
fi

echo ""
echo "✅ Готово! Репозиторий опубликован:"
echo "   https://github.com/$(gh api user -q .login)/$REPO_NAME"
