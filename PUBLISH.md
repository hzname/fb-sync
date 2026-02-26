# Публикация fb-sync на GitHub

## Быстрый старт (Docker)

### 1. Сборка образа с git
```bash
cd /home/sg/.openclaw/workspace/fb-sync
docker build -f Dockerfile.dev -t fb-sync:dev .
```

### 2. Запуск контейнера
```bash
# Интерактивный режим
docker run -it -v $(pwd):/workspace fb-sync:dev

# Внутри контейнера выполни:
echo "YOUR_TOKEN_HERE" | gh auth login --with-token
/usr/local/bin/publish
```

### 3. Или через docker-compose
```bash
export GH_TOKEN=YOUR_GITHUB_TOKEN_HERE
docker-compose -f docker-compose.publish.yml run publish
```

## Ручная публикация (если git установлен)

```bash
cd /home/sg/.openclaw/workspace/fb-sync
git init
git add .
git commit -m "Initial commit: fb-sync v1.0.0"
git branch -M main
echo "YOUR_TOKEN_HERE" | gh auth login --with-token
gh repo create fb-sync --public --source=. --push
```

**⚠️ ВАЖНО: Используй свой токен и отзови его после публикации!**
https://github.com/settings/tokens
